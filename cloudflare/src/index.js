import { DurableObject } from "cloudflare:workers";

const MAX_PLAYERS_PER_ROOM = 16;
const MAX_ROOM_LENGTH = 32;

function cleanRoomName(value) {
  if (!/^[a-zA-Z0-9_-]{1,32}$/.test(value || "")) return null;
  return value.toLowerCase().slice(0, MAX_ROOM_LENGTH);
}

function finiteNumber(value, min, max, fallback = 0) {
  const number = Number(value);
  if (!Number.isFinite(number)) return fallback;
  return Math.max(min, Math.min(max, number));
}

function publicPlayer(player) {
  return {
    id: player.id,
    name: player.name,
    x: player.x,
    y: player.y,
    z: player.z,
    qx: player.qx,
    qy: player.qy,
    qz: player.qz,
    qw: player.qw,
    yaw: player.yaw,
    plane: player.plane,
    mode: player.mode,
    health: player.health,
    kills: player.kills,
    deaths: player.deaths,
  };
}

function distanceToShot(point, origin, direction, maxRange) {
  const px = point.x - origin.x;
  const py = point.y - origin.y;
  const pz = point.z - origin.z;
  const along = Math.max(0, Math.min(maxRange,
    px * direction.x + py * direction.y + pz * direction.z));
  const dx = px - direction.x * along;
  const dy = py - direction.y * along;
  const dz = pz - direction.z * along;
  return { distanceSquared: dx * dx + dy * dy + dz * dz, along };
}

function isAlive(player) {
  return player && player.health > 0;
}

export class GameRoom extends DurableObject {
  constructor(ctx, env) {
    super(ctx, env);
  }

  async fetch(request) {
    if (request.headers.get("Upgrade")?.toLowerCase() !== "websocket") {
      return new Response("Upgrade to WebSocket required.", { status: 426 });
    }
    if (request.method !== "GET") {
      return new Response("GET required.", { status: 405 });
    }

    const current = this.ctx.getWebSockets();
    if (current.length >= MAX_PLAYERS_PER_ROOM) {
      return new Response("Room is full (16 pilots maximum).", { status: 429 });
    }

    const url = new URL(request.url);
    const room = cleanRoomName(url.pathname.split("/").filter(Boolean).pop());
    if (!room) return new Response("Invalid room code.", { status: 400 });

    const players = [];
    for (const socket of current) {
      try {
        const attachment = socket.deserializeAttachment();
        if (isAlive(attachment)) players.push(publicPlayer(attachment));
      } catch {
        // A socket without a restorable attachment is ignored.
      }
    }

    const pair = new WebSocketPair();
    const [client, server] = Object.values(pair);
    const id = crypto.randomUUID();
    const player = {
      id,
      name: "PILOT-" + id.slice(0, 4).toUpperCase(),
      x: 0, y: 0, z: 0,
      qx: 0, qy: 0, qz: 0, qw: 1,
      yaw: 0,
      plane: 0,
      mode: 0,
      health: 100,
      kills: 0,
      deaths: 0,
      lastUpdate: 0,
      lastGunAt: 0,
      lastPistolAt: 0,
      lastMissileAt: 0,
      deadAt: 0,
    };

    this.ctx.acceptWebSocket(server);
    server.serializeAttachment(player);
    server.send(JSON.stringify({ type: "welcome", id: player.id, players }));
    this.broadcast({ type: "join", player: publicPlayer(player) }, server);

    return new Response(null, { status: 101, webSocket: client });
  }

  async webSocketMessage(socket, message) {
    if (typeof message !== "string" || message.length > 2048) return;

    let packet;
    try {
      packet = JSON.parse(message);
    } catch {
      return;
    }

    let player;
    try {
      player = socket.deserializeAttachment();
    } catch {
      return;
    }
    if (!player) return;

    const now = Date.now();

    if (packet?.type === "state") {
      this.handleState(socket, player, packet, now);
      return;
    }
    if (packet?.type === "fire") {
      await this.handleFire(socket, player, packet, now);
      return;
    }
    if (packet?.type === "respawn") {
      this.handleRespawn(socket, player, now);
    }
  }

  handleState(socket, player, packet, now) {
    if (!isAlive(player)) return;
    // State snapshots are limited to 25 Hz per pilot.
    if (now - player.lastUpdate < 35) return;

    const qx = finiteNumber(packet.qx, -1, 1);
    const qy = finiteNumber(packet.qy, -1, 1);
    const qz = finiteNumber(packet.qz, -1, 1);
    const qw = finiteNumber(packet.qw, -1, 1, 1);
    const qLength = Math.hypot(qx, qy, qz, qw) || 1;
    player.x = finiteNumber(packet.x, -50000, 50000);
    player.y = finiteNumber(packet.y, -5000, 35000);
    player.z = finiteNumber(packet.z, -50000, 50000);
    player.qx = qx / qLength;
    player.qy = qy / qLength;
    player.qz = qz / qLength;
    player.qw = qw / qLength;
    player.yaw = finiteNumber(packet.yaw, -360000, 360000);
    player.plane = Math.round(finiteNumber(packet.plane, 0, 13));
    player.mode = Math.round(finiteNumber(packet.mode, 0, 2));
    player.lastUpdate = now;

    socket.serializeAttachment(player);
    this.broadcast({ type: "state", player: publicPlayer(player) }, socket);
  }

  async handleFire(socket, player, packet, now) {
    if (!isAlive(player)) return;
    const weapon = packet.weapon === "missile" ? "missile"
      : (packet.weapon === "pistol" ? "pistol" : "gun");

    if (weapon === "gun" && now - player.lastGunAt < 55) return;
    if (weapon === "pistol" && now - player.lastPistolAt < 190) return;
    if (weapon === "missile" && now - player.lastMissileAt < 1150) return;

    const origin = {
      x: finiteNumber(packet.x, -50000, 50000),
      y: finiteNumber(packet.y, -5000, 35000),
      z: finiteNumber(packet.z, -50000, 50000),
    };
    let dx = finiteNumber(packet.dx, -1, 1);
    let dy = finiteNumber(packet.dy, -1, 1);
    let dz = finiteNumber(packet.dz, -1, 1);
    const directionLength = Math.hypot(dx, dy, dz);
    if (directionLength < 0.5 || directionLength > 1.5) return;
    dx /= directionLength;
    dy /= directionLength;
    dz /= directionLength;
    const direction = { x: dx, y: dy, z: dz };

    // The firing point must be close to the sender's most recent snapshot.
    const originDistance = Math.hypot(origin.x - player.x, origin.y - player.y, origin.z - player.z);
    if (originDistance > (player.mode === 0 ? 85 : 12)) return;

    if (weapon === "gun") player.lastGunAt = now;
    else if (weapon === "pistol") player.lastPistolAt = now;
    else player.lastMissileAt = now;
    socket.serializeAttachment(player);

    const maxRange = weapon === "missile" ? 12000 : (weapon === "pistol" ? 1050 : 7600);
    const damage = weapon === "missile" ? 82 : (weapon === "pistol" ? 24 : 9);
    const hitRadius = weapon === "missile" ? 0 : (weapon === "pistol" ? 3.8 : 40);
    let hitTarget = null;
    let hitTargetSocket = null;
    let bestAlong = maxRange + 1;
    let missileDistance = 0;

    if (weapon === "missile") {
      const targetId = typeof packet.targetId === "string" ? packet.targetId : "";
      for (const candidateSocket of this.ctx.getWebSockets()) {
        if (candidateSocket === socket) continue;
        let candidate;
        try { candidate = candidateSocket.deserializeAttachment(); } catch { continue; }
        if (!isAlive(candidate) || candidate.id !== targetId || candidate.mode !== 0) continue;
        const tx = candidate.x - origin.x;
        const ty = candidate.y - origin.y;
        const tz = candidate.z - origin.z;
        const distance = Math.hypot(tx, ty, tz);
        if (distance < 1 || distance > maxRange) continue;
        missileDistance = distance;
        const alignment = (tx * dx + ty * dy + tz * dz) / distance;
        if (alignment < 0.42) continue;
        hitTarget = candidate;
        hitTargetSocket = candidateSocket;
        break;
      }
    } else {
      for (const candidateSocket of this.ctx.getWebSockets()) {
        if (candidateSocket === socket) continue;
        let candidate;
        try { candidate = candidateSocket.deserializeAttachment(); } catch { continue; }
        if (!isAlive(candidate)) continue;
        if (weapon === "gun" && candidate.mode !== 0) continue;
        if (weapon === "pistol" && candidate.mode === 0) continue;
        const aimPoint = candidate.mode === 1
          ? { ...candidate, y: candidate.y + 1.12 }
          : (candidate.mode === 2 ? { ...candidate, y: candidate.y + 0.95 } : candidate);
        const closest = distanceToShot(aimPoint, origin, direction, maxRange);
        if (closest.distanceSquared > hitRadius * hitRadius || closest.along >= bestAlong) continue;
        bestAlong = closest.along;
        hitTarget = candidate;
        hitTargetSocket = candidateSocket;
      }
    }

    // Every other pilot sees the same tracer/missile event.
    this.broadcast({
      type: "shot",
      shooterId: player.id,
      weapon,
      x: origin.x, y: origin.y, z: origin.z,
      dx, dy, dz,
      targetId: typeof packet.targetId === "string" ? packet.targetId : "",
    }, socket);

    if (!hitTarget || !hitTargetSocket) return;

    if (weapon === "missile") {
      // Resolve the impact after a distance-based flight time. The target may
      // move far enough from its launch snapshot to evade before impact.
      const flightMs = Math.max(450, Math.min(25000, missileDistance / 470 * 1000));
      const dueAt = now + flightMs;
      const pending = await this.ctx.storage.get("pendingMissiles") || [];
      pending.push({
        id: crypto.randomUUID(),
        dueAt,
        createdAt: now,
        shooterId: player.id,
        targetId: hitTarget.id,
        targetLaunch: { x: hitTarget.x, y: hitTarget.y, z: hitTarget.z },
        damage,
        weapon: "MISSILE",
      });
      await this.ctx.storage.put("pendingMissiles", pending);
      const currentAlarm = await this.ctx.storage.getAlarm();
      if (!currentAlarm || dueAt < currentAlarm) await this.ctx.storage.setAlarm(dueAt);
      return;
    }

    this.applyDamage(player.id, hitTargetSocket, hitTarget, weapon.toUpperCase(), damage, now);
  }

  applyDamage(shooterId, targetSocket, target, weapon, damage, now) {
    if (!isAlive(target)) return;
    target.health = Math.max(0, target.health - damage);
    targetSocket.serializeAttachment(target);
    this.broadcast({
      type: "hit",
      shooterId,
      targetId: target.id,
      weapon,
      damage,
      health: target.health,
    });

    if (target.health <= 0) {
      target.deaths += 1;
      target.deadAt = now;
      targetSocket.serializeAttachment(target);
      let shooterSocket = null;
      let shooter = null;
      for (const socket of this.ctx.getWebSockets()) {
        try {
          const candidate = socket.deserializeAttachment();
          if (candidate?.id === shooterId) {
            shooterSocket = socket;
            shooter = candidate;
            break;
          }
        } catch {
          // Ignore sockets whose attachment is no longer available.
        }
      }
      if (shooter && shooterSocket) {
        shooter.kills += 1;
        shooterSocket.serializeAttachment(shooter);
      }
      this.broadcast({
        type: "kill",
        shooterId,
        targetId: target.id,
        shooterKills: shooter?.kills ?? 0,
        targetDeaths: target.deaths,
      });
    }
  }

  async alarm() {
    const now = Date.now();
    const pending = await this.ctx.storage.get("pendingMissiles") || [];
    const remaining = [];
    for (const missile of pending) {
      if (missile.dueAt > now) {
        remaining.push(missile);
        continue;
      }
      let targetSocket = null;
      let target = null;
      for (const socket of this.ctx.getWebSockets()) {
        try {
          const candidate = socket.deserializeAttachment();
          if (candidate?.id === missile.targetId) {
            targetSocket = socket;
            target = candidate;
            break;
          }
        } catch {
          // Ignore closed or stale sockets.
        }
      }
      if (!target || !targetSocket || !isAlive(target)) continue;
      const movement = Math.hypot(
        target.x - missile.targetLaunch.x,
        target.y - missile.targetLaunch.y,
        target.z - missile.targetLaunch.z
      );
      const flightSeconds = (missile.dueAt - missile.createdAt) / 1000;
      const evadeRadius = 180 + flightSeconds * 95;
      if (movement > evadeRadius) {
        this.broadcast({ type: "miss", shooterId: missile.shooterId, targetId: missile.targetId });
        continue;
      }
      this.applyDamage(missile.shooterId, targetSocket, target, missile.weapon, missile.damage, now);
    }
    await this.ctx.storage.put("pendingMissiles", remaining);
    if (remaining.length > 0) {
      const nextAlarm = Math.min(...remaining.map(missile => missile.dueAt));
      await this.ctx.storage.setAlarm(nextAlarm);
    }
  }

  handleRespawn(socket, player, now) {
    if (isAlive(player) || !player.deadAt || now - player.deadAt < 2200) return;
    player.x = 0;
    player.y = 1800;
    player.z = 0;
    player.qx = 0;
    player.qy = 0;
    player.qz = 0;
    player.qw = 1;
    player.yaw = 0;
    player.mode = 0;
    player.health = 100;
    player.deadAt = 0;
    player.lastUpdate = now;
    socket.serializeAttachment(player);
    this.broadcast({ type: "respawn", player: publicPlayer(player) });
  }

  webSocketClose(socket) {
    this.removePlayer(socket);
  }

  webSocketError(socket) {
    this.removePlayer(socket);
  }

  removePlayer(socket) {
    try {
      const player = socket.deserializeAttachment();
      if (player?.id) this.broadcast({ type: "leave", id: player.id }, socket);
    } catch {
      // The connection may already have lost its attachment.
    }
  }

  broadcast(packet, except = null) {
    const payload = JSON.stringify(packet);
    for (const socket of this.ctx.getWebSockets()) {
      if (socket === except) continue;
      try {
        socket.send(payload);
      } catch {
        try { socket.close(1011, "Relay send failed"); } catch {}
      }
    }
  }
}

export default {
  async fetch(request, env) {
    const url = new URL(request.url);
    if (url.pathname === "/health") {
      return Response.json({ ok: true, service: "crimson-skies-multiplayer" });
    }

    const match = url.pathname.match(/^\/room\/([a-zA-Z0-9_-]{1,32})\/?$/);
    if (!match) {
      return new Response("Crimson Skies multiplayer relay. Connect to /room/{room-code}.", {
        headers: { "content-type": "text/plain; charset=utf-8" },
      });
    }
    if (request.headers.get("Upgrade")?.toLowerCase() !== "websocket") {
      return new Response("WebSocket upgrade required.", { status: 426 });
    }
    const room = cleanRoomName(match[1]);
    const id = env.ROOMS.idFromName(room);
    return env.ROOMS.get(id).fetch(request);
  },
};
