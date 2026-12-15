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
    x: player.x,
    y: player.y,
    z: player.z,
    qx: player.qx,
    qy: player.qy,
    qz: player.qz,
    qw: player.qw,
    plane: player.plane,
    mode: player.mode,
  };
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
        if (attachment) players.push(publicPlayer(attachment));
      } catch {
        // A socket without a restorable attachment is ignored.
      }
    }

    const pair = new WebSocketPair();
    const [client, server] = Object.values(pair);
    const player = {
      id: crypto.randomUUID(),
      x: 0, y: 0, z: 0,
      qx: 0, qy: 0, qz: 0, qw: 1,
      plane: 0, mode: 0,
      lastUpdate: 0,
    };

    this.ctx.acceptWebSocket(server);
    server.serializeAttachment(player);
    server.send(JSON.stringify({ type: "welcome", id: player.id, players }));
    this.broadcast({ type: "join", player: publicPlayer(player) }, server);

    return new Response(null, { status: 101, webSocket: client });
  }

  webSocketMessage(socket, message) {
    if (typeof message !== "string" || message.length > 2048) return;

    let packet;
    try {
      packet = JSON.parse(message);
    } catch {
      return;
    }
    if (packet?.type !== "state") return;

    let player;
    try {
      player = socket.deserializeAttachment();
    } catch {
      return;
    }
    if (!player) return;

    const now = Date.now();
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
    player.plane = Math.round(finiteNumber(packet.plane, 0, 13));
    player.mode = Math.round(finiteNumber(packet.mode, 0, 1));
    player.lastUpdate = now;

    socket.serializeAttachment(player);
    this.broadcast({ type: "state", player: publicPlayer(player) }, socket);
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
