package com.hummingbird.crimsonskies;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.PerspectiveCamera;
import com.badlogic.gdx.graphics.VertexAttributes;
import com.badlogic.gdx.graphics.g3d.Environment;
import com.badlogic.gdx.graphics.g3d.Material;
import com.badlogic.gdx.graphics.g3d.Model;
import com.badlogic.gdx.graphics.g3d.ModelBatch;
import com.badlogic.gdx.graphics.g3d.ModelInstance;
import com.badlogic.gdx.graphics.g3d.attributes.ColorAttribute;
import com.badlogic.gdx.graphics.g3d.utils.MeshPartBuilder;
import com.badlogic.gdx.graphics.g3d.utils.ModelBuilder;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Quaternion;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.Disposable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Compact streamed-adjacent urban sandbox: a handcrafted procedural downtown,
 * civilian traffic, pedestrians, stealable cars and a lightweight wanted system.
 * Geometry is shared between instances to keep the draw and memory costs modest.
 */
public final class OpenWorldSystem implements Disposable {
    private static final float CITY_X = TerrainWorld.cityCenterX();
    private static final float CITY_Z = TerrainWorld.cityCenterZ();
    private static final float STREET_SPACING = 210f;
    private static final float CITY_EDGE = 980f;
    private static final float MAP_RADIUS_METRES = 780f;
    private static final long CITY_SEED = 0x4352494D534F4EL;
    private static final String[] CAR_MODEL_FILES = {
        "cars/longnote.glb", "cars/bluehour.glb", "cars/windshift.glb",
        "cars/skipjack.glb", "cars/quickstep.glb"
    };
    private static final float[] CAR_ROOF_HEIGHTS = {1.27f, 1.18f, 1.35f, 1.49f, 1.29f};
    private static final String[] CAR_MODEL_PARTS = {"wheel_fl", "wheel_fr", "wheel_rl", "wheel_rr"};
    private static final float WHEEL_RADIUS_FALLBACK = 0.36f;
    private static final String[] DRIFT_RADIO = {
        "Sideways is still technically forward!",
        "That's not driving, that's interpretive dance!",
        "Tires are optional. Style is not.",
        "Smooth! Smooth-ish. Smooth adjacent."
    };
    private static final String[] AIR_RADIO = {
        "Gravity has been notified of your absence.",
        "The car flew! Briefly. Beautifully.",
        "Air time! The road missed you.",
        "And we're back on the ground! Mostly in one piece."
    };

    private final Random random = new Random(CITY_SEED);
    private final List<Building> buildings = new ArrayList<>();
    private final List<Car> cars = new ArrayList<>();
    private final List<Pedestrian> pedestrians = new ArrayList<>();
    private final List<Animal> animals = new ArrayList<>();
    private final List<FootBullet> footBullets = new ArrayList<>();
    private final Map<String, RemoteAvatar> remoteAvatars = new HashMap<>();
    private final List<CashPickup> cashPickups = new ArrayList<>();
    private final List<ModelInstance> gasStationInstances = new ArrayList<>();
    private final List<Vector3> gasStationPositions = new ArrayList<>();
    private final List<ModelInstance> settlementProps = new ArrayList<>();
    private final List<ModelInstance> settlementRoads = new ArrayList<>();
    private final List<Settlement> settlements = new ArrayList<>();
    private final List<Model> ownedModels = new ArrayList<>();
    private final Vector3 actorPosition = new Vector3();
    private final Vector3 footPosition = new Vector3();
    private final Vector3 forward = new Vector3();
    private final Vector3 right = new Vector3();
    private final Vector3 desiredCameraPosition = new Vector3();
    private final Vector3 cameraTarget = new Vector3();
    private final Vector3 movement = new Vector3();
    private final Vector3 temporary = new Vector3();
    private final Vector3 temporary2 = new Vector3();
    private final Vector3 footVelocity = new Vector3();
    private final Vector3 bulletSegment = new Vector3();
    private final Vector3 lastPistolShotOrigin = new Vector3();
    private final Vector3 lastPistolShotDirection = new Vector3();
    private final Vector3 cameraForward = new Vector3();
    private boolean pistolShotPending;
    private final Matrix4 transform = new Matrix4();

    private Model citySurfaceModel;
    private Model[] buildingModels;
    private CarModel[] carModels;
    private Model policeLightbarModel;
    private Model[] pedestrianModels;
    private Model[] pedestrianLegModels;
    private Model[] pedestrianArmModels;
    private Model[] ruralModels;
    private Model[] settlementLandmarkModels;
    private Model[] animalModels;
    private Model cashPickupModel;
    private Model gasStationModel;
    private Model pistolModel;
    private Model pistolFlashModel;
    private Model footBulletModel;
    private Model footBulletGlowModel;
    private Model dirtRoadModel;
    private Model waterTowerModel;
    private ModelInstance playerAvatar;
    private ModelInstance playerLeftLeg;
    private ModelInstance playerRightLeg;
    private ModelInstance playerLeftArm;
    private ModelInstance playerRightArm;
    private ModelInstance playerPistol;
    private ModelInstance pistolFlash;
    private ModelInstance citySurfaceInstance;
    private Car occupiedCar;
    private boolean onFoot;
    private float footYaw;
    private float cameraYaw;
    private float cameraPitch = 8f;
    private float footVerticalVelocity;
    private float footStamina = 100f;
    private float footStepPhase;
    private float muzzleFlashTimer;
    private float pistolRecoilTimer;
    private float footHealth = 100f;
    private int pistolAmmo = 12;
    private int pistolReserve = 48;
    private float pistolCooldown;
    private float wantedLevel;
    private float wantedDecay;
    private float attackCooldown;
    private float cameraSmoothing = 1f;
    private float worldClock;
    private float messageTimer;
    private String message = "DOWNTOWN  /  CIVILIAN DISTRICT";
    private String pendingRadio = "";
    private int cash = 500;

    public OpenWorldSystem() {
        buildCitySurface();
        buildBuildingModels();
        placeBuildings();
        buildRuralModels();
        placeRegionalSettlements();
        buildVehicleModels();
        buildGasStationModel();
        placeGasStations();
        buildPedestrianModels();
        buildAnimalModels();
        buildSidearmModels();
        playerAvatar = new ModelInstance(pedestrianModels[6]);
        playerLeftLeg = new ModelInstance(pedestrianLegModels[6]);
        playerRightLeg = new ModelInstance(pedestrianLegModels[6]);
        playerLeftArm = new ModelInstance(pedestrianArmModels[6]);
        playerRightArm = new ModelInstance(pedestrianArmModels[6]);
        playerPistol = new ModelInstance(pistolModel);
        pistolFlash = new ModelInstance(pistolFlashModel);
        buildCashPickupModel();
        placeCashPickups();
        populateTraffic();
        populatePedestrians();
        populateRegionalResidents();
        populateWildlife();
    }

    public boolean isOnFoot() { return onFoot; }
    public boolean isDriving() { return occupiedCar != null; }
    public String consumeRadioLine() {
        String line = pendingRadio;
        pendingRadio = "";
        return line;
    }
    public int getNetworkMode() { return !onFoot ? 0 : (occupiedCar == null ? 1 : 2); }
    public float getNetworkYaw() { return occupiedCar == null ? footYaw : occupiedCar.yaw; }
    public void getNetworkPosition(Vector3 out) { out.set(onFoot ? actorPosition : footPosition); }
    public boolean consumePistolShot(Vector3 origin, Vector3 direction) {
        if (!pistolShotPending) return false;
        origin.set(lastPistolShotOrigin);
        direction.set(lastPistolShotDirection);
        pistolShotPending = false;
        return true;
    }
    public void addRemotePistolShot(Vector3 origin, Vector3 direction) {
        Vector3 velocity = new Vector3(direction).nor().scl(175f);
        FootBullet bullet = new FootBullet(origin, velocity);
        bullet.visualOnly = true;
        footBullets.add(bullet);
        while (footBullets.size() > 48) footBullets.remove(0);
    }
    public void removeRemotePlayer(String id) { remoteAvatars.remove(id); }
    public int getWantedStars() { return MathUtils.clamp((int)Math.ceil(wantedLevel), 0, 5); }
    public int getCash() { return cash; }
    public float getHealth() { return footHealth; }
    public void applyRemoteDamage(float damage) {
        if (!onFoot) return;
        float amount = Math.max(0f, damage);
        if (occupiedCar != null) {
            occupiedCar.health = Math.max(0f, occupiedCar.health - amount);
            footHealth = occupiedCar.health;
            showMessage(footHealth > 0f ? "VEHICLE HIT BY PLAYER  /  BODY " + (int)footHealth + "%"
                : "VEHICLE DISABLED  /  WAITING FOR MULTIPLAYER RESPAWN");
        } else {
            footHealth = Math.max(0f, footHealth - amount);
            showMessage(footHealth > 0f ? "HIT BY ENEMY PILOT  /  HEALTH " + (int)footHealth + "%"
                : "DOWNED  /  WAITING FOR MULTIPLAYER RESPAWN");
        }
    }
    public float getStamina() { return footStamina; }
    public int getNearbyPedestrianCount() {
        int count = 0;
        for (Pedestrian pedestrian : pedestrians) {
            if (pedestrian.knockdownTimer <= 0f && pedestrian.position.dst2(actorPosition) < 850f * 850f) count++;
        }
        return count;
    }
    public int getNearbyAnimalCount() {
        int count = 0;
        for (Animal animal : animals) {
            if (animal.position.dst2(actorPosition) < 1400f * 1400f) count++;
        }
        return count;
    }
    public float getSpeedKph() { return occupiedCar == null ? 0f : Math.abs(occupiedCar.speed) * 3.6f; }
    public int getFuelPercent() { return occupiedCar == null ? 0 : MathUtils.clamp((int)occupiedCar.fuel, 0, 100); }
    public String getAmmoDisplay() { return pistolAmmo + "/" + pistolReserve; }
    public String getStatusName() {
        if (occupiedCar != null) return occupiedCar.police ? "POLICE CRUISER" : occupiedCar.displayName;
        return "ON FOOT";
    }
    public String getMessage() { return messageTimer > 0f ? message : ""; }
    public float getFocusX() { return onFoot ? actorPosition.x : footPosition.x; }
    public float getFocusZ() { return onFoot ? actorPosition.z : footPosition.z; }
    public String getRegionName() {
        Settlement nearest = null;
        float best = Float.MAX_VALUE;
        for (Settlement settlement : settlements) {
            float distance = actorPosition.dst2(settlement.center);
            if (distance < best) { best = distance; nearest = settlement; }
        }
        if (nearest != null && best < 2400f * 2400f) return nearest.name;
        if (Vector3.dst2(actorPosition.x, 0f, actorPosition.z, CITY_X, 0f, CITY_Z) < 1700f * 1700f) {
            return "DOWNTOWN";
        }
        return TerrainWorld.biomeName(TerrainWorld.biomeAt(actorPosition.x, actorPosition.z));
    }

    public void reset() {
        onFoot = false;
        occupiedCar = null;
        footHealth = 100f;
        pistolAmmo = 12;
        pistolReserve = 48;
        pistolCooldown = 0f;
        wantedLevel = 0f;
        wantedDecay = 0f;
        attackCooldown = 0f;
        messageTimer = 0f;
        cash = Math.max(cash, 500);
        random.setSeed(CITY_SEED);
        cars.clear();
        pedestrians.clear();
        animals.clear();
        footBullets.clear();
        remoteAvatars.clear();
        pistolShotPending = false;
        footVelocity.setZero();
        footVerticalVelocity = 0f;
        footStamina = 100f;
        muzzleFlashTimer = 0f;
        pistolRecoilTimer = 0f;
        populateTraffic();
        populatePedestrians();
        populateRegionalResidents();
        populateWildlife();
    }

    public void enterOnFoot(Vector3 aircraftPosition, Quaternion aircraftOrientation) {
        Matrix4 orientation = new Matrix4().idt().rotate(aircraftOrientation);
        forward.set(0f, 0f, -1f).rot(orientation).nor();
        right.set(1f, 0f, 0f).rot(orientation).nor();
        footPosition.set(aircraftPosition).mulAdd(right, 9.5f);
        footPosition.y = TerrainWorld.surfaceHeightAt(footPosition.x, footPosition.z) + 0.08f;
        footVelocity.setZero();
        footVerticalVelocity = 0f;
        footStamina = 100f;
        actorPosition.set(footPosition);
        seedLocalCrowd(footPosition);
        seedLocalWildlife(footPosition);
        footYaw = MathUtils.atan2(forward.x, -forward.z) * MathUtils.radiansToDegrees;
        cameraYaw = footYaw;
        cameraPitch = 8f;
        occupiedCar = null;
        onFoot = true;
        cameraSmoothing = 1f;
        pistolShotPending = false;
        Gdx.input.setCursorCatched(true);
        showMessage("ON FOOT  /  MOUSE LOOK  /  W A S D MOVE  /  R SPRINT  /  F VEHICLE");
    }

    /**
     * Called only while the player is outside the aircraft. F enters or leaves
     * cars, or returns to the parked aircraft when close enough.
     *
     * @return true while ground mode remains active.
     */
    public boolean update(float delta, Vector3 parkedAircraftPosition) {
        if (!onFoot) return false;
        worldClock += delta;
        messageTimer = Math.max(0f, messageTimer - delta);
        attackCooldown = Math.max(0f, attackCooldown - delta);
        pistolCooldown = Math.max(0f, pistolCooldown - delta);
        muzzleFlashTimer = Math.max(0f, muzzleFlashTimer - delta);
        pistolRecoilTimer = Math.max(0f, pistolRecoilTimer - delta);
        wantedDecay = Math.max(0f, wantedDecay - delta);
        if (Gdx.input.isKeyJustPressed(Input.Keys.G)) reloadPistol();
        if (Gdx.input.isKeyJustPressed(Input.Keys.B)) {
            if (occupiedCar == null) buyFirstAid();
            else refuelVehicle();
        }

        if (Gdx.input.isKeyJustPressed(Input.Keys.F)) {
            if (occupiedCar != null) {
                exitVehicle();
            } else {
                Car nearest = nearestVehicle(footPosition, 13f);
                float planeDistance = footPosition.dst(parkedAircraftPosition);
                if (nearest != null && nearest.position.dst(footPosition) < planeDistance + 1.5f) {
                    occupiedCar = nearest;
                    occupiedCar.traffic = false;
                    occupiedCar.speed = 0f;
                    occupiedCar.velocity.setZero();
                    occupiedCar.steerAngle = 0f;
                    occupiedCar.airTime = 0f;
                    occupiedCar.verticalVelocity = 0f;
                    occupiedCar.previousGroundY = occupiedCar.position.y;
                    occupiedCar.playerOwned = true;
                    footPosition.set(occupiedCar.position);
                    raiseWanted(0.85f);
                    showMessage("VEHICLE TAKEN  /  POLICE ARE WATCHING");
                    pendingRadio = "Grand theft auto? In this economy? Bold.";
                } else if (planeDistance < 18f) {
                    onFoot = false;
                    occupiedCar = null;
                    Gdx.input.setCursorCatched(false);
                    showMessage("BACK IN AIRCRAFT  /  TAXI OR TAKE OFF");
                    cameraSmoothing = 1f;
                    return false;
                } else {
                    showMessage("NO VEHICLE NEARBY  /  MOVE CLOSER");
                }
            }
        }

        if (occupiedCar != null) updatePlayerVehicle(delta);
        else updatePlayerOnFoot(delta);

        actorPosition.set(occupiedCar == null ? footPosition : occupiedCar.position);
        updateFootBullets(delta);
        collectCashPickups();
        updateTraffic(delta);
        updatePedestrians(delta);
        updateAnimals(delta);
        updatePolice(delta);
        updateWanted(delta);
        if (footHealth <= 0f) respawnAtHospital();
        return onFoot;
    }

    private void updatePlayerOnFoot(float delta) {
        if (footHealth <= 0f) {
            footVelocity.setZero();
            footVerticalVelocity = 0f;
            return;
        }
        boolean aiming = Gdx.input.isButtonPressed(Input.Buttons.RIGHT);
        boolean mouseLook = Gdx.input.isCursorCatched() || aiming;
        if (mouseLook) {
            cameraYaw -= Gdx.input.getDeltaX() * 0.18f;
            cameraPitch = MathUtils.clamp(cameraPitch - Gdx.input.getDeltaY() * 0.16f, -22f, 48f);
        }

        // Modern third-person layout: WASD moves relative to the camera,
        // while Q/E provide small manual facing corrections.
        float walk = axis(Input.Keys.W, Input.Keys.S);
        float strafe = axis(Input.Keys.D, Input.Keys.A);
        footYaw += axis(Input.Keys.E, Input.Keys.Q) * 118f * delta;
        boolean sprintHeld = Gdx.input.isKeyPressed(Input.Keys.R)
            || Gdx.input.isKeyPressed(Input.Keys.SHIFT_LEFT)
            || Gdx.input.isKeyPressed(Input.Keys.SHIFT_RIGHT);
        boolean crouching = Gdx.input.isKeyPressed(Input.Keys.CONTROL_LEFT)
            || Gdx.input.isKeyPressed(Input.Keys.CONTROL_RIGHT);
        boolean sprinting = sprintHeld && !crouching && footStamina > 1f
            && (walk != 0f || strafe != 0f);
        float maxSpeed = crouching ? 1.75f : (sprinting ? 9.8f : 4.9f);

        float radians = cameraYaw * MathUtils.degreesToRadians;
        forward.set(MathUtils.sin(radians), 0f, -MathUtils.cos(radians));
        right.set(MathUtils.cos(radians), 0f, MathUtils.sin(radians));
        movement.set(forward).scl(walk).mulAdd(right, strafe);
        if (movement.len2() > 1f) movement.nor();
        movement.scl(maxSpeed);
        if (movement.len2() > 0.02f) {
            footYaw = MathUtils.atan2(movement.x, -movement.z) * MathUtils.radiansToDegrees;
        } else if (aiming) {
            footYaw = cameraYaw;
        }

        float acceleration = movement.len2() > 0.01f ? (sprinting ? 25f : 21f) : 15f;
        float response = 1f - (float)Math.exp(-acceleration * delta);
        footVelocity.x = MathUtils.lerp(footVelocity.x, movement.x, response);
        footVelocity.z = MathUtils.lerp(footVelocity.z, movement.z, response);

        // Separate axis checks preserve wall-sliding instead of stopping the
        // character dead when only one side of the capsule meets a corner.
        temporary.set(footPosition).add(footVelocity.x * delta, 0f, 0f);
        if (!blockedByBuilding(temporary.x, temporary.z, 0.78f)
            && !blockedByVehicle(temporary, null, 1.85f)) footPosition.x = temporary.x;
        temporary.set(footPosition).add(0f, 0f, footVelocity.z * delta);
        if (!blockedByBuilding(temporary.x, temporary.z, 0.78f)
            && !blockedByVehicle(temporary, null, 1.85f)) footPosition.z = temporary.z;

        float groundY = TerrainWorld.surfaceHeightAt(footPosition.x, footPosition.z) + 0.08f;
        if (Gdx.input.isKeyJustPressed(Input.Keys.SPACE) && Math.abs(footPosition.y - groundY) < 0.16f) {
            footVerticalVelocity = 8.0f;
            showMessage("JUMP");
        }
        footVerticalVelocity -= 20f * delta;
        footPosition.y += footVerticalVelocity * delta;
        if (footPosition.y <= groundY) {
            footPosition.y = groundY;
            footVerticalVelocity = 0f;
        }

        if (sprinting) footStamina = Math.max(0f, footStamina - 23f * delta);
        else footStamina = Math.min(100f, footStamina + (crouching ? 18f : 11f) * delta);
        float horizontalSpeed = (float)Math.sqrt(footVelocity.x * footVelocity.x + footVelocity.z * footVelocity.z);
        footStepPhase += delta * horizontalSpeed * (sprinting ? 2.55f : 1.85f);

        if (Gdx.input.isKeyJustPressed(Input.Keys.V)) talkToNearestPedestrian();
        if (Gdx.input.isKeyJustPressed(Input.Keys.X) && attackCooldown <= 0f) {
            attackCooldown = 0.58f;
            Pedestrian victim = nearestPedestrian(footPosition, 3.35f);
            if (victim == null) {
                showMessage("PUNCH  /  NO ONE IN REACH");
            } else {
                victim.knockdownTimer = 10f;
                victim.panicTimer = 18f;
                victim.health = 0f;
                raiseWanted(0.58f);
                showMessage("CIVILIAN ASSAULT  /  WANTED LEVEL INCREASED");
            }
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.Z) && pistolCooldown <= 0f) firePistol();
    }

    private void talkToNearestPedestrian() {
        Pedestrian nearest = null;
        float bestDistance = 5.8f * 5.8f;
        for (Pedestrian pedestrian : pedestrians) {
            if (pedestrian.knockdownTimer > 0f) continue;
            float distance = footPosition.dst2(pedestrian.position);
            if (distance < bestDistance) {
                bestDistance = distance;
                nearest = pedestrian;
            }
        }
        if (nearest == null) {
            Animal nearestAnimal = null;
            bestDistance = 4.5f * 4.5f;
            for (Animal animal : animals) {
                float distance = footPosition.dst2(animal.position);
                if (distance < bestDistance) {
                    bestDistance = distance;
                    nearestAnimal = animal;
                }
            }
            if (nearestAnimal != null) {
                nearestAnimal.panicTimer = Math.max(nearestAnimal.panicTimer, 2.5f);
                showMessage("WILDLIFE  /  IT BACKS AWAY CAUTIOUSLY");
            } else {
                showMessage("NO ONE CLOSE ENOUGH TO TALK TO");
            }
            return;
        }

        nearest.conversationTimer = 2.4f;
        nearest.panicTimer = 0f;
        nearest.target.set(nearest.position);
        float dx = footPosition.x - nearest.position.x;
        float dz = footPosition.z - nearest.position.z;
        nearest.yaw = MathUtils.atan2(dx, -dz) * MathUtils.radiansToDegrees;

        String[] ordinaryLines = {
            "CIVILIAN  /  NICE DAY TO STAY OFF THE MAIN ROAD.",
            "CIVILIAN  /  THE OLD MILL ROAD GETS ROUGH AFTER RAIN.",
            "CIVILIAN  /  KEEP YOUR EYES OPEN OUT PAST THE RIDGE.",
            "CIVILIAN  /  THEY SAY THE LIGHTHOUSE STILL WORKS.",
            "CIVILIAN  /  THERE'S WORK AT THE RIVER DOCK IF YOU CAN HAUL.",
            "CIVILIAN  /  THE CATTLE TRAIL CUTS THROUGH THE PINE TREES."
        };
        String[] wantedLines = {
            "CIVILIAN  /  I DON'T WANT ANY TROUBLE WITH YOU.",
            "CIVILIAN  /  THE POLICE HAVE BEEN ASKING ABOUT THAT CAR.",
            "CIVILIAN  /  MAYBE YOU SHOULD PUT THAT WEAPON AWAY.",
            "CIVILIAN  /  I'M JUST TRYING TO GET HOME."
        };
        String line = wantedLevel > 0.2f
            ? wantedLines[random.nextInt(wantedLines.length)]
            : ordinaryLines[random.nextInt(ordinaryLines.length)];
        showMessage(line);
    }

    private void firePistol() {
        pistolCooldown = 0.24f;
        if (pistolAmmo <= 0) {
            showMessage("PISTOL EMPTY  /  PRESS G TO RELOAD");
            return;
        }
        pistolAmmo--;
        float yaw = cameraYaw * MathUtils.degreesToRadians;
        float pitch = cameraPitch * MathUtils.degreesToRadians;
        float horizontal = MathUtils.cos(pitch);
        forward.set(MathUtils.sin(yaw) * horizontal, MathUtils.sin(pitch),
            -MathUtils.cos(yaw) * horizontal).nor();
        right.set(MathUtils.cos(yaw), 0f, MathUtils.sin(yaw)).nor();
        Vector3 origin = new Vector3(footPosition).mulAdd(right, 0.47f)
            .add(0f, 1.18f, 0f).mulAdd(forward, 0.65f);
        float spread = Gdx.input.isButtonPressed(Input.Buttons.RIGHT) ? 0.035f : 0.16f;
        Vector3 velocity = new Vector3(forward).scl(175f)
            .mulAdd(right, MathUtils.random(-spread, spread))
            .add(MathUtils.random(-spread * 0.42f, spread * 0.42f),
                MathUtils.random(-spread * 0.42f, spread * 0.42f),
                MathUtils.random(-spread * 0.42f, spread * 0.42f));
        footBullets.add(new FootBullet(origin, velocity));
        lastPistolShotOrigin.set(origin);
        lastPistolShotDirection.set(forward);
        pistolShotPending = true;
        while (footBullets.size() > 42) footBullets.remove(0);
        muzzleFlashTimer = 0.075f;
        pistolRecoilTimer = 0.14f;
        showMessage("PISTOL  /  " + pistolAmmo + " ROUNDS LEFT");
    }

    private void updateFootBullets(float delta) {
        Iterator<FootBullet> iterator = footBullets.iterator();
        while (iterator.hasNext()) {
            FootBullet bullet = iterator.next();
            bullet.previous.set(bullet.position);
            bullet.position.mulAdd(bullet.velocity, delta);
            bullet.life -= delta;
            if (bullet.life <= 0f) {
                iterator.remove();
                continue;
            }
            if (bullet.visualOnly) continue;
            boolean hit = false;
            for (Pedestrian pedestrian : pedestrians) {
                if (pedestrian.knockdownTimer > 0f) continue;
                temporary.set(pedestrian.position).add(0f, 1.18f, 0f);
                if (distanceSquaredToSegment(temporary, bullet.previous, bullet.position) < 1.35f * 1.35f) {
                    pedestrian.health -= 70f;
                    pedestrian.panicTimer = 18f;
                    if (pedestrian.health <= 0f) {
                        pedestrian.knockdownTimer = 14f;
                        raiseWanted(1.15f);
                        showMessage("CIVILIAN SHOT  /  POLICE RESPONSE");
                    } else {
                        raiseWanted(0.8f);
                        showMessage("CIVILIAN HIT  /  POLICE ALERTED");
                    }
                    hit = true;
                    break;
                }
            }
            if (!hit) {
                for (Car car : cars) {
                    if (car.health <= 0f || car == occupiedCar) continue;
                    temporary.set(car.position).add(0f, 1.05f, 0f);
                    if (distanceSquaredToSegment(temporary, bullet.previous, bullet.position)
                        < 1.85f * 1.85f) {
                        car.health -= 28f;
                        raiseWanted(0.55f);
                        showMessage("VEHICLE HIT  /  POLICE ALERTED");
                        hit = true;
                        break;
                    }
                }
            }
            if (!hit) {
                for (Animal animal : animals) {
                    if (animal.knockdownTimer > 0f) continue;
                    if (distanceSquaredToSegment(animal.position, bullet.previous, bullet.position)
                        < 1.15f * 1.15f) {
                        animal.panicTimer = 20f;
                        animal.position.mulAdd(bullet.velocity, -0.025f);
                        raiseWanted(0.18f);
                        showMessage("WILDLIFE DISTURBED");
                        hit = true;
                        break;
                    }
                }
            }
            if (hit) iterator.remove();
        }
    }

    private float distanceSquaredToSegment(Vector3 point, Vector3 start, Vector3 end) {
        bulletSegment.set(end).sub(start);
        float length2 = bulletSegment.len2();
        if (length2 < 0.0001f) return point.dst2(start);
        float along = MathUtils.clamp(temporary2.set(point).sub(start).dot(bulletSegment)
            / length2, 0f, 1f);
        temporary2.set(start).mulAdd(bulletSegment, along);
        return point.dst2(temporary2);
    }

    private void reloadPistol() {
        if (pistolAmmo >= 12) {
            showMessage("PISTOL ALREADY LOADED");
            return;
        }
        if (pistolReserve <= 0) {
            showMessage("NO RESERVE AMMUNITION");
            return;
        }
        int load = Math.min(12 - pistolAmmo, pistolReserve);
        pistolAmmo += load;
        pistolReserve -= load;
        showMessage("PISTOL RELOADED  /  " + pistolAmmo + " + " + pistolReserve);
    }

    private void updatePlayerVehicle(float delta) {
        Car car = occupiedCar;
        CarModel model = car.model;
        float throttle = axis(Input.Keys.W, Input.Keys.S);
        float steerInput = axis(Input.Keys.D, Input.Keys.A);
        boolean handbrake = Gdx.input.isKeyPressed(Input.Keys.SPACE);
        if (car.fuel <= 0.01f) throttle = 0f;

        float yawRadians = car.yaw * MathUtils.degreesToRadians;
        forward.set((float)Math.sin(yawRadians), 0f, -(float)Math.cos(yawRadians));
        right.set((float)Math.cos(yawRadians), 0f, (float)Math.sin(yawRadians));
        float previousForwardSpeed = car.velocity.x * forward.x + car.velocity.z * forward.z;

        // Steering is limited by a lateral grip budget, so high speed gives
        // wider turns while low speed keeps a tight lock.
        float speedFactor = MathUtils.clamp(Math.abs(previousForwardSpeed) / 46f, 0f, 1f);
        float steerLimit = MathUtils.lerp(32f, 8.5f, speedFactor);
        car.steerAngle = MathUtils.lerp(car.steerAngle, steerInput * steerLimit, Math.min(1f, delta * 7.5f));
        float yawRate = previousForwardSpeed / Math.max(1.6f, model.wheelbase)
            * (float)Math.tan(car.steerAngle * MathUtils.degreesToRadians);
        float yawLimit = (handbrake ? 15f : 10.5f) / Math.max(2.5f, Math.abs(previousForwardSpeed));
        yawRate = MathUtils.clamp(yawRate, -yawLimit, yawLimit);
        car.yaw += yawRate * MathUtils.radiansToDegrees * delta;

        yawRadians = car.yaw * MathUtils.degreesToRadians;
        forward.set((float)Math.sin(yawRadians), 0f, -(float)Math.cos(yawRadians));
        right.set((float)Math.cos(yawRadians), 0f, (float)Math.sin(yawRadians));
        float forwardSpeed = car.velocity.x * forward.x + car.velocity.z * forward.z;
        float lateralSpeed = car.velocity.x * right.x + car.velocity.z * right.z;
        float maxSpeed = 46f;
        if (throttle > 0f) {
            float headroom = 1f - MathUtils.clamp(forwardSpeed / maxSpeed, 0f, 1f) * 0.92f;
            forwardSpeed += 26f * throttle * headroom * delta;
        } else if (throttle < 0f) {
            if (forwardSpeed > 1.2f) forwardSpeed -= 36f * delta;
            else forwardSpeed = Math.max(-14f, forwardSpeed - 13f * delta);
        } else {
            forwardSpeed *= (float)Math.exp(-0.38f * delta);
        }
        if (handbrake) forwardSpeed *= (float)Math.exp(-2.4f * delta);
        forwardSpeed *= (float)Math.exp(-0.055f * delta);
        // Lateral grip bleeds off slide; the handbrake lowers grip for drifts.
        float gripRate = handbrake ? 1.6f : 7.2f;
        lateralSpeed *= (float)Math.exp(-gripRate * delta);
        car.velocity.set(forward).scl(forwardSpeed).mulAdd(right, lateralSpeed);

        temporary.set(car.position).mulAdd(car.velocity, delta);
        boolean collision = blockedByBuilding(temporary.x, temporary.z, 2.1f)
            || blockedByVehicle(temporary, car, 3.3f);
        if (collision) {
            float impact = car.velocity.len();
            car.velocity.scl(-0.16f);
            forwardSpeed = -forwardSpeed * 0.16f;
            lateralSpeed = 0f;
            car.health -= impact * 0.30f + 2f;
            showMessage("VEHICLE IMPACT  /  BODY DAMAGE");
        } else {
            car.position.x = temporary.x;
            car.position.z = temporary.z;
        }
        car.position.x = MathUtils.clamp(car.position.x, CITY_X - 14500f, CITY_X + 14500f);
        car.position.z = MathUtils.clamp(car.position.z, CITY_Z - 14500f, CITY_Z + 14500f);
        car.speed = forwardSpeed;
        car.slip = lateralSpeed;

        // Sample the terrain under each wheel to drive body pitch, roll and
        // per-wheel suspension travel.
        for (int i = 0; i < 4; i++) {
            float px = model.pivots[i].x, pz = model.pivots[i].z;
            float wheelX = car.position.x + forward.x * pz - right.x * px;
            float wheelZ = car.position.z + forward.z * pz - right.z * px;
            car.wheelGround[i] = TerrainWorld.surfaceHeightAt(wheelX, wheelZ);
        }
        float frontAverage = (car.wheelGround[0] + car.wheelGround[1]) * 0.5f;
        float rearAverage = (car.wheelGround[2] + car.wheelGround[3]) * 0.5f;
        float leftAverage = (car.wheelGround[0] + car.wheelGround[2]) * 0.5f;
        float rightAverage = (car.wheelGround[1] + car.wheelGround[3]) * 0.5f;
        float groundAverage = (frontAverage + rearAverage) * 0.5f;
        float targetPitch = (float)Math.atan2(frontAverage - rearAverage,
            Math.max(1f, model.wheelbase)) * MathUtils.radiansToDegrees;
        float targetRoll = (float)Math.atan2(leftAverage - rightAverage,
            Math.max(1f, model.halfTrack * 2f)) * MathUtils.radiansToDegrees;
        float alignResponse = Math.min(1f, delta * 9f);
        car.terrainPitch = MathUtils.lerp(car.terrainPitch, targetPitch, alignResponse);
        car.terrainRoll = MathUtils.lerp(car.terrainRoll, targetRoll, alignResponse);

        if (car.airTime > 0f) {
            car.airTime += delta;
            car.verticalVelocity -= 20f * delta;
            car.position.y += car.verticalVelocity * delta;
            if (car.position.y <= groundAverage) {
                float landingSpeed = car.verticalVelocity;
                car.position.y = groundAverage;
                car.verticalVelocity = 0f;
                if (car.airTime > 0.55f) {
                    int bonus = Math.min(150, 25 + (int)(car.airTime * 35f));
                    cash += bonus;
                    showMessage("AIR TIME  /  +$" + bonus);
                    pendingRadio = AIR_RADIO[random.nextInt(AIR_RADIO.length)];
                }
                if (landingSpeed < -3f) car.bodyLiftVelocity += landingSpeed * 0.085f;
                car.airTime = 0f;
            }
        } else {
            float drop = car.previousGroundY - groundAverage;
            if (drop > 0.22f && car.velocity.len2() > 100f) {
                car.verticalVelocity = Math.min(7f, drop / Math.max(delta, 0.001f) * 0.32f);
                car.airTime = 0.001f;
            } else {
                car.position.y = groundAverage;
            }
        }
        car.previousGroundY = groundAverage;

        // Body heave, squat and roll springs sit on top of the terrain alignment.
        car.bodyLiftVelocity += (-car.bodyLift * 110f - car.bodyLiftVelocity * 10f) * delta;
        car.bodyLift = MathUtils.clamp(car.bodyLift + car.bodyLiftVelocity * delta, -0.18f, 0.16f);
        float longitudinalAccel = (forwardSpeed - previousForwardSpeed) / Math.max(delta, 0.001f);
        float lateralAccel = forwardSpeed * yawRate;
        float pitchTarget = MathUtils.clamp(longitudinalAccel * 0.16f, -5.5f, 5.5f)
            - car.bodyLiftVelocity * 0.6f;
        float rollTarget = MathUtils.clamp(-lateralAccel * 0.24f, -8f, 8f);
        car.bodyPitchVelocity += ((pitchTarget - car.bodyPitch) * 70f - car.bodyPitchVelocity * 8.5f) * delta;
        car.bodyPitch += car.bodyPitchVelocity * delta;
        car.bodyRollVelocity += ((rollTarget - car.bodyRoll) * 70f - car.bodyRollVelocity * 8.5f) * delta;
        car.bodyRoll += car.bodyRollVelocity * delta;

        car.wheelRotation = (car.wheelRotation + forwardSpeed
            / Math.max(0.1f, model.wheelRadius) * MathUtils.radiansToDegrees * delta) % 360f;
        if (Math.abs(lateralSpeed) > 4.5f && Math.abs(forwardSpeed) > 11f) {
            car.driftTime += delta;
            if (car.driftTime >= 1.3f) {
                car.driftTime = 0f;
                cash += 25;
                showMessage("DRIFT  /  +$25");
                pendingRadio = DRIFT_RADIO[random.nextInt(DRIFT_RADIO.length)];
            }
        } else {
            car.driftTime = Math.max(0f, car.driftTime - delta * 1.5f);
        }
        car.fuel = Math.max(0f, car.fuel - Math.abs(forwardSpeed) / 48f * 0.20f * delta);
        footPosition.set(car.position);

        for (Pedestrian pedestrian : pedestrians) {
            if (pedestrian.knockdownTimer > 0f) continue;
            if (pedestrian.position.dst2(car.position) < 7.0f) {
                pedestrian.knockdownTimer = 12f;
                pedestrian.health = 0f;
                pedestrian.panicTimer = 20f;
                raiseWanted(1.15f);
                car.speed *= 0.72f;
                car.velocity.scl(0.72f);
                showMessage("PEDESTRIAN STRUCK  /  POLICE RESPONSE");
            }
        }
        if (car.health <= 0f) {
            showMessage("VEHICLE DISABLED  /  EXIT WITH F");
            car.speed = 0f;
            car.velocity.setZero();
            exitVehicle();
        }
    }

    private void exitVehicle() {
        Car car = occupiedCar;
        if (car == null) return;
        float radians = car.yaw * MathUtils.degreesToRadians;
        float sideX = MathUtils.cos(radians);
        float sideZ = MathUtils.sin(radians);
        footPosition.set(car.position.x + sideX * 3.4f, car.position.y,
            car.position.z + sideZ * 3.4f);
        footPosition.y = TerrainWorld.surfaceHeightAt(footPosition.x, footPosition.z) + 0.08f;
        footYaw = car.yaw;
        car.speed *= 0.45f;
        car.velocity.scl(0.45f);
        car.steerAngle = 0f;
        occupiedCar = null;
        showMessage("VEHICLE EXITED  /  F TO ENTER ANOTHER");
    }

    private void updateTraffic(float delta) {
        for (Car car : cars) {
            if (!car.traffic || car.police || car == occupiedCar) continue;
            car.position.mulAdd(car.direction, car.speed * delta);
            if (car.direction.z != 0f) {
                if (car.position.z < CITY_Z - 890f) car.position.z = CITY_Z + 890f;
                if (car.position.z > CITY_Z + 890f) car.position.z = CITY_Z - 890f;
            } else {
                if (car.position.x < CITY_X - 890f) car.position.x = CITY_X + 890f;
                if (car.position.x > CITY_X + 890f) car.position.x = CITY_X - 890f;
            }
            car.alignToTerrain(delta);
            car.wheelRotation = (car.wheelRotation + car.speed * delta
                / Math.max(0.1f, car.model.wheelRadius) * MathUtils.radiansToDegrees) % 360f;
        }
    }

    private void updatePedestrians(float delta) {
        for (Pedestrian pedestrian : pedestrians) {
            if (pedestrian.knockdownTimer > 0f) {
                pedestrian.knockdownTimer -= delta;
                if (pedestrian.knockdownTimer <= 0f) {
                    pedestrian.health = 100f;
                    pedestrian.position.set(pedestrian.spawnPosition);
                    pedestrian.target.set(pedestrian.spawnPosition);
                    pedestrian.panicTimer = 0f;
                }
                continue;
            }

            pedestrian.conversationTimer = Math.max(0f, pedestrian.conversationTimer - delta);
            if (pedestrian.conversationTimer > 0f) {
                temporary.set(actorPosition).sub(pedestrian.position);
                if (temporary.len2() > 0.01f) {
                    pedestrian.yaw = MathUtils.atan2(temporary.x, -temporary.z) * MathUtils.radiansToDegrees;
                }
                pedestrian.target.set(pedestrian.position);
                continue;
            }
            float distance = pedestrian.position.dst(actorPosition);
            // Civilians keep walking normally until the player gets close or
            // causes trouble; this prevents the whole town fleeing at once.
            if (distance < 10f || (wantedLevel > 0.2f && distance < 95f)) {
                pedestrian.panicTimer = Math.max(pedestrian.panicTimer,
                    distance < 12f ? 7.5f : 3.0f);
            }
            pedestrian.panicTimer = Math.max(0f, pedestrian.panicTimer - delta);
            if (pedestrian.panicTimer > 0f) {
                temporary.set(pedestrian.position).sub(actorPosition);
                if (temporary.len2() < 0.1f) temporary.set(1f, 0f, 0f);
                temporary.nor();
                pedestrian.target.set(pedestrian.position).mulAdd(temporary, 80f);
            } else if (pedestrian.position.dst2(pedestrian.target) < 4f
                || random.nextFloat() < delta * 0.018f) {
                float wanderAngle = random.nextFloat() * MathUtils.PI2;
                float wanderRadius = 16f + random.nextFloat() * 88f;
                pedestrian.target.set(
                    pedestrian.spawnPosition.x + MathUtils.cos(wanderAngle) * wanderRadius,
                    0f,
                    pedestrian.spawnPosition.z + MathUtils.sin(wanderAngle) * wanderRadius);
            }

            temporary.set(pedestrian.target).sub(pedestrian.position);
            temporary.y = 0f;
            float distanceToTarget = temporary.len();
            if (distanceToTarget > 0.5f) {
                temporary.scl(1f / distanceToTarget);
                float speed = pedestrian.panicTimer > 0f ? 5.0f : 1.25f;
                temporary.scl(speed * delta);
                pedestrian.position.add(temporary);
                pedestrian.yaw = MathUtils.atan2(temporary.x, -temporary.z) * MathUtils.radiansToDegrees;
            }
            pedestrian.position.y = TerrainWorld.surfaceHeightAt(
                pedestrian.position.x, pedestrian.position.z) + 0.08f;
            pedestrian.walkPhase += delta * (pedestrian.panicTimer > 0f ? 15f : 5f);
        }
    }

    private void updatePolice(float delta) {
        if (wantedLevel < 0.75f) return;
        int required = MathUtils.clamp((int)Math.ceil(wantedLevel), 1, 5);
        int activePolice = 0;
        for (Car car : cars) if (car.police && car.health > 0f) activePolice++;
        while (activePolice < required) {
            float angle = random.nextFloat() * MathUtils.PI2;
            float spawnX = CITY_X + MathUtils.cos(angle) * 1050f;
            float spawnZ = CITY_Z + MathUtils.sin(angle) * 1050f;
            Car patrol = new Car(3, spawnX, spawnZ, 0f, false);
            patrol.police = true;
            patrol.traffic = false;
            patrol.speed = 0f;
            cars.add(patrol);
            activePolice++;
        }

        actorPosition.set(occupiedCar == null ? footPosition : occupiedCar.position);
        for (Car car : cars) {
            if (!car.police || car.health <= 0f) continue;
            temporary.set(actorPosition).sub(car.position);
            temporary.y = 0f;
            float distance = temporary.len();
            if (distance > 6f) {
                temporary.nor();
                float targetYaw = MathUtils.atan2(temporary.x, -temporary.z) * MathUtils.radiansToDegrees;
                car.yaw = lerpAngle(car.yaw, targetYaw, Math.min(1f, delta * 1.8f));
                float chaseSpeed = MathUtils.clamp(distance * 0.72f, 12f, 34f);
                forward.set(MathUtils.sin(car.yaw * MathUtils.degreesToRadians), 0f,
                    -MathUtils.cos(car.yaw * MathUtils.degreesToRadians));
                car.position.mulAdd(forward, chaseSpeed * delta);
                car.speed = chaseSpeed;
                car.wheelRotation = (car.wheelRotation + chaseSpeed * delta
                    / Math.max(0.1f, car.model.wheelRadius) * MathUtils.radiansToDegrees) % 360f;
            } else {
                car.speed = 0f;
                if (occupiedCar == null) {
                    footHealth = Math.max(0f, footHealth - 5.5f * delta);
                    footPosition.mulAdd(temporary.nor(), -1.8f * delta);
                } else {
                    occupiedCar.health -= 4.5f * delta;
                }
            }
            car.alignToTerrain(delta);
        }
    }

    private void updateWanted(float delta) {
        if (wantedLevel <= 0f) {
            for (Car car : cars) if (car.police) car.health = 0f;
            return;
        }
        boolean policeNearby = false;
        for (Car car : cars) {
            if (car.police && car.position.dst2(actorPosition) < 560f * 560f) {
                policeNearby = true;
                break;
            }
        }
        if (policeNearby) wantedDecay = 14f;
        else if (wantedDecay <= 0f) wantedLevel = Math.max(0f, wantedLevel - 0.025f * delta);
    }

    private void raiseWanted(float amount) {
        wantedLevel = Math.min(5f, wantedLevel + amount);
        wantedDecay = 24f;
    }

    private void respawnAtHospital() {
        footHealth = 100f;
        cash = Math.max(0, cash - 100);
        wantedLevel = 0f;
        occupiedCar = null;
        footPosition.set(CITY_X + 170f, TerrainWorld.cityGroundLevel(), CITY_Z + 150f);
        showMessage("HOSPITAL RELEASE  /  $100 MEDICAL FEE");
    }

    private Car nearestVehicle(Vector3 point, float range) {
        Car nearest = null;
        float best = range * range;
        for (Car car : cars) {
            if (car.police || car.health <= 0f) continue;
            float distance = point.dst2(car.position);
            if (distance < best) {
                best = distance;
                nearest = car;
            }
        }
        return nearest;
    }

    private Pedestrian nearestPedestrian(Vector3 point, float range) {
        Pedestrian nearest = null;
        float best = range * range;
        for (Pedestrian pedestrian : pedestrians) {
            if (pedestrian.knockdownTimer > 0f) continue;
            float distance = point.dst2(pedestrian.position);
            if (distance < best) {
                best = distance;
                nearest = pedestrian;
            }
        }
        return nearest;
    }

    public boolean collidesWithBuilding(float x, float y, float z, float radius) {
        for (Building building : buildings) {
            if (Math.abs(x - building.x) > building.halfWidth + radius
                || Math.abs(z - building.z) > building.halfDepth + radius) continue;
            float ground = TerrainWorld.surfaceHeightAt(building.x, building.z);
            if (y >= ground - radius && y <= ground + building.height + radius) return true;
        }
        return false;
    }

    private boolean blockedByBuilding(float x, float z, float radius) {
        for (Building building : buildings) {
            if (Math.abs(x - building.x) < building.halfWidth + radius
                && Math.abs(z - building.z) < building.halfDepth + radius) return true;
        }
        return false;
    }

    private boolean blockedByVehicle(Vector3 point, Car ignored, float radius) {
        for (Car car : cars) {
            if (car == ignored || car.health <= 0f) continue;
            if (point.dst2(car.position) < radius * radius) return true;
        }
        return false;
    }


    private void refuelVehicle() {
        if (occupiedCar == null) return;
        if (!nearFuelStation(occupiedCar.position, 58f)) {
            showMessage("NO FUEL STATION NEARBY  /  CHECK THE MAP");
            return;
        }
        if (occupiedCar.fuel >= 99f) {
            showMessage("TANK ALREADY FULL");
            return;
        }
        if (cash < 50) {
            showMessage("REFUEL COSTS $50");
            return;
        }
        cash -= 50;
        occupiedCar.fuel = 100f;
        showMessage("TANK FULL  /  $50 PAID");
    }

    private boolean nearFuelStation(Vector3 position, float range) {
        float range2 = range * range;
        for (Vector3 station : gasStationPositions) {
            float dx = position.x - station.x;
            float dz = position.z - station.z;
            if (dx * dx + dz * dz <= range2) return true;
        }
        return false;
    }

    private void populateTraffic() {
        for (int i = 0; i < 42; i++) {
            boolean vertical = random.nextBoolean();
            int street = random.nextInt(9) - 4;
            float direction = random.nextBoolean() ? -1f : 1f;
            float x, z, dx, dz;
            if (vertical) {
                x = CITY_X + street * STREET_SPACING + direction * 4.7f;
                z = CITY_Z + random.nextFloat() * 1640f - 820f;
                dx = 0f;
                dz = direction;
            } else {
                z = CITY_Z + street * STREET_SPACING + direction * 4.7f;
                x = CITY_X + random.nextFloat() * 1640f - 820f;
                dx = direction;
                dz = 0f;
            }
            Car car = new Car(random.nextInt(5), x, z, MathUtils.atan2(dx, -dz)
                * MathUtils.radiansToDegrees, true);
            car.direction.set(dx, 0f, dz);
            car.speed = 8.5f + random.nextFloat() * 8.0f;
            cars.add(car);
        }
    }

    private void populatePedestrians() {
        // Dense sidewalk population so a player can see people from the first
        // block, not only after walking through the entire downtown grid.
        for (int i = 0; i < 104; i++) {
            boolean vertical = random.nextBoolean();
            int street = random.nextInt(9) - 4;
            float side = random.nextBoolean() ? -1f : 1f;
            float x, z;
            if (vertical) {
                x = CITY_X + street * STREET_SPACING + side * (12.4f + random.nextFloat() * 3.2f);
                z = CITY_Z + random.nextFloat() * 1740f - 870f;
            } else {
                z = CITY_Z + street * STREET_SPACING + side * (12.4f + random.nextFloat() * 3.2f);
                x = CITY_X + random.nextFloat() * 1740f - 870f;
            }
            if (!blockedByBuilding(x, z, 1.1f)) {
                pedestrians.add(new Pedestrian(random.nextInt(pedestrianModels.length), x, z));
            }
        }
    }

    private void seedLocalCrowd(Vector3 center) {
        float downtownDistance = Vector3.dst(center.x, 0f, center.z, CITY_X, 0f, CITY_Z);
        if (downtownDistance > 2200f) return;
        int nearby = 0;
        for (Pedestrian pedestrian : pedestrians) {
            if (pedestrian.knockdownTimer <= 0f && pedestrian.position.dst2(center) < 210f * 210f) nearby++;
        }
        int attempts = 0;
        while (nearby < 18 && attempts++ < 100) {
            float angle = random.nextFloat() * MathUtils.PI2;
            float distance = 24f + random.nextFloat() * 170f;
            float x = center.x + MathUtils.cos(angle) * distance;
            float z = center.z + MathUtils.sin(angle) * distance;
            if (Vector3.dst(x, 0f, z, CITY_X, 0f, CITY_Z) > 1050f
                || blockedByBuilding(x, z, 1.1f)) continue;
            pedestrians.add(new Pedestrian(random.nextInt(pedestrianModels.length), x, z));
            nearby++;
        }
    }

    private void populateRegionalResidents() {
        for (Settlement settlement : settlements) {
            Random townRandom = new Random(CITY_SEED ^ (long)settlement.biome * 0x45D9F3BL);
            int count = 7 + townRandom.nextInt(5);
            for (int i = 0; i < count; i++) {
                float angle = townRandom.nextFloat() * MathUtils.PI2;
                float radius = 28f + townRandom.nextFloat() * 105f;
                float x = settlement.center.x + MathUtils.cos(angle) * radius;
                float z = settlement.center.z + MathUtils.sin(angle) * radius;
                pedestrians.add(new Pedestrian(townRandom.nextInt(pedestrianModels.length), x, z));
            }
            // A couple of parked cars give the rural settlements a lived-in feel.
            for (int i = 0; i < 2; i++) {
                float x = settlement.center.x + (i == 0 ? -35f : 38f);
                float z = settlement.center.z + 28f;
                cars.add(new Car(i == 0 ? 2 : 0, x, z, i == 0 ? 90f : -90f, false));
            }
        }
    }

    private void populateWildlife() {
        int[] habitats = {TerrainWorld.BIOME_FOREST, TerrainWorld.BIOME_PLAINS,
            TerrainWorld.BIOME_HIGHLANDS, TerrainWorld.BIOME_COAST,
            TerrainWorld.BIOME_VOLCANIC, TerrainWorld.BIOME_RIVERLAND};
        int[] species = {0, 1, 3, 2, 2, 4};
        for (int habitat = 0; habitat < habitats.length; habitat++) {
            int spawned = 0;
            int attempts = 0;
            while (spawned < 13 && attempts++ < 420) {
                float angle = random.nextFloat() * MathUtils.PI2;
                float radius = 2600f + random.nextFloat() * 8000f;
                float x = CITY_X + MathUtils.cos(angle) * radius;
                float z = CITY_Z + MathUtils.sin(angle) * radius;
                if (TerrainWorld.biomeAt(x, z) != habitats[habitat]) continue;
                float ground = TerrainWorld.surfaceHeightAt(x, z);
                if (ground < 3f || ground > 260f || TerrainWorld.isHydraulicMiningZone(x, z)) continue;
                float slopeX = TerrainWorld.surfaceHeightAt(x + 18f, z)
                    - TerrainWorld.surfaceHeightAt(x - 18f, z);
                float slopeZ = TerrainWorld.surfaceHeightAt(x, z + 18f)
                    - TerrainWorld.surfaceHeightAt(x, z - 18f);
                if ((float)Math.sqrt(slopeX * slopeX + slopeZ * slopeZ) > 34f) continue;
                animals.add(new Animal(species[habitat], x, z));
                spawned++;
            }
        }
    }

    private void seedLocalWildlife(Vector3 center) {
        if (Vector3.dst(center.x, 0f, center.z, CITY_X, 0f, CITY_Z) < 1900f) return;
        int nearby = 0;
        for (Animal animal : animals) if (animal.position.dst2(center) < 220f * 220f) nearby++;
        if (nearby >= 3) return;
        int biome = TerrainWorld.biomeAt(center.x, center.z);
        int type = biome == TerrainWorld.BIOME_RIVERLAND ? 4
            : (biome == TerrainWorld.BIOME_HIGHLANDS ? 3
            : (biome == TerrainWorld.BIOME_COAST ? 2
            : (biome == TerrainWorld.BIOME_FOREST ? 0 : 1)));
        for (int i = nearby; i < 5; i++) {
            float angle = random.nextFloat() * MathUtils.PI2;
            float radius = 55f + random.nextFloat() * 165f;
            float x = center.x + MathUtils.cos(angle) * radius;
            float z = center.z + MathUtils.sin(angle) * radius;
            if (TerrainWorld.surfaceHeightAt(x, z) > 3f) animals.add(new Animal(type, x, z));
        }
    }


    private void buildCashPickupModel() {
        ModelBuilder builder = new ModelBuilder();
        long attributes = VertexAttributes.Usage.Position | VertexAttributes.Usage.Normal;
        builder.begin();
        MeshPartBuilder bundle = builder.part("cash-bundle", GL20.GL_TRIANGLES, attributes,
            new Material(ColorAttribute.createDiffuse(new Color(0.10f, 0.46f, 0.25f, 1f)),
                ColorAttribute.createEmissive(new Color(0.015f, 0.07f, 0.03f, 1f))));
        MeshPartBuilder band = builder.part("gold-cash-band", GL20.GL_TRIANGLES, attributes,
            new Material(ColorAttribute.createDiffuse(new Color(0.83f, 0.66f, 0.25f, 1f))));
        addBox(bundle, 0f, 0f, 0f, 0.9f, 0.42f, 0.58f);
        addBox(band, 0f, 0.02f, 0f, 0.18f, 0.45f, 0.60f);
        cashPickupModel = builder.end();
        ownedModels.add(cashPickupModel);
    }

    private void placeCashPickups() {
        for (int i = 0; i < 28; i++) {
            boolean verticalStreet = (i & 1) == 0;
            int street = (i % 9) - 4;
            float side = (i % 4 < 2) ? -1f : 1f;
            float along = -710f + ((i * 263) % 1420);
            float x = verticalStreet
                ? CITY_X + street * STREET_SPACING + side * 15f
                : CITY_X + along;
            float z = verticalStreet
                ? CITY_Z + along
                : CITY_Z + street * STREET_SPACING + side * 15f;
            Vector3 position = new Vector3(x,
                TerrainWorld.surfaceHeightAt(x, z) + 0.70f, z);
            cashPickups.add(new CashPickup(position));
        }
    }

    private void collectCashPickups() {
        for (CashPickup pickup : cashPickups) {
            if (pickup.collected) continue;
            float range = occupiedCar == null ? 3.2f : 5.0f;
            if (actorPosition.dst2(pickup.position) <= range * range) {
                pickup.collected = true;
                cash += 50;
                showMessage("CASH FOUND  /  +$50");
            }
        }
    }

    private void buyFirstAid() {
        if (footHealth >= 99.5f) {
            showMessage("HEALTH ALREADY FULL");
        } else if (cash < 100) {
            showMessage("FIRST AID COSTS $100");
        } else {
            cash -= 100;
            footHealth = Math.min(100f, footHealth + 55f);
            showMessage("FIRST AID  /  HEALTH RESTORED");
        }
    }

    private void buildCitySurface() {
        ModelBuilder builder = new ModelBuilder();
        long attributes = VertexAttributes.Usage.Position | VertexAttributes.Usage.Normal;
        builder.begin();
        MeshPartBuilder asphalt = builder.part("asphalt", GL20.GL_TRIANGLES, attributes,
            diffuse(new Color(0.105f, 0.115f, 0.13f, 1f)));
        MeshPartBuilder sidewalk = builder.part("concrete-sidewalk", GL20.GL_TRIANGLES, attributes,
            diffuse(new Color(0.50f, 0.48f, 0.43f, 1f)));
        MeshPartBuilder lanePaint = builder.part("road-markings", GL20.GL_TRIANGLES, attributes,
            diffuse(new Color(0.91f, 0.78f, 0.43f, 1f)));
        MeshPartBuilder crosswalk = builder.part("crosswalks", GL20.GL_TRIANGLES, attributes,
            diffuse(new Color(0.80f, 0.81f, 0.78f, 1f)));
        MeshPartBuilder greenery = builder.part("park-grass", GL20.GL_TRIANGLES, attributes,
            diffuse(new Color(0.12f, 0.28f, 0.19f, 1f)));
        MeshPartBuilder trunk = builder.part("park-tree-trunks", GL20.GL_TRIANGLES, attributes,
            diffuse(new Color(0.25f, 0.16f, 0.09f, 1f)));
        MeshPartBuilder foliage = builder.part("park-tree-crowns", GL20.GL_TRIANGLES, attributes,
            diffuse(new Color(0.10f, 0.29f, 0.18f, 1f)));
        MeshPartBuilder streetMetal = builder.part("street-furniture", GL20.GL_TRIANGLES, attributes,
            diffuse(new Color(0.13f, 0.16f, 0.18f, 1f)));
        MeshPartBuilder lampGlass = builder.part("street-lamp-glass", GL20.GL_TRIANGLES, attributes,
            new Material(ColorAttribute.createDiffuse(new Color(0.96f, 0.68f, 0.37f, 1f)),
                ColorAttribute.createEmissive(new Color(0.55f, 0.25f, 0.07f, 1f))));

        float ground = TerrainWorld.cityGroundLevel();
        for (int i = -4; i <= 4; i++) {
            float offset = i * STREET_SPACING;
            addBox(asphalt, CITY_X + offset, ground + 0.18f, CITY_Z, 20f, 0.32f, 1900f);
            addBox(asphalt, CITY_X, ground + 0.18f, CITY_Z + offset, 1900f, 0.32f, 20f);
            for (int d = -880; d <= 880; d += 44) {
                addBox(lanePaint, CITY_X + offset, ground + 0.37f, CITY_Z + d, 0.42f, 0.035f, 15f);
                addBox(lanePaint, CITY_X + d, ground + 0.37f, CITY_Z + offset, 15f, 0.035f, 0.42f);
            }
            addBox(sidewalk, CITY_X + offset - 14f, ground + 0.42f, CITY_Z, 5.5f, 0.55f, 1900f);
            addBox(sidewalk, CITY_X + offset + 14f, ground + 0.42f, CITY_Z, 5.5f, 0.55f, 1900f);
            addBox(sidewalk, CITY_X, ground + 0.42f, CITY_Z + offset - 14f, 1900f, 0.55f, 5.5f);
            addBox(sidewalk, CITY_X, ground + 0.42f, CITY_Z + offset + 14f, 1900f, 0.55f, 5.5f);
        }

        for (int ix = -4; ix <= 4; ix += 2) {
            for (int iz = -4; iz <= 4; iz += 2) {
                float x = CITY_X + ix * STREET_SPACING;
                float z = CITY_Z + iz * STREET_SPACING;
                for (int stripe = -4; stripe <= 4; stripe++) {
                    addBox(crosswalk, x + stripe * 1.8f, ground + 0.38f, z - 15f, 0.95f, 0.04f, 7f);
                    addBox(crosswalk, x + stripe * 1.8f, ground + 0.38f, z + 15f, 0.95f, 0.04f, 7f);
                    addBox(crosswalk, x - 15f, ground + 0.38f, z + stripe * 1.8f, 7f, 0.04f, 0.95f);
                    addBox(crosswalk, x + 15f, ground + 0.38f, z + stripe * 1.8f, 7f, 0.04f, 0.95f);
                }
            }
        }

        // A four-block civic park breaks up the dense street canyon.
        float parkX = CITY_X + 105f;
        float parkZ = CITY_Z + 105f;
        addBox(greenery, parkX, ground + 0.48f, parkZ, 175f, 0.42f, 175f);
        for (int i = 0; i < 25; i++) {
            float x = parkX + (random.nextFloat() - 0.5f) * 148f;
            float z = parkZ + (random.nextFloat() - 0.5f) * 148f;
            transform.idt().setToTranslation(x, ground + 0.9f, z);
            trunk.setVertexTransform(transform);
            trunk.cylinder(0.75f, 6.5f, 0.75f, 7);
            transform.idt().setToTranslation(x, ground + 5.3f, z);
            foliage.setVertexTransform(transform);
            foliage.cone(8f, 10f, 8f, 7);
        }

        // Repeated street lamps and utility poles give the avenues a human scale.
        for (int street = -4; street <= 4; street++) {
            for (int along = -3; along <= 3; along++) {
                float x = CITY_X + street * STREET_SPACING + 19f;
                float z = CITY_Z + along * 245f;
                transform.idt().setToTranslation(x, ground + 4.9f, z);
                streetMetal.setVertexTransform(transform);
                streetMetal.cylinder(0.22f, 9.4f, 0.22f, 7);
                addBox(streetMetal, x + 1.2f, ground + 9.4f, z, 2.6f, 0.20f, 0.22f);
                addBox(lampGlass, x + 2.2f, ground + 9.25f, z, 1.2f, 0.38f, 0.62f);
            }
        }

        citySurfaceModel = builder.end();
        ownedModels.add(citySurfaceModel);
        citySurfaceInstance = new ModelInstance(citySurfaceModel);
    }

    private void buildBuildingModels() {
        buildingModels = new Model[8];
        Color[] facades = {
            new Color(0.47f,0.46f,0.43f,1f), new Color(0.30f,0.35f,0.38f,1f),
            new Color(0.61f,0.53f,0.40f,1f), new Color(0.34f,0.39f,0.34f,1f),
            new Color(0.57f,0.57f,0.54f,1f), new Color(0.38f,0.31f,0.28f,1f),
            new Color(0.28f,0.34f,0.43f,1f), new Color(0.68f,0.63f,0.52f,1f)
        };
        for (int style = 0; style < buildingModels.length; style++) {
            ModelBuilder builder = new ModelBuilder();
            long attributes = VertexAttributes.Usage.Position | VertexAttributes.Usage.Normal;
            builder.begin();
            MeshPartBuilder wall = builder.part("facade", GL20.GL_TRIANGLES, attributes,
                new Material(ColorAttribute.createDiffuse(facades[style]),
                    ColorAttribute.createSpecular(new Color(0.18f,0.19f,0.20f,1f))));
            MeshPartBuilder glass = builder.part("window-glass", GL20.GL_TRIANGLES, attributes,
                diffuse(new Color(0.055f, 0.13f, 0.18f, 1f)));
            MeshPartBuilder trim = builder.part("facade-trim", GL20.GL_TRIANGLES, attributes,
                diffuse(new Color(0.70f, 0.69f, 0.61f, 1f)));
            MeshPartBuilder roof = builder.part("roof-equipment", GL20.GL_TRIANGLES, attributes,
                diffuse(new Color(0.22f, 0.24f, 0.25f, 1f)));

            addBox(wall, 0f, 0.5f, 0f, 1f, 1f, 1f);
            for (int row = 0; row < 7; row++) {
                float y = 0.13f + row * 0.112f;
                for (int col = 0; col < 7; col++) {
                    float x = -0.40f + col * 0.133f;
                    addBox(glass, x, y, -0.506f, 0.061f, 0.066f, 0.012f);
                    addBox(glass, x, y,  0.506f, 0.061f, 0.066f, 0.012f);
                }
                for (int col = 0; col < 5; col++) {
                    float z = -0.36f + col * 0.18f;
                    addBox(glass, -0.506f, y, z, 0.012f, 0.066f, 0.075f);
                    addBox(glass,  0.506f, y, z, 0.012f, 0.066f, 0.075f);
                }
            }
            addBox(trim, 0f, 0.035f, 0f, 1.03f, 0.055f, 1.03f);
            addBox(trim, 0f, 0.985f, 0f, 1.05f, 0.035f, 1.05f);
            addBox(roof, -0.23f, 1.035f, 0.15f, 0.20f, 0.07f, 0.24f);
            addBox(roof, 0.22f, 1.025f, -0.18f, 0.26f, 0.09f, 0.22f);
            if (style == 2 || style == 7) {
                for (int col = 0; col < 5; col++) {
                    float x = -0.40f + col * 0.20f;
                    addBox(trim, x, 0.055f, -0.516f, 0.10f, 0.15f, 0.025f);
                }
            }
            if (style == 6) {
                addBox(roof, 0f, 1.12f, 0f, 0.72f, 0.10f, 0.16f);
            }
            buildingModels[style] = builder.end();
            ownedModels.add(buildingModels[style]);
        }
    }

    private void placeBuildings() {
        for (int ix = -4; ix <= 3; ix++) {
            for (int iz = -4; iz <= 3; iz++) {
                if (ix == 0 && iz == 0) continue;
                if ((ix == -2 && iz == 2) || (ix == 2 && iz == -2)) continue;
                float x = CITY_X + (ix + 0.5f) * STREET_SPACING;
                float z = CITY_Z + (iz + 0.5f) * STREET_SPACING;
                float distance = Vector3.dst(x, 0f, z, CITY_X, 0f, CITY_Z);
                float downtown = 1f - MathUtils.clamp(distance / 920f, 0f, 1f);
                int style = random.nextInt(buildingModels.length);
                if (downtown > 0.58f) style = 1 + random.nextInt(3);
                if (Math.abs(ix) == 3 || Math.abs(iz) == 3) style = random.nextInt(4);
                float width = 126f + random.nextFloat() * 38f;
                float depth = 126f + random.nextFloat() * 38f;
                float height = 25f + random.nextFloat() * 38f + downtown * (45f + random.nextFloat() * 62f);
                if (style == 6) height += 30f;
                ModelInstance instance = new ModelInstance(buildingModels[style]);
                float baseY = TerrainWorld.surfaceHeightAt(x, z) + 0.55f;
                float rotation = random.nextBoolean() ? 0f : 90f;
                instance.transform.idt().translate(x, baseY, z).rotate(Vector3.Y, rotation)
                    .scale(width, height, depth);
                buildings.add(new Building(instance, x, z, width * 0.5f, depth * 0.5f, height));
            }
        }
    }

    private void buildRuralModels() {
        ruralModels = new Model[5];
        Color[] walls = {
            new Color(0.48f, 0.34f, 0.23f, 1f),
            new Color(0.72f, 0.66f, 0.52f, 1f),
            new Color(0.29f, 0.24f, 0.19f, 1f),
            new Color(0.45f, 0.48f, 0.47f, 1f),
            new Color(0.40f, 0.30f, 0.25f, 1f)
        };
        Color[] roofs = {
            new Color(0.34f, 0.12f, 0.085f, 1f),
            new Color(0.20f, 0.33f, 0.39f, 1f),
            new Color(0.16f, 0.14f, 0.12f, 1f),
            new Color(0.34f, 0.37f, 0.39f, 1f),
            new Color(0.21f, 0.20f, 0.18f, 1f)
        };
        for (int i = 0; i < ruralModels.length; i++) {
            ModelBuilder builder = new ModelBuilder();
            long attributes = VertexAttributes.Usage.Position | VertexAttributes.Usage.Normal;
            builder.begin();
            MeshPartBuilder wall = builder.part("house-walls", GL20.GL_TRIANGLES, attributes, diffuse(walls[i]));
            MeshPartBuilder roof = builder.part("pitched-roof", GL20.GL_TRIANGLES, attributes, diffuse(roofs[i]));
            MeshPartBuilder trim = builder.part("doors-windows-trim", GL20.GL_TRIANGLES, attributes,
                diffuse(new Color(0.10f, 0.13f, 0.14f, 1f)));
            MeshPartBuilder glass = builder.part("window-glass", GL20.GL_TRIANGLES, attributes,
                diffuse(new Color(0.10f, 0.22f, 0.25f, 1f)));
            addBox(wall, 0f, 2.6f, 0f, 12f, 5.2f, 9.5f);
            transform.idt().setToTranslation(0f, 5.8f, 0f).rotate(Vector3.Z, 35f);
            roof.setVertexTransform(transform);
            roof.box(7.3f, 0.42f, 10.5f);
            transform.idt().setToTranslation(0f, 5.8f, 0f).rotate(Vector3.Z, -35f);
            roof.setVertexTransform(transform);
            roof.box(7.3f, 0.42f, 10.5f);
            addBox(trim, 0f, 1.25f, -4.84f, 1.45f, 2.5f, 0.12f);
            addBox(glass, -3.55f, 3.2f, -4.86f, 1.8f, 1.55f, 0.10f);
            addBox(glass, 3.55f, 3.2f, -4.86f, 1.8f, 1.55f, 0.10f);
            addBox(trim, 0f, 2.55f, 4.84f, 4.0f, 0.18f, 0.12f);
            ruralModels[i] = builder.end();
            ownedModels.add(ruralModels[i]);
        }

        ModelBuilder roadBuilder = new ModelBuilder();
        long attributes = VertexAttributes.Usage.Position | VertexAttributes.Usage.Normal;
        dirtRoadModel = roadBuilder.createBox(10f, 0.16f, 230f,
            diffuse(new Color(0.31f, 0.27f, 0.20f, 1f)), attributes);
        ownedModels.add(dirtRoadModel);

        ModelBuilder towerBuilder = new ModelBuilder();
        towerBuilder.begin();
        MeshPartBuilder timber = towerBuilder.part("water-tower-legs", GL20.GL_TRIANGLES, attributes,
            diffuse(new Color(0.24f, 0.18f, 0.12f, 1f)));
        MeshPartBuilder tank = towerBuilder.part("water-tank", GL20.GL_TRIANGLES, attributes,
            diffuse(new Color(0.40f, 0.47f, 0.48f, 1f)));
        for (int sx : new int[] {-1, 1}) for (int sz : new int[] {-1, 1}) {
            addBox(timber, sx * 3.5f, 6f, sz * 3.5f, 0.45f, 12f, 0.45f);
        }
        transform.idt().setToTranslation(0f, 13.4f, 0f);
        tank.setVertexTransform(transform);
        tank.cylinder(6.4f, 4.5f, 6.4f, 9);
        waterTowerModel = towerBuilder.end();
        ownedModels.add(waterTowerModel);

        // One recognizable skyline feature per biome gives every rural town
        // a different silhouette from a distance.
        settlementLandmarkModels = new Model[6];
        for (int biome = 0; biome < settlementLandmarkModels.length; biome++) {
            ModelBuilder landmarkBuilder = new ModelBuilder();
            landmarkBuilder.begin();
            MeshPartBuilder masonry = landmarkBuilder.part("landmark-structure",
                GL20.GL_TRIANGLES, attributes, diffuse(new Color(0.46f, 0.42f, 0.34f, 1f)));
            MeshPartBuilder accent = landmarkBuilder.part("landmark-detail",
                GL20.GL_TRIANGLES, attributes, diffuse(new Color(0.20f, 0.29f, 0.33f, 1f)));
            MeshPartBuilder bright = landmarkBuilder.part("landmark-highlight",
                GL20.GL_TRIANGLES, attributes, diffuse(new Color(0.82f, 0.72f, 0.42f, 1f)));
            if (biome == 0) { // Breakwater lighthouse
                addBox(masonry, 0f, 8f, 0f, 4.4f, 16f, 4.4f);
                addBox(bright, 0f, 16.7f, 0f, 6.0f, 1.3f, 6.0f);
                addBox(accent, 0f, 18.2f, 0f, 3.8f, 2.0f, 3.8f);
                transform.idt().setToTranslation(0f, 19.8f, 0f);
                bright.setVertexTransform(transform);
                bright.cone(2.8f, 3.2f, 2.8f, 8);
            } else if (biome == 1) { // Pinewatch fire lookout
                for (int sx : new int[] {-1, 1}) for (int sz : new int[] {-1, 1}) {
                    addBox(masonry, sx * 3.1f, 7f, sz * 3.1f, 0.38f, 14f, 0.38f);
                }
                addBox(bright, 0f, 14.3f, 0f, 8.4f, 0.6f, 8.4f);
                addBox(accent, 0f, 17.0f, 0f, 6.6f, 4.8f, 6.6f);
                addBox(bright, 0f, 20.0f, 0f, 7.2f, 0.35f, 7.2f);
            } else if (biome == 2) { // Dry Creek windmill
                addBox(masonry, 0f, 5.8f, 0f, 3.6f, 11.6f, 3.6f);
                addBox(accent, 0f, 12.6f, -2.15f, 0.45f, 0.45f, 0.7f);
                addBox(bright, 0f, 12.6f, -2.7f, 0.35f, 0.35f, 0.3f);
                for (int blade = 0; blade < 4; blade++) {
                    transform.idt().setToTranslation(0f, 12.6f, -2.9f)
                        .rotate(Vector3.Z, blade * 90f);
                    bright.setVertexTransform(transform);
                    bright.box(0.44f, 7.2f, 0.22f);
                }
            } else if (biome == 3) { // Eagle Pass stone arch
                addBox(masonry, -4.8f, 5.5f, 0f, 2.0f, 11f, 2.6f);
                addBox(masonry, 4.8f, 5.5f, 0f, 2.0f, 11f, 2.6f);
                addBox(bright, 0f, 11.0f, 0f, 11.5f, 2.0f, 3.0f);
                addBox(accent, 0f, 8.0f, -1.45f, 4.8f, 0.5f, 0.18f);
            } else if (biome == 4) { // Ashford mining smelter
                addBox(masonry, 0f, 4.0f, 0f, 10f, 8f, 8f);
                addBox(accent, -2.9f, 12.5f, 1.8f, 2.0f, 9f, 2.0f);
                addBox(accent, 2.9f, 13.5f, -1.6f, 2.0f, 11f, 2.0f);
                addBox(bright, 0f, 8.4f, -4.2f, 3.2f, 2.4f, 0.4f);
            } else { // Riverbend footbridge
                addBox(masonry, 0f, 2.4f, 0f, 18f, 0.65f, 5.0f);
                addBox(bright, 0f, 4.4f, -2.1f, 18f, 0.25f, 0.25f);
                addBox(bright, 0f, 4.4f, 2.1f, 18f, 0.25f, 0.25f);
                for (int post = -4; post <= 4; post += 2) {
                    addBox(accent, post * 1.8f, 3.3f, -2.1f, 0.22f, 1.8f, 0.22f);
                    addBox(accent, post * 1.8f, 3.3f, 2.1f, 0.22f, 1.8f, 0.22f);
                }
            }
            settlementLandmarkModels[biome] = landmarkBuilder.end();
            ownedModels.add(settlementLandmarkModels[biome]);
        }
    }

    private void placeRegionalSettlements() {
        int[] biomes = {TerrainWorld.BIOME_COAST, TerrainWorld.BIOME_FOREST,
            TerrainWorld.BIOME_PLAINS, TerrainWorld.BIOME_HIGHLANDS,
            TerrainWorld.BIOME_VOLCANIC, TerrainWorld.BIOME_RIVERLAND};
        String[] names = {"BREAKWATER", "PINEWATCH", "DRY CREEK", "EAGLE PASS",
            "ASHFORD CAMP", "RIVERBEND"};
        float[] targetRadii = {7400f, 5200f, 8800f, 6800f, 9400f, 6100f};
        for (int index = 0; index < biomes.length; index++) {
            Vector3 chosen = null;
            float bestScore = Float.MAX_VALUE;
            // Search a deterministic grid for buildable land in the requested
            // terrain biome. This keeps towns attached to the actual landscape.
            for (int gx = -12; gx <= 12; gx++) {
                for (int gz = -12; gz <= 12; gz++) {
                    float x = CITY_X + gx * 760f + 137f;
                    float z = CITY_Z + gz * 760f - 91f;
                    float distance = Vector3.dst(x, 0f, z, CITY_X, 0f, CITY_Z);
                    if (distance < 2850f || distance > 11800f) continue;
                    if (TerrainWorld.biomeAt(x, z) != biomes[index]) continue;
                    float ground = TerrainWorld.surfaceHeightAt(x, z);
                    if (ground < 2.6f || ground > 245f) continue;
                    float slopeX = TerrainWorld.surfaceHeightAt(x + 24f, z)
                        - TerrainWorld.surfaceHeightAt(x - 24f, z);
                    float slopeZ = TerrainWorld.surfaceHeightAt(x, z + 24f)
                        - TerrainWorld.surfaceHeightAt(x, z - 24f);
                    float slope = (float)Math.sqrt(slopeX * slopeX + slopeZ * slopeZ);
                    if (slope > 28f) continue;
                    float score = Math.abs(distance - targetRadii[index]) + slope * 3f
                        + Math.abs(TerrainWorld.heightAt(x, z) - 34f) * 0.12f;
                    if (score < bestScore) {
                        bestScore = score;
                        chosen = new Vector3(x, ground, z);
                    }
                }
            }
            if (chosen == null) continue;
            Settlement settlement = new Settlement(names[index], biomes[index], chosen);
            settlements.add(settlement);

            ModelInstance mainRoad = new ModelInstance(dirtRoadModel);
            mainRoad.transform.idt().translate(chosen.x, chosen.y + 0.05f, chosen.z);
            settlementRoads.add(mainRoad);
            ModelInstance crossRoad = new ModelInstance(dirtRoadModel);
            crossRoad.transform.idt().translate(chosen.x, chosen.y + 0.06f, chosen.z)
                .rotate(Vector3.Y, 90f);
            settlementRoads.add(crossRoad);

            Random townRandom = new Random(CITY_SEED + 0x9E3779B9L * (index + 1));
            for (int house = 0; house < 13; house++) {
                float angle = house * 2.3999632f + townRandom.nextFloat() * 0.22f;
                float radius = 45f + (house % 4) * 27f + townRandom.nextFloat() * 13f;
                float x = chosen.x + MathUtils.cos(angle) * radius;
                float z = chosen.z + MathUtils.sin(angle) * radius;
                float ground = TerrainWorld.surfaceHeightAt(x, z);
                int modelStyle = biomes[index] == TerrainWorld.BIOME_COAST ? 1
                    : (biomes[index] == TerrainWorld.BIOME_HIGHLANDS ? 3
                    : (biomes[index] == TerrainWorld.BIOME_VOLCANIC ? 4
                    : (biomes[index] == TerrainWorld.BIOME_FOREST ? 2 : 0)));
                ModelInstance houseInstance = new ModelInstance(ruralModels[modelStyle]);
                float yaw = MathUtils.atan2(chosen.x - x, chosen.z - z)
                    * MathUtils.radiansToDegrees + (townRandom.nextBoolean() ? 90f : -90f);
                houseInstance.transform.idt().translate(x, ground + 0.1f, z).rotate(Vector3.Y, yaw);
                buildings.add(new Building(houseInstance, x, z, 7.2f, 6.0f, 8.5f));
            }
            ModelInstance tower = new ModelInstance(waterTowerModel);
            tower.transform.idt().translate(chosen.x + 26f,
                TerrainWorld.surfaceHeightAt(chosen.x + 26f, chosen.z) + 0.1f, chosen.z - 35f);
            settlementProps.add(tower);
            ModelInstance landmark = new ModelInstance(settlementLandmarkModels[index]);
            float landmarkX = chosen.x + 72f;
            float landmarkZ = chosen.z + 68f;
            landmark.transform.idt().translate(landmarkX,
                TerrainWorld.surfaceHeightAt(landmarkX, landmarkZ) + 0.1f, landmarkZ)
                .rotate(Vector3.Y, index * 23f);
            settlementProps.add(landmark);
        }
    }

    private void buildVehicleModels() {
        carModels = new CarModel[CAR_MODEL_FILES.length];
        for (int type = 0; type < carModels.length; type++) {
            carModels[type] = loadCarModel(CAR_MODEL_FILES[type], CAR_ROOF_HEIGHTS[type]);
            if (carModels[type] == null) carModels[type] = buildProceduralCarModel(type);
        }
        policeLightbarModel = buildPoliceLightbarModel();
        ownedModels.add(policeLightbarModel);
    }

    private CarModel loadCarModel(String path, float roofHeight) {
        Array<ModelLoader.Part> parts = ModelLoader.load(path);
        ModelLoader.Part body = ModelLoader.find(parts, "body");
        if (body == null) return null;
        Model[] wheels = new Model[4];
        Vector3[] pivots = new Vector3[4];
        for (int i = 0; i < 4; i++) {
            ModelLoader.Part part = ModelLoader.find(parts, CAR_MODEL_PARTS[i]);
            if (part == null) return null;
            wheels[i] = part.model;
            pivots[i] = new Vector3(part.pivot);
        }
        ownedModels.add(body.model);
        for (Model wheel : wheels) ownedModels.add(wheel);
        return new CarModel(body.model, wheels, pivots, roofHeight, true, 0.12f);
    }

    private Model buildPoliceLightbarModel() {
        ModelBuilder builder = new ModelBuilder();
        long attributes = VertexAttributes.Usage.Position | VertexAttributes.Usage.Normal;
        builder.begin();
        MeshPartBuilder bar = builder.part("police-lightbar", GL20.GL_TRIANGLES, attributes,
            diffuse(new Color(0.08f, 0.10f, 0.12f, 1f)));
        MeshPartBuilder red = builder.part("red-emergency-lamp", GL20.GL_TRIANGLES, attributes,
            new Material(ColorAttribute.createDiffuse(Color.RED),
                ColorAttribute.createEmissive(new Color(0.8f, 0.01f, 0.01f, 1f))));
        MeshPartBuilder blue = builder.part("blue-emergency-lamp", GL20.GL_TRIANGLES, attributes,
            new Material(ColorAttribute.createDiffuse(Color.BLUE),
                ColorAttribute.createEmissive(new Color(0.01f, 0.12f, 0.85f, 1f))));
        addBox(bar, 0f, 0.06f, 0f, 1.05f, 0.12f, 0.30f);
        addBox(red, -0.32f, 0.15f, 0f, 0.40f, 0.17f, 0.26f);
        addBox(blue, 0.32f, 0.15f, 0f, 0.40f, 0.17f, 0.26f);
        return builder.end();
    }

    private CarModel buildProceduralCarModel(int wantedType) {
        Model[] vehicleModels = new Model[5];
        Color[] paints = {
            new Color(0.72f, 0.17f, 0.12f, 1f), new Color(0.13f, 0.28f, 0.42f, 1f),
            new Color(0.66f, 0.65f, 0.58f, 1f), new Color(0.18f, 0.22f, 0.20f, 1f),
            new Color(0.69f, 0.58f, 0.31f, 1f)
        };
        for (int type = 0; type < vehicleModels.length; type++) {
            ModelBuilder builder = new ModelBuilder();
            long attributes = VertexAttributes.Usage.Position | VertexAttributes.Usage.Normal;
            builder.begin();
            MeshPartBuilder body = builder.part("painted-body", GL20.GL_TRIANGLES, attributes,
                new Material(ColorAttribute.createDiffuse(paints[type]),
                    ColorAttribute.createSpecular(new Color(0.72f,0.74f,0.76f,1f))));
            MeshPartBuilder glass = builder.part("tinted-glass", GL20.GL_TRIANGLES, attributes,
                new Material(ColorAttribute.createDiffuse(new Color(0.07f,0.14f,0.18f,1f)),
                    ColorAttribute.createSpecular(new Color(0.78f,0.88f,0.94f,1f))));
            MeshPartBuilder trim = builder.part("vehicle-trim", GL20.GL_TRIANGLES, attributes,
                diffuse(new Color(0.12f,0.14f,0.15f,1f)));
            MeshPartBuilder chrome = builder.part("chrome-and-grille", GL20.GL_TRIANGLES, attributes,
                diffuse(new Color(0.57f,0.60f,0.60f,1f)));
            MeshPartBuilder headlamp = builder.part("headlamps", GL20.GL_TRIANGLES, attributes,
                new Material(ColorAttribute.createDiffuse(new Color(0.98f,0.91f,0.66f,1f)),
                    ColorAttribute.createEmissive(new Color(0.62f,0.48f,0.23f,1f))));
            MeshPartBuilder taillamp = builder.part("tail-lamps", GL20.GL_TRIANGLES, attributes,
                new Material(ColorAttribute.createDiffuse(new Color(0.65f,0.035f,0.025f,1f)),
                    ColorAttribute.createEmissive(new Color(0.36f,0.008f,0.004f,1f))));
            float width = (type == 2 || type == 4) ? 2.45f : 2.12f;
            float length = type == 2 ? 5.2f : (type == 4 ? 6.1f : (type == 1 ? 4.5f : 4.7f));
            addBox(body, 0f, 0.92f, 0f, width, 0.78f, length);
            if (type == 4) {
                // A tall square cargo box and a forward cab make the delivery van
                // read as a different vehicle silhouette at the game's low resolution.
                addBox(body, 0f, 1.82f, 0.78f, width * 0.90f, 1.65f, 3.25f);
                addBox(body, 0f, 1.53f, -1.52f, width * 0.84f, 0.92f, 1.50f);
                addBox(glass, 0f, 1.70f, -2.30f, width * 0.72f, 0.46f, 0.045f);
                addBox(glass, -width * 0.425f, 1.70f, -1.52f, 0.035f, 0.42f, 1.10f);
                addBox(glass,  width * 0.425f, 1.70f, -1.52f, 0.035f, 0.42f, 1.10f);
            } else {
                addBox(body, 0f, 1.48f, 0.36f, width * 0.82f, 0.72f, type == 1 ? 1.45f : 2.0f);
                addBox(body, 0f, 1.34f, -length * 0.39f, width * 0.94f, 0.28f, 0.78f);
                addBox(body, 0f, 1.30f, length * 0.40f, width * 0.94f, 0.32f, 0.55f);
                addBox(glass, 0f, 1.53f, -0.66f, width * 0.73f, 0.48f, 0.045f);
                addBox(glass, 0f, 1.53f, 1.35f, width * 0.72f, 0.45f, 0.045f);
                addBox(glass, -width * 0.415f, 1.53f, 0.36f, 0.035f, 0.42f, 1.45f);
                addBox(glass,  width * 0.415f, 1.53f, 0.36f, 0.035f, 0.42f, 1.45f);
            }
            addBox(trim, 0f, 0.47f, -length * 0.47f, width * 0.98f, 0.20f, 0.15f);
            addBox(trim, 0f, 0.47f, length * 0.47f, width * 0.98f, 0.20f, 0.15f);
            addBox(chrome, 0f, 0.78f, -length * 0.505f, width * 0.42f, 0.26f, 0.035f);
            addBox(headlamp, -0.70f, 1.03f, -length * 0.505f, 0.34f, 0.22f, 0.04f);
            addBox(headlamp,  0.70f, 1.03f, -length * 0.505f, 0.34f, 0.22f, 0.04f);
            addBox(taillamp, -0.72f, 1.00f, length * 0.505f, 0.30f, 0.22f, 0.04f);
            addBox(taillamp,  0.72f, 1.00f, length * 0.505f, 0.30f, 0.22f, 0.04f);
            vehicleModels[type] = builder.end();
            ownedModels.add(vehicleModels[type]);
        }
        ModelBuilder wheelBuilder = new ModelBuilder();
        long wheelAttributes = VertexAttributes.Usage.Position | VertexAttributes.Usage.Normal;
        wheelBuilder.begin();
        MeshPartBuilder tyre = wheelBuilder.part("rubber-tyre", GL20.GL_TRIANGLES, wheelAttributes,
            diffuse(new Color(0.025f,0.03f,0.035f,1f)));
        tyre.cylinder(0.72f, 0.34f, 0.72f, 14);
        MeshPartBuilder hub = wheelBuilder.part("alloy-hub", GL20.GL_TRIANGLES, wheelAttributes,
            diffuse(new Color(0.48f,0.51f,0.52f,1f)));
        transform.idt().setToTranslation(0f, 0f, 0.19f).rotate(Vector3.Z, 90f);
        hub.setVertexTransform(transform);
        hub.cylinder(0.36f, 0.36f, 0.36f, 12);
        Model wheelModel = wheelBuilder.end();
        ownedModels.add(wheelModel);
        float wheelbase = wantedType == 4 ? 1.95f : (wantedType == 2 ? 1.65f : 1.48f);
        Vector3[] pivots = {
            new Vector3(1.04f, 0.47f, wheelbase), new Vector3(-1.04f, 0.47f, wheelbase),
            new Vector3(1.04f, 0.47f, -wheelbase), new Vector3(-1.04f, 0.47f, -wheelbase)
        };
        Model[] wheels = {wheelModel, wheelModel, wheelModel, wheelModel};
        return new CarModel(vehicleModels[wantedType], wheels, pivots, 1.88f, false, -0.25f);
    }

    private static final class CarModel {
        final Model body;
        final Model[] wheels;
        final Vector3[] pivots;
        final float roofHeight;
        final float lightbarZ;
        final boolean glb;
        final float wheelRadius;
        final float wheelbase;
        final float halfWheelbase;
        final float halfTrack;

        CarModel(Model body, Model[] wheels, Vector3[] pivots, float roofHeight, boolean glb,
                 float lightbarZ) {
            this.body = body;
            this.wheels = wheels;
            this.pivots = pivots;
            this.roofHeight = roofHeight;
            this.lightbarZ = lightbarZ;
            this.glb = glb;
            wheelRadius = (pivots[0].y + pivots[1].y) * 0.5f;
            wheelbase = Math.abs(pivots[0].z) + Math.abs(pivots[2].z);
            halfWheelbase = Math.abs(pivots[0].z);
            halfTrack = (Math.abs(pivots[0].x) + Math.abs(pivots[1].x)) * 0.5f;
        }
    }

    private void buildGasStationModel() {
        ModelBuilder builder = new ModelBuilder();
        long attributes = VertexAttributes.Usage.Position | VertexAttributes.Usage.Normal;
        builder.begin();
        MeshPartBuilder posts = builder.part("canopy-posts", GL20.GL_TRIANGLES, attributes,
            diffuse(new Color(0.24f, 0.27f, 0.27f, 1f)));
        MeshPartBuilder roof = builder.part("canopy-roof", GL20.GL_TRIANGLES, attributes,
            diffuse(new Color(0.72f, 0.73f, 0.68f, 1f)));
        MeshPartBuilder redStripe = builder.part("station-red-stripe", GL20.GL_TRIANGLES, attributes,
            diffuse(new Color(0.70f, 0.13f, 0.10f, 1f)));
        MeshPartBuilder pump = builder.part("fuel-pumps", GL20.GL_TRIANGLES, attributes,
            diffuse(new Color(0.80f, 0.78f, 0.69f, 1f)));
        MeshPartBuilder pumpScreen = builder.part("pump-screens", GL20.GL_TRIANGLES, attributes,
            diffuse(new Color(0.035f, 0.085f, 0.095f, 1f)));
        MeshPartBuilder hose = builder.part("pump-hoses", GL20.GL_TRIANGLES, attributes,
            diffuse(new Color(0.08f, 0.09f, 0.085f, 1f)));
        for (int sx : new int[] {-1, 1}) {
            for (int sz : new int[] {-1, 1}) {
                addBox(posts, sx * 18f, 2.9f, sz * 10f, 0.72f, 5.8f, 0.72f);
            }
        }
        addBox(roof, 0f, 5.95f, 0f, 44f, 1.0f, 28f);
        addBox(redStripe, 0f, 5.42f, 0f, 44.4f, 0.18f, 28.4f);
        for (int i = -1; i <= 1; i++) {
            float x = i * 11f;
            addBox(pump, x, 1.65f, 0f, 3.2f, 2.5f, 2.5f);
            addBox(pumpScreen, x, 2.05f, -1.29f, 1.75f, 0.66f, 0.08f);
            addBox(hose, x + 1.68f, 1.65f, -0.15f, 0.12f, 1.65f, 0.12f);
        }
        addBox(redStripe, 0f, 7.25f, 0f, 12f, 1.1f, 0.5f);
        gasStationModel = builder.end();
        ownedModels.add(gasStationModel);
    }

    private void placeGasStations() {
        float[][] locations = {
            {CITY_X - 315f, CITY_Z + 525f},
            {CITY_X + 525f, CITY_Z - 315f}
        };
        for (float[] location : locations) {
            float x = location[0], z = location[1];
            float y = TerrainWorld.surfaceHeightAt(x, z) + 0.1f;
            ModelInstance instance = new ModelInstance(gasStationModel);
            instance.transform.idt().translate(x, y, z);
            gasStationInstances.add(instance);
            gasStationPositions.add(new Vector3(x, y, z));
        }
    }

    private void buildPedestrianModels() {
        pedestrianModels = new Model[8];
        pedestrianLegModels = new Model[8];
        pedestrianArmModels = new Model[8];
        Color[] clothes = {
            new Color(0.16f,0.28f,0.42f,1f), new Color(0.56f,0.22f,0.12f,1f),
            new Color(0.28f,0.38f,0.24f,1f), new Color(0.44f,0.36f,0.27f,1f),
            new Color(0.32f,0.28f,0.40f,1f), new Color(0.58f,0.52f,0.40f,1f),
            new Color(0.10f,0.15f,0.20f,1f), new Color(0.10f,0.20f,0.36f,1f)
        };
        for (int i = 0; i < pedestrianModels.length; i++) {
            ModelBuilder builder = new ModelBuilder();
            long attributes = VertexAttributes.Usage.Position | VertexAttributes.Usage.Normal;
            builder.begin();
            MeshPartBuilder outfit = builder.part("clothing-and-torso", GL20.GL_TRIANGLES,
                attributes, diffuse(clothes[i]));
            MeshPartBuilder skin = builder.part("head-and-neck", GL20.GL_TRIANGLES,
                attributes, diffuse(new Color(0.62f,0.43f,0.32f,1f)));
            MeshPartBuilder hair = builder.part("hair", GL20.GL_TRIANGLES, attributes,
                diffuse(new Color(0.09f,0.075f,0.06f,1f)));
            addBox(outfit, 0f, 1.38f, 0f, 0.72f, 0.92f, 0.36f);
            addBox(skin, 0f, 2.08f, 0f, 0.47f, 0.48f, 0.43f);
            addBox(hair, 0f, 2.31f, 0f, 0.48f, 0.16f, 0.44f);
            pedestrianModels[i] = builder.end();
            ownedModels.add(pedestrianModels[i]);

            Color trousers = i % 2 == 0
                ? new Color(0.10f,0.12f,0.15f,1f) : new Color(0.24f,0.22f,0.18f,1f);
            ModelBuilder legBuilder = new ModelBuilder();
            pedestrianLegModels[i] = legBuilder.createBox(0.25f, 0.86f, 0.30f,
                diffuse(trousers), attributes);
            ownedModels.add(pedestrianLegModels[i]);

            ModelBuilder armBuilder = new ModelBuilder();
            pedestrianArmModels[i] = armBuilder.createBox(0.22f, 0.78f, 0.25f,
                diffuse(clothes[i]), attributes);
            ownedModels.add(pedestrianArmModels[i]);
        }
    }

    private void buildAnimalModels() {
        animalModels = new Model[5];
        Color[] hides = {
            new Color(0.47f, 0.30f, 0.16f, 1f),
            new Color(0.72f, 0.38f, 0.12f, 1f),
            new Color(0.26f, 0.23f, 0.19f, 1f),
            new Color(0.60f, 0.57f, 0.48f, 1f),
            new Color(0.30f, 0.19f, 0.12f, 1f)
        };
        for (int type = 0; type < animalModels.length; type++) {
            ModelBuilder builder = new ModelBuilder();
            long attributes = VertexAttributes.Usage.Position | VertexAttributes.Usage.Normal;
            builder.begin();
            MeshPartBuilder hide = builder.part("animal-body", GL20.GL_TRIANGLES,
                attributes, diffuse(hides[type]));
            MeshPartBuilder muzzle = builder.part("face-and-legs", GL20.GL_TRIANGLES,
                attributes, diffuse(type == 2 ? new Color(0.16f, 0.14f, 0.12f, 1f)
                    : new Color(0.32f, 0.24f, 0.16f, 1f)));
            MeshPartBuilder horns = builder.part("ears-antlers", GL20.GL_TRIANGLES,
                attributes, diffuse(new Color(0.17f, 0.13f, 0.10f, 1f)));
            if (type == 0) { // deer
                addBox(hide, 0f, 1.08f, 0f, 0.76f, 0.78f, 1.55f);
                addBox(hide, 0f, 1.40f, -0.52f, 0.36f, 0.78f, 0.40f);
                addBox(muzzle, 0f, 1.87f, -0.70f, 0.38f, 0.38f, 0.42f);
                for (int sx : new int[] {-1, 1}) for (int sz : new int[] {-1, 1}) {
                    addBox(muzzle, sx * 0.25f, 0.48f, sz * 0.48f, 0.14f, 0.92f, 0.16f);
                }
                addBox(horns, -0.15f, 2.25f, -0.68f, 0.10f, 0.70f, 0.10f);
                addBox(horns, 0.15f, 2.25f, -0.68f, 0.10f, 0.70f, 0.10f);
                addBox(horns, -0.34f, 2.42f, -0.68f, 0.38f, 0.10f, 0.10f);
                addBox(horns, 0.34f, 2.42f, -0.68f, 0.38f, 0.10f, 0.10f);
            } else if (type == 1) { // fox / coyote
                addBox(hide, 0f, 0.76f, 0f, 0.64f, 0.62f, 1.30f);
                addBox(hide, 0f, 1.10f, -0.57f, 0.35f, 0.42f, 0.42f);
                addBox(muzzle, 0f, 1.02f, -0.91f, 0.27f, 0.20f, 0.42f);
                addBox(hide, 0f, 0.74f, 0.92f, 0.34f, 0.36f, 0.86f);
                for (int sx : new int[] {-1, 1}) for (int sz : new int[] {-1, 1}) {
                    addBox(muzzle, sx * 0.21f, 0.33f, sz * 0.40f, 0.13f, 0.62f, 0.14f);
                }
                addBox(horns, -0.13f, 1.52f, -0.67f, 0.12f, 0.36f, 0.14f);
                addBox(horns, 0.13f, 1.52f, -0.67f, 0.12f, 0.36f, 0.14f);
            } else if (type == 2) { // wild boar
                addBox(hide, 0f, 0.86f, 0f, 1.0f, 0.88f, 1.55f);
                addBox(hide, 0f, 0.98f, -0.75f, 0.75f, 0.60f, 0.60f);
                addBox(muzzle, 0f, 0.82f, -1.05f, 0.58f, 0.30f, 0.24f);
                for (int sx : new int[] {-1, 1}) for (int sz : new int[] {-1, 1}) {
                    addBox(muzzle, sx * 0.34f, 0.34f, sz * 0.47f, 0.20f, 0.58f, 0.22f);
                }
                addBox(horns, -0.35f, 1.22f, -0.85f, 0.12f, 0.22f, 0.26f);
                addBox(horns, 0.35f, 1.22f, -0.85f, 0.12f, 0.22f, 0.26f);
            } else if (type == 3) { // mountain goat / bighorn
                addBox(hide, 0f, 1.02f, 0f, 0.88f, 0.82f, 1.35f);
                addBox(hide, 0f, 1.43f, -0.48f, 0.42f, 0.68f, 0.40f);
                addBox(muzzle, 0f, 1.75f, -0.70f, 0.38f, 0.30f, 0.38f);
                for (int sx : new int[] {-1, 1}) for (int sz : new int[] {-1, 1}) {
                    addBox(muzzle, sx * 0.30f, 0.45f, sz * 0.40f, 0.17f, 0.84f, 0.18f);
                }
                addBox(horns, -0.20f, 2.05f, -0.58f, 0.13f, 0.48f, 0.13f);
                addBox(horns, 0.20f, 2.05f, -0.58f, 0.13f, 0.48f, 0.13f);
                addBox(horns, -0.31f, 2.27f, -0.50f, 0.13f, 0.12f, 0.35f);
                addBox(horns, 0.31f, 2.27f, -0.50f, 0.13f, 0.12f, 0.35f);
            } else { // beaver / river otter
                addBox(hide, 0f, 0.62f, 0f, 0.92f, 0.66f, 1.65f);
                addBox(hide, 0f, 0.92f, -0.64f, 0.50f, 0.52f, 0.54f);
                addBox(muzzle, 0f, 0.78f, -0.94f, 0.45f, 0.26f, 0.32f);
                addBox(hide, 0f, 0.34f, 1.00f, 0.66f, 0.15f, 1.08f);
                for (int sx : new int[] {-1, 1}) for (int sz : new int[] {-1, 1}) {
                    addBox(muzzle, sx * 0.34f, 0.30f, sz * 0.44f, 0.16f, 0.48f, 0.20f);
                }
                addBox(horns, -0.16f, 1.22f, -0.72f, 0.12f, 0.16f, 0.16f);
                addBox(horns, 0.16f, 1.22f, -0.72f, 0.12f, 0.16f, 0.16f);
            }
            animalModels[type] = builder.end();
            ownedModels.add(animalModels[type]);
        }
    }

    private void buildSidearmModels() {
        ModelBuilder builder = new ModelBuilder();
        long attributes = VertexAttributes.Usage.Position | VertexAttributes.Usage.Normal;
        builder.begin();
        MeshPartBuilder slide = builder.part("pistol-slide", GL20.GL_TRIANGLES, attributes,
            new Material(ColorAttribute.createDiffuse(new Color(0.18f, 0.21f, 0.23f, 1f)),
                ColorAttribute.createSpecular(new Color(0.65f, 0.68f, 0.70f, 1f))));
        MeshPartBuilder grip = builder.part("polymer-grip", GL20.GL_TRIANGLES, attributes,
            diffuse(new Color(0.055f, 0.065f, 0.07f, 1f)));
        MeshPartBuilder sights = builder.part("front-sight-and-trigger", GL20.GL_TRIANGLES, attributes,
            diffuse(new Color(0.035f, 0.04f, 0.045f, 1f)));
        addBox(slide, 0f, 0.17f, -0.10f, 0.18f, 0.17f, 0.62f);
        addBox(slide, 0f, 0.055f, -0.24f, 0.12f, 0.06f, 0.28f);
        addBox(grip, 0f, -0.13f, 0.16f, 0.15f, 0.42f, 0.20f);
        addBox(grip, 0f, -0.32f, 0.22f, 0.19f, 0.08f, 0.22f);
        addBox(sights, 0f, 0.275f, -0.35f, 0.055f, 0.045f, 0.08f);
        addBox(sights, 0f, 0.275f, 0.14f, 0.075f, 0.05f, 0.08f);
        addBox(sights, 0.0f, -0.03f, 0.015f, 0.045f, 0.16f, 0.035f);
        pistolModel = builder.end();
        ownedModels.add(pistolModel);

        Material flashMaterial = new Material(
            ColorAttribute.createDiffuse(new Color(1f, 0.70f, 0.24f, 0.86f)),
            ColorAttribute.createEmissive(new Color(1f, 0.34f, 0.05f, 1f)),
            new com.badlogic.gdx.graphics.g3d.attributes.BlendingAttribute(
                GL20.GL_SRC_ALPHA, GL20.GL_ONE, 0.88f));
        pistolFlashModel = new ModelBuilder().createCone(0.20f, 0.58f, 0.20f, 8,
            flashMaterial, attributes);
        ownedModels.add(pistolFlashModel);

        Material bulletMaterial = new Material(
            ColorAttribute.createDiffuse(new Color(1f, 0.96f, 0.68f, 1f)),
            ColorAttribute.createEmissive(new Color(1f, 0.82f, 0.24f, 1f)));
        footBulletModel = new ModelBuilder().createCylinder(0.14f, 2.25f, 0.14f,
            8, bulletMaterial, attributes);
        ownedModels.add(footBulletModel);

        Material bulletGlowMaterial = new Material(
            ColorAttribute.createDiffuse(new Color(1f, 0.24f, 0.035f, 0.48f)),
            ColorAttribute.createEmissive(new Color(1f, 0.10f, 0.015f, 0.90f)),
            new com.badlogic.gdx.graphics.g3d.attributes.BlendingAttribute(
                GL20.GL_SRC_ALPHA, GL20.GL_ONE, 0.52f));
        footBulletGlowModel = new ModelBuilder().createCylinder(0.34f, 3.25f, 0.34f,
            8, bulletGlowMaterial, attributes);
        ownedModels.add(footBulletGlowModel);
    }

    private void updateAnimals(float delta) {
        for (Animal animal : animals) {
            if (animal.knockdownTimer > 0f) {
                animal.knockdownTimer -= delta;
                continue;
            }
            float distance = animal.position.dst(actorPosition);
            if (distance < 42f) {
                animal.panicTimer = Math.max(animal.panicTimer, distance < 20f ? 7f : 3.5f);
                temporary.set(animal.position).sub(actorPosition);
                if (temporary.len2() < 0.1f) temporary.set(1f, 0f, 0f);
                animal.target.set(animal.position).mulAdd(temporary.nor(), 85f);
            }
            animal.panicTimer = Math.max(0f, animal.panicTimer - delta);
            if (animal.panicTimer <= 0f && (animal.position.dst2(animal.target) < 16f
                || random.nextFloat() < delta * 0.013f)) {
                float angle = random.nextFloat() * MathUtils.PI2;
                float radius = 18f + random.nextFloat() * 62f;
                animal.target.set(animal.position.x + MathUtils.cos(angle) * radius, 0f,
                    animal.position.z + MathUtils.sin(angle) * radius);
            }
            temporary.set(animal.target).sub(animal.position);
            temporary.y = 0f;
            float targetDistance = temporary.len();
            if (targetDistance > 0.6f) {
                temporary.scl(1f / targetDistance);
                float speed = animal.panicTimer > 0f ? (animal.species == 0 ? 8f : 6.2f) : 1.25f;
                animal.position.mulAdd(temporary, speed * delta);
                animal.yaw = MathUtils.atan2(temporary.x, -temporary.z) * MathUtils.radiansToDegrees;
                animal.walkPhase += delta * (animal.panicTimer > 0f ? 18f : 5.5f);
            }
            animal.position.y = TerrainWorld.surfaceHeightAt(animal.position.x, animal.position.z) + 0.08f;
        }
    }

    private void renderCar(ModelBatch batch, Car car) {
        if (car.health <= 0f) return;
        CarModel model = car.model;
        float yawRadians = car.yaw * MathUtils.degreesToRadians;
        float fx = (float)Math.sin(yawRadians), fz = -(float)Math.cos(yawRadians);
        float rx = (float)Math.cos(yawRadians), rz = (float)Math.sin(yawRadians);
        // GLB cars face +Z, while the procedural fallback faces -Z.
        float flipPitch = model.glb ? -1f : 1f;
        float rollSign = model.glb ? 1f : -1f;
        car.body.transform.idt()
            .translate(car.position.x, car.position.y + car.bodyLift, car.position.z)
            .rotate(Vector3.Y, -car.yaw + (model.glb ? 180f : 0f))
            .rotate(Vector3.X, flipPitch * (car.terrainPitch + car.bodyPitch))
            .rotate(Vector3.Z, rollSign * (car.terrainRoll + car.bodyRoll));
        batch.render(car.body, currentEnvironment);
        if (car.lightbar != null) {
            car.lightbar.transform.set(car.body.transform)
                .translate(0f, model.roofHeight + 0.02f, model.lightbarZ);
            batch.render(car.lightbar, currentEnvironment);
        }
        boolean playerDriven = car == occupiedCar;
        for (int i = 0; i < car.wheels.length; i++) {
            ModelInstance wheel = car.wheels[i];
            if (playerDriven) {
                // Player wheels stay on the ground; the body moves above them on
                // its springs, which reads as suspension travel.
                float px = model.pivots[i].x, pz = model.pivots[i].z;
                float wheelX = car.position.x + fx * pz - rx * px;
                float wheelZ = car.position.z + fz * pz - rz * px;
                float wheelY = TerrainWorld.surfaceHeightAt(wheelX, wheelZ) + model.wheelRadius;
                wheel.transform.idt().translate(wheelX, wheelY, wheelZ);
                if (model.glb) {
                    wheel.transform.rotate(Vector3.Y, -car.yaw + 180f - (i < 2 ? car.steerAngle : 0f))
                        .rotate(Vector3.X, car.wheelRotation);
                } else {
                    wheel.transform.rotate(Vector3.Y, -car.yaw).rotate(Vector3.Z, 90f)
                        .rotate(Vector3.X, car.wheelRotation);
                }
            } else {
                wheel.transform.set(car.body.transform)
                    .translate(model.pivots[i].x, model.pivots[i].y, model.pivots[i].z);
                if (model.glb) wheel.transform.rotate(Vector3.X, car.wheelRotation);
                else wheel.transform.rotate(Vector3.Z, 90f).rotate(Vector3.X, car.wheelRotation);
            }
            batch.render(wheel, currentEnvironment);
        }
    }

    private Environment currentEnvironment;

    public void render(ModelBatch batch, Environment environment, float focusX, float focusZ) {
        float renderX = onFoot ? actorPosition.x : focusX;
        float renderZ = onFoot ? actorPosition.z : focusZ;
        float distanceToCity = Vector3.dst(renderX, 0f, renderZ, CITY_X, 0f, CITY_Z);
        currentEnvironment = environment;

        if (distanceToCity < 1850f) batch.render(citySurfaceInstance, environment);
        for (int i = 0; i < gasStationInstances.size(); i++) {
            Vector3 station = gasStationPositions.get(i);
            if (Vector3.dst2(renderX, 0f, renderZ, station.x, 0f, station.z) < 2300f * 2300f) {
                batch.render(gasStationInstances.get(i), environment);
            }
        }
        for (Building building : buildings) {
            if (Vector3.dst2(renderX, 0f, renderZ, building.x, 0f, building.z) < 2800f * 2800f) {
                batch.render(building.instance, environment);
            }
        }
        for (int i = 0; i < settlements.size(); i++) {
            Settlement settlement = settlements.get(i);
            if (Vector3.dst2(renderX, 0f, renderZ,
                settlement.center.x, 0f, settlement.center.z) > 1850f * 1850f) continue;
            int first = i * 2;
            if (first < settlementRoads.size()) batch.render(settlementRoads.get(first), environment);
            if (first + 1 < settlementRoads.size()) batch.render(settlementRoads.get(first + 1), environment);
        }
        for (ModelInstance prop : settlementProps) {
            // Houses are also present in the collision/building collection; use
            // their translation to keep draw distance local and avoid far-town overdraw.
            prop.transform.getTranslation(temporary2);
            if (Vector3.dst2(renderX, 0f, renderZ,
                temporary2.x, 0f, temporary2.z) < 2200f * 2200f) batch.render(prop, environment);
        }
        for (Car car : cars) {
            if (Vector3.dst2(renderX, 0f, renderZ, car.position.x, 0f, car.position.z) < 2200f * 2200f) {
                renderCar(batch, car);
            }
        }
        for (Pedestrian pedestrian : pedestrians) {
            if (Vector3.dst2(renderX, 0f, renderZ,
                pedestrian.position.x, 0f, pedestrian.position.z) > 1050f * 1050f) continue;
            pedestrian.render(batch, environment);
        }
        for (Animal animal : animals) {
            if (Vector3.dst2(renderX, 0f, renderZ,
                animal.position.x, 0f, animal.position.z) > 1950f * 1950f) continue;
            animal.render(batch, environment);
        }
        for (FootBullet bullet : footBullets) {
            bullet.direction.set(bullet.velocity).nor();
            bullet.orientation.setFromCross(Vector3.Y, bullet.direction);
            bullet.midpoint.set(bullet.previous).lerp(bullet.position, 0.5f);
            float visibleLength = Math.max(3.0f, bullet.previous.dst(bullet.position) + 1.25f);
            bullet.glowInstance.transform.idt().translate(bullet.midpoint).rotate(bullet.orientation)
                .scale(1.05f, visibleLength / 3.25f, 1.05f);
            batch.render(bullet.glowInstance, environment);
            bullet.instance.transform.idt().translate(bullet.midpoint).rotate(bullet.orientation)
                .scale(0.90f, visibleLength / 2.25f, 0.90f);
            batch.render(bullet.instance, environment);
        }
        if (onFoot && occupiedCar == null) {
            float bob = Math.abs(MathUtils.sin(footStepPhase)) * 0.055f;
            playerAvatar.transform.idt().translate(footPosition).translate(0f, bob, 0f)
                .rotate(Vector3.Y, -footYaw)
                .rotate(Vector3.Z, MathUtils.sin(footStepPhase) * 1.8f);
            batch.render(playerAvatar, environment);
            float stride = MathUtils.sin(footStepPhase) * 30f;
            float armSwing = -stride * 0.72f;
            playerLeftLeg.transform.idt().translate(footPosition).rotate(Vector3.Y, -footYaw)
                .translate(-0.19f, 0.57f, 0f).rotate(Vector3.X, stride);
            playerRightLeg.transform.idt().translate(footPosition).rotate(Vector3.Y, -footYaw)
                .translate(0.19f, 0.57f, 0f).rotate(Vector3.X, -stride);
            playerLeftArm.transform.idt().translate(footPosition).rotate(Vector3.Y, -footYaw)
                .translate(-0.50f, 1.40f, 0f).rotate(Vector3.X, armSwing);
            // The right arm stays forward around the weapon; the left arm
            // counter-swings with the legs while running.
            playerRightArm.transform.idt().translate(footPosition).rotate(Vector3.Y, -footYaw)
                .translate(0.50f, 1.40f, 0f).rotate(Vector3.X, -48f);
            batch.render(playerLeftLeg, environment);
            batch.render(playerRightLeg, environment);
            batch.render(playerLeftArm, environment);
            batch.render(playerRightArm, environment);

            float recoil = (pistolRecoilTimer / 0.14f);
            playerPistol.transform.idt().translate(footPosition).rotate(Vector3.Y, -footYaw)
                .translate(0.47f, 1.15f + bob + recoil * 0.08f, -0.40f + recoil * 0.18f)
                .rotate(Vector3.X, -10f - recoil * 18f).scale(1.18f, 1.18f, 1.18f);
            batch.render(playerPistol, environment);
            if (muzzleFlashTimer > 0f) {
                pistolFlash.transform.idt().translate(footPosition).rotate(Vector3.Y, -footYaw)
                    .translate(0.47f, 1.17f + bob, -0.86f)
                    .rotate(Vector3.X, -90f)
                    .scale(0.7f + muzzleFlashTimer * 4f, 0.85f, 0.7f + muzzleFlashTimer * 4f);
                batch.render(pistolFlash, environment);
            }
        }
        for (CashPickup pickup : cashPickups) {
            if (pickup.collected || Vector3.dst2(renderX, 0f, renderZ,
                pickup.position.x, 0f, pickup.position.z) > 1450f * 1450f) continue;
            pickup.instance.transform.idt().translate(pickup.position)
                .translate(0f, MathUtils.sin(worldClock * 2.4f + pickup.position.x) * 0.13f, 0f)
                .rotate(Vector3.Y, worldClock * 65f);
            batch.render(pickup.instance, environment);
        }
    }

    public void renderRemotePlayer(ModelBatch batch, Environment environment, String id,
                                   Vector3 position, float yaw, int mode) {
        if (id == null || id.isEmpty()) return;
        RemoteAvatar avatar = remoteAvatars.get(id);
        if (avatar == null) {
            avatar = new RemoteAvatar();
            remoteAvatars.put(id, avatar);
        }
        avatar.render(batch, environment, position, yaw, mode == 2);
    }

    private final class RemoteAvatar {
        final ModelInstance body = new ModelInstance(pedestrianModels[5]);
        final ModelInstance leftLeg = new ModelInstance(pedestrianLegModels[5]);
        final ModelInstance rightLeg = new ModelInstance(pedestrianLegModels[5]);
        final ModelInstance leftArm = new ModelInstance(pedestrianArmModels[5]);
        final ModelInstance rightArm = new ModelInstance(pedestrianArmModels[5]);
        final CarModel model = carModels[0];
        final ModelInstance car = new ModelInstance(model.body);
        final ModelInstance[] wheels = {
            new ModelInstance(model.wheels[0]), new ModelInstance(model.wheels[1]),
            new ModelInstance(model.wheels[2]), new ModelInstance(model.wheels[3])
        };
        float phase;
        void render(ModelBatch batch, Environment environment, Vector3 position, float yaw, boolean driving) {
            if (driving) {
                car.transform.idt().translate(position)
                    .rotate(Vector3.Y, -yaw + (model.glb ? 180f : 0f));
                batch.render(car, environment);
                for (int i = 0; i < wheels.length; i++) {
                    wheels[i].transform.set(car.transform)
                        .translate(model.pivots[i].x, model.pivots[i].y, model.pivots[i].z);
                    if (!model.glb) wheels[i].transform.rotate(Vector3.Z, 90f);
                    batch.render(wheels[i], environment);
                }
                return;
            }
            phase += Gdx.graphics.getDeltaTime() * 5f;
            float stride = MathUtils.sin(phase) * 18f;
            body.transform.idt().translate(position).rotate(Vector3.Y, -yaw);
            leftLeg.transform.idt().translate(position).rotate(Vector3.Y, -yaw)
                .translate(-0.19f, 0.57f, 0f).rotate(Vector3.X, stride);
            rightLeg.transform.idt().translate(position).rotate(Vector3.Y, -yaw)
                .translate(0.19f, 0.57f, 0f).rotate(Vector3.X, -stride);
            leftArm.transform.idt().translate(position).rotate(Vector3.Y, -yaw)
                .translate(-0.50f, 1.40f, 0f).rotate(Vector3.X, -stride * 0.45f);
            rightArm.transform.idt().translate(position).rotate(Vector3.Y, -yaw)
                .translate(0.50f, 1.40f, 0f).rotate(Vector3.X, stride * 0.45f);
            batch.render(body, environment);
            batch.render(leftLeg, environment);
            batch.render(rightLeg, environment);
            batch.render(leftArm, environment);
            batch.render(rightArm, environment);
        }
    }

    public void updateCamera(PerspectiveCamera camera, float delta) {
        actorPosition.set(occupiedCar == null ? footPosition : occupiedCar.position);
        float yaw = occupiedCar == null ? cameraYaw : occupiedCar.yaw;
        float radians = yaw * MathUtils.degreesToRadians;
        forward.set(MathUtils.sin(radians), 0f, -MathUtils.cos(radians));
        right.set(MathUtils.cos(radians), 0f, MathUtils.sin(radians));
        boolean crouching = Gdx.input.isKeyPressed(Input.Keys.CONTROL_LEFT)
            || Gdx.input.isKeyPressed(Input.Keys.CONTROL_RIGHT);
        boolean aiming = occupiedCar == null && Gdx.input.isButtonPressed(Input.Buttons.RIGHT);
        float distance = occupiedCar == null ? (aiming ? 4.25f : 5.8f) : 12.2f;
        float height = occupiedCar == null ? (crouching ? 2.25f : (aiming ? 2.55f : 3.0f)) : 5.0f;
        desiredCameraPosition.set(actorPosition).mulAdd(forward, -distance)
            .mulAdd(right, occupiedCar == null ? (aiming ? 0.62f : 0.78f) : 0f).add(0f, height, 0f);

        // Keep the shoulder camera out of walls and below steep terrain lips.
        temporary.set(actorPosition).add(0f, occupiedCar == null ? 1.35f : 1.65f, 0f);
        temporary2.set(desiredCameraPosition).sub(temporary);
        float cameraRayLength = temporary2.len();
        if (cameraRayLength > 0.01f) {
            temporary2.scl(1f / cameraRayLength);
            for (int sample = 1; sample <= 14; sample++) {
                float along = cameraRayLength * sample / 14f;
                float sampleX = temporary.x + temporary2.x * along;
                float sampleZ = temporary.z + temporary2.z * along;
                if (blockedByBuilding(sampleX, sampleZ, 0.30f)) {
                    desiredCameraPosition.set(temporary).mulAdd(temporary2, Math.max(0.85f, along - 0.72f));
                    break;
                }
            }
        }
        float cameraGround = TerrainWorld.surfaceHeightAt(
            desiredCameraPosition.x, desiredCameraPosition.z) + 0.72f;
        desiredCameraPosition.y = Math.max(desiredCameraPosition.y, cameraGround);
        if (cameraSmoothing >= 1f) {
            camera.position.set(desiredCameraPosition);
            cameraSmoothing = 0f;
        } else {
            camera.position.lerp(desiredCameraPosition, 1f - (float)Math.exp(-6.2f * delta));
        }
        float pitchRadians = (occupiedCar == null ? cameraPitch : 4f) * MathUtils.degreesToRadians;
        cameraForward.set(forward).scl(MathUtils.cos(pitchRadians))
            .add(0f, MathUtils.sin(pitchRadians), 0f).nor();
        cameraTarget.set(actorPosition).mulAdd(cameraForward, occupiedCar == null ? 9.0f : 14.0f)
            .add(0f, occupiedCar == null ? (crouching ? 1.35f : 1.65f) : 1.35f, 0f);
        if (occupiedCar == null) {
            float bob = Math.abs(MathUtils.sin(footStepPhase)) * 0.035f;
            cameraTarget.add(0f, bob, 0f);
        }
        camera.direction.set(cameraTarget).sub(camera.position).nor();
        camera.up.set(Vector3.Y);
        camera.fieldOfView = occupiedCar == null ? (aiming ? 54f : 70f) : 76f;
        camera.near = 0.1f;
        camera.far = 16000f;
        camera.update();
    }

    public void drawMinimap(ShapeRenderer renderer, float width, float height) {
        float x = width - 112f;
        float y = height - 123f;
        float radius = 88f;
        renderer.begin(ShapeRenderer.ShapeType.Filled);
        renderer.setColor(new Color(0.018f, 0.035f, 0.045f, 0.88f));
        renderer.circle(x, y, radius, 48);
        float scale = radius / MAP_RADIUS_METRES;
        for (int i = -4; i <= 4; i++) {
            float rx = x + (CITY_X + i * STREET_SPACING - actorPosition.x) * scale;
            float rz = y - (CITY_Z + i * STREET_SPACING - actorPosition.z) * scale;
            renderer.setColor(new Color(0.36f, 0.40f, 0.42f, 0.65f));
            if (Math.abs(rx - x) < radius) renderer.rectLine(rx, y - radius, rx, y + radius, 2f);
            if (Math.abs(rz - y) < radius) renderer.rectLine(x - radius, rz, x + radius, rz, 2f);
        }
        for (Car car : cars) {
            if (car.health <= 0f) continue;
            float px = x + (car.position.x - actorPosition.x) * scale;
            float py = y - (car.position.z - actorPosition.z) * scale;
            if (Math.abs(px - x) > radius || Math.abs(py - y) > radius) continue;
            renderer.setColor(car.police ? Color.RED : new Color(0.35f,0.78f,0.93f,1f));
            renderer.circle(px, py, car.police ? 3.2f : 2.2f, 8);
        }
        for (Vector3 station : gasStationPositions) {
            float px = x + (station.x - actorPosition.x) * scale;
            float py = y - (station.z - actorPosition.z) * scale;
            if (Math.abs(px - x) > radius || Math.abs(py - y) > radius) continue;
            renderer.setColor(new Color(1f, 0.72f, 0.24f, 0.98f));
            renderer.circle(px, py, 3.5f, 8);
        }
        for (CashPickup pickup : cashPickups) {
            if (pickup.collected) continue;
            float px = x + (pickup.position.x - actorPosition.x) * scale;
            float py = y - (pickup.position.z - actorPosition.z) * scale;
            if (Math.abs(px - x) > radius || Math.abs(py - y) > radius) continue;
            renderer.setColor(new Color(0.25f, 0.96f, 0.46f, 0.95f));
            renderer.rect(px - 2.2f, py - 2.2f, 4.4f, 4.4f);
        }
        for (Pedestrian pedestrian : pedestrians) {
            if (pedestrian.knockdownTimer > 0f) continue;
            float px = x + (pedestrian.position.x - actorPosition.x) * scale;
            float py = y - (pedestrian.position.z - actorPosition.z) * scale;
            if (Math.abs(px - x) > radius || Math.abs(py - y) > radius) continue;
            renderer.setColor(new Color(0.96f,0.78f,0.38f,0.9f));
            renderer.circle(px, py, 1.8f, 6);
        }
        for (Animal animal : animals) {
            float px = x + (animal.position.x - actorPosition.x) * scale;
            float py = y - (animal.position.z - actorPosition.z) * scale;
            if (Math.abs(px - x) > radius || Math.abs(py - y) > radius) continue;
            renderer.setColor(new Color(0.40f, 0.84f, 0.43f, 0.95f));
            renderer.circle(px, py, 2.0f, 6);
        }
        for (Settlement settlement : settlements) {
            float px = x + (settlement.center.x - actorPosition.x) * scale;
            float py = y - (settlement.center.z - actorPosition.z) * scale;
            if (Math.abs(px - x) > radius || Math.abs(py - y) > radius) continue;
            renderer.setColor(new Color(0.77f, 0.72f, 0.96f, 0.95f));
            renderer.circle(px, py, 4.0f, 4);
        }
        renderer.setColor(new Color(0.34f, 0.96f, 0.88f, 1f));
        renderer.circle(x, y, 4.5f, 12);
        renderer.end();

        renderer.begin(ShapeRenderer.ShapeType.Line);
        renderer.setColor(new Color(0.42f,0.83f,0.89f,0.9f));
        renderer.circle(x, y, radius, 48);
        renderer.setColor(new Color(0.55f,0.65f,0.67f,0.65f));
        renderer.line(x - radius, y, x + radius, y);
        renderer.line(x, y - radius, x, y + radius);
        renderer.end();
    }

    private void showMessage(String text) {
        message = text;
        messageTimer = 3.2f;
    }

    private float axis(int positive, int negative) {
        return (Gdx.input.isKeyPressed(positive) ? 1f : 0f)
            - (Gdx.input.isKeyPressed(negative) ? 1f : 0f);
    }

    private static float lerpAngle(float from, float to, float alpha) {
        float difference = to - from;
        while (difference > 180f) difference -= 360f;
        while (difference < -180f) difference += 360f;
        return from + difference * alpha;
    }

    private Material diffuse(Color color) {
        return new Material(ColorAttribute.createDiffuse(color));
    }

    private void addBox(MeshPartBuilder mesh, float x, float y, float z,
                        float width, float height, float depth) {
        transform.idt().setToTranslation(x, y, z);
        mesh.setVertexTransform(transform);
        mesh.box(width, height, depth);
    }

    private final class Settlement {
        final String name;
        final int biome;
        final Vector3 center;
        Settlement(String name, int biome, Vector3 center) {
            this.name = name;
            this.biome = biome;
            this.center = new Vector3(center);
        }
    }

    private final class Animal {
        final int species;
        final Vector3 position = new Vector3();
        final Vector3 target = new Vector3();
        final ModelInstance visual;
        float yaw;
        float walkPhase;
        float panicTimer;
        float knockdownTimer;

        Animal(int species, float x, float z) {
            this.species = species;
            position.set(x, TerrainWorld.surfaceHeightAt(x, z) + 0.08f, z);
            target.set(position);
            visual = new ModelInstance(animalModels[species]);
            yaw = random.nextFloat() * 360f;
        }

        void render(ModelBatch batch, Environment environment) {
            float bob = knockdownTimer > 0f ? 0f : Math.abs(MathUtils.sin(walkPhase)) * 0.035f;
            visual.transform.idt().translate(position).translate(0f, bob, 0f)
                .rotate(Vector3.Y, -yaw)
                .rotate(Vector3.Z, knockdownTimer > 0f ? 74f : MathUtils.sin(walkPhase) * 2.0f);
            batch.render(visual, environment);
        }
    }

    private final class FootBullet {
        final Vector3 position = new Vector3();
        final Vector3 previous = new Vector3();
        final Vector3 velocity = new Vector3();
        final Vector3 midpoint = new Vector3();
        final Vector3 direction = new Vector3();
        final Quaternion orientation = new Quaternion();
        final ModelInstance instance;
        final ModelInstance glowInstance;
        boolean visualOnly;
        float life = 6.0f;

        FootBullet(Vector3 origin, Vector3 velocity) {
            position.set(origin);
            previous.set(origin);
            this.velocity.set(velocity);
            instance = new ModelInstance(footBulletModel);
            glowInstance = new ModelInstance(footBulletGlowModel);
        }
    }

    private final class CashPickup {
        final Vector3 position;
        final ModelInstance instance;
        boolean collected;
        CashPickup(Vector3 position) {
            this.position = new Vector3(position);
            instance = new ModelInstance(cashPickupModel);
        }
    }

    private final class Building {
        final ModelInstance instance;
        final float x, z, halfWidth, halfDepth, height;
        Building(ModelInstance instance, float x, float z, float halfWidth, float halfDepth, float height) {
            this.instance = instance;
            this.x = x;
            this.z = z;
            this.halfWidth = halfWidth;
            this.halfDepth = halfDepth;
            this.height = height;
        }
    }

    private final class Car {
        final Vector3 position = new Vector3();
        final Vector3 direction = new Vector3(0f, 0f, -1f);
        final Vector3 velocity = new Vector3();
        final int type;
        final CarModel model;
        final ModelInstance body;
        final ModelInstance[] wheels = new ModelInstance[4];
        final ModelInstance lightbar;
        final String displayName;
        final float[] wheelGround = new float[4];
        float yaw;
        float speed;
        float health = 100f;
        float fuel = 100f;
        float wheelRotation;
        float steerAngle;
        float bodyLift;
        float bodyLiftVelocity;
        float bodyPitch;
        float bodyPitchVelocity;
        float bodyRoll;
        float bodyRollVelocity;
        float terrainPitch;
        float terrainRoll;
        float verticalVelocity;
        float airTime;
        float driftTime;
        float slip;
        float previousGroundY;
        boolean traffic;
        boolean police;
        boolean playerOwned;

        Car(int type, float x, float z, float yaw, boolean traffic) {
            this.type = type;
            this.yaw = yaw;
            this.traffic = traffic;
            model = carModels[type];
            body = new ModelInstance(model.body);
            for (int i = 0; i < wheels.length; i++) wheels[i] = new ModelInstance(model.wheels[i]);
            lightbar = type == 3 ? new ModelInstance(policeLightbarModel) : null;
            float ground = TerrainWorld.surfaceHeightAt(x, z);
            position.set(x, ground, z);
            previousGroundY = ground;
            displayName = new String[] {"CIVIC SEDAN", "SPORT COUPE", "CLUB RACER", "PATROL SEDAN", "STREET COUPE"}[type];
        }

        void alignToTerrain(float delta) {
            float yawRadians = yaw * MathUtils.degreesToRadians;
            float fx = (float)Math.sin(yawRadians), fz = -(float)Math.cos(yawRadians);
            float rx = (float)Math.cos(yawRadians), rz = (float)Math.sin(yawRadians);
            float halfBase = model.halfWheelbase;
            float halfTrackVal = model.halfTrack;
            float front = TerrainWorld.surfaceHeightAt(position.x + fx * halfBase, position.z + fz * halfBase);
            float rear = TerrainWorld.surfaceHeightAt(position.x - fx * halfBase, position.z - fz * halfBase);
            float left = TerrainWorld.surfaceHeightAt(position.x - rx * halfTrackVal, position.z - rz * halfTrackVal);
            float rightSide = TerrainWorld.surfaceHeightAt(position.x + rx * halfTrackVal, position.z + rz * halfTrackVal);
            position.y = (front + rear) * 0.5f;
            float targetPitch = (float)Math.atan2(front - rear, Math.max(1f, model.wheelbase)) * MathUtils.radiansToDegrees;
            float targetRoll = (float)Math.atan2(left - rightSide, Math.max(1f, halfTrackVal * 2f)) * MathUtils.radiansToDegrees;
            float response = Math.min(1f, delta * 8f);
            terrainPitch = MathUtils.lerp(terrainPitch, targetPitch, response);
            terrainRoll = MathUtils.lerp(terrainRoll, targetRoll, response);
            bodyPitch = MathUtils.lerp(bodyPitch, 0f, response);
            bodyRoll = MathUtils.lerp(bodyRoll, 0f, response);
            bodyLift = MathUtils.lerp(bodyLift, 0f, response);
        }
    }

    private final class Pedestrian {
        final Vector3 position = new Vector3();
        final Vector3 spawnPosition = new Vector3();
        final Vector3 target = new Vector3();
        final ModelInstance visual;
        final ModelInstance leftLeg;
        final ModelInstance rightLeg;
        final ModelInstance leftArm;
        final ModelInstance rightArm;
        float yaw;
        float walkPhase;
        float health = 100f;
        float panicTimer;
        float knockdownTimer;
        float conversationTimer;

        Pedestrian(int style, float x, float z) {
            position.set(x, TerrainWorld.surfaceHeightAt(x, z) + 0.08f, z);
            spawnPosition.set(position);
            target.set(position);
            visual = new ModelInstance(pedestrianModels[style]);
            leftLeg = new ModelInstance(pedestrianLegModels[style]);
            rightLeg = new ModelInstance(pedestrianLegModels[style]);
            leftArm = new ModelInstance(pedestrianArmModels[style]);
            rightArm = new ModelInstance(pedestrianArmModels[style]);
        }

        void render(ModelBatch batch, Environment environment) {
            boolean down = knockdownTimer > 0f;
            float stride = down ? 0f : MathUtils.sin(walkPhase) * 30f;
            float armSwing = -stride * 0.72f;
            visual.transform.idt().translate(position).rotate(Vector3.Y, -yaw)
                .rotate(Vector3.Z, down ? 86f : MathUtils.sin(walkPhase) * 2.5f);
            batch.render(visual, environment);
            leftLeg.transform.idt().translate(position).rotate(Vector3.Y, -yaw)
                .translate(-0.19f, 0.57f, 0f).rotate(Vector3.X, down ? 78f : stride);
            rightLeg.transform.idt().translate(position).rotate(Vector3.Y, -yaw)
                .translate(0.19f, 0.57f, 0f).rotate(Vector3.X, down ? 78f : -stride);
            leftArm.transform.idt().translate(position).rotate(Vector3.Y, -yaw)
                .translate(-0.50f, 1.40f, 0f).rotate(Vector3.X, down ? -20f : armSwing);
            rightArm.transform.idt().translate(position).rotate(Vector3.Y, -yaw)
                .translate(0.50f, 1.40f, 0f).rotate(Vector3.X, down ? -20f : -armSwing);
            batch.render(leftLeg, environment);
            batch.render(rightLeg, environment);
            batch.render(leftArm, environment);
            batch.render(rightArm, environment);
        }
    }

    @Override
    public void dispose() {
        for (Model model : ownedModels) if (model != null) model.dispose();
        ownedModels.clear();
        cashPickups.clear();
        buildings.clear();
        cars.clear();
        pedestrians.clear();
        animals.clear();
        footBullets.clear();
        settlementProps.clear();
        settlementRoads.clear();
        settlements.clear();
    }
}