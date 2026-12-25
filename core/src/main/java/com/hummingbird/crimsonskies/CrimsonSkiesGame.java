package com.hummingbird.crimsonskies;

import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.Preferences;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.PerspectiveCamera;
import com.badlogic.gdx.graphics.VertexAttributes;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g3d.Environment;
import com.badlogic.gdx.graphics.g3d.Material;
import com.badlogic.gdx.graphics.g3d.Model;
import com.badlogic.gdx.graphics.g3d.ModelBatch;
import com.badlogic.gdx.graphics.g3d.ModelInstance;
import com.badlogic.gdx.graphics.g3d.attributes.BlendingAttribute;
import com.badlogic.gdx.graphics.g3d.attributes.TextureAttribute;
import com.badlogic.gdx.graphics.g3d.attributes.ColorAttribute;
import com.badlogic.gdx.graphics.g3d.environment.DirectionalLight;
import com.badlogic.gdx.graphics.g3d.utils.ModelBuilder;
import com.badlogic.gdx.graphics.g3d.utils.MeshPartBuilder;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.graphics.glutils.FrameBuffer;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.math.Quaternion;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.HashMap;
import java.util.Random;

/**
 * Crimson Skies is a lightweight arcade flight-combat sandbox with locally
 * bundled glTF aircraft, quaternion attitude and AC04-inspired combat systems.
 */
public final class CrimsonSkiesGame extends ApplicationAdapter {
    private static final boolean DEVELOPMENT_MODE = true;
    private static final int MISSION_ONE_GUN_COUNT = 5;
    private static final int MISSION_ONE_TUNNEL_COUNT = 3;
    private static final float[] MISSION_TUNNEL_Z = {-900f, -2200f, -3450f};
    private static final float PLAYER_MAX_HEALTH = 100f;
    private static final int STARTING_MISSILES = 6;
    private static final float CHAIN_WINDOW_SECONDS = 6.5f;
    private static final int MAX_CHAIN = 8;
    private static final int MAX_PARTICLES = 280;
    private static final String[] ENEMY_CALLSIGNS = {
        "TOASTER 1", "PICKLE 2", "MUFFIN 3", "WALRUS 4", "NUGGET 5", "GOOSE 6",
        "RAISIN 7", "PIGEON 8", "MAGPIE 9", "PANCAKE 2", "BISCUIT 5", "PUDDING 7"
    };
    private static final String[] CHATTER_START = {
        "Radar is clean! ...No wait, fourteen bandits. My bad.",
        "Welcome to the free flight range! Please do not feed the hostiles.",
        "All aircraft, this is Overlord. Try not to crash before the fun part.",
        "Launch complete! The enemy has been notified and is mildly annoyed."
    };
    private static final String[] CHATTER_ENEMY_OPENING = {
        "Bandit on your tail! Wait, that's me. I'm the bandit.",
        "Radar says you're a fighter. My eyes say you're a flying toaster.",
        "Today's forecast: 100% chance of me winning. Tomorrow: mild embarrassment.",
        "I woke up at 0400 for this. Somebody is going to pay.",
        "You! Yes, you! Your paint job offends me!",
        "Control said engage the enemy. They didn't say you'd be this ugly.",
        "I have snacks in the cockpit and I'm not afraid to use them.",
        "Prepare to be mildly inconvenienced!",
        "I flew through a cloud for this. It smelled like a wet dog.",
        "Fun fact: my jet costs more than my house. Please aim carefully.",
        "Let's make this quick. I left soup on the stove.",
        "I see you! You're the one with the suspiciously shiny plane!"
    };
    private static final String[] CHATTER_ENEMY_HIT = {
        "Ow! That was my good wing!",
        "Hey! That's coming out of my paycheck!",
        "Who taught you to shoot? Good form. Stop it.",
        "You scratched the paint! You monster!",
        "My insurance does NOT cover 'got shot at'.",
        "Oh, so we're doing this for real now?",
        "That's fine. I didn't need that antenna anyway.",
        "I felt that in my teeth.",
        "Rude! Very rude!",
        "Control, he hit me! ...Yes, I know I started it."
    };
    private static final String[] CHATTER_ENEMY_WING_LOST = {
        "I'm a glider now! Look ma, no wings!",
        "Oh great, now I'm steering with my thoughts!",
        "Left wing? Never heard of her.",
        "This is fine. Everything is fine. Wheeeee!",
        "Tell my goldfish I loved him!",
        "I always wanted to be a paper airplane!",
        "Banking is optional anyway, right?",
        "I meant to do that! It's a new maneuver!"
    };
    private static final String[] CHATTER_ENEMY_TAIL_LOST = {
        "I don't need a tail! I have... vibes!",
        "Who needs stability? Stability is for cargo planes!",
        "Control, I'm having a slight directional issue. Also all the issues.",
        "I'm a dart now! A very scared dart!",
        "The back fell off! That's not supposed to happen!"
    };
    private static final String[] CHATTER_ENEMY_ENGINE_FIRE = {
        "Engine's on fire. That's fine. Everything is fine.",
        "Who put a campfire in my turbine?!",
        "Smells like victory! Or burning jet fuel. Same thing.",
        "Mayday, mayday, I'm slightly on fire!",
        "I said I wanted a HOT meal, not a hot jet!",
        "The engine light is on. I'm sure it's nothing."
    };
    private static final String[] CHATTER_ENEMY_FIRING = {
        "Peekaboo! Eat lead!",
        "Say hello to my little bullets!",
        "I've got you in my sights! Wait, no, that's a cloud.",
        "Dodge this! Or don't. Your call.",
        "Take that! And that! Mostly that!",
        "Stop moving! It's rude!",
        "This one is for my soup!"
    };
    private static final String[] CHATTER_DEAD_PILOT = {
        "I regret nothing! Except this!",
        "Tell my base commander he smells!",
        "AAAAAAaaaaa... I'm okay!",
        "This is the worst vacation ever!",
        "I should have stayed in accounting!",
        "I'll be back! Probably. Maybe. Bye!"
    };
    private static final String[] CHATTER_SPLASH = {
        "Splash one! Somebody tell his goldfish.",
        "He's fine. He's just doing a very fast impression of a lawn dart.",
        "That's a kill. I'd say he'll walk it off, but...",
        "Bandit down! Physics remains undefeated!",
        "Good hit! Somebody collect his snacks.",
        "Target destroyed. His soup is getting cold.",
        "One bandit turned into many small pieces. Efficient!",
        "Bandit down! He has left the chat."
    };
    private static final String[] CHATTER_PLAYER_HIT = {
        "You've been hit! That was a warning shot. Probably.",
        "They're shooting at you! How rude.",
        "Damage on your jet. Try not to take it personally.",
        "Ouch. That's going to leave a dent in both of you.",
        "You're leaking! Not fuel, just confidence.",
        "Hey, you got mail! It was lead.",
        "That's gonna need a bucket of duct tape."
    };
    private static final String[] CHATTER_PULL_UP = {
        "PULL UP! The ground is not a runway. Usually.",
        "PULL UP! The terrain called. It wants a hug. Don't hug it.",
        "PULL UP! Trees are not soft, I checked.",
        "Terrain! Terrain! Pull up before you become landscaping!",
        "PULL UP! Gravity is very excited to meet you."
    };
    private static final String[] CHATTER_GUN = {
        "Guns, guns, guns! Brrrrt, as the professionals say.",
        "Careful, those bullets are expensive! Actually they're free. Fire away.",
        "Gunfire! That's the sound of diplomacy!",
        "Remember: aim at the other plane, not at the sky."
    };
    private static final String[] CHATTER_MISSILE_LOCKED = {
        "Fox two! That one cost more than my car.",
        "Missile away! It's got a mind of its own, mostly.",
        "Locked and launched! Somebody's having a bad day.",
        "Fox two! Please enjoy this very fast gift.",
        "Missile gone! I'm sure it read the instructions."
    };
    private static final String[] CHATTER_MISSILE_FREE = {
        "Unguided missile away! It's more of a suggestion than a missile.",
        "Throwing a very fast rock in their general direction!",
        "No lock, no problem! Probably.",
        "Free-range missile deployed! It roams wild and free."
    };
    private static final String[] CHATTER_CHAIN = {
        "The bandits are lining up like it's a drive-through!",
        "Keep going! They're basically serving themselves!",
        "Somebody check the enemy respawn button. It's stuck!",
        "This is turning into a bird strike simulator!",
        "Chain kill! They should really stop parking there!"
    };
    private static final String[] CHATTER_CRAM_FIRE = {
        "CRAM battery is firing! The sky is spicy today!",
        "Anti-air guns are awake! They bite, by the way.",
        "Somebody woke up the CRAM! It's very grumpy!",
        "That's the anti-air alarm! It means 'duck', but louder!"
    };
    private static final String[] CHATTER_CRAM_DOWN = {
        "CRAM site down! Air defense is now just 'defense'.",
        "The anti-air gun is toast! Literally, it's on fire.",
        "CRAM destroyed! Somebody tell the locals it was a sky-quake.",
        "Air defense silenced! I'm sure nobody heard that."
    };
    private static final String[] CHATTER_CRASH = {
        "The ground won. Rematch?",
        "Well. That's one way to meet the locals.",
        "Aircraft destroyed! Press R. The ground accepts apologies.",
        "You have successfully converted a jet into a crater!",
        "That's a write-off! The paperwork will be tremendous.",
        "Gravity: still undefeated!",
        "On the bright side, you've saved on landing gear!"
    };
    private static final String[] CHATTER_HARD_LANDING = {
        "That wasn't a landing, that was an argument with the ground.",
        "Any landing you can complain about is still a landing.",
        "The landing gear would like a word with you.",
        "The runway called. It says 'ow'."
    };
    private static final String[] CHATTER_LAND = {
        "Gear-down touchdown! Smooth as a very fast brick.",
        "Welcome to the ground! Keep all limbs inside the aircraft.",
        "He landed it! Somebody write that down.",
        "Beautiful landing! Dignity optional.",
        "Wheels on the ground! T is the magic 'get out' button."
    };
    private static final String[] CHATTER_TAKEOFF = {
        "Liftoff! Absolutely nothing is beeping! ...Wait.",
        "You're airborne! The sky is yours. Well, partly.",
        "Takeoff complete! The tower is mildly impressed.",
        "And he's off! Somebody open a window."
    };
    private static final String[] CHATTER_AUTOPILOT = {
        "Autopilot engaged. Time for a nap!",
        "Level flight achieved! The plane is driving itself, as usual.",
        "Autopilot on! You're now a passenger with a nice view.",
        "Let the plane handle it. Press P again to take credit."
    };
    private static final String[] CHATTER_ON_FOOT = {
        "You walked away from a perfectly good jet. For a walk.",
        "On foot now! Try not to get run over.",
        "Left the aircraft! The car keys are... somewhere.",
        "A pilot, on foot. Nature is healing."
    };
    private static final String[] CHATTER_BACK_IN_AIRCRAFT = {
        "Back in the cockpit! The jet missed you.",
        "Welcome back! Your seat is still warm, which is concerning.",
        "The jet forgives you for leaving. Now fly.",
        "Cockpit occupied! Taxi carefully."
    };
    private static final String[] CHATTER_AMBIENT_ENEMY = {
        "I can't see him! Wait, he's right there. He's always right there!",
        "Control, permission to do a barrel roll? No? Doing it anyway.",
        "Anyone else smell burning toast? Just me?",
        "I ate a whole pizza before this mission. Regrets: many.",
        "My seat is vibrating. Is that the engine or fear?",
        "Reminder: the red button is NOT the radio.",
        "Does anyone know what this switch does? ...Oh no.",
        "I'm not saying I'm lost, but the ocean looks familiar.",
        "Somebody in this formation is farting and it's not me.",
        "You ever think about how clouds are just sky soup?",
        "Control, I'm bored. Can I go home? No? Rude.",
        "If I go down, delete my browser history!",
        "All I wanted was a quiet patrol and maybe a sandwich.",
        "I went to flight school for this. Three years. For this.",
        "That's not a cloud, that's a mountain. Copy that.",
        "My callsign is on the nose of my jet and I have a fear of heights.",
        "Radar shows a small bird. Or the enemy. Hard to tell.",
        "I asked for a raise. They gave me more missiles.",
        "Control, permission to sing on an open channel? Denied. Understood.",
        "The ejection seat is broken. Good to know. Great.",
        "Did anybody else see that? No? Cool. Cool cool cool.",
        "I'm telling my mom about this. She's on the radio, actually.",
        "Remember: if you're on fire, smile. It confuses the enemy.",
        "My wingman is a pigeon and honestly he's doing great."
    };
    private static final String[] CHATTER_AMBIENT_CONTROL = {
        "Radar is quiet. Suspiciously quiet. Like a surprise party.",
        "Friendly reminder: the ground is down. Very down.",
        "This is Overlord. I'm legally required to wish you luck.",
        "If you get lost, follow the giant red glow on the horizon. That's the sun.",
        "Mission update: nobody knows what's happening.",
        "I'd tell you a joke, but you're flying into a war zone. Read the room.",
        "Overlord to all aircraft: the snack bar is closed.",
        "Reminder: the enemy is the one shooting at you. Usually.",
        "If this were easy, they'd have sent somebody taller.",
        "Everything is under control. Control is a strong word.",
        "The weather today is sunset with a chance of explosions.",
        "You're doing great! I have no way to verify that."
    };
    private static final String[] CHATTER_BARON = {
        "You dare challenge Baron Von Crumb? I own every snack in this sky!",
        "My jet is crimson because it keeps my fries warm. Also fear. Mostly fear.",
        "You call that flying? I've seen toast fly better. Delicious, delicious toast.",
        "I graduated from Villain Academy with a C+. It was curved.",
        "My mustache has its own air traffic controller!",
        "Give up now and I'll let you run my snack factory. Great hours. Terrible pay.",
        "You scratched my plane! That comes out of your snack rations!",
        "I'm not evil. I'm just extremely protective of my chips!",
        "Baron Von Crumb bows to no one! Except the health inspector. She's terrifying.",
        "You'll never take my pretzels! I mean... my freedom! Yes. Freedom."
    };
    private static final String[] CHATTER_BARON_HIT = {
        "Ow! Do you know how much a crimson paint job costs?!",
        "You hit the Baron! Somebody call the Baron's lawyer!",
        "Careful! This mustache is load-bearing!",
        "Insolence! Delicious, wounded insolence!"
    };
    private static final String[] CHATTER_PICKUP_REPAIR = {
        "Repair kit collected! Duct tape and hope, applied.",
        "Airframe patched! You're now 38 percent more aerodynamic. Probably.",
        "Fresh parts! They fell off a bandit, so they're basically artisanal.",
        "Damage repaired! Please try to keep the wings attached this time."
    };
    private static final String[] CHATTER_PICKUP_OVERDRIVE = {
        "Overdrive engaged! Guns are twice as angry now!",
        "The engines found the spicy throttle! Go go go!",
        "Overdrive! You are legally required to say 'zoom'.",
        "That was pure adrenaline! Your guns double damage for a bit!"
    };
    private static final String[] CHATTER_PICKUP_SNACK = {
        "Snack recovered! It's warm. That's concerning.",
        "A sandwich! It was behind a bandit the whole time. +250 points!",
        "Tactical pretzels secured. The Baron will be furious!",
        "Snack acquired! Somebody guard the dip!"
    };
    private static final String[] STORY_CHAPTER_TITLES = {
        "THE WING OF DOOM", "SILENCE THE SIRENS", "HEAVY METAL", "BARON VON CRUMB"
    };
    private static final String[] STORY_OBJECTIVES = {
        "SHOOT DOWN 5 GOONS", "DESTROY 3 CRAM SITES",
        "SHOOT DOWN 6 HEAVY FIGHTERS", "SHOOT DOWN BARON VON CRUMB"
    };
    private static final float BOSS_MAX_HEALTH = 360f;
    private static final int PICKUP_REPAIR = 0;
    private static final int PICKUP_OVERDRIVE = 1;
    private static final int PICKUP_SNACK = 2;
    private static final float MISSILE_COOLDOWN_SECONDS = 1.25f;
    private static final float MISSILE_LOCK_RANGE = 7600f;
    private static final float MISSILE_LOCK_DOT = 0.72f;
    private static final float ENEMY_DETECTION_RANGE = 9000f;
    private static final int[] PLANE_UNLOCK_KILLS = {
        0, 3, 7, 32, 24, 10, 14, 18, 20, 23, 26, 0, 0, 0, 0, 0, 0
    };
    private static final float MISSILE_LOCK_SECONDS = 0.60f;
    private static final float GUN_MUZZLE_SPEED = 820f;
    private static final float SPEED_OF_SOUND = 343f;
    private static final float MISSILE_SPEED = 470f;
    private static final float WORLD_CEILING = 26000f;
    private static final float CLOUD_BASE_ALTITUDE = 1650f;
    private static final float CLOUD_TOP_ALTITUDE = 2250f;
    private static final float CLOUD_HIDE_ALTITUDE = 2450f;
    private static final float CLOUD_CELL_SIZE = 2500f;
    private static final float PLAYER_GROUND_CLEARANCE = 1.42f;

    private final Vector3 forward = new Vector3();
    private final Matrix4 aircraftRotation = new Matrix4();
    private final Matrix4 inverseAircraftRotation = new Matrix4();
    private final Matrix4 cameraOrientationMatrix = new Matrix4();
    private final Matrix4 surfaceRotationMatrix = new Matrix4();
    private final Vector3 localAir = new Vector3();
    private final Vector3 airflowDirection = new Vector3();
    private final Vector3 cameraOffset = new Vector3();
    private final Vector3 cameraDesiredPosition = new Vector3();
    private final Vector3 cameraFollowError = new Vector3();
    private final Vector3 cameraTarget = new Vector3();
    private final Vector3 cameraForward = new Vector3();
    private final Vector3 desired = new Vector3();
    private final Quaternion cameraOrientation = new Quaternion();
    private final Quaternion attitudeStep = new Quaternion();
    private final Quaternion desiredEnemyOrientation = new Quaternion();
    private final Quaternion vaporOrientation = new Quaternion();
    private final Vector3 localForward = new Vector3(0f, 0f, -1f);
    private final Vector3 cameraPositionVelocity = new Vector3();
    private final Vector3 cameraRight = new Vector3();
    private final Vector3 cameraScreenUp = new Vector3();
    private final Vector3 velocityBeforePhysics = new Vector3();
    private final Vector3 measuredAcceleration = new Vector3();
    private final Vector3 horizontalHeading = new Vector3();
    private final Vector3 radarContact = new Vector3();
    private final Vector3 targetScreen = new Vector3();
    private final Vector3 aircraftUp = new Vector3();
    private final Vector3 groundNormal = new Vector3();
    private final Vector3 positionBeforeStep = new Vector3();
    private final Vector3 positionAfterStep = new Vector3();
    private final Vector3 sweepPosition = new Vector3();
    private final Vector3 collisionPoint = new Vector3();
    private final Vector3 vaporDirection = new Vector3();
    private final Vector3 billboardFacing = new Vector3();
    private final Vector3 vaporSpawnOffset = new Vector3();
    private final Vector3 gunAimPoint = new Vector3();
    private final Vector3 gunAimRelativePosition = new Vector3();
    private final Vector3 gunAimRelativeVelocity = new Vector3();
    private final Vector3 velocityAlignmentDirection = new Vector3();
    private boolean cameraInitialized;
    private float cameraShakeClock;
    private float cameraShakeIntensity;
    private float pitchRate;
    private float rollRate;
    private float yawRate;
    private float stallSeverity;
    private float gLoad = 1f;
    private final Vector3 airVelocity = new Vector3(), wind = new Vector3(), liftDirection = new Vector3(), right = new Vector3();
    private final List<Enemy> enemies = new ArrayList<>();
    private final List<Projectile> projectiles = new ArrayList<>();
    private final List<VaporParticle> vaporParticles = new ArrayList<>();
    private final List<ExplosionParticle> explosionParticles = new ArrayList<>();
    private final List<DebrisPiece> debrisPieces = new ArrayList<>();
    private final List<GroundGun> missionGroundGuns = new ArrayList<>();
    private final List<CramBattery> cramBatteries = new ArrayList<>();
    private final List<Pickup> pickups = new ArrayList<>();

    private PerspectiveCamera camera;
    private ModelBatch modelBatch;
    private SpriteBatch spriteBatch;
    private ShapeRenderer shapes;
    private FrameBuffer lowResolutionBuffer;
    private int lowResolutionWidth = 480;
    private int lowResolutionHeight = 270;
    private BitmapFont font;
    private Environment environment;
    private Environment showroomEnvironment;
    private Preferences progress;

    private AircraftModel[] playerAircraftModels;
    private AircraftStats[] playerAircraftProfiles;
    private AircraftModel[] enemyAircraftModels;
    private AircraftStats[] enemyAircraftProfiles;
    private Model cloudFormationModel;
    private final Map<Long, ModelInstance> cloudInstances = new HashMap<>();
    private final MultiplayerTransport multiplayer;
    private final JsonReader multiplayerJsonReader = new JsonReader();
    private final Map<String, RemotePilot> remotePilots = new HashMap<>();
    private String multiplayerPlayerId = "";
    private String multiplayerRoom = "public";
    private String multiplayerStatus = "OFFLINE";
    private float multiplayerSendTimer;
    private float multiplayerReconnectTimer;
    private boolean multiplayerMode;
    private int selectedGameMode;
    private RemotePilot selectedRemotePilot;
    private RemotePilot missileLockRemote;
    private float remoteMissileLockTimer;
    private float multiplayerRespawnTimer = -1f;
    private int multiplayerKills;
    private int multiplayerDeaths;
    private boolean multiplayerSpawnAssigned;
    private final Vector3 multiplayerNetworkPosition = new Vector3();
    private final Vector3 multiplayerNetworkOrigin = new Vector3();
    private final Vector3 multiplayerNetworkDirection = new Vector3();
    private final Vector3 multiplayerAimPoint = new Vector3();
    private TerrainWorld terrainWorld;
    private OpenWorldSystem openWorld;
    private Model playerBulletModel;
    private Model enemyBulletModel;
    private Model missileModel;
    private Model missileFlameModel;
    private Model missileCoreModel;
    private Model vaporConeModel;
    private Model vaporStreakModel;
    private ModelInstance vaporConeInstance;
    private Model explosionFireModel;
    private Model explosionSmokeModel;
    private Texture explosionFireTexture;
    private Texture explosionSmokeTexture;
    private Texture sunsetSkyTexture;
    private Model sunsetSkyDomeModel;
    private ModelInstance sunsetSkyDomeInstance;
    private Environment sunsetSkyEnvironment;
    private Model explosionDebrisModel;
    private Model explosionSparkModel;
    private Model explosionRingModel;
    private Model[] pickupModels;
    private AircraftModel bossModel;
    private Model landingStrutModel;
    private Model landingWheelModel;
    private Model damageMarkModel;
    private Model missionGunBaseModel;
    private Model missionGunBarrelModel;
    private Model cramBaseModel;
    private Model cramBarrelModel;
    private float vaporConeStrength;
    private final Matrix4 aircraftPartTransform = new Matrix4();
    private final Matrix4 cloudTransform = new Matrix4();
    private final Matrix4 transformForModel = new Matrix4();
    private Aircraft player;
    private float playerHealth = PLAYER_MAX_HEALTH;
    private float playerMaxHealth = PLAYER_MAX_HEALTH;
    private int playerAircraftIndex;
    private float gunCooldown;
    private float missileCooldown;
    private final Vector3 playerVelocity = new Vector3(0f, 0f, -48f);
    private float speed = 48f;
    private float throttle = 48f;
    private boolean stalled;
    private boolean autopilot;
    private int cameraMode;
    private int missiles = STARTING_MISSILES;
    private int destroyed;
    private int score;
    private int totalKills;
    private boolean started;
    private boolean missionOneSelected;
    private boolean missionOneActive;
    private boolean missionOneComplete;
    private int missionGunsDestroyed;
    private int missionTunnelsCleared;
    private float steamVisionOpacity;
    private boolean insideVolcanicSteam;
    private float menuClock;
    private String menuMessage = "";
    private int radarScaleIndex = 2;
    private Enemy selectedTarget;
    private Enemy missileLockTarget;
    private float missileLockTimer;
    private float weaponMessageTimer;
    private String weaponMessage = "";
    private int chain;
    private float chainTimer;
    private final Array<RadioLine> radioQueue = new Array<>();
    private String radioSpeaker = "";
    private String radioText = "";
    private float radioTimer;
    private float ambientRadioTimer = 7f;
    private boolean pullUpSpoken;
    private boolean storyMode;
    private boolean storyComplete;
    private int storyChapter;
    private int storyKills;
    private int storyCramKills;
    private Enemy storyBoss;
    private float bossMaxHealth = BOSS_MAX_HEALTH;
    private boolean bossSpawned;
    private boolean pendingBossSpawn;
    private float overdriveTimer;
    private float pickupRotation;
    private float slowMoTimer;
    private String announceText = "";
    private float announceTimer;
    private final Vector3 pickupVector = new Vector3();
    private float missionTime;
    private float currentMach;
    private float vaporSpawnAccumulator;
    private float crashImpactSpeed;
    private boolean playerCrashed;
    private boolean landingGearDown;
    private float gearDeployment;
    private boolean playerLanded;
    private boolean bellyLanding;
    private boolean blockPitchUntilSReleased;
    private final Vector3 localHitPoint = new Vector3();
    private final Vector3 localHitNormal = new Vector3();
    private final Vector3 renderedPoint = new Vector3();
    private final Vector3 renderedNormal = new Vector3();
    private final Quaternion renderedRotation = new Quaternion();
    private final Quaternion wheelAxisRotation = new Quaternion().setFromAxis(Vector3.Z, 90f);
    private int enemySerial;

    public CrimsonSkiesGame() {
        this(null);
    }

    public CrimsonSkiesGame(MultiplayerTransport multiplayer) {
        this.multiplayer = multiplayer;
        if (multiplayer != null) multiplayerRoom = multiplayer.room();
    }

    @Override
    public void create() {
        Gdx.gl.glEnable(GL20.GL_DEPTH_TEST);
        Gdx.gl.glClearColor(0.025f, 0.012f, 0.040f, 1f);

        modelBatch = new ModelBatch();
        spriteBatch = new SpriteBatch();
        sunsetSkyTexture = createSunsetSkyTexture();
        createSunsetSkyDome();
        shapes = new ShapeRenderer();
        rebuildLowResolutionBuffer(Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
        font = new BitmapFont();
        font.getData().setScale(1.05f);

        camera = new PerspectiveCamera(67f, Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
        camera.near = 0.1f;
        camera.far = 52000f;

        environment = new Environment();
        // Warm late-day key light, cool sky fill and distance haze.
        environment.set(new ColorAttribute(ColorAttribute.AmbientLight, 0.49f, 0.34f, 0.43f, 1f));
        environment.set(new ColorAttribute(ColorAttribute.Fog, 0.74f, 0.31f, 0.32f, 1f));
        environment.add(new DirectionalLight().set(1.0f, 0.57f, 0.38f, -0.48f, -0.30f, -0.62f));

        // Neutral showroom light so the hangar preview shows true paint colours.
        showroomEnvironment = new Environment();
        showroomEnvironment.set(new ColorAttribute(ColorAttribute.AmbientLight, 0.52f, 0.52f, 0.54f, 1f));
        showroomEnvironment.add(new DirectionalLight().set(0.92f, 0.88f, 0.80f, -0.45f, -0.55f, -0.70f));
        showroomEnvironment.add(new DirectionalLight().set(0.36f, 0.42f, 0.52f, 0.55f, 0.20f, 0.60f));

        buildModels();
        buildAircraftModels();
        buildCloudFormationModel();
        terrainWorld = new TerrainWorld();
        openWorld = new OpenWorldSystem();
        progress = Gdx.app.getPreferences("CrimsonSkiesCareer");
        totalKills = Math.max(0, progress.getInteger("totalKills", 0));
        int savedPlane = progress.getInteger("selectedPlane", 0);
        playerAircraftIndex = savedPlane >= 0 && savedPlane < playerAircraftModels.length
            && isPlaneUnlocked(savedPlane) ? savedPlane : 0;
        started = false;
        startSandbox();
    }

    private void buildModels() {
        ModelBuilder builder = new ModelBuilder();
        long attributes = VertexAttributes.Usage.Position | VertexAttributes.Usage.Normal;

        // Tracers are long, hot cores surrounded by a subtle additive glow,
        // rather than slow-looking solid pellets.
        ModelBuilder playerTracerBuilder = new ModelBuilder();
        playerTracerBuilder.begin();
        MeshPartBuilder playerTracerGlow = playerTracerBuilder.part("tracer-glow",
            GL20.GL_TRIANGLES, attributes,
            new Material(ColorAttribute.createDiffuse(new Color(1f, 0.55f, 0.18f, 0.32f)),
                ColorAttribute.createEmissive(new Color(1f, 0.30f, 0.06f, 0.65f)),
                new BlendingAttribute(GL20.GL_SRC_ALPHA, GL20.GL_ONE, 0.34f)));
        playerTracerGlow.cylinder(0.22f, 4.8f, 0.22f, 14);
        MeshPartBuilder playerTracerCore = playerTracerBuilder.part("tracer-core",
            GL20.GL_TRIANGLES, attributes,
            new Material(ColorAttribute.createDiffuse(new Color(1f, 0.91f, 0.58f, 1f)),
                ColorAttribute.createEmissive(new Color(1f, 0.55f, 0.20f, 1f))));
        playerTracerCore.cylinder(0.065f, 4.3f, 0.065f, 14);
        playerBulletModel = playerTracerBuilder.end();

        ModelBuilder enemyTracerBuilder = new ModelBuilder();
        enemyTracerBuilder.begin();
        MeshPartBuilder enemyTracerGlow = enemyTracerBuilder.part("enemy-tracer-glow",
            GL20.GL_TRIANGLES, attributes,
            new Material(ColorAttribute.createDiffuse(new Color(1f, 0.12f, 0.06f, 0.35f)),
                ColorAttribute.createEmissive(new Color(1f, 0.06f, 0.015f, 0.75f)),
                new BlendingAttribute(GL20.GL_SRC_ALPHA, GL20.GL_ONE, 0.36f)));
        enemyTracerGlow.cylinder(0.21f, 4.6f, 0.21f, 14);
        MeshPartBuilder enemyTracerCore = enemyTracerBuilder.part("enemy-tracer-core",
            GL20.GL_TRIANGLES, attributes,
            new Material(ColorAttribute.createDiffuse(new Color(1f, 0.72f, 0.42f, 1f)),
                ColorAttribute.createEmissive(new Color(1f, 0.20f, 0.04f, 1f))));
        enemyTracerCore.cylinder(0.062f, 4.2f, 0.062f, 14);
        enemyBulletModel = enemyTracerBuilder.end();

        // A missile is a visible body, pointed nose and cross-fins, not a tiny box.
        ModelBuilder missileBuilder = new ModelBuilder();
        missileBuilder.begin();
        MeshPartBuilder body = missileBuilder.part("missile-body", GL20.GL_TRIANGLES,
            attributes, material(new Color(0.82f, 0.84f, 0.82f, 1f)));
        body.cylinder(0.17f, 2.35f, 0.17f, 16);
        MeshPartBuilder nose = missileBuilder.part("missile-nose", GL20.GL_TRIANGLES,
            attributes, material(new Color(0.96f, 0.58f, 0.18f, 1f)));
        nose.setVertexTransform(new Matrix4().setToTranslation(0f, 1.31f, 0f));
        nose.cone(0.17f, 0.62f, 0.17f, 16);
        MeshPartBuilder fins = missileBuilder.part("missile-fins", GL20.GL_TRIANGLES,
            attributes, material(new Color(0.38f, 0.42f, 0.43f, 1f)));
        fins.setVertexTransform(new Matrix4().setToTranslation(0f, -0.91f, 0f));
        fins.box(0.42f, 0.055f, 0.68f);
        fins.setVertexTransform(new Matrix4().setToTranslation(0f, -0.91f, 0f)
            .rotate(Vector3.Y, 90f));
        fins.box(0.42f, 0.055f, 0.68f);
        missileModel = missileBuilder.end();

        // Tapered layered exhaust: a broad orange plume and a hotter narrow core.
        Material missileFlameMaterial = new Material(
            ColorAttribute.createDiffuse(new Color(1f, 0.24f, 0.025f, 0.76f)),
            ColorAttribute.createEmissive(new Color(1f, 0.13f, 0.015f, 1f)),
            new BlendingAttribute(GL20.GL_SRC_ALPHA, GL20.GL_ONE, 0.78f));
        Material missileCoreMaterial = new Material(
            ColorAttribute.createDiffuse(new Color(1f, 0.82f, 0.34f, 0.90f)),
            ColorAttribute.createEmissive(new Color(1f, 0.52f, 0.12f, 1f)),
            new BlendingAttribute(GL20.GL_SRC_ALPHA, GL20.GL_ONE, 0.92f));
        missileFlameModel = builder.createCone(0.42f, 2.65f, 0.42f, 14,
            missileFlameMaterial, attributes);
        missileCoreModel = builder.createCone(0.21f, 1.85f, 0.21f, 12,
            missileCoreMaterial, attributes);

        // A translucent shock cone appears as the aircraft enters the
        // transonic region. Short-lived wingtip filaments leave a visible wake.
        Material coneVapor = new Material(
            ColorAttribute.createDiffuse(new Color(0.78f, 0.91f, 1f, 0.42f)),
            new BlendingAttribute(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA, 0.42f));
        vaporConeModel = buildVaporConeShell(coneVapor);
        vaporConeInstance = new ModelInstance(vaporConeModel);

        Material streakVapor = new Material(
            ColorAttribute.createDiffuse(new Color(0.78f, 0.91f, 1f, 0.34f)),
            new BlendingAttribute(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA, 0.34f));
        vaporStreakModel = builder.createCylinder(0.13f, 7.8f, 0.13f, 10, streakVapor, attributes);

        // Soft procedural textures turn fire and smoke into camera-facing
        // clouds with feathered edges instead of opaque low-poly balls.
        explosionFireTexture = createParticleTexture(true);
        explosionSmokeTexture = createParticleTexture(false);
        long billboardAttributes = attributes | VertexAttributes.Usage.TextureCoordinates;
        Material fireBillboardMaterial = new Material(
            TextureAttribute.createDiffuse(explosionFireTexture),
            new BlendingAttribute(GL20.GL_SRC_ALPHA, GL20.GL_ONE, 0.88f));
        Material smokeBillboardMaterial = new Material(
            TextureAttribute.createDiffuse(explosionSmokeTexture),
            new BlendingAttribute(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA, 0.76f));
        explosionFireModel = builder.createRect(
            -1f, -1f, 0f,  1f, -1f, 0f,  1f, 1f, 0f,  -1f, 1f, 0f,
            0f, 0f, 1f, fireBillboardMaterial, billboardAttributes);
        explosionSmokeModel = builder.createRect(
            -1f, -1f, 0f,  1f, -1f, 0f,  1f, 1f, 0f,  -1f, 1f, 0f,
            0f, 0f, 1f, smokeBillboardMaterial, billboardAttributes);

        explosionDebrisModel = builder.createBox(0.65f, 0.42f, 0.8f,
            material(new Color(0.19f, 0.18f, 0.17f, 1f)), attributes);
        Material sparkMaterial = new Material(
            ColorAttribute.createDiffuse(new Color(1f, 0.72f, 0.22f, 1f)),
            ColorAttribute.createEmissive(new Color(1f, 0.32f, 0.04f, 1f)),
            new BlendingAttribute(GL20.GL_SRC_ALPHA, GL20.GL_ONE, 0.95f));
        explosionSparkModel = builder.createCylinder(0.045f, 1.8f, 0.045f, 6, sparkMaterial, attributes);

        Material gearMetal = new Material(
            ColorAttribute.createDiffuse(new Color(0.34f, 0.38f, 0.41f, 1f)),
            ColorAttribute.createSpecular(new Color(0.62f, 0.66f, 0.70f, 1f)));
        Material tyreRubber = new Material(
            ColorAttribute.createDiffuse(new Color(0.055f, 0.065f, 0.075f, 1f)));
        Material impactScorch = new Material(
            ColorAttribute.createDiffuse(new Color(0.12f, 0.105f, 0.095f, 1f)),
            ColorAttribute.createEmissive(new Color(0.055f, 0.018f, 0.008f, 1f)));
        // Compact retractable gear sized to the aircraft.
        landingStrutModel = builder.createCylinder(0.048f, 1.0f, 0.048f, 10, gearMetal, attributes);
        landingWheelModel = builder.createCylinder(0.23f, 0.14f, 0.23f, 16, tyreRubber, attributes);
        damageMarkModel = builder.createSphere(1f, 0.12f, 0.74f, 12, 8, impactScorch, attributes);

        Material mineGunMetal = new Material(
            ColorAttribute.createDiffuse(new Color(0.24f, 0.25f, 0.22f, 1f)),
            ColorAttribute.createSpecular(new Color(0.34f, 0.32f, 0.27f, 1f)));
        Material mineGunBarrel = new Material(
            ColorAttribute.createDiffuse(new Color(0.105f, 0.12f, 0.12f, 1f)),
            ColorAttribute.createSpecular(new Color(0.42f, 0.43f, 0.40f, 1f)));
        missionGunBaseModel = builder.createBox(7.4f, 3.4f, 7.4f,
            mineGunMetal, attributes);
        missionGunBarrelModel = builder.createCylinder(0.56f, 7.2f, 0.56f,
            12, mineGunBarrel, attributes);

        Material cramArmor = new Material(
            ColorAttribute.createDiffuse(new Color(0.20f, 0.23f, 0.22f, 1f)),
            ColorAttribute.createSpecular(new Color(0.47f, 0.51f, 0.47f, 1f)));
        Material cramSteel = new Material(
            ColorAttribute.createDiffuse(new Color(0.075f, 0.085f, 0.085f, 1f)),
            ColorAttribute.createSpecular(new Color(0.54f, 0.58f, 0.56f, 1f)));
        cramBaseModel = builder.createBox(8.8f, 3.4f, 8.8f, cramArmor, attributes);
        ModelBuilder cramBuilder = new ModelBuilder();
        cramBuilder.begin();
        MeshPartBuilder barrels = cramBuilder.part("six-barrel-rotary-cannon",
            GL20.GL_TRIANGLES, attributes, cramSteel);
        for (int i = 0; i < 6; i++) {
            float angle = MathUtils.PI2 * i / 6f;
            transformForModel.setToTranslation(MathUtils.cos(angle) * 0.43f, 0f,
                MathUtils.sin(angle) * 0.43f);
            barrels.setVertexTransform(transformForModel);
            barrels.cylinder(0.14f, 8.6f, 0.14f, 8);
        }
        MeshPartBuilder hub = cramBuilder.part("rotary-hub", GL20.GL_TRIANGLES,
            attributes, cramArmor);
        hub.cylinder(0.48f, 8.9f, 0.48f, 10);
        cramBarrelModel = cramBuilder.end();

        // Glowing pickup orbs: repair (green), overdrive (orange), snack (gold).
        Color[] pickupColors = {new Color(0.30f, 1f, 0.55f, 1f),
            new Color(1f, 0.62f, 0.16f, 1f), new Color(1f, 0.86f, 0.34f, 1f)};
        pickupModels = new Model[3];
        for (int i = 0; i < 3; i++) {
            Material glow = new Material(
                ColorAttribute.createDiffuse(pickupColors[i]),
                ColorAttribute.createEmissive(pickupColors[i].cpy().mul(0.65f)),
                ColorAttribute.createSpecular(new Color(1f, 1f, 1f, 1f)));
            pickupModels[i] = builder.createSphere(0.85f, 0.85f, 0.85f, 10, 7, glow, attributes);
        }

        // Additive shockwave ring for explosions.
        Material ringMaterial = new Material(
            TextureAttribute.createDiffuse(createShockRingTexture()),
            new BlendingAttribute(GL20.GL_SRC_ALPHA, GL20.GL_ONE, 0.85f));
        long ringAttributes = attributes | VertexAttributes.Usage.TextureCoordinates;
        explosionRingModel = builder.createRect(
            -1f, -1f, 0f,  1f, -1f, 0f,  1f, 1f, 0f,  -1f, 1f, 0f,
            0f, 0f, 1f, ringMaterial, ringAttributes);
    }

    private Texture createShockRingTexture() {
        final int size = 64;
        Pixmap pixmap = new Pixmap(size, size, Pixmap.Format.RGBA8888);
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                float nx = (x + 0.5f) / size * 2f - 1f;
                float ny = (y + 0.5f) / size * 2f - 1f;
                float radius = (float)Math.sqrt(nx * nx + ny * ny);
                float ring = (float)Math.exp(-Math.pow((radius - 0.76f) / 0.085f, 2.0));
                float inner = (float)Math.exp(-Math.pow((radius - 0.52f) / 0.16f, 2.0)) * 0.22f;
                float alpha = MathUtils.clamp((ring + inner) * MathUtils.clamp((1f - radius) * 9f, 0f, 1f), 0f, 1f);
                pixmap.drawPixel(x, y, (255 << 24) | (240 << 16) | (205 << 8) | (int)(255f * alpha));
            }
        }
        Texture texture = new Texture(pixmap);
        texture.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
        texture.setWrap(Texture.TextureWrap.ClampToEdge, Texture.TextureWrap.ClampToEdge);
        pixmap.dispose();
        return texture;
    }

    private Texture createParticleTexture(boolean fire) {
        final int size = 64;
        Pixmap pixmap = new Pixmap(size, size, Pixmap.Format.RGBA8888);
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                float nx = (x + 0.5f) / size * 2f - 1f;
                float ny = (y + 0.5f) / size * 2f - 1f;
                float radius = (float)Math.sqrt(nx * nx + ny * ny);
                float turbulence = 0.5f
                    + 0.18f * MathUtils.sin(nx * 17f + ny * 11f)
                    + 0.13f * MathUtils.sin(ny * 23f - nx * 9f)
                    + 0.08f * MathUtils.sin((nx + ny) * 37f);
                float alpha;
                float red;
                float green;
                float blue;
                if (fire) {
                    float core = MathUtils.clamp(1.12f - radius * 1.45f, 0f, 1f);
                    alpha = (float)Math.pow(MathUtils.clamp(1f - radius, 0f, 1f), 1.65f)
                        * MathUtils.clamp(0.82f + turbulence * 0.22f, 0f, 1f);
                    red = 1f;
                    green = 0.20f + 0.72f * core;
                    blue = 0.025f + 0.22f * core;
                } else {
                    float lobeA = (float)Math.exp(-((nx + 0.22f) * (nx + 0.22f) * 2.6f
                        + (ny - 0.08f) * (ny - 0.08f) * 2.0f));
                    float lobeB = 0.82f * (float)Math.exp(-((nx - 0.28f) * (nx - 0.28f) * 3.8f
                        + (ny + 0.20f) * (ny + 0.20f) * 3.1f));
                    float edge = MathUtils.clamp((1.12f - radius) * 2.7f, 0f, 1f);
                    alpha = MathUtils.clamp(Math.max(lobeA, lobeB) * edge
                        * (0.42f + turbulence * 0.56f), 0f, 0.82f);
                    float shade = MathUtils.clamp(0.54f + turbulence * 0.14f, 0.40f, 0.76f);
                    red = shade;
                    green = shade * 0.99f;
                    blue = shade * 1.04f;
                }
                int rgba = ((int)(red * 255f) << 24)
                    | ((int)(green * 255f) << 16)
                    | ((int)(blue * 255f) << 8)
                    | (int)(alpha * 255f);
                pixmap.drawPixel(x, y, rgba);
            }
        }
        Texture texture = new Texture(pixmap);
        texture.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
        texture.setWrap(Texture.TextureWrap.ClampToEdge, Texture.TextureWrap.ClampToEdge);
        pixmap.dispose();
        return texture;
    }

    private Texture createSunsetSkyTexture() {
        final int width = 640, height = 320;
        Pixmap pixels = new Pixmap(width, height, Pixmap.Format.RGBA8888);
        for (int y = 0; y < height; y++) {
            float t = y / (float)(height - 1);
            float r, g, b;
            if (t < 0.46f) {
                float f = t / 0.46f;
                r = MathUtils.lerp(0.98f, 0.89f, f);
                g = MathUtils.lerp(0.43f, 0.24f, f);
                b = MathUtils.lerp(0.18f, 0.32f, f);
            } else if (t < 0.72f) {
                float f = (t - 0.46f) / 0.26f;
                r = MathUtils.lerp(0.89f, 0.42f, f);
                g = MathUtils.lerp(0.24f, 0.13f, f);
                b = MathUtils.lerp(0.32f, 0.31f, f);
            } else {
                float f = (t - 0.72f) / 0.28f;
                r = MathUtils.lerp(0.42f, 0.075f, f);
                g = MathUtils.lerp(0.13f, 0.055f, f);
                b = MathUtils.lerp(0.31f, 0.15f, f);
            }
            float horizonGlow = (float)Math.exp(-Math.pow((t - 0.48f) / 0.17f, 2.0));
            r = MathUtils.clamp(r + horizonGlow * 0.12f, 0f, 1f);
            g = MathUtils.clamp(g + horizonGlow * 0.075f, 0f, 1f);
            b = MathUtils.clamp(b + horizonGlow * 0.015f, 0f, 1f);
            for (int x = 0; x < width; x++) {
                float nx = x / (float)width;
                // Integer longitude cycles make the texture seamless at the sphere seam.
                float cloudBand = (float)Math.sin(nx * MathUtils.PI2 * 7f + Math.sin(t * 19f) * 1.4f)
                    * (float)Math.sin(nx * MathUtils.PI2 * 3f - t * 9f);
                float cloudEnvelope = (float)Math.exp(-Math.pow((t - 0.49f) / 0.095f, 2.0));
                float cloud = MathUtils.clamp((cloudBand - 0.12f) * 0.27f, 0f, 0.20f) * cloudEnvelope;
                float sunDx = Math.abs((nx - 0.72f) * width);
                sunDx = Math.min(sunDx, width - sunDx);
                float sunDy = (t - 0.485f) * height;
                float sunDistance = (float)Math.sqrt(sunDx * sunDx + sunDy * sunDy);
                float sunGlow = MathUtils.clamp(1f - sunDistance / 112f, 0f, 1f);
                float sr = r * (1f - cloud) + 0.91f * cloud;
                float sg = g * (1f - cloud) + 0.43f * cloud;
                float sb = b * (1f - cloud) + 0.43f * cloud;
                sr = MathUtils.clamp(sr + sunGlow * 0.28f, 0f, 1f);
                sg = MathUtils.clamp(sg + sunGlow * 0.16f, 0f, 1f);
                sb = MathUtils.clamp(sb + sunGlow * 0.045f, 0f, 1f);
                if (sunDistance < 25f) {
                    sr = MathUtils.lerp(sr, 1f, 0.90f);
                    sg = MathUtils.lerp(sg, 0.82f, 0.90f);
                    sb = MathUtils.lerp(sb, 0.52f, 0.90f);
                }
                // Sparse stars appear in the deep upper sky.
                if (t > 0.80f) {
                    int starHash = (x * 73 + y * 157 + x * y * 7 + x * x * 3) % 997;
                    if (starHash < 3) {
                        float star = t > 0.90f ? 0.85f : 0.45f;
                        sr = MathUtils.lerp(sr, 1f, star);
                        sg = MathUtils.lerp(sg, 0.96f, star);
                        sb = MathUtils.lerp(sb, 0.90f, star);
                    }
                }
                int rgba = ((int)(sr * 255f) << 24) | ((int)(sg * 255f) << 16)
                    | ((int)(sb * 255f) << 8) | 255;
                pixels.drawPixel(x, y, rgba);
            }
        }
        Texture texture = new Texture(pixels);
        texture.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
        texture.setWrap(Texture.TextureWrap.ClampToEdge, Texture.TextureWrap.ClampToEdge);
        pixels.dispose();
        return texture;
    }

    /**
     * A complete world-aligned sky sphere. Its centre follows the camera so it
     * never runs out of range, but the sphere itself is never rotated with the
     * camera or aircraft. The sun, clouds and horizon therefore stay fixed to
     * the map's north/east axes through banks, pitch and turns.
     */
    private void createSunsetSkyDome() {
        sunsetSkyTexture.setWrap(Texture.TextureWrap.Repeat, Texture.TextureWrap.ClampToEdge);
        Material skyMaterial = new Material(
            TextureAttribute.createDiffuse(sunsetSkyTexture),
            ColorAttribute.createDiffuse(Color.WHITE),
            com.badlogic.gdx.graphics.g3d.attributes.IntAttribute.createCullFace(GL20.GL_NONE));
        ModelBuilder skyBuilder = new ModelBuilder();
        long skyAttributes = VertexAttributes.Usage.Position
            | VertexAttributes.Usage.Normal
            | VertexAttributes.Usage.TextureCoordinates;
        sunsetSkyDomeModel = skyBuilder.createSphere(
            9000f, 9000f, 9000f, 128, 64, skyMaterial, skyAttributes);
        sunsetSkyDomeInstance = new ModelInstance(sunsetSkyDomeModel);

        // No fog or directional shading on the sky. The generated texture is
        // the complete sky lighting, so its sunset colours stay vivid.
        sunsetSkyEnvironment = new Environment();
        sunsetSkyEnvironment.set(
            new ColorAttribute(ColorAttribute.AmbientLight, 1f, 1f, 1f, 1f));
    }

    private void drawSunsetSkyBackdrop() {
        if (sunsetSkyDomeInstance == null || camera == null) return;

        // Translate only. Never copy camera rotation into this transform.
        sunsetSkyDomeInstance.transform.idt().translate(camera.position);

        Gdx.gl.glDisable(GL20.GL_DEPTH_TEST);
        Gdx.gl.glDepthMask(false);
        Gdx.gl.glDisable(GL20.GL_CULL_FACE);
        modelBatch.begin(camera);
        modelBatch.render(sunsetSkyDomeInstance, sunsetSkyEnvironment);
        modelBatch.end();
        Gdx.gl.glDepthMask(true);
        Gdx.gl.glEnable(GL20.GL_CULL_FACE);
        Gdx.gl.glEnable(GL20.GL_DEPTH_TEST);
    }

    /**
     * Every flyable aircraft is assembled from project-authored mesh geometry.
     * This deliberately avoids substituting a shared GLB with different paint.
     */
    private void buildAircraftModels() {
        playerAircraftProfiles = new AircraftStats[] {
            AircraftStats.F16, AircraftStats.F14, AircraftStats.F15, AircraftStats.F22,
            AircraftStats.F35, AircraftStats.FA18, AircraftStats.MIG29, AircraftStats.TYPHOON,
            AircraftStats.RAFALE, AircraftStats.GRIPEN, AircraftStats.SU27,
            AircraftStats.P40, AircraftStats.T6, AircraftStats.SR71,
            AircraftStats.MIRAGE2000, AircraftStats.DRAKEN, AircraftStats.F106
        };
        playerAircraftModels = new AircraftModel[playerAircraftProfiles.length];
        for (int i = 0; i < playerAircraftProfiles.length; i++) {
            playerAircraftModels[i] = buildAircraftModel(playerAircraftProfiles[i]);
        }

        // The opposing roster contains fighters, not unarmed trainers or the Blackbird.
        int[] enemyIndices = {14, 15, 16, 8, 9, 10, 1, 2, 3, 4, 5, 6, 7, 0};
        enemyAircraftModels = new AircraftModel[enemyIndices.length];
        enemyAircraftProfiles = new AircraftStats[enemyIndices.length];
        for (int i = 0; i < enemyIndices.length; i++) {
            enemyAircraftModels[i] = playerAircraftModels[enemyIndices[i]];
            enemyAircraftProfiles[i] = playerAircraftProfiles[enemyIndices[i]];
        }
        bossModel = buildAircraftModel(AircraftStats.BARON);
    }

    private static String glbFileFor(AircraftStats stats) {
        if (stats == AircraftStats.F16) return "f16.glb";
        if (stats == AircraftStats.F14) return "f14.glb";
        if (stats == AircraftStats.F15) return "f15.glb";
        if (stats == AircraftStats.F22) return "f22.glb";
        if (stats == AircraftStats.F35) return "f35.glb";
        if (stats == AircraftStats.FA18) return "fa18.glb";
        if (stats == AircraftStats.MIG29) return "mig29.glb";
        if (stats == AircraftStats.TYPHOON) return "typhoon.glb";
        if (stats == AircraftStats.RAFALE) return "rafale.glb";
        if (stats == AircraftStats.GRIPEN) return "gripen.glb";
        if (stats == AircraftStats.SU27) return "su27.glb";
        if (stats == AircraftStats.P40) return "p40.glb";
        if (stats == AircraftStats.T6) return "t6.glb";
        return null;
    }

    private static Model glbPart(Array<ModelLoader.Part> parts, String name) {
        ModelLoader.Part part = ModelLoader.find(parts, name);
        return part == null ? null : part.model;
    }

    private AircraftModel buildAircraftModel(AircraftStats stats) {
        AirframeShape shape = stats.shape;
        String glbName = glbFileFor(stats);
        if (glbName != null) {
            Array<ModelLoader.Part> parts = ModelLoader.load("aircraft/" + glbName);
            Model glbBody = glbPart(parts, "body");
            if (glbBody != null) {
                return new AircraftModel(null, null, null, null, null, shape, false,
                    glbBody, glbPart(parts, "wing_left"), glbPart(parts, "wing_right"),
                    glbPart(parts, "tail"));
            }
        }
        ModelBuilder builder = new ModelBuilder();
        long attributes = VertexAttributes.Usage.Position | VertexAttributes.Usage.Normal;
        builder.begin();

        MeshPartBuilder fuselage = builder.part("fuselage", GL20.GL_TRIANGLES, attributes,
            aircraftMaterial(shape.paint));
        addFuselage(fuselage, shape);

        MeshPartBuilder wings = builder.part("main-wing", GL20.GL_TRIANGLES, attributes,
            aircraftMaterial(shape.paint.cpy().mul(0.90f, 0.93f, 0.98f, 1f)));
        addWingPlanform(wings, shape.wingSpan, shape.rootChord, shape.tipChord,
            shape.sweep, shape.wingY, -shape.length * 0.10f, 0.16f);

        MeshPartBuilder tail = builder.part("tailplanes", GL20.GL_TRIANGLES, attributes,
            aircraftMaterial(shape.paint.cpy().mul(0.82f, 0.86f, 0.90f, 1f)));
        addWingPlanform(tail, shape.tailSpan, shape.tailChord, shape.tailChord * 0.46f,
            shape.tailSweep, -0.02f, shape.length * 0.30f, 0.11f);

        MeshPartBuilder fins = builder.part("vertical-stabilizers", GL20.GL_TRIANGLES, attributes,
            aircraftMaterial(shape.paint.cpy().mul(0.78f, 0.82f, 0.88f, 1f)));
        for (int i = 0; i < shape.tailCount; i++) {
            float side = shape.tailCount == 1 ? 0f : (i == 0 ? -1f : 1f);
            addVerticalTail(fins, side * shape.engineSpacing * 0.68f, side,
                shape.length * 0.17f, shape.length * 0.42f, 2.15f,
                shape.length * 0.22f, shape.tailCant);
        }

        if (shape.canards) {
            MeshPartBuilder canards = builder.part("canards", GL20.GL_TRIANGLES, attributes,
                aircraftMaterial(shape.paint.cpy().mul(0.84f, 0.88f, 0.93f, 1f)));
            addWingPlanform(canards, shape.wingSpan * 0.34f, shape.rootChord * 0.46f,
                shape.tipChord * 0.78f, shape.sweep * 0.60f, 0.22f,
                -shape.length * 0.31f, 0.075f);
        }

        if (shape.engineCount == 2 || (shape.engineCount == 1 && !shape.propeller)) {
            MeshPartBuilder engines = builder.part("engine-nacelles", GL20.GL_TRIANGLES, attributes,
                aircraftMaterial(shape.paint.cpy().mul(0.64f, 0.68f, 0.72f, 1f)));
            if (shape.engineCount == 2) {
                addEngineNacelle(engines, -shape.engineSpacing * 0.5f, shape, stats.isBlackbird);
                addEngineNacelle(engines,  shape.engineSpacing * 0.5f, shape, stats.isBlackbird);
            } else {
                addEngineNacelle(engines, 0f, shape, false);
            }
        }

        MeshPartBuilder intake = builder.part("intake-and-exhaust-darkwork", GL20.GL_TRIANGLES,
            attributes, aircraftMaterial(new Color(0.055f, 0.075f, 0.090f, 1f)));
        if (shape.engineCount == 2 && !stats.isBlackbird) {
            addDarkIntake(intake, -shape.engineSpacing * 0.5f, -shape.length * 0.08f, shape.wingY);
            addDarkIntake(intake,  shape.engineSpacing * 0.5f, -shape.length * 0.08f, shape.wingY);
        } else if (shape.engineCount == 1 && !shape.propeller) {
            addDarkIntake(intake, 0f, -shape.length * 0.08f, shape.wingY);
        } else if (shape.engineCount == 1 && shape.propeller) {
            addDarkIntake(intake, 0f, -shape.length * 0.34f, shape.wingY - 0.38f);
        }

        MeshPartBuilder canopy = builder.part("cockpit-glazing", GL20.GL_TRIANGLES, attributes,
            new Material(ColorAttribute.createDiffuse(new Color(0.055f, 0.17f, 0.23f, 0.92f)),
                ColorAttribute.createSpecular(new Color(0.86f, 0.94f, 1f, 1f)),
                new BlendingAttribute(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA, 0.92f),
                com.badlogic.gdx.graphics.g3d.attributes.IntAttribute.createCullFace(GL20.GL_NONE)));
        addCockpit(canopy, shape, stats.isBlackbird);

        if (shape.highWing) {
            MeshPartBuilder struts = builder.part("high-wing-supports", GL20.GL_TRIANGLES,
                attributes, aircraftMaterial(new Color(0.46f, 0.40f, 0.28f, 1f)));
            addWingStruts(struts, shape.wingSpan);
        }
        if (shape.propeller) {
            MeshPartBuilder spinner = builder.part("propeller-spinner", GL20.GL_TRIANGLES, attributes,
                aircraftMaterial(shape.trim));
            addSpinner(spinner, shape.length);
        }

        Model airframe = builder.end();
        Model aileron = buildControlSurfaceModel(MathUtils.clamp(shape.wingSpan * 0.18f, 1.55f, 2.85f), 0.62f, shape.trim);
        Model tailControl = buildControlSurfaceModel(Math.max(1.2f, shape.tailSpan * 0.48f), 0.72f, shape.trim);
        Model rudder = buildRudderModel(shape.trim);
        Model propeller = shape.propeller ? buildPropellerModel(shape.trim) : null;
        return new AircraftModel(airframe, aileron, tailControl, rudder, propeller,
            shape, shape.propeller, null, null, null, null);
    }

    /** Thin, translucent annular shell with a sharp apex and feathered widening aft. */
    private Model buildVaporConeShell(Material material) {
        ModelBuilder builder = new ModelBuilder();
        builder.begin();
        long attributes = VertexAttributes.Usage.Position | VertexAttributes.Usage.Normal;
        MeshPartBuilder shell = builder.part("transonic-condensation-shell",
            GL20.GL_TRIANGLES, attributes, material);
        final int rings = 18, segments = 64;
        short[][] vertices = new short[rings + 1][segments];
        for (int ring = 0; ring <= rings; ring++) {
            float t = ring / (float)rings;
            float y = 25f * t;
            float baseRadius = 0.10f + 5.4f * t;
            float envelope = (float)Math.sin(Math.PI * t);
            for (int segment = 0; segment < segments; segment++) {
                float angle = MathUtils.PI2 * segment / segments;
                float ripple = 1f + 0.035f * (float)Math.sin(angle * 9f + t * 14f);
                float radius = baseRadius * ripple + 0.20f * envelope;
                float nx = (float)Math.cos(angle), nz = (float)Math.sin(angle);
                Vector3 normal = new Vector3(nx, -0.22f, nz).nor();
                vertices[ring][segment] = addMeshVertex(shell,
                    nx * radius, y, nz * radius, normal.x, normal.y, normal.z,
                    new Color(0.88f, 0.95f, 1f, 0.34f * (1f - 0.38f * t)));
            }
        }
        for (int ring = 0; ring < rings; ring++) {
            for (int segment = 0; segment < segments; segment++) {
                int next = (segment + 1) % segments;
                short a = vertices[ring][segment], b = vertices[ring][next];
                short c = vertices[ring + 1][next], d = vertices[ring + 1][segment];
                shell.triangle(a, b, c);
                shell.triangle(a, c, d);
            }
        }
        return builder.end();
    }

    private Material aircraftMaterial(Color color) {
        return new Material(ColorAttribute.createDiffuse(color),
            ColorAttribute.createSpecular(new Color(0.35f, 0.37f, 0.40f, 1f)),
            com.badlogic.gdx.graphics.g3d.attributes.IntAttribute.createCullFace(GL20.GL_NONE));
    }

    private short addMeshVertex(MeshPartBuilder mesh, float x, float y, float z,
                                float nx, float ny, float nz, Color color) {
        MeshPartBuilder.VertexInfo info = new MeshPartBuilder.VertexInfo()
            .setPos(x, y, z).setNor(nx, ny, nz).setUV(0f, 0f).setCol(color);
        return mesh.vertex(info);
    }

    private void addFuselage(MeshPartBuilder mesh, AirframeShape shape) {
        float length = shape.length;
        float width = shape.bodyWidth;
        float height = shape.bodyHeight;
        float[][] sections = {
            {-0.52f * length, 0.018f, 0.025f, 0.00f},
            {-0.45f * length, 0.16f * width, 0.16f * height, 0.00f},
            {-0.34f * length, 0.34f * width, 0.29f * height, 0.015f},
            {-0.20f * length, 0.48f * width, 0.39f * height, 0.02f},
            {-0.02f * length, 0.50f * width, 0.41f * height, 0.00f},
            { 0.18f * length, 0.43f * width, 0.35f * height, 0.00f},
            { 0.34f * length, 0.32f * width, 0.28f * height, 0.015f},
            { 0.46f * length, 0.16f * width, 0.15f * height, 0.00f},
            { 0.52f * length, 0.035f, 0.045f, 0.00f}
        };
        if (shape.longChines) {
            sections[2][1] *= 1.12f;
            sections[3][1] *= 1.28f;
            sections[4][1] *= 1.28f;
            sections[5][1] *= 1.16f;
            sections[2][2] *= 0.74f;
            sections[3][2] *= 0.70f;
            sections[4][2] *= 0.72f;
            sections[5][2] *= 0.76f;
        }
        addLoft(mesh, 0f, sections, 16, shape.paint);
    }

    /** Elliptical loft along the aircraft's longitudinal Z axis. */
    private void addLoft(MeshPartBuilder mesh, float offsetX, float[][] sections,
                         int segments, Color color) {
        short[][] rings = new short[sections.length][segments];
        for (int s = 0; s < sections.length; s++) {
            float z = sections[s][0], rx = Math.max(0.015f, sections[s][1]);
            float ry = Math.max(0.015f, sections[s][2]), cy = sections[s][3];
            for (int i = 0; i < segments; i++) {
                float angle = MathUtils.PI2 * i / segments;
                float nx = (float)Math.cos(angle), ny = (float)Math.sin(angle);
                rings[s][i] = addMeshVertex(mesh, offsetX + nx * rx, cy + ny * ry, z,
                    nx / rx, ny / ry, 0f, color);
            }
        }
        for (int s = 0; s < sections.length - 1; s++) {
            for (int i = 0; i < segments; i++) {
                int next = (i + 1) % segments;
                short a = rings[s][i], b = rings[s][next];
                short c = rings[s + 1][next], d = rings[s + 1][i];
                mesh.triangle(a, b, c);
                mesh.triangle(a, c, d);
            }
        }
        short nose = addMeshVertex(mesh, offsetX, sections[0][3], sections[0][0], 0f, 0f, -1f, color);
        int last = sections.length - 1;
        short tail = addMeshVertex(mesh, offsetX, sections[last][3], sections[last][0], 0f, 0f, 1f, color);
        for (int i = 0; i < segments; i++) {
            int next = (i + 1) % segments;
            mesh.triangle(nose, rings[0][next], rings[0][i]);
            mesh.triangle(tail, rings[last][i], rings[last][next]);
        }
    }

    private void addWingPlanform(MeshPartBuilder mesh, float span, float rootChord,
                                 float tipChord, float sweep, float wingY,
                                 float leadingRootZ, float thickness) {
        for (int side = -1; side <= 1; side += 2) {
            float rootX = side * 0.22f, tipX = side * span * 0.5f;
            float tipLeadZ = leadingRootZ + sweep;
            float[] x = {rootX, tipX, tipX, rootX};
            float[] z = {leadingRootZ, tipLeadZ, tipLeadZ + tipChord, leadingRootZ + rootChord};
            short[] top = new short[4], bottom = new short[4];
            Color upper = new Color(0.73f, 0.76f, 0.79f, 1f);
            Color lower = new Color(0.55f, 0.59f, 0.63f, 1f);
            for (int i = 0; i < 4; i++) {
                top[i] = addMeshVertex(mesh, x[i], wingY + thickness, z[i], 0f, 1f, 0f, upper);
                bottom[i] = addMeshVertex(mesh, x[i], wingY - thickness, z[i], 0f, -1f, 0f, lower);
            }
            mesh.triangle(top[0], top[1], top[2]);
            mesh.triangle(top[0], top[2], top[3]);
            mesh.triangle(bottom[0], bottom[2], bottom[1]);
            mesh.triangle(bottom[0], bottom[3], bottom[2]);
            for (int edge = 0; edge < 4; edge++) {
                int next = (edge + 1) % 4;
                mesh.triangle(top[edge], bottom[edge], bottom[next]);
                mesh.triangle(top[edge], bottom[next], top[next]);
            }
        }
    }

    private void addVerticalTail(MeshPartBuilder mesh, float baseX, float side,
                                 float baseZ, float aftZ, float height,
                                 float rootHeight, float cant) {
        float topX = baseX + side * cant;
        float[][] q = {
            {baseX,0.05f,baseZ}, {baseX,0.05f,aftZ},
            {topX,height,baseZ+rootHeight},
            {topX,height*0.98f,baseZ+rootHeight+(aftZ-baseZ)*0.50f}
        };
        Color color = new Color(0.63f, 0.67f, 0.72f, 1f);
        short a=addMeshVertex(mesh,q[0][0],q[0][1],q[0][2],side,0f,0f,color);
        short b=addMeshVertex(mesh,q[1][0],q[1][1],q[1][2],side,0f,0f,color);
        short c=addMeshVertex(mesh,q[2][0],q[2][1],q[2][2],side,0f,0f,color);
        short d=addMeshVertex(mesh,q[3][0],q[3][1],q[3][2],side,0f,0f,color);
        mesh.triangle(a,b,d); mesh.triangle(a,d,c);
        short a2=addMeshVertex(mesh,q[0][0]+side*0.09f,q[0][1],q[0][2],-side,0f,0f,color);
        short b2=addMeshVertex(mesh,q[1][0]+side*0.09f,q[1][1],q[1][2],-side,0f,0f,color);
        short c2=addMeshVertex(mesh,q[2][0]+side*0.09f,q[2][1],q[2][2],-side,0f,0f,color);
        short d2=addMeshVertex(mesh,q[3][0]+side*0.09f,q[3][1],q[3][2],-side,0f,0f,color);
        mesh.triangle(a2,d2,b2); mesh.triangle(a2,c2,d2);
    }

    private void addEngineNacelle(MeshPartBuilder mesh, float x, AirframeShape shape,
                                  boolean blackbird) {
        float halfLength = blackbird ? shape.length * 0.31f : shape.length * 0.24f;
        float radius = blackbird ? 0.95f : 0.34f;
        float y = blackbird ? -0.02f : shape.wingY - 0.05f;
        float[][] sections = {
            {-halfLength,radius*0.76f,radius*0.70f,y},
            {-halfLength*0.76f,radius,radius*0.82f,y},
            { halfLength*0.48f,radius*0.92f,radius*0.82f,y},
            { halfLength*0.72f,radius*1.08f,radius*0.90f,y},
            { halfLength,radius*0.88f,radius*0.75f,y}
        };
        addLoft(mesh, x, sections, 12, blackbird
            ? new Color(0.085f,0.10f,0.115f,1f)
            : shape.paint.cpy().mul(0.75f,0.78f,0.82f,1f));
    }

    private void addDarkIntake(MeshPartBuilder mesh, float x, float z, float y) {
        float sign = x < 0f ? -1f : 1f, cx = x + sign * 0.20f;
        short a=addMeshVertex(mesh,cx-0.24f,y-0.16f,z,0f,0f,-1f,Color.BLACK);
        short b=addMeshVertex(mesh,cx+0.24f,y-0.16f,z,0f,0f,-1f,Color.BLACK);
        short c=addMeshVertex(mesh,cx+0.18f,y+0.16f,z,0f,0f,-1f,Color.BLACK);
        short d=addMeshVertex(mesh,cx-0.18f,y+0.16f,z,0f,0f,-1f,Color.BLACK);
        mesh.triangle(a,b,c); mesh.triangle(a,c,d);
    }

    private void addCockpit(MeshPartBuilder mesh, AirframeShape shape, boolean blackbird) {
        float start = blackbird ? -shape.length*0.28f : -shape.length*0.31f;
        float end = blackbird ? -shape.length*0.04f : -shape.length*0.06f;
        int stations = blackbird ? 2 : 1;
        for (int cockpit=0; cockpit<stations; cockpit++) {
            float offset = stations==2 ? cockpit*(shape.length*0.16f) : 0f;
            float[][] canopy = {
                {start+offset,0.025f,0.025f,0.40f},
                {start+(end-start)*0.25f+offset,0.34f,0.35f,0.43f},
                {start+(end-start)*0.72f+offset,0.31f,0.27f,0.43f},
                {end+offset,0.035f,0.045f,0.40f}
            };
            addLoft(mesh,0f,canopy,12,new Color(0.12f,0.27f,0.34f,0.92f));
        }
    }

    private void addWingStruts(MeshPartBuilder mesh, float span) {
        Color color = new Color(0.46f,0.40f,0.28f,1f);
        for(int side=-1;side<=1;side+=2){
            short a=addMeshVertex(mesh,side*1.05f,0.05f,-0.45f,0f,0f,1f,color);
            short b=addMeshVertex(mesh,side*(span*0.31f),1.35f,-0.40f,0f,0f,1f,color);
            short c=addMeshVertex(mesh,side*(span*0.31f),1.35f,0.00f,0f,0f,1f,color);
            short d=addMeshVertex(mesh,side*1.05f,0.05f,0.10f,0f,0f,1f,color);
            mesh.triangle(a,b,c); mesh.triangle(a,c,d);
        }
    }

    private void addSpinner(MeshPartBuilder mesh, float length) {
        float z=-length*0.505f;
        Color trim=new Color(0.73f,0.76f,0.78f,1f);
        for(int i=0;i<12;i++){
            float a=MathUtils.PI2*i/12f, b=MathUtils.PI2*(i+1)/12f;
            short center=addMeshVertex(mesh,0f,0f,z-0.35f,0f,0f,-1f,trim);
            short v0=addMeshVertex(mesh,(float)Math.cos(a)*0.43f,(float)Math.sin(a)*0.43f,z,0f,0f,-1f,trim);
            short v1=addMeshVertex(mesh,(float)Math.cos(b)*0.43f,(float)Math.sin(b)*0.43f,z,0f,0f,-1f,trim);
            mesh.triangle(center,v0,v1);
        }
    }

    private Model buildControlSurfaceModel(float span, float chord, Color color) {
        ModelBuilder builder=new ModelBuilder();
        long attrs=VertexAttributes.Usage.Position|VertexAttributes.Usage.Normal;
        return builder.createBox(span,0.055f,chord,aircraftMaterial(color.cpy().mul(0.78f,0.81f,0.86f,1f)),attrs);
    }

    private Model buildRudderModel(Color color) {
        ModelBuilder builder=new ModelBuilder();
        long attrs=VertexAttributes.Usage.Position|VertexAttributes.Usage.Normal;
        return builder.createBox(0.07f,1.20f,0.76f,aircraftMaterial(color.cpy().mul(0.78f,0.81f,0.86f,1f)),attrs);
    }

    private Model buildPropellerModel(Color color) {
        ModelBuilder builder=new ModelBuilder();
        builder.begin();
        long attrs=VertexAttributes.Usage.Position|VertexAttributes.Usage.Normal;
        MeshPartBuilder blades=builder.part("three-blade-propeller",GL20.GL_TRIANGLES,attrs,aircraftMaterial(color));
        for(int i=0;i<3;i++){
            Matrix4 transform=new Matrix4().rotate(Vector3.Z,i*120f);
            blades.setVertexTransform(transform);
            blades.box(0.15f,1.65f,0.10f);
        }
        return builder.end();
    }

    private void buildCloudFormationModel() {
        ModelBuilder builder = new ModelBuilder();
        builder.begin();
        long attrs = VertexAttributes.Usage.Position | VertexAttributes.Usage.Normal;
        Material material = new Material(
            ColorAttribute.createDiffuse(new Color(0.78f, 0.84f, 0.91f, 0.68f)),
            new BlendingAttribute(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA, 0.55f),
            com.badlogic.gdx.graphics.g3d.attributes.IntAttribute.createCullFace(GL20.GL_NONE));
        MeshPartBuilder cloud = builder.part("faceted-stratocumulus-bank",
            GL20.GL_TRIANGLES, attrs, material);

        // Wide, low overlapping masses make a broken cloud deck rather than
        // a stack of obvious spheres. Each lobe has a deliberately angular rim.
        float[][] forms = {
            {0f, 0f, 0f, 520f, 105f, 245f, 0.10f},
            {-340f, 18f, 45f, 330f, 90f, 205f, 0.75f},
            {350f, 28f, -35f, 350f, 98f, 218f, 1.25f},
            {-205f, 58f, -205f, 285f, 90f, 190f, 2.10f},
            {205f, 50f, 210f, 310f, 95f, 205f, 2.80f},
            {-665f, -6f, -170f, 245f, 72f, 168f, 3.35f},
            {670f, 0f, 150f, 270f, 78f, 178f, 4.00f},
            {-25f, 42f, 390f, 280f, 83f, 190f, 4.65f},
            {65f, 32f, -390f, 295f, 88f, 195f, 5.35f}
        };
        for (float[] form : forms) {
            addLowPolyCloudLobe(cloud, form[0], form[1], form[2],
                form[3], form[4], form[5], form[6]);
        }
        cloudFormationModel = builder.end();
    }

    private void addLowPolyCloudLobe(MeshPartBuilder mesh, float centerX, float centerY,
                                     float centerZ, float halfWidth, float height,
                                     float halfDepth, float phase) {
        final int segments = 8;
        final float[] ringHeight = {-0.16f, 0.02f, 0.58f, 0.82f};
        final float[] ringScale = {0.76f, 1.00f, 0.62f, 0.16f};
        short[][] rings = new short[ringHeight.length][segments];

        for (int ring = 0; ring < ringHeight.length; ring++) {
            for (int i = 0; i < segments; i++) {
                float angle = MathUtils.PI2 * i / segments + phase;
                float irregular = 1f
                    + 0.12f * MathUtils.sin(angle * 2f + phase * 1.7f)
                    + 0.055f * MathUtils.cos(angle * 3f - phase * 0.8f);
                float nx = MathUtils.cos(angle);
                float nz = MathUtils.sin(angle);
                float x = centerX + nx * halfWidth * ringScale[ring] * irregular;
                float y = centerY + height * ringHeight[ring]
                    + 0.035f * height * MathUtils.sin(angle * 2f + phase);
                float z = centerZ + nz * halfDepth * ringScale[ring] * irregular;
                Vector3 normal = new Vector3(nx * 0.62f, 0.72f, nz * 0.62f).nor();
                rings[ring][i] = addMeshVertex(mesh, x, y, z,
                    normal.x, normal.y, normal.z, Color.WHITE);
            }
        }

        short underside = addMeshVertex(mesh, centerX, centerY - height * 0.19f,
            centerZ, 0f, -1f, 0f, Color.WHITE);
        short crown = addMeshVertex(mesh, centerX, centerY + height * 0.86f,
            centerZ, 0f, 1f, 0f, Color.WHITE);
        for (int i = 0; i < segments; i++) {
            int next = (i + 1) % segments;
            mesh.triangle(underside, rings[0][next], rings[0][i]);
            for (int ring = 0; ring < ringHeight.length - 1; ring++) {
                short a = rings[ring][i];
                short b = rings[ring][next];
                short c = rings[ring + 1][next];
                short d = rings[ring + 1][i];
                mesh.triangle(a, b, c);
                mesh.triangle(a, c, d);
            }
            mesh.triangle(rings[ringHeight.length - 1][i],
                rings[ringHeight.length - 1][next], crown);
        }
    }

    private void prepareClouds(float worldX,float worldZ) {
        int cx=MathUtils.floor(worldX/CLOUD_CELL_SIZE), cz=MathUtils.floor(worldZ/CLOUD_CELL_SIZE);
        for(int z=cz-3;z<=cz+3;z++){
            for(int x=cx-3;x<=cx+3;x++){
                long key=(((long)x)<<32)^(z&0xffffffffL);
                if(cloudInstances.containsKey(key))continue;
                Random random=new Random(key*6364136223846793005L+1442695040888963407L);
                if(random.nextFloat()<0.10f)continue;
                float px=(x+0.5f)*CLOUD_CELL_SIZE+random.nextFloat()*520f-260f;
                float pz=(z+0.5f)*CLOUD_CELL_SIZE+random.nextFloat()*520f-260f;
                float py=CLOUD_BASE_ALTITUDE+random.nextFloat()*280f;
                float scale=0.76f+random.nextFloat()*0.55f;
                ModelInstance instance=new ModelInstance(cloudFormationModel);
                instance.transform.idt().translate(px,py,pz)
                    .rotate(Vector3.Y,random.nextFloat()*360f).scale(scale,scale,scale);
                cloudInstances.put(key,instance);
            }
        }
        Iterator<Map.Entry<Long,ModelInstance>> iterator=cloudInstances.entrySet().iterator();
        while(iterator.hasNext()){
            Map.Entry<Long,ModelInstance> entry=iterator.next();
            int x=(int)(entry.getKey()>>32), z=(int)(long)entry.getKey();
            if(Math.abs(x-cx)>3||Math.abs(z-cz)>3)iterator.remove();
        }
    }

    private boolean playerAboveClouds() {
        return player!=null&&player.position.y>CLOUD_HIDE_ALTITUDE;
    }

    private float airDensityFactor(float altitude) {
        return MathUtils.clamp((float)Math.exp(-Math.max(0f,altitude)/8500f),0.045f,1f);
    }

    private float speedOfSoundAtAltitude(float altitude) {
        return MathUtils.clamp(SPEED_OF_SOUND-Math.max(0f,altitude)*0.0018f,296f,SPEED_OF_SOUND);
    }

    private Material material(Color color) {
        return new Material(ColorAttribute.createDiffuse(color));
    }

    private boolean isPlaneUnlocked(int index) {
        return index >= 0 && index < playerAircraftModels.length
            && (DEVELOPMENT_MODE || totalKills >= PLANE_UNLOCK_KILLS[index]);
    }

    private void saveCareerProgress() {
        if (progress == null) return;
        progress.putInteger("totalKills", totalKills);
        progress.putInteger("selectedPlane", playerAircraftIndex);
        progress.flush();
    }

    private void selectMenuPlane(int direction) {
        for (int step = 1; step <= playerAircraftModels.length; step++) {
            int candidate = Math.floorMod(playerAircraftIndex + direction * step,
                playerAircraftModels.length);
            if (isPlaneUnlocked(candidate)) {
                playerAircraftIndex = candidate;
                menuMessage = "";
                saveCareerProgress();
                startSandbox();
                return;
            }
        }
    }

    private void updateStartScreen(float delta) {
        menuClock += delta;
        if (player != null) {
            player.orientation.setFromAxis(Vector3.Y, MathUtils.sin(menuClock * 0.28f) * 12f);
            player.orientation.mul(attitudeStep.setFromAxis(Vector3.Z,
                -5f + MathUtils.sin(menuClock * 0.42f) * 2f)).nor();
        }

        if (Gdx.input.isKeyJustPressed(Input.Keys.TAB)) {
            selectedGameMode = (selectedGameMode + 1) % 4;
            storyMode = selectedGameMode == 1;
            missionOneSelected = selectedGameMode == 2;
            boolean wasMultiplayer = multiplayerMode;
            multiplayerMode = selectedGameMode == 3;
            if (wasMultiplayer && !multiplayerMode && multiplayer != null) {
                multiplayer.close();
                remotePilots.clear();
                selectedRemotePilot = null;
                missileLockRemote = null;
                multiplayerPlayerId = "";
                multiplayerSpawnAssigned = false;
            }
            menuMessage = selectedGameMode == 1
                ? "STORY SELECTED  /  OPERATION 02: THE BARON'S LAST SNACK"
                : (selectedGameMode == 2 ? "MISSION SELECTED  /  OPERATION 01"
                    : (selectedGameMode == 3 ? "MULTIPLAYER COMBAT  /  ROOM " + multiplayerRoom
                        : "FREE FLIGHT TEST RANGE SELECTED"));
            startSandbox();
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.LEFT)) selectMenuPlane(-1);
        else if (Gdx.input.isKeyJustPressed(Input.Keys.RIGHT)) selectMenuPlane(1);

        int requested = -1;
        if (Gdx.input.isKeyJustPressed(Input.Keys.NUM_1)) requested = 0;
        else if (Gdx.input.isKeyJustPressed(Input.Keys.NUM_2)) requested = 1;
        else if (Gdx.input.isKeyJustPressed(Input.Keys.NUM_3)) requested = 2;
        else if (Gdx.input.isKeyJustPressed(Input.Keys.NUM_4)) requested = 3;
        else if (Gdx.input.isKeyJustPressed(Input.Keys.NUM_5)) requested = 4;
        else if (Gdx.input.isKeyJustPressed(Input.Keys.NUM_6)) requested = 5;
        else if (Gdx.input.isKeyJustPressed(Input.Keys.NUM_7)) requested = 6;
        else if (Gdx.input.isKeyJustPressed(Input.Keys.NUM_8)) requested = 7;
        else if (Gdx.input.isKeyJustPressed(Input.Keys.NUM_9)) requested = 8;
        else if (Gdx.input.isKeyJustPressed(Input.Keys.NUM_0)) requested = 9;
        else if (Gdx.input.isKeyJustPressed(Input.Keys.F)) requested = 10;
        else if (Gdx.input.isKeyJustPressed(Input.Keys.H)) requested = 11;
        else if (Gdx.input.isKeyJustPressed(Input.Keys.J)) requested = 12;
        else if (Gdx.input.isKeyJustPressed(Input.Keys.K)) requested = 13;
        else if (Gdx.input.isKeyJustPressed(Input.Keys.L)) requested = 14;
        else if (Gdx.input.isKeyJustPressed(Input.Keys.U)) requested = 15;
        else if (Gdx.input.isKeyJustPressed(Input.Keys.O)) requested = 16;
        if (requested >= 0) {
            if (isPlaneUnlocked(requested)) {
                playerAircraftIndex = requested;
                menuMessage = "";
                saveCareerProgress();
                startSandbox();
            } else {
                menuMessage = "LOCKED - REQUIRES " + PLANE_UNLOCK_KILLS[requested] + " CAREER KILLS";
            }
        }

        if (Gdx.input.isKeyJustPressed(Input.Keys.ENTER)
            || Gdx.input.isKeyJustPressed(Input.Keys.SPACE)) {
            storyMode = selectedGameMode == 1;
            missionOneSelected = selectedGameMode == 2;
            boolean wasMultiplayer = multiplayerMode;
            multiplayerMode = selectedGameMode == 3;
            if (wasMultiplayer && !multiplayerMode && multiplayer != null) {
                multiplayer.close();
                remotePilots.clear();
                selectedRemotePilot = null;
                missileLockRemote = null;
                multiplayerPlayerId = "";
                multiplayerSpawnAssigned = false;
            }
            started = true;
            menuMessage = "";
            startSandbox();
        }
    }

    private void renderTitleScreen() {
        updateTitleCamera();
        Gdx.gl.glClearColor(0.012f, 0.026f, 0.043f, 1f);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT | GL20.GL_DEPTH_BUFFER_BIT);

        // The hangar preview contains only the selected aircraft: no live terrain,
        // enemies, weapons, radar contacts or flight HUD are rendered on this screen.
        Environment previousEnvironment = environment;
        environment = showroomEnvironment;
        modelBatch.begin(camera);
        if (player != null) player.render(modelBatch);
        modelBatch.end();
        environment = previousEnvironment;
        drawStartScreen();
    }

    private void updateTitleCamera() {
        if (player == null) return;

        // A fixed three-quarter showroom angle keeps the preview composed while
        // the aircraft slowly rotates on its display position.
        // Longer aircraft such as the SR-71 are framed from farther away.
        float airframeLength = player.modelAsset.glb ? 16f : player.modelAsset.shape.length;
        float zoom = airframeLength / 16f;
        camera.position.set(player.position).add(18f * zoom, 7f * zoom, 20f * zoom);
        camera.direction.set(player.position).sub(camera.position).nor();
        camera.up.set(Vector3.Y);
        cameraRight.set(camera.direction).crs(camera.up).nor();
        cameraTarget.set(player.position).mulAdd(cameraRight, 7.5f * zoom);
        camera.direction.set(cameraTarget).sub(camera.position).nor();
        camera.fieldOfView = 45f;
        camera.near = 0.1f;
        camera.far = 2500f;
        camera.viewportWidth = Gdx.graphics.getWidth();
        camera.viewportHeight = Gdx.graphics.getHeight();
        camera.update();
    }

    private void drawStartScreen() {
        float width = Gdx.graphics.getWidth();
        float height = Gdx.graphics.getHeight();
        float panelX = width * 0.625f;
        float panelY = height * 0.065f;
        float panelWidth = width * 0.325f;
        float panelHeight = height * 0.87f;
        float rowGap = MathUtils.clamp(height * 0.037f, 26f, 40f);
        float listTop = panelY + panelHeight - 132f;
        // Shrink the row pitch on short displays so all aircraft fit above the info block.
        rowGap = Math.min(rowGap, (listTop - (panelY + 178f)) / Math.max(1, playerAircraftModels.length - 1));
        AircraftStats selected = playerAircraftProfiles[playerAircraftIndex];

        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        shapes.setProjectionMatrix(cameraProjection(width, height));
        shapes.begin(ShapeRenderer.ShapeType.Filled);

        // Opaque selector panel, not a translucent overlay over the flight world.
        shapes.setColor(new Color(0.012f, 0.031f, 0.050f, 0.985f));
        shapes.rect(panelX, panelY, panelWidth, panelHeight);
        shapes.setColor(new Color(0.10f, 0.57f, 0.68f, 1f));
        shapes.rect(panelX, panelY + panelHeight - 4f, panelWidth, 4f);
        shapes.rect(panelX - 2f, panelY, 2f, panelHeight);

        // Selected aircraft highlight and mobility meter.
        for (int i = 0; i < playerAircraftModels.length; i++) {
            if (i == playerAircraftIndex) {
                float rowY = listTop - i * rowGap;
                shapes.setColor(new Color(0.055f, 0.19f, 0.24f, 1f));
                shapes.rect(panelX + 17f, rowY - 9f, panelWidth - 34f, rowGap - 2f);
                shapes.setColor(new Color(0.18f, 0.82f, 0.91f, 1f));
                shapes.rect(panelX + 17f, rowY - 9f, 3f, rowGap - 2f);
            }
        }

        shapes.setColor(new Color(0.09f, 0.20f, 0.25f, 1f));
        shapes.rect(panelX + 24f, panelY + 91f, panelWidth - 48f, 6f);
        shapes.setColor(new Color(0.19f, 0.78f, 0.87f, 1f));
        shapes.rect(panelX + 24f, panelY + 91f,
            (panelWidth - 48f) * MathUtils.clamp(selected.mobility / 1.08f, 0f, 1f), 6f);
        shapes.end();
        Gdx.gl.glDisable(GL20.GL_BLEND);

        // Minimal hangar guide marks keep the preview area intentional without
        // painting a world or scenery layer behind the title screen.
        shapes.begin(ShapeRenderer.ShapeType.Line);
        shapes.setColor(new Color(0.12f, 0.31f, 0.38f, 0.55f));
        shapes.line(width * 0.055f, height * 0.23f, width * 0.57f, height * 0.23f);
        shapes.line(width * 0.055f, height * 0.23f, width * 0.11f, height * 0.17f);
        shapes.line(width * 0.57f, height * 0.23f, width * 0.52f, height * 0.17f);
        shapes.end();

        spriteBatch.setProjectionMatrix(cameraProjection(width, height));
        spriteBatch.begin();

        font.getData().setScale(2.55f);
        font.setColor(Color.WHITE);
        font.draw(spriteBatch, "CRIMSON SKIES", width * 0.065f, height * 0.875f);

        font.getData().setScale(1.08f);
        font.setColor(new Color(0.42f, 0.85f, 0.93f, 1f));
        String modeHeading = selectedGameMode == 1 ? "STORY  /  OPERATION 02: THE BARON'S LAST SNACK"
            : (selectedGameMode == 2 ? "MISSIONS  /  OPERATION 01"
                : (selectedGameMode == 3 ? "MULTIPLAYER  /  DOGFIGHT ROOMS"
                    : "FREE FLIGHT  /  TACTICAL AIRCRAFT TEST"));
        font.draw(spriteBatch, modeHeading, width * 0.068f, height * 0.815f);

        font.setColor(new Color(0.82f, 0.88f, 0.91f, 1f));
        font.draw(spriteBatch, "DEVELOPMENT BUILD  /  ALL 17 AIRCRAFT AVAILABLE",
            width * 0.068f, height * 0.765f);
        font.setColor(new Color(0.58f, 0.70f, 0.76f, 1f));
        font.draw(spriteBatch, selectedGameMode == 1
            ? "BARON VON CRUMB  /  SKY PIRATE & SNACK HOARDER"
            : (selectedGameMode == 2
                ? "JARBENDELLER MINING CO.  /  ILLEGAL HYDRAULIC EXTRACTION"
                : (selectedGameMode == 3
                    ? "CLOUD ROOM  " + multiplayerRoom + "   /   " + multiplayerStatus
                    : "CAREER KILLS  " + totalKills + "     /     FREE FLIGHT TEST RANGE")),
            width * 0.068f, height * 0.725f);

        if (selectedGameMode == 1) {
            font.getData().setScale(0.86f);
            font.setColor(new Color(0.80f, 0.85f, 0.87f, 1f));
            font.draw(spriteBatch, "BARON VON CRUMB, SELF-STYLED SNACK EMPEROR,",
                width * 0.068f, height * 0.678f);
            font.draw(spriteBatch, "HAS STOLEN EVERY SNACK IN THE FREE WORLD.",
                width * 0.068f, height * 0.649f);
            font.draw(spriteBatch, "HE FLIES A CRIMSON SUPER-JET AND LAUGHS A LOT.",
                width * 0.068f, height * 0.620f);
            font.setColor(new Color(1f, 0.72f, 0.34f, 1f));
            font.draw(spriteBatch, "FOUR CHAPTERS  /  GOONS, CRAM SITES, THEN THE BARON.",
                width * 0.068f, height * 0.576f);
            font.setColor(new Color(0.72f, 0.78f, 0.81f, 1f));
            font.draw(spriteBatch, "HE'S LOUD. HE'S RUDE. HE'S BETWEEN YOU AND LUNCH.",
                width * 0.068f, height * 0.547f);
            font.draw(spriteBatch, "GRAB DROPPED REPAIR, OVERDRIVE AND SNACK ORBS.",
                width * 0.068f, height * 0.518f);
            font.getData().setScale(0.98f);
        } else if (selectedGameMode == 2) {
            font.getData().setScale(0.86f);
            font.setColor(new Color(0.80f, 0.85f, 0.87f, 1f));
            font.draw(spriteBatch, "JARBENDELLER IS ILLEGALLY USING HIGH-PRESSURE",
                width * 0.068f, height * 0.678f);
            font.draw(spriteBatch, "HYDRAULIC MINING TO EXTRACT RARE RESOURCES.",
                width * 0.068f, height * 0.649f);
            font.draw(spriteBatch, "THE WASHOUT IS POISONING RIVERS AND DESTROYING",
                width * 0.068f, height * 0.620f);
            font.draw(spriteBatch, "THE HIGHLANDS. THEIR SECURITY FIGHTERS ARE",
                width * 0.068f, height * 0.591f);
            font.draw(spriteBatch, "PROTECTING THE ILLEGAL SITE.",
                width * 0.068f, height * 0.562f);
            font.setColor(new Color(0.43f, 0.82f, 0.88f, 1f));
            font.draw(spriteBatch, "FLIGHT TEST: THREAD THREE LOW MINE TUNNELS,",
                width * 0.068f, height * 0.518f);
            font.draw(spriteBatch, "DESTROY FIVE HYDRAULIC MONITORS, AND EVADE",
                width * 0.068f, height * 0.489f);
            font.draw(spriteBatch, "JARBENDELLER'S FIGHTER PATROLS.",
                width * 0.068f, height * 0.460f);
            font.setColor(new Color(0.72f, 0.78f, 0.81f, 1f));
            font.draw(spriteBatch, "STAY LOW. BANK THROUGH THE CUTS. WATCH THE ROCK.",
                width * 0.068f, height * 0.421f);
            font.getData().setScale(0.98f);
        } else if (selectedGameMode == 3) {
            font.getData().setScale(0.94f);
            font.setColor(new Color(0.82f, 0.88f, 0.91f, 1f));
            font.draw(spriteBatch, "JOIN THE SAME ROOM CODE TO FLY AND FIGHT TOGETHER.",
                width * 0.068f, height * 0.678f);
            font.draw(spriteBatch, "GUNS, LOCK-ON MISSILES, DAMAGE AND RESPAWNS ARE", 
                width * 0.068f, height * 0.646f);
            font.draw(spriteBatch, "SYNCHRONIZED THROUGH A CLOUDFLARE ROOM.",
                width * 0.068f, height * 0.614f);
            font.setColor(new Color(0.43f, 0.88f, 0.84f, 1f));
            font.draw(spriteBatch, "ROOM CODE: " + multiplayerRoom.toUpperCase(java.util.Locale.ROOT),
                width * 0.068f, height * 0.555f);
            font.setColor(new Color(0.72f, 0.78f, 0.81f, 1f));
            font.draw(spriteBatch, "SHARE THE GAME URL WITH ?room=" + multiplayerRoom,
                width * 0.068f, height * 0.521f);
            font.draw(spriteBatch, "TAB CHANGES GAME MODE  /  ENTER JOINS THE ROOM",
                width * 0.068f, height * 0.487f);
            font.getData().setScale(0.98f);
        }

        font.setColor(new Color(0.75f, 0.84f, 0.88f, 1f));
        font.draw(spriteBatch, "AIRCRAFT DISPLAY", width * 0.068f, height * 0.285f);
        font.setColor(new Color(0.42f, 0.85f, 0.93f, 1f));
        font.draw(spriteBatch, selected.name + "  /  MOBILITY "
            + String.format(java.util.Locale.ROOT, "%.2f", selected.mobility),
            width * 0.068f, height * 0.245f);

        font.getData().setScale(1.25f);
        font.setColor(Color.WHITE);
        font.draw(spriteBatch, "ENTER  /  SPACE     START FLIGHT", width * 0.068f, height * 0.145f);
        font.getData().setScale(0.98f);
        font.setColor(new Color(0.63f, 0.76f, 0.81f, 1f));
        font.draw(spriteBatch, "ARROWS OR 1-9, 0, F, H, J, K, L, U, O  SELECT AIRCRAFT   /   TAB  SELECT MODE",
            width * 0.068f, height * 0.105f);
        if (!menuMessage.isEmpty()) {
            font.setColor(new Color(1f, 0.55f, 0.35f, 1f));
            font.draw(spriteBatch, menuMessage, width * 0.068f, height * 0.065f);
        }

        font.getData().setScale(1.13f);
        font.setColor(new Color(0.78f, 0.87f, 0.90f, 1f));
        font.draw(spriteBatch, "SELECT AIRCRAFT", panelX + 24f, panelY + panelHeight - 52f);
        font.getData().setScale(0.88f);
        font.setColor(new Color(0.43f, 0.64f, 0.71f, 1f));
        font.draw(spriteBatch, "DEVELOPMENT  /  ALL 17 AIRCRAFT READY",
            panelX + 24f, panelY + panelHeight - 82f);

        font.getData().setScale(1.02f);
        for (int i = 0; i < playerAircraftModels.length; i++) {
            float rowY = listTop - i * rowGap;
            boolean selectedRow = i == playerAircraftIndex;
            font.setColor(selectedRow ? new Color(1f, 0.88f, 0.48f, 1f)
                : new Color(0.77f, 0.87f, 0.90f, 1f));
            String[] aircraftKeys = {"1","2","3","4","5","6","7","8","9","0","F","H","J","K","L","U","O"};
            String selectKey = aircraftKeys[i];
            font.draw(spriteBatch, selectKey + "   " + playerAircraftProfiles[i].name,
                panelX + 31f, rowY + 2f);
            font.setColor(selectedRow ? new Color(0.34f, 0.91f, 0.95f, 1f)
                : new Color(0.43f, 0.68f, 0.74f, 1f));
            font.draw(spriteBatch, selectedRow ? "SELECTED" : "READY",
                panelX + panelWidth - 107f, rowY + 2f);
        }

        font.setColor(new Color(0.43f, 0.83f, 0.90f, 1f));
        font.draw(spriteBatch, "SELECTED  " + selected.name, panelX + 24f, panelY + 145f);
        font.setColor(new Color(0.72f, 0.82f, 0.86f, 1f));
        font.draw(spriteBatch, "MOBILITY  "
            + String.format(java.util.Locale.ROOT, "%.2f", selected.mobility)
            + "  /  1.08 MAX", panelX + 24f, panelY + 117f);
        spriteBatch.end();
        font.getData().setScale(1.05f);
    }

    private void startSandbox() {
        Gdx.input.setCursorCatched(false);
        if (!isPlaneUnlocked(playerAircraftIndex)) playerAircraftIndex = 0;
        missionOneActive = missionOneSelected;
        missionOneComplete = false;
        missionGunsDestroyed = 0;
        missionTunnelsCleared = 0;
        storyComplete = false;
        storyChapter = 0;
        storyKills = 0;
        storyCramKills = 0;
        storyBoss = null;
        bossSpawned = false;
        pendingBossSpawn = false;
        bossMaxHealth = BOSS_MAX_HEALTH;
        overdriveTimer = 0f;
        slowMoTimer = 0f;
        announceTimer = 0f;
        announceText = "";
        pickups.clear();
        steamVisionOpacity = 0f;
        insideVolcanicSteam = false;
        missionGroundGuns.clear();
        cramBatteries.clear();
        openWorld.reset();
        TerrainWorld.setHydraulicMiningActive(missionOneActive);
        enemies.clear();
        projectiles.clear();
        vaporParticles.clear();
        explosionParticles.clear();
        debrisPieces.clear();
        playerCrashed = false;
        crashImpactSpeed = 0f;
        landingGearDown = false;
        gearDeployment = 0f;
        playerLanded = false;
        bellyLanding = false;
        blockPitchUntilSReleased = false;
        currentMach = 0f;
        vaporConeStrength = 0f;
        vaporSpawnAccumulator = 0f;
        float startZ = missionOneActive ? 220f : 0f;
        float groundAtStart = TerrainWorld.surfaceHeightAt(0f, startZ);
        AircraftStats selectedStats = playerAircraftProfiles[playerAircraftIndex];
        float startingAltitude = Math.max(selectedStats.initialAltitude, groundAtStart + 330f);
        player = new Aircraft(false, new Vector3(0f, startingAltitude, startZ),
            playerAircraftModels[playerAircraftIndex], selectedStats.modelScale, selectedStats);
        // The first playable frame must never inherit an inverted/banked attitude.
        player.orientation.idt();
        playerMaxHealth = PLAYER_MAX_HEALTH;
        playerHealth = playerMaxHealth;
        speed = selectedStats.initialSpeed;
        throttle = selectedStats.initialThrottle;
        playerVelocity.set(0f, 0f, -speed);
        if (multiplayerMode && multiplayerSpawnAssigned) applyMultiplayerSpawnOffset();
        stalled = false;
        cameraMode = 0;
        autopilot = false;
        selectedTarget = null;
        missileLockTarget = null;
        missileLockTimer = 0f;
        missileLockRemote = null;
        remoteMissileLockTimer = 0f;
        selectedRemotePilot = null;
        multiplayerRespawnTimer = -1f;
        weaponMessageTimer = 0f;
        weaponMessage = "";
        radioQueue.clear();
        radioSpeaker = "";
        radioText = "";
        radioTimer = 0f;
        ambientRadioTimer = 6f;
        pullUpSpoken = false;
        missiles = selectedStats.armed && selectedStats != AircraftStats.P40
            ? STARTING_MISSILES : 0;
        destroyed = 0;
        score = 0;
        chain = 0;
        chainTimer = 0f;
        radarScaleIndex = 2;
        pitchRate = rollRate = yawRate = 0f;
        stallSeverity = 0f;
        missionTime = 0f;
        gunCooldown = 0f;
        missileCooldown = 0f;
        enemySerial = 0;
        cameraInitialized = false;
        cameraOrientation.idt();
        cameraOrientationMatrix.idt();
        cameraPositionVelocity.setZero();
        cameraShakeClock = 0f;
        cameraShakeIntensity = 0f;
        // Spawn facing -Z with a world-up chase camera. The camera will begin
        // following the aircraft's attitude normally after this first frame.
        camera.position.set(player.position).add(0f, 2.15f, 7.1f);
        camera.direction.set(0f, -0.045f, -0.999f).nor();
        camera.up.set(Vector3.Y);
        camera.viewportWidth = Gdx.graphics.getWidth();
        camera.viewportHeight = Gdx.graphics.getHeight();
        camera.update();
        rollRate = 0f;
        gLoad = 1f;

        if (missionOneActive) {
            addMissionGroundGuns();
            addEnemy(-330f, startingAltitude + 92f, -650f);
            addEnemy(280f, startingAltitude + 54f, -980f);
            addEnemy(-160f, startingAltitude + 118f, -1510f);
            addEnemy(410f, startingAltitude + 70f, -2250f);
            addEnemy(-760f, startingAltitude + 175f, -1120f);
            addEnemy(780f, startingAltitude + 145f, -1420f);
            addEnemy(-580f, startingAltitude + 205f, -2050f);
            addEnemy(640f, startingAltitude + 185f, -2580f);
            addEnemy(80f, startingAltitude + 115f, -3020f);
            addEnemy(-920f, startingAltitude + 135f, -3380f);
            addEnemy(940f, startingAltitude + 155f, -3700f);
            addEnemy(-420f, startingAltitude + 210f, -4520f);
            addEnemy(1180f, startingAltitude + 175f, -4960f);
            addEnemy(-1320f, startingAltitude + 195f, -5480f);
            showWeaponMessage("OPERATION 01  /  JARBENDELLER MINING SITE");
        } else {
            addEnemy(-150f, startingAltitude + 22f, -620f);
            addEnemy(165f, startingAltitude - 18f, -790f);
            addEnemy(18f, startingAltitude + 42f, -940f);
            addEnemy(-650f, startingAltitude + 110f, -1250f);
            addEnemy(720f, startingAltitude + 85f, -1450f);
            addEnemy(-960f, startingAltitude + 160f, -1880f);
            addEnemy(1080f, startingAltitude + 125f, -2140f);
            addEnemy(-420f, startingAltitude + 210f, 720f);
            addEnemy(520f, startingAltitude + 185f, 920f);
            addEnemy(1350f, startingAltitude + 95f, -760f);
            addEnemy(-1320f, startingAltitude + 130f, -980f);
            addEnemy(2050f, startingAltitude + 180f, -2520f);
            addEnemy(-2050f, startingAltitude + 145f, -2460f);
            addEnemy(1850f, startingAltitude + 165f, 1680f);
        }
        if (storyMode) {
            showWeaponMessage("OPERATION 02  /  THE BARON'S LAST SNACK");
            say("OVERLORD", "Operation 02: The Baron's Last Snack. Warlord Baron Von Crumb has stolen every snack in the free world!");
            say("OVERLORD", "Chapter one: shoot down 5 of his goons. They're the ones with stolen chips and bad jokes.");
        } else {
            sayFrom("OVERLORD", CHATTER_START);
        }
        addCramBatteries();
    }

    private void updateMissionTunnelPassage() {
        if (!missionOneActive || missionOneComplete
            || missionTunnelsCleared >= MISSION_ONE_TUNNEL_COUNT) return;

        float previousZ = positionBeforeStep.z;
        float currentZ = player.position.z;
        if (currentZ >= previousZ) return;
        float tunnelZ = MISSION_TUNNEL_Z[missionTunnelsCleared];
        if (previousZ < tunnelZ || currentZ > tunnelZ) return;

        float crossing = (previousZ - tunnelZ) / Math.max(0.001f, previousZ - currentZ);
        float crossingX = MathUtils.lerp(positionBeforeStep.x, player.position.x, crossing);
        float crossingY = MathUtils.lerp(positionBeforeStep.y, player.position.y, crossing);
        float centerX = TerrainWorld.miningChannelCenterX(tunnelZ);
        float ceiling = TerrainWorld.miningTunnelCeilingAt(crossingX, tunnelZ);
        boolean centered = Math.abs(crossingX - centerX) < 50f;
        boolean clearOfFloor = crossingY > 15f;
        boolean clearOfRoof = crossingY < ceiling - 9f;

        if (centered && clearOfFloor && clearOfRoof) {
            missionTunnelsCleared++;
            score += 125;
            showWeaponMessage("TUNNEL CLEARED  /  " + missionTunnelsCleared
                + " OF " + MISSION_ONE_TUNNEL_COUNT);
            checkMissionOneComplete();
        } else {
            showWeaponMessage("TUNNEL MISSED  /  LINE UP WITH THE OPENING");
        }
    }

    private void checkMissionOneComplete() {
        if (!missionOneActive || missionOneComplete) return;
        if (missionGunsDestroyed >= MISSION_ONE_GUN_COUNT
            && missionTunnelsCleared >= MISSION_ONE_TUNNEL_COUNT) {
            missionOneComplete = true;
            score += 1000;
            showWeaponMessage("OPERATION COMPLETE  /  JARBENDELLER SITE DISABLED");
        }
    }

    private void addMissionGroundGuns() {
        float[][] sites = {
            {-560f, -1180f}, {520f, -1780f}, {-650f, -2540f},
            {620f, -3150f}, {-180f, -3940f}
        };
        for (float[] site : sites) {
            float ground = TerrainWorld.surfaceHeightAt(site[0], site[1]);
            missionGroundGuns.add(new GroundGun(new Vector3(site[0], ground, site[1])));
        }
    }

    private void addCramBatteries() {
        float cityX = TerrainWorld.cityCenterX();
        float cityZ = TerrainWorld.cityCenterZ();
        float[][] sites = storyMode
            ? new float[][] {{-430f, -1500f}, {470f, -2400f}, {-280f, -3350f}}
            : missionOneActive
            ? new float[][] {
                {-1120f, -820f}, {1080f, -1680f}, {-1180f, -2840f},
                {1120f, -3580f}, {220f, -4460f}
            }
            : new float[][] {
                // The first ring stays outside the initial flight area so the
                // player can take off and find the defenses before they engage.
                {cityX - 2700f, cityZ - 1000f}, {cityX + 2450f, cityZ - 950f},
                {cityX - 650f, cityZ + 2550f}, {cityX + 650f, cityZ - 2950f},
                {-3150f, 2450f}, {3200f, 2500f}, {-3400f, -2800f}, {4200f, -4250f}
            };
        for (float[] site : sites) {
            float x = site[0], z = site[1];
            float ground = TerrainWorld.surfaceHeightAt(x, z);
            if (ground < 2.5f && !storyMode) continue;
            ground = Math.max(ground, 3f);
            cramBatteries.add(new CramBattery(new Vector3(x, ground, z), cramBatteries.size()));
        }
    }


    private void addEnemy(float x, float y, float z) {
        int slot = enemySerial % enemyAircraftModels.length;
        float spawnY = Math.min(WORLD_CEILING - 25f, Math.max(y, TerrainWorld.heightAt(x, z) + 52f));
        if (playerAboveClouds()) spawnY = Math.min(spawnY, CLOUD_TOP_ALTITUDE - 140f);
        Enemy enemy = new Enemy(new Aircraft(true, new Vector3(x, spawnY, z),
            enemyAircraftModels[slot], 0.58f, enemyAircraftProfiles[slot]), enemySerial++);
        enemy.initialize(player.position);
        enemies.add(enemy);
        if (selectedTarget == null) selectedTarget = enemy;
    }

    private void announce(String text) {
        announceText = text;
        announceTimer = 2.4f;
    }

    private String storyObjectiveText() {
        if (storyComplete || storyChapter >= 4) return "OPERATION 02 COMPLETE  /  THE SNACKS ARE FREE";
        if (storyChapter == 1) return "CH 2/4  " + STORY_CHAPTER_TITLES[1] + "  /  CRAM " + storyCramKills + "/3";
        if (storyChapter == 2) return "CH 3/4  " + STORY_CHAPTER_TITLES[2] + "  /  KILLS " + storyKills + "/6";
        if (storyChapter == 3) {
            int health = storyBoss != null && storyBoss.active
                ? (int)MathUtils.clamp(100f * storyBoss.health / bossMaxHealth, 0f, 100f) : 0;
            return "CH 4/4  " + STORY_CHAPTER_TITLES[3] + "  /  BARON HEALTH " + health + "%";
        }
        return "CH 1/4  " + STORY_CHAPTER_TITLES[0] + "  /  GOONS " + storyKills + "/5";
    }

    private void spawnBoss(boolean storyPhase) {
        player.getForward(forward);
        Vector3 pos = new Vector3(player.position).mulAdd(forward, 720f).add(0f, 110f, 0f);
        pos.y = Math.min(WORLD_CEILING - 200f,
            Math.max(pos.y, TerrainWorld.surfaceHeightAt(pos.x, pos.z) + 260f));
        Enemy boss = new Enemy(new Aircraft(true, pos, bossModel, 0.76f, AircraftStats.BARON), 0);
        boss.boss = true;
        boss.callsign = "BARON 0";
        boss.health = BOSS_MAX_HEALTH;
        boss.fireTimer = 1.4f;
        boss.taunted = true;
        boss.tauntTimer = 6f;
        boss.initialize(player.position);
        enemies.add(boss);
        selectedTarget = boss;
        storyBoss = boss;
        bossMaxHealth = BOSS_MAX_HEALTH;
        slowMoTimer = 1.1f;
        showWeaponMessage("BARON VON CRUMB  /  CRIMSON SUPER-JET  /  WATCH YOUR TAIL");
    }

    private void checkStoryProgress() {
        if (!storyMode || storyComplete || storyBoss != null) return;
        if (storyChapter == 0 && storyKills >= 5) advanceStory();
        else if (storyChapter == 1 && storyCramKills >= 3) advanceStory();
        else if (storyChapter == 2 && storyKills >= 6) advanceStory();
    }

    private void advanceStory() {
        storyChapter++;
        storyKills = 0;
        if (storyChapter == 1) {
            announce("CHAPTER 2  /  SILENCE THE SIRENS");
            showWeaponMessage("OBJECTIVE  /  DESTROY 3 STORY CRAM SITES");
            say("OVERLORD", "Chapter two! Those CRAM batteries won't stop yelling at us. Blow up 3 of them!");
            say("OVERLORD", "They're the amber diamonds on radar. Try not to get hit by your own enthusiasm.");
        } else if (storyChapter == 2) {
            announce("CHAPTER 3  /  HEAVY METAL");
            showWeaponMessage("OBJECTIVE  /  SHOOT DOWN 6 HEAVY FIGHTERS");
            say("OVERLORD", "Chapter three! The Baron is sending his heavy squadron. Six more fighters, please.");
            say("OVERLORD", "He says if you win he'll stop calling you 'Snack Thief'. He is very rude.");
        } else if (storyChapter == 3) {
            announce("CHAPTER 4  /  BARON VON CRUMB");
            say("OVERLORD", "Chapter four! That's Baron Von Crumb himself in the crimson jet!");
            say("OVERLORD", "He's tough, he's loud, and his mustache has its own callsign. Good luck!");
            // Spawned from updateStory, outside the enemy iteration loop.
            pendingBossSpawn = true;
        }
    }

    private void finishStory() {
        storyComplete = true;
        storyChapter = 4;
        score += 5000;
        slowMoTimer = 2.6f;
        announce("VICTORY  /  THE SNACKS ARE FREE");
        showWeaponMessage("OPERATION 02 COMPLETE  /  +5000  /  THE SNACKS ARE FREE");
        say("OVERLORD", "Operation 02 complete! The snacks are free, the Baron is toast, and you are officially the Snack Commander.");
        say("OVERLORD", "Free flight continues! Stay as long as you like. The bandits respawn anyway.");
    }

    private void updateStory(float delta) {
        if (storyMode) {
            if (storyBoss != null && !storyBoss.active) storyBoss = null;
            if (pendingBossSpawn && !playerCrashed) {
                pendingBossSpawn = false;
                spawnBoss(true);
                sayFrom("BARON 0", CHATTER_BARON);
            }
            return;
        }
        if (missionOneActive || multiplayerMode || bossSpawned || playerCrashed || playerLanded) return;
        if (destroyed >= 6) {
            bossSpawned = true;
            spawnBoss(false);
            say("OVERLORD", "ALERT! The skies just got fancy! Baron Von Crumb has entered the area!");
            sayFrom("BARON 0", CHATTER_BARON);
            announce("BARON INBOUND!");
        }
    }

    private void updatePickups(float delta) {
        if (playerCrashed) return;
        pickupRotation += delta * 130f;
        Iterator<Pickup> iterator = pickups.iterator();
        while (iterator.hasNext()) {
            Pickup pickup = iterator.next();
            pickup.age += delta;
            if (pickup.age >= pickup.life) { iterator.remove(); continue; }
            pickupVector.set(player.position).sub(pickup.position);
            float distance = pickupVector.len();
            if (!playerLanded && distance < 140f && distance > 0.01f) {
                pickup.velocity.mulAdd(pickupVector, 90f * delta / distance);
                pickup.velocity.limit(260f);
            } else {
                pickup.velocity.scl(1f - Math.min(1f, 1.4f * delta));
            }
            pickup.position.mulAdd(pickup.velocity, delta);
            pickup.position.y += MathUtils.sin(pickup.age * 2.6f + pickup.type) * 5f * delta;
            if (!playerLanded && distance < 16f) {
                collectPickup(pickup.type, pickup.position);
                iterator.remove();
            }
        }
    }

    private void collectPickup(int type, Vector3 at) {
        spawnExplosion(at, 0.20f);
        if (type == PICKUP_REPAIR) {
            playerHealth = Math.min(playerMaxHealth, playerHealth + 38f);
            player.fuselageDamage *= 0.45f;
            player.engineDamage *= 0.45f;
            showWeaponMessage("REPAIR KIT  /  AIRFRAME +38  /  DAMAGE PATCHED");
            sayFrom("OVERLORD", CHATTER_PICKUP_REPAIR);
        } else if (type == PICKUP_OVERDRIVE) {
            overdriveTimer = Math.max(overdriveTimer, 12f);
            showWeaponMessage("OVERDRIVE  /  12S  /  GUNS x2.2  /  FAST MISSILE RELOAD");
            sayFrom("OVERLORD", CHATTER_PICKUP_OVERDRIVE);
        } else {
            score += 250;
            showWeaponMessage("SNACK RECOVERED  /  +250");
            sayFrom("OVERLORD", CHATTER_PICKUP_SNACK);
        }
        announce(type == PICKUP_REPAIR ? "REPAIRED!" : (type == PICKUP_OVERDRIVE ? "OVERDRIVE!" : "SNACK!"));
    }

    @Override
    public void render() {
        float rawDelta = Math.min(Gdx.graphics.getDeltaTime(), 1f / 30f);
        float delta = rawDelta;
        if (started) {
            if (slowMoTimer > 0f) {
                slowMoTimer -= rawDelta;
                delta = rawDelta * 0.35f;
            }
            update(delta);
            updateMultiplayer(delta);
        } else updateStartScreen(delta);

        if (!started) {
            renderTitleScreen();
            return;
        }

        Gdx.gl.glClearColor(0.025f, 0.012f, 0.040f, 1f);
        updateCamera(delta);
        if (lowResolutionBuffer != null) lowResolutionBuffer.begin();
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT | GL20.GL_DEPTH_BUFFER_BIT);
        drawSunsetSkyBackdrop();

        float sceneX = openWorld != null && openWorld.isOnFoot()
            ? openWorld.getFocusX() : player.position.x;
        float sceneZ = openWorld != null && openWorld.isOnFoot()
            ? openWorld.getFocusZ() : player.position.z;
        terrainWorld.prepare(sceneX, sceneZ);
        prepareClouds(sceneX, sceneZ);
        modelBatch.begin(camera);
        terrainWorld.render(modelBatch, environment, sceneX, sceneZ);
        openWorld.render(modelBatch, environment, sceneX, sceneZ);
        for (ModelInstance cloud : cloudInstances.values()) modelBatch.render(cloud, environment);
        if (cameraMode == 0) player.render(modelBatch);
        for (Enemy enemy : enemies) if (enemy.active) enemy.aircraft.render(modelBatch);
        for (RemotePilot pilot : remotePilots.values()) {
            if (pilot.secondsSinceUpdate > 8f) continue;
            if (pilot.mode == 0) pilot.aircraft.render(modelBatch);
            else openWorld.renderRemotePlayer(modelBatch, environment, pilot.id,
                pilot.aircraft.position, pilot.yaw, pilot.mode);
        }
        for (RemotePilot pilot : remotePilots.values()) {
            if (pilot.mode == 0 && pilot.secondsSinceUpdate < 8f) pilot.aircraft.render(modelBatch);
        }
        for (GroundGun gun : missionGroundGuns) if (gun.active) gun.render(modelBatch);
        for (CramBattery battery : cramBatteries) if (battery.active) battery.render(modelBatch);
        if (!playerCrashed && vaporConeStrength > 0.04f && playerVelocity.len2() > 0.001f) {
            // The shock sheath opens behind the nose, aligned with local airflow.
            vaporDirection.set(playerVelocity).nor().scl(-1f);
            vaporOrientation.setFromCross(Vector3.Y, vaporDirection);
            float coneScale = MathUtils.clamp(0.48f + vaporConeStrength * 0.95f, 0.48f, 1.35f);
            BlendingAttribute coneBlend = (BlendingAttribute)vaporConeInstance.materials.get(0)
                .get(BlendingAttribute.Type);
            if (coneBlend != null) coneBlend.opacity = 0.06f + 0.20f * vaporConeStrength;
            vaporConeInstance.transform.idt().translate(player.position).rotate(vaporOrientation)
                .scale(coneScale, 1f, coneScale);
            modelBatch.render(vaporConeInstance, environment);
        }
        for (VaporParticle particle : vaporParticles) {
            modelBatch.render(particle.instance, environment);
        }
        for (ExplosionParticle particle : explosionParticles) {
            modelBatch.render(particle.instance, environment);
        }
        for (DebrisPiece piece : debrisPieces) {
            piece.instance.transform.idt().translate(piece.position).rotate(piece.orientation)
                .scale(piece.scale, piece.scale, piece.scale);
            modelBatch.render(piece.instance, environment);
        }
        for (Pickup pickup : pickups) {
            float bob = 0.95f + 0.15f * MathUtils.sin(missionTime * 4.2f + pickup.age * 6f);
            pickup.instance.transform.idt().translate(pickup.position)
                .rotate(Vector3.Y, pickupRotation + pickup.type * 40f)
                .rotate(Vector3.X, 22f)
                .scale(bob, bob, bob);
            modelBatch.render(pickup.instance, environment);
        }
        for (Projectile projectile : projectiles) {
            projectile.direction.set(projectile.velocity).nor();
            projectile.orientation.setFromCross(Vector3.Y, projectile.direction);
            projectile.instance.transform.idt().translate(projectile.position).rotate(projectile.orientation);
            modelBatch.render(projectile.instance, environment);
            if (projectile.missile) {
                // The cones point aft, with a bright inner jet and a broader
                // orange outer plume. A slight flicker makes exhaust feel hot.
                float flameFlicker = 1f + 0.08f * MathUtils.sin(missionTime * 53f + projectile.life * 7f);
                projectile.flamePosition.set(projectile.position).mulAdd(projectile.direction, -1.30f);
                projectile.flameInstance.transform.idt().translate(projectile.flamePosition)
                    .rotate(projectile.orientation).rotate(Vector3.X, 180f)
                    .scale(0.82f * flameFlicker, 1f, 0.82f * flameFlicker);
                modelBatch.render(projectile.flameInstance, environment);
                projectile.flamePosition.set(projectile.position).mulAdd(projectile.direction, -0.92f);
                projectile.coreFlameInstance.transform.idt().translate(projectile.flamePosition)
                    .rotate(projectile.orientation).rotate(Vector3.X, 180f)
                    .scale(0.48f * flameFlicker, 0.82f, 0.48f * flameFlicker);
                modelBatch.render(projectile.coreFlameInstance, environment);
            }
        }
        modelBatch.end();
        if (lowResolutionBuffer != null) {
            lowResolutionBuffer.end();
            Gdx.gl.glViewport(0, 0, Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
            spriteBatch.setProjectionMatrix(cameraProjection(Gdx.graphics.getWidth(), Gdx.graphics.getHeight()));
            spriteBatch.begin();
            spriteBatch.setColor(Color.WHITE);
            // LibGDX framebuffer textures need the normal 0..1 UV order
            // when copied to the screen; reversing V here flips the whole world.
            // Linear filtering keeps the high-resolution framebuffer smooth.
            spriteBatch.draw(lowResolutionBuffer.getColorBufferTexture(), 0f, 0f,
                Gdx.graphics.getWidth(), Gdx.graphics.getHeight(), 0f, 0f, 1f, 1f);
            spriteBatch.end();
        }
        if (started) drawHud();
        else drawStartScreen();
    }

    private void updateVolcanicHazard(float delta) {
        float density = terrainWorld == null ? 0f
            : terrainWorld.steamObscurationAt(player.position.x, player.position.y, player.position.z);
        float desiredOpacity = MathUtils.clamp(density * 0.68f, 0f, 0.62f);
        steamVisionOpacity = MathUtils.lerp(steamVisionOpacity, desiredOpacity,
            1f - (float)Math.exp(-3.2f * delta));

        boolean inHazard = density > 0.12f;
        if (inHazard && !insideVolcanicSteam) {
            showWeaponMessage(density > 0.55f
                ? "DANGER VOLCANO  /  STEAM CLOUD AHEAD"
                : "VOLCANIC STEAM  /  VISIBILITY REDUCED");
        } else if (!inHazard && insideVolcanicSteam) {
            showWeaponMessage("CLEAR OF VOLCANIC STEAM");
        }
        insideVolcanicSteam = inHazard;

        if (density > 0.08f && !playerLanded) {
            float turbulence = density * 7.5f;
            playerVelocity.x += MathUtils.sin(missionTime * 2.7f + player.position.z * 0.01f)
                * turbulence * delta;
            playerVelocity.y += MathUtils.cos(missionTime * 3.1f + player.position.x * 0.01f)
                * turbulence * 0.62f * delta;
            playerVelocity.z += MathUtils.sin(missionTime * 1.9f) * turbulence * 0.35f * delta;
            cameraShakeIntensity = Math.max(cameraShakeIntensity, density * 0.40f);
            playerHealth = Math.max(0f, playerHealth - density * 2.2f * delta);
            if (playerHealth <= 0f && !playerCrashed) crashPlayer(0f);
        }
    }

    private void update(float delta) {
        missionTime += delta;
        wind.set(2.2f * MathUtils.sin(missionTime * 0.17f),
            0.35f * MathUtils.sin(missionTime * 0.11f),
            1.4f * MathUtils.cos(missionTime * 0.13f));
        gunCooldown -= delta;
        missileCooldown = Math.max(0f, missileCooldown - delta);
        weaponMessageTimer = Math.max(0f, weaponMessageTimer - delta);
        overdriveTimer = Math.max(0f, overdriveTimer - delta);
        announceTimer = Math.max(0f, announceTimer - delta);
        if (chainTimer > 0f) {
            chainTimer -= delta;
            if (chainTimer <= 0f) chain = 0;
        }
        updateRadio(delta);
        if (Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) {
            Gdx.input.setCursorCatched(false);
            if (multiplayer != null && multiplayerMode) multiplayer.close();
            remotePilots.clear();
            selectedRemotePilot = null;
            missileLockRemote = null;
            multiplayerPlayerId = "";
            multiplayerSpawnAssigned = false;
            started = false;
            menuMessage = "";
            startSandbox();
            return;
        }
        if (playerCrashed) {
            updateVaporEffects(delta);
            updateExplosions(delta);
            return;
        }
        if (!openWorld.isOnFoot() && playerLanded
            && Gdx.input.isKeyJustPressed(Input.Keys.T)) {
            openWorld.enterOnFoot(player.position, player.orientation);
            playerVelocity.setZero();
            speed = 0f;
            cameraMode = 0;
            cameraInitialized = false;
            showWeaponMessage("LEFT AIRCRAFT  /  F ENTER CARS");
            sayFrom("OVERLORD", CHATTER_ON_FOOT);
            return;
        }
        if (openWorld.isOnFoot()) {
            if (!openWorld.update(delta, player.position)) {
                playerVelocity.setZero();
                speed = 0f;
                cameraInitialized = false;
                cameraPositionVelocity.setZero();
                sayFrom("OVERLORD", CHATTER_BACK_IN_AIRCRAFT);
                return;
            }
            String groundRadio = openWorld.consumeRadioLine();
            if (!groundRadio.isEmpty()) say("OVERLORD", groundRadio);
            if (openWorld.consumePistolShot(multiplayerNetworkOrigin, multiplayerNetworkDirection)) {
                sendMultiplayerFire("pistol", multiplayerNetworkOrigin, multiplayerNetworkDirection, null);
            }
            return;
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.G)) {
            landingGearDown = !landingGearDown;
            showWeaponMessage(landingGearDown ? "LANDING GEAR EXTENDING" : "LANDING GEAR RETRACTING");
        }
        gearDeployment = MathUtils.lerp(gearDeployment,
            landingGearDown ? 1f : 0f, Math.min(1f, delta * 1.8f));
        int requestedAircraft = -1;
        if (Gdx.input.isKeyJustPressed(Input.Keys.NUM_1)) requestedAircraft = 0;
        else if (Gdx.input.isKeyJustPressed(Input.Keys.NUM_2)) requestedAircraft = 1;
        else if (Gdx.input.isKeyJustPressed(Input.Keys.NUM_3)) requestedAircraft = 2;
        else if (Gdx.input.isKeyJustPressed(Input.Keys.NUM_4)) requestedAircraft = 3;
        else if (Gdx.input.isKeyJustPressed(Input.Keys.NUM_5)) requestedAircraft = 4;
        else if (Gdx.input.isKeyJustPressed(Input.Keys.NUM_6)) requestedAircraft = 5;
        else if (Gdx.input.isKeyJustPressed(Input.Keys.NUM_7)) requestedAircraft = 6;
        else if (Gdx.input.isKeyJustPressed(Input.Keys.NUM_8)) requestedAircraft = 7;
        else if (Gdx.input.isKeyJustPressed(Input.Keys.NUM_9)) requestedAircraft = 8;
        else if (Gdx.input.isKeyJustPressed(Input.Keys.NUM_0)) requestedAircraft = 9;
        else if (Gdx.input.isKeyJustPressed(Input.Keys.F)) requestedAircraft = 10;
        else if (Gdx.input.isKeyJustPressed(Input.Keys.H)) requestedAircraft = 11;
        else if (Gdx.input.isKeyJustPressed(Input.Keys.J)) requestedAircraft = 12;
        else if (Gdx.input.isKeyJustPressed(Input.Keys.K)) requestedAircraft = 13;
        else if (Gdx.input.isKeyJustPressed(Input.Keys.L)) requestedAircraft = 14;
        else if (Gdx.input.isKeyJustPressed(Input.Keys.U)) requestedAircraft = 15;
        else if (Gdx.input.isKeyJustPressed(Input.Keys.O)) requestedAircraft = 16;
        if (requestedAircraft >= 0) {
            if (isPlaneUnlocked(requestedAircraft)) {
                playerAircraftIndex = requestedAircraft;
                saveCareerProgress();
                startSandbox();
            } else {
                showWeaponMessage("AIRCRAFT LOCKED  /  NEED "
                    + PLANE_UNLOCK_KILLS[requestedAircraft] + " CAREER KILLS");
            }
            return;
        }

        // AC04 Normal-style layout: pitch and roll on the main axes, with
        // slower independent yaw for fine heading corrections.
        float pitchInput = axis(Input.Keys.S, Input.Keys.W);
        // S also powers the runway run. After liftoff, ignore it until released
        // so the held throttle key cannot become a sustained pitch-up command.
        if (blockPitchUntilSReleased) {
            if (!Gdx.input.isKeyPressed(Input.Keys.S)) blockPitchUntilSReleased = false;
            else pitchInput = 0f;
        }
        float rollInput = axis(Input.Keys.D, Input.Keys.A);
        float yawInput = axis(Input.Keys.E, Input.Keys.Q);
        if (Gdx.input.isKeyJustPressed(Input.Keys.P)) {
            autopilot = !autopilot;
            if (autopilot) sayFrom("OVERLORD", CHATTER_AUTOPILOT);
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.B)) {
            showWeaponMessage("MISSILES UNLIMITED  /  AUTO-RELOAD COOLDOWN");
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.TAB)) {
            if (multiplayerMode) cycleRemoteTarget();
            else cycleTarget();
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.Y)) cycleTarget();
        if (Gdx.input.isKeyJustPressed(Input.Keys.M)) radarScaleIndex = (radarScaleIndex + 1) % 4;
        if (playerLanded) {
            updateLandingRoll(delta);
            updateAircraftDamage(delta);
            updateEnemies(delta);
            updateMissionGuns(delta);
            updateCramBatteries(delta);
            updateProjectiles(delta);
            updateMissileLock(delta);
            updateVaporEffects(delta);
            updateExplosions(delta);
            return;
        }
        if (autopilot) {
            player.getForward(forward);
            horizontalHeading.set(forward.x, 0f, forward.z);
            if (horizontalHeading.len2() > 0.0001f) {
                desiredEnemyOrientation.setFromCross(localForward, horizontalHeading.nor());
                player.orientation.slerp(desiredEnemyOrientation, 1f - (float)Math.exp(-2.4f * delta)).nor();
            }
            pitchInput = rollInput = yawInput = 0f;
        }
        airVelocity.set(playerVelocity).sub(wind);
        float controlAirspeed = airVelocity.len();
        // Keep useful control authority at low speed while stall penalties are
        // temporarily disabled for arcade flight tuning.
        float wingDamage = Math.max(player.leftWingDamage, player.rightWingDamage);
        float controlHealth = MathUtils.clamp(
            1f - wingDamage * 0.28f - player.tailDamage * 0.24f - player.fuselageDamage * 0.12f,
            0.42f, 1f);
        float authority = MathUtils.clamp(0.56f + controlAirspeed / 205f, 0.56f, 1.30f)
            * player.stats.mobility * 1.12f * controlHealth;
        float controlResponse = 1f - (float)Math.exp(-12.5f * delta);
        pitchRate = MathUtils.lerp(pitchRate,
            pitchInput * 76f * authority * player.stats.pitchControl
                * (1f - player.tailDamage * 0.28f), controlResponse);
        // A/D is a hold-to-accelerate roll control. The rotation builds while
        // a key is held, but rapidly brakes when released so a glide never
        // keeps the aircraft slowly rolling by itself.
        float rollAuthority = authority * player.stats.rollControl
            * (1f - wingDamage * 0.34f);
        float rollLimit = 210f * rollAuthority;
        float desiredRollRate = rollInput * rollLimit;
        float rollAcceleration;
        if (Math.abs(rollInput) < 0.001f) {
            rollAcceleration = 1180f * Math.max(0.55f, rollAuthority);
        } else if (rollRate * rollInput < 0f) {
            // Reversing the stick first arrests the previous spin decisively.
            rollAcceleration = 1420f * Math.max(0.55f, rollAuthority);
        } else {
            rollAcceleration = 760f * Math.max(0.55f, rollAuthority);
        }
        float rollStep = rollAcceleration * delta;
        rollRate += MathUtils.clamp(desiredRollRate - rollRate, -rollStep, rollStep);
        rollRate = MathUtils.clamp(rollRate, -rollLimit, rollLimit);
        yawRate = MathUtils.lerp(yawRate,
            yawInput * 16f * authority * player.stats.yawControl
                * (1f - player.tailDamage * 0.42f), controlResponse);
        // Body-axis integration stays stable through inverted and vertical flight.
        player.orientation.mul(attitudeStep.setFromAxis(Vector3.X, pitchRate * delta));
        player.orientation.mul(attitudeStep.setFromAxis(Vector3.Z, -rollRate * delta));
        player.orientation.mul(attitudeStep.setFromAxis(Vector3.Y, -yawRate * delta));
        float asymmetricWingDamage = player.leftWingDamage - player.rightWingDamage;
        if (Math.abs(asymmetricWingDamage) > 0.02f) {
            float rollBias = player.hasWingDetached() ? 46f : 18f;
            player.orientation.mul(attitudeStep.setFromAxis(Vector3.Z,
                -asymmetricWingDamage * rollBias * delta));
        }
        player.orientation.nor();
        if (player.leftWingDetached && player.rightWingDetached && !playerCrashed) {
            crashPlayer(0f);
            return;
        }

        // The F-16 exposes separate wing-control and stabilator-control meshes.
        // Animate them with a little actuator lag rather than proxy geometry.
        float pitchElevon = pitchInput * 36f;
        float rollElevon = rollInput * 19f;
        player.leftElevonDeflection = MathUtils.lerp(player.leftElevonDeflection,
            (pitchElevon + rollElevon) * (1f - player.leftWingDamage * 0.68f),
            Math.min(1f, delta * 14f));
        player.rightElevonDeflection = MathUtils.lerp(player.rightElevonDeflection,
            (pitchElevon - rollElevon) * (1f - player.rightWingDamage * 0.68f),
            Math.min(1f, delta * 14f));
        player.animateControlSurfaces(player.leftElevonDeflection, player.rightElevonDeflection,
            (player.leftElevonDeflection + player.rightElevonDeflection) * 0.5f, yawInput * 14f);
        if (Gdx.input.isKeyPressed(Input.Keys.SHIFT_LEFT) || Gdx.input.isKeyPressed(Input.Keys.SHIFT_RIGHT)) throttle = Math.min(80f, throttle + 24f * delta);
        else if (Gdx.input.isKeyPressed(Input.Keys.CONTROL_LEFT) || Gdx.input.isKeyPressed(Input.Keys.CONTROL_RIGHT)) throttle = Math.max(14f, throttle - 24f * delta);

        player.getForward(forward);
        speed = playerVelocity.len();
        float forwardSpeed = playerVelocity.dot(forward);
        // Keep the sandbox at a slower, more manageable airspeed.
        float commandedSpeed = throttle * 2.10f * player.stats.speed
            * (1f - player.engineDamage * 0.22f - (player.hasWingDetached() ? 0.10f : 0f));
        playerVelocity.mulAdd(forward,
            MathUtils.clamp((commandedSpeed - forwardSpeed) * 0.62f, -12f, 18f) * delta);
        airVelocity.set(playerVelocity).sub(wind);
        float airspeed = airVelocity.len();

        // Compact arcade flight model inspired by 6-DoF FDM architecture:
        // evaluate relative airflow in body axes, then apply lift and drag.
        player.getOrientation(aircraftRotation);
        right.set(Vector3.X).rot(aircraftRotation).nor();
        aircraftUp.set(Vector3.Y).rot(aircraftRotation).nor();

        // Turn the actual air-velocity vector toward the aircraft nose rather
        // than merely adding a small sideways force. This keeps the speed
        // magnitude while changing its direction, so a hard turn cannot leave
        // the fighter travelling backwards until thrust slowly rebuilds speed.
        airflowDirection.set(airVelocity).nor();
        float noseAlignment = MathUtils.clamp(airflowDirection.dot(forward), -1f, 1f);
        float alignmentAngle = MathUtils.acos(noseAlignment) * MathUtils.radiansToDegrees;
        if (alignmentAngle > 0.05f) {
            velocityAlignmentDirection.set(airflowDirection).crs(forward);
            if (velocityAlignmentDirection.len2() < 0.0001f && noseAlignment < 0f) {
                // At exactly 180 degrees the cross product is undefined; use
                // the aircraft's right axis as a stable turn direction.
                velocityAlignmentDirection.set(right)
                    .mulAdd(airflowDirection, -right.dot(airflowDirection));
            }
            if (velocityAlignmentDirection.len2() > 0.0001f) {
                velocityAlignmentDirection.nor();
                float alignmentStep = Math.min(alignmentAngle, 100f * delta);
                airVelocity.rotate(velocityAlignmentDirection, alignmentStep);
                airVelocity.nor().scl(airspeed);
                playerVelocity.set(airVelocity).add(wind);
                airflowDirection.set(airVelocity).nor();
            }
        }
        float bankAngle = MathUtils.atan2(-right.y, aircraftUp.y);
        float bankCosine = Math.max(0.35f, Math.abs(MathUtils.cos(bankAngle)));
        float coordinatedTurnBias = (1f / bankCosine - 1f) * 0.08f;
        inverseAircraftRotation.set(aircraftRotation).inv();
        localAir.set(airVelocity).rot(inverseAircraftRotation);
        velocityBeforePhysics.set(playerVelocity);
        float forwardAir = -localAir.z;
        float angleOfAttack = MathUtils.atan2(-localAir.y, Math.max(1f, forwardAir));
        float elevonLift = (player.leftElevonDeflection + player.rightElevonDeflection)
            * 0.5f * MathUtils.degreesToRadians * 0.92f;
        float effectiveAngleOfAttack = angleOfAttack + elevonLift + coordinatedTurnBias;

        // Temporary arcade tuning: aerodynamic stall onset and its lift loss
        // are disabled. Keep a capped lift curve, with a small terrain recovery
        // assist only while the pilot is actively pitching up near the ground.
        float terrainClearance = player.position.y
            - TerrainWorld.surfaceHeightAt(player.position.x, player.position.z);
        float pullUpAssist = pitchInput > 0f
            ? MathUtils.clamp((260f - terrainClearance) / 260f, 0f, 1f) * 0.72f
            : 0f;
        // Automatic trim supplies approximately one G of level-flight lift at
        // the current airspeed, so slowing the whole game does not make the
        // aircraft sink before the pilot can recover.
        float density = airDensityFactor(player.position.y);
        float wingLoss = (player.leftWingDetached ? 1f : 0f) + (player.rightWingDetached ? 1f : 0f);
        float effectiveLift = player.stats.liftScale * (1f - wingLoss * 0.30f);
        float trimLiftCoefficient = 9.8f / Math.max(1f,
            airspeed * airspeed * 0.00084f * effectiveLift * density);
        float liftCoefficient = MathUtils.clamp(
            effectiveAngleOfAttack * 4.8f + trimLiftCoefficient + pullUpAssist,
            -1.80f, 2.55f);
        stallSeverity = 0f;
        stalled = false;

        // Lift is perpendicular to relative wind and follows the aircraft's
        // wing plane, including inverted flight and sustained rolls.
        liftDirection.set(Vector3.Y).rot(aircraftRotation).nor();
        liftDirection.mulAdd(airflowDirection, -liftDirection.dot(airflowDirection));
        if (liftDirection.len2() > 0.0001f) liftDirection.nor();
        velocityBeforePhysics.set(playerVelocity);
        playerVelocity.mulAdd(liftDirection,
            airspeed * airspeed * 0.00084f * liftCoefficient * effectiveLift * density * delta);

        // Lower parasite drag preserves energy in a sustained turn; induced
        // drag still rises with lift coefficient, so hard pulls cost speed.
        float drag = (0.00004f * airspeed * airspeed
            + 0.000018f * airspeed * airspeed * liftCoefficient * liftCoefficient)
            * player.stats.dragScale * density * (1f + player.fuselageDamage * 0.75f + wingLoss * 0.55f);
        playerVelocity.mulAdd(airVelocity, -drag / Math.max(1f, airspeed) * delta);
        playerVelocity.y -= 9.8f * delta;
        // Vertical-tail stability damps sideslip relative to the air mass.
        float sideSlip = airVelocity.dot(right);
        float sideSlipDamping = MathUtils.clamp(0.72f + airspeed * 0.0048f, 0.72f, 2.2f);
        playerVelocity.mulAdd(right, -sideSlip * sideSlipDamping * delta);

        // Specific force (inertial acceleration with gravity removed) is a
        // useful approximation of the G-load felt by the pilot.
        // Compare against the velocity captured before aerodynamic forces.
        measuredAcceleration.set(playerVelocity).sub(velocityBeforePhysics).scl(1f / Math.max(delta, 0.0001f));
        measuredAcceleration.y += 9.81f;
        gLoad = MathUtils.clamp(measuredAcceleration.len() / 9.81f, 0f, 10f);

        playerVelocity.limit(player.stats.maxVelocity);
        speed = playerVelocity.len();
        positionBeforeStep.set(player.position);
        player.position.mulAdd(playerVelocity, delta);
        if (resolvePlayerGroundContact()) return;
        if (player.position.y > Math.min(WORLD_CEILING, player.stats.maxAltitude)) {
            player.position.y = Math.min(WORLD_CEILING, player.stats.maxAltitude);
            if (playerVelocity.y > 0f) playerVelocity.y = 0f;
        }
        updateMissionTunnelPassage();
        updateVolcanicHazard(delta);
        if (playerCrashed) return;
        if (Gdx.input.isKeyPressed(Input.Keys.X) && gunCooldown <= 0f) {
            if (player.stats.armed) {
                fireGun();
                if (MathUtils.random() < 0.008f) sayFrom("OVERLORD", CHATTER_GUN);
            } else showWeaponMessage("UNARMED AIRCRAFT  /  RECON OR TRAINING ROLE");
            gunCooldown = overdriveTimer > 0f ? 0.065f : 0.095f;
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.Z)) {
            if (!player.stats.armed) showWeaponMessage("NO WEAPONS FITTED TO THIS AIRCRAFT");
            else if (player.stats == AircraftStats.P40) showWeaponMessage("P-40  /  GUNS ONLY");
            else if (missileCooldown <= 0f) fireMissile();
            else showWeaponMessage("MISSILE RELOADING  /  "
                + String.format(java.util.Locale.ROOT, "%.1f", missileCooldown) + " SEC");
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.C)) {
            cameraMode = (cameraMode + 1) % 3;
            cameraInitialized = false;
            cameraPositionVelocity.setZero();
        }

        float highGShake = MathUtils.clamp((gLoad - 2.2f) / 4.2f, 0f, 0.62f);
        float rollShake = MathUtils.clamp(Math.abs(rollRate) / 300f, 0f, 0.12f);
        float stallShake = 0f;
        float steamShake = steamVisionOpacity * 0.42f;
        float shakeTarget = Math.max(steamShake,
            Math.max(stallShake, Math.max(highGShake, rollShake)));
        cameraShakeIntensity = MathUtils.lerp(cameraShakeIntensity, shakeTarget,
            1f - (float)Math.exp(-7.0f * delta));
        cameraShakeClock += delta * (15f + 30f * cameraShakeIntensity);

        float chatAgl = player.position.y - TerrainWorld.surfaceHeightAt(player.position.x, player.position.z);
        if (chatAgl > 150f) pullUpSpoken = false;
        else if (chatAgl < 58f && !playerLanded && !pullUpSpoken && !playerCrashed) {
            pullUpSpoken = true;
            sayFrom("OVERLORD", CHATTER_PULL_UP);
        }
        updateAircraftDamage(delta);
        updateStory(delta);
        updatePickups(delta);
        updateVaporEffects(delta);
        updateExplosions(delta);
        updateEnemies(delta);
        updateMissionGuns(delta);
        updateCramBatteries(delta);
        updateMissileLock(delta);
        updateProjectiles(delta);
    }

    private boolean resolvePlayerGroundContact() {
        final float hullClearance = PLAYER_GROUND_CLEARANCE;
        final int sweepSegments = 6;
        positionAfterStep.set(player.position);
        float previousT = 0f;

        for (int segment = 1; segment <= sweepSegments; segment++) {
            float currentT = segment / (float)sweepSegments;
            sweepPosition.set(positionBeforeStep).lerp(positionAfterStep, currentT);
            if (openWorld != null && openWorld.collidesWithBuilding(
                sweepPosition.x, sweepPosition.y, sweepPosition.z, 4.2f)) {
                player.position.set(sweepPosition);
                collisionPoint.set(sweepPosition);
                crashPlayer(Math.max(42f, playerVelocity.len() * 0.72f), collisionPoint);
                return true;
            }
            float tunnelRoof = TerrainWorld.miningTunnelCeilingAt(sweepPosition.x, sweepPosition.z);
            if (Float.isFinite(tunnelRoof)
                && sweepPosition.y > tunnelRoof - 7.5f
                && sweepPosition.y < tunnelRoof + 0.5f) {
                player.position.set(sweepPosition);
                collisionPoint.set(sweepPosition.x, tunnelRoof, sweepPosition.z);
                crashPlayer(Math.max(22f, playerVelocity.len() * 0.20f), collisionPoint);
                return true;
            }
            float surface = TerrainWorld.surfaceHeightAt(sweepPosition.x, sweepPosition.z);
            if (sweepPosition.y > surface + hullClearance) {
                previousT = currentT;
                continue;
            }

            // Refine the first point of intersection so impact occurs exactly
            // on the displayed terrain/water surface instead of after it.
            float low = previousT;
            float high = currentT;
            for (int i = 0; i < 7; i++) {
                float mid = (low + high) * 0.5f;
                sweepPosition.set(positionBeforeStep).lerp(positionAfterStep, mid);
                float midSurface = TerrainWorld.surfaceHeightAt(sweepPosition.x, sweepPosition.z);
                if (sweepPosition.y > midSurface + hullClearance) low = mid;
                else high = mid;
            }

            player.position.set(positionBeforeStep).lerp(positionAfterStep, high);
            float surfaceY = TerrainWorld.surfaceHeightAt(player.position.x, player.position.z);
            player.position.y = surfaceY + hullClearance;
            TerrainWorld.surfaceNormalAt(player.position.x, player.position.z, groundNormal);
            float impactSpeed = Math.max(0f, -playerVelocity.dot(groundNormal));
            float totalImpactSpeed = playerVelocity.len();
            collisionPoint.set(player.position.x, surfaceY + 0.65f, player.position.z);

            player.getForward(forward);
            player.getOrientation(aircraftRotation);
            aircraftUp.set(Vector3.Y).rot(aircraftRotation).nor();
            boolean gearReady = landingGearDown && gearDeployment >= 0.92f;
            boolean stableAttitude = aircraftUp.dot(groundNormal) > 0.78f
                && Math.abs(forward.dot(groundNormal)) < 0.32f;
            boolean safeLanding = gearReady && stableAttitude
                && impactSpeed < 11f && totalImpactSpeed < 165f;

            if (safeLanding) {
                playerLanded = true;
                bellyLanding = false;
                throttle = Math.min(throttle, 24f);
                pitchRate = 0f;
                showWeaponMessage("GEAR-DOWN TOUCHDOWN  /  ROLLING OUT");
                sayFrom("OVERLORD", CHATTER_LAND);
            } else {
                float damage = gearReady
                    ? MathUtils.clamp(10f + impactSpeed * 0.9f, 10f, 28f)
                    : MathUtils.clamp(28f + impactSpeed * 1.15f, 28f, 58f);
                applyAircraftImpactDamage(player, collisionPoint, groundNormal, damage);
                if (!gearReady) {
                    // A belly/wing-first touchdown scrapes both wing roots; the
                    // local scorch marks and component damage remain after the slide.
                    float wingScrape = damage / 96f;
                    player.leftWingDamage = MathUtils.clamp(player.leftWingDamage + wingScrape, 0f, 1f);
                    player.rightWingDamage = MathUtils.clamp(player.rightWingDamage + wingScrape, 0f, 1f);
                    player.addDamageMark(new Vector3(-3.15f, -0.26f, 0.55f), Vector3.Y, 0.58f);
                    player.addDamageMark(new Vector3(3.15f, -0.26f, 0.55f), Vector3.Y, 0.58f);
                    if (Math.abs(forward.dot(groundNormal)) > 0.48f) {
                        player.tailDamage = MathUtils.clamp(player.tailDamage + damage / 170f, 0f, 1f);
                    }
                    if (player.leftWingDamage >= 0.88f) shearWing(player, true);
                    if (player.rightWingDamage >= 0.88f) shearWing(player, false);
                    if (player.tailDamage >= 0.92f) shearTail(player);
                }
                playerHealth = Math.max(0f, playerHealth - damage);
                bellyLanding = !gearReady;
                playerLanded = true;
                throttle = Math.min(throttle, 18f);
                pitchRate = 0f;
                showWeaponMessage(gearReady
                    ? "HARD LANDING  /  AIRFRAME DAMAGED"
                    : "BELLY LANDING  /  FUSELAGE SCRAPE DAMAGE");
                sayFrom("OVERLORD", CHATTER_HARD_LANDING);
                if (impactSpeed > 25f || (totalImpactSpeed > 180f && impactSpeed > 15f)
                    || playerHealth <= 0f) {
                    crashPlayer(impactSpeed, collisionPoint);
                    return true;
                }
            }

            float intoSurface = playerVelocity.dot(groundNormal);
            if (intoSurface < 0f) playerVelocity.mulAdd(groundNormal, -intoSurface);
            return false;
        }
        return false;
    }

    private void updateLandingRoll(float delta) {
        boolean takeoffInput = Gdx.input.isKeyPressed(Input.Keys.S);
        if (takeoffInput) throttle = Math.min(80f, throttle + 70f * delta);
        else if (Gdx.input.isKeyPressed(Input.Keys.SHIFT_LEFT)
            || Gdx.input.isKeyPressed(Input.Keys.SHIFT_RIGHT)) throttle = Math.min(80f, throttle + 24f * delta);
        else if (Gdx.input.isKeyPressed(Input.Keys.CONTROL_LEFT)
            || Gdx.input.isKeyPressed(Input.Keys.CONTROL_RIGHT)) throttle = Math.max(14f, throttle - 24f * delta);

        float surfaceBeforeMove = TerrainWorld.surfaceHeightAt(player.position.x, player.position.z);
        TerrainWorld.surfaceNormalAt(player.position.x, player.position.z, groundNormal);
        float normalSpeed = playerVelocity.dot(groundNormal);
        if (normalSpeed < 0f) playerVelocity.mulAdd(groundNormal, -normalSpeed);

        player.getForward(forward);
        float runwayForwardSpeed = playerVelocity.dot(forward);
        // Keep the takeoff attitude shallow: S provides thrust while grounded.
        if (takeoffInput && runwayForwardSpeed > 36f) {
            float noseUp = forward.dot(groundNormal);
            if (noseUp < 0.18f) {
                float rotationRate = MathUtils.clamp((runwayForwardSpeed - 34f) * 0.25f, 4.5f, 11.5f);
                player.orientation.mul(attitudeStep.setFromAxis(Vector3.X, rotationRate * delta)).nor();
                player.getForward(forward);
                runwayForwardSpeed = playerVelocity.dot(forward);
            }
        }

        boolean runwayPower = takeoffInput
            || Gdx.input.isKeyPressed(Input.Keys.SHIFT_LEFT)
            || Gdx.input.isKeyPressed(Input.Keys.SHIFT_RIGHT);
        float enginePush = runwayPower
            ? MathUtils.clamp((throttle * 2.10f - runwayForwardSpeed) * 0.68f, 0f, 56f) : 0f;
        playerVelocity.mulAdd(forward, enginePush * delta);

        float rollingDrag = Gdx.input.isKeyPressed(Input.Keys.SPACE) ? 3.4f
            : (bellyLanding ? 0.22f : 0.095f);
        playerVelocity.scl((float)Math.exp(-rollingDrag * delta));
        float rudderSteering = axis(Input.Keys.E, Input.Keys.Q);
        float aileronSteering = axis(Input.Keys.D, Input.Keys.A);
        float steering = MathUtils.clamp(rudderSteering * 0.78f + aileronSteering * 0.70f, -1f, 1f);
        if (Math.abs(steering) > 0.01f && playerVelocity.len() > 0.8f) {
            float steeringRate = MathUtils.lerp(14f, 36f,
                MathUtils.clamp(playerVelocity.len() / 70f, 0f, 1f));
            player.orientation.mul(attitudeStep.setFromAxis(groundNormal, steering * steeringRate * delta)).nor();
        }

        player.position.mulAdd(playerVelocity, delta);
        float surface = TerrainWorld.surfaceHeightAt(player.position.x, player.position.z);
        player.getForward(forward);
        float aheadSurface = TerrainWorld.surfaceHeightAt(
            player.position.x + forward.x * 7f, player.position.z + forward.z * 7f);
        speed = playerVelocity.len();

        // Let the aircraft leave a sharp edge on its existing momentum. Do not
        // snap it to lower ground or add a strong artificial vertical impulse.
        float stepDown = surfaceBeforeMove - surface;
        float dropAhead = surface - aheadSurface;
        if (!bellyLanding && speed > 32f && (stepDown > 1.25f || dropAhead > 3.0f)) {
            player.position.y = Math.max(player.position.y, surfaceBeforeMove + PLAYER_GROUND_CLEARANCE);
            playerLanded = false;
            blockPitchUntilSReleased = Gdx.input.isKeyPressed(Input.Keys.S);
            showWeaponMessage("RUNWAY EDGE  /  AIRBORNE");
            return;
        }

        player.position.y = surface + PLAYER_GROUND_CLEARANCE;
        if (playerVelocity.len2() < 0.64f) playerVelocity.setZero();
        float noseUpAngle = forward.dot(groundNormal);
        if (takeoffInput && throttle > 43f
            && playerVelocity.len() > 48f && noseUpAngle > 0.045f) {
            playerLanded = false;
            bellyLanding = false;
            playerVelocity.mulAdd(groundNormal, 7.5f);
            player.position.y += 0.55f;
            blockPitchUntilSReleased = takeoffInput && Gdx.input.isKeyPressed(Input.Keys.S);
            showWeaponMessage("LIFTOFF  /  CLIMB AWAY");
            sayFrom("OVERLORD", CHATTER_TAKEOFF);
        }
    }

    private void crashPlayer(float impactSpeed) {
        crashPlayer(impactSpeed, player.position);
    }

    private void crashPlayer(float impactSpeed, Vector3 explosionOrigin) {
        if (playerCrashed) return;
        playerCrashed = true;
        crashImpactSpeed = impactSpeed;
        playerHealth = 0f;
        autopilot = false;
        breakApart(player);
        playerVelocity.setZero();
        cameraShakeIntensity = 0.18f;
        cameraShakeClock += 4f;
        spawnExplosion(explosionOrigin, 1.25f);
        sayFrom("OVERLORD", CHATTER_CRASH);
        if (storyMode && !storyComplete) {
            say("OVERLORD", "The Baron is still out there! Press R to retry. The snacks believe in you.");
        }
        storyBoss = null;
    }

    private void applyAircraftImpactDamage(Aircraft aircraft, Vector3 worldPoint,
                                           Vector3 incomingDirection, float amount) {
        if (aircraft == null || amount <= 0f) return;
        // Hit points are classified in a normalised 16-unit model space so GLB
        // parts and procedural airframes share the same component thresholds.
        float unitScale = aircraft.modelScale * aircraft.modelAsset.glbScale;
        inverseAircraftRotation.idt().rotate(aircraft.orientation).inv();
        localHitPoint.set(worldPoint).sub(aircraft.position)
            .rot(inverseAircraftRotation).scl(1f / unitScale);
        float x = localHitPoint.x, y = localHitPoint.y, z = localHitPoint.z;

        if (Math.abs(x) > 2.0f && z < 5.6f) {
            float componentDamage = amount / 62f;
            if (x < 0f) {
                aircraft.leftWingDamage = MathUtils.clamp(aircraft.leftWingDamage + componentDamage, 0f, 1f);
            } else {
                aircraft.rightWingDamage = MathUtils.clamp(aircraft.rightWingDamage + componentDamage, 0f, 1f);
            }
            if (aircraft == player && componentDamage > 0.05f) {
                if (aircraft.leftWingDamage > 0.55f && aircraft.leftWingDamage < 0.88f && x < 0f) {
                    showWeaponMessage("LEFT WING DAMAGED  /  ROLL RESPONSE LOST");
                } else if (aircraft.rightWingDamage > 0.55f && aircraft.rightWingDamage < 0.88f && x > 0f) {
                    showWeaponMessage("RIGHT WING DAMAGED  /  ROLL RESPONSE LOST");
                }
            }
        } else if (z > 4.2f) {
            aircraft.tailDamage = MathUtils.clamp(aircraft.tailDamage + amount / 64f, 0f, 1f);
            if (aircraft == player && aircraft.tailDamage > 0.55f && aircraft.tailDamage < 0.92f) {
                showWeaponMessage("TAIL DAMAGE  /  PITCH AND YAW DEGRADED");
            }
        } else if (z > 0.6f && Math.abs(x) < 3.0f && y < 1.2f) {
            boolean engineWasCool = aircraft.engineDamage <= 0.5f;
            aircraft.engineDamage = MathUtils.clamp(aircraft.engineDamage + amount / 55f, 0f, 1f);
            aircraft.fuselageDamage = MathUtils.clamp(aircraft.fuselageDamage + amount / 140f, 0f, 1f);
            if (aircraft == player && aircraft.engineDamage > 0.5f) {
                showWeaponMessage(aircraft.engineDamage > 0.75f
                    ? "ENGINE FIRE  /  THRUST FALLING" : "ENGINE HIT  /  SMOKE TRAIL");
            } else if (aircraft != player && engineWasCool && aircraft.engineDamage > 0.5f) {
                sayFrom(callsignOf(aircraft), CHATTER_ENEMY_ENGINE_FIRE);
            }
        } else {
            aircraft.fuselageDamage = MathUtils.clamp(aircraft.fuselageDamage + amount / 120f, 0f, 1f);
        }
        if (aircraft != player && MathUtils.random() < 0.32f) {
            String speaker = callsignOf(aircraft);
            sayFrom(speaker, speaker.equals("BARON 0") ? CHATTER_BARON_HIT : CHATTER_ENEMY_HIT);
        } else if (aircraft == player && MathUtils.random() < 0.30f) {
            sayFrom("OVERLORD", CHATTER_PLAYER_HIT);
        }
        if (aircraft.leftWingDamage >= 0.88f && !aircraft.leftWingDetached) shearWing(aircraft, true);
        if (aircraft.rightWingDamage >= 0.88f && !aircraft.rightWingDetached) shearWing(aircraft, false);
        if (aircraft.tailDamage >= 0.92f && !aircraft.tailDetached) shearTail(aircraft);

        localHitPoint.x = MathUtils.clamp(x, -8.5f, 8.5f);
        localHitPoint.y = MathUtils.clamp(y, -3.6f, 4.2f);
        localHitPoint.z = MathUtils.clamp(z, -8.2f, 8.2f);
        if (!aircraft.modelAsset.glb) localHitPoint.scl(aircraft.modelAsset.glbScale);
        localHitNormal.set(incomingDirection).scl(-1f).rot(inverseAircraftRotation);
        if (localHitNormal.len2() < 0.0001f) localHitNormal.set(0f, 1f, 0f);
        else localHitNormal.nor();

        float markSize = MathUtils.clamp(0.26f + amount * 0.0036f, 0.26f, 0.72f);
        aircraft.addDamageMark(localHitPoint, localHitNormal, markSize);
    }

    private void shearWing(Aircraft aircraft, boolean left) {
        if (left) {
            aircraft.leftWingDamage = 1f;
            if (aircraft.leftWingDetached) return;
            aircraft.detachWing(true);
        } else {
            aircraft.rightWingDamage = 1f;
            if (aircraft.rightWingDetached) return;
            aircraft.detachWing(false);
        }
        AircraftModel asset = aircraft.modelAsset;
        if (asset.glb) {
            spawnPartDebris(aircraft, left ? asset.glbWingLeft : asset.glbWingRight,
                new Vector3(left ? -3.4f : 3.4f, 0.6f, 0.8f), true);
        }
        if (aircraft == player) {
            showWeaponMessage(left ? "LEFT WING SHEARED OFF  /  CONTROLS FAILING"
                : "RIGHT WING SHEARED OFF  /  CONTROLS FAILING");
            if (aircraft.leftWingDetached && aircraft.rightWingDetached && !playerCrashed) crashPlayer(0f);
        } else {
            sayFrom(callsignOf(aircraft), CHATTER_ENEMY_WING_LOST);
        }
    }

    private void shearTail(Aircraft aircraft) {
        aircraft.tailDamage = 1f;
        if (aircraft.tailDetached) return;
        aircraft.detachTail();
        if (aircraft.modelAsset.glb) {
            spawnPartDebris(aircraft, aircraft.modelAsset.glbTail, new Vector3(0f, 1.2f, 5.6f), true);
        }
        if (aircraft == player) showWeaponMessage("TAIL SECTION LOST  /  STABILITY FAILING");
        else sayFrom(callsignOf(aircraft), CHATTER_ENEMY_TAIL_LOST);
    }

    private void velocityOfAircraft(Aircraft aircraft, Vector3 out) {
        if (aircraft == player) {
            out.set(playerVelocity);
            return;
        }
        out.setZero();
        for (Enemy enemy : enemies) {
            if (enemy.aircraft == aircraft) { out.set(enemy.velocity); return; }
        }
    }

    private void spawnPartDebris(Aircraft aircraft, Model partModel, Vector3 localPush, boolean burning) {
        if (partModel == null) return;
        Vector3 baseVelocity = new Vector3();
        velocityOfAircraft(aircraft, baseVelocity);
        float s = aircraft.modelScale * aircraft.modelAsset.glbScale;
        Vector3 push = new Vector3(localPush).scl(7.5f)
            .add(MathUtils.random(-5f, 5f), MathUtils.random(1f, 7f), MathUtils.random(-5f, 5f));
        push.rot(new Matrix4().set(aircraft.orientation));
        Vector3 velocity = new Vector3(baseVelocity).scl(0.84f).add(push);
        Vector3 spawn = new Vector3(aircraft.position).add(0f, 0.4f, 0f);
        debrisPieces.add(new DebrisPiece(partModel, spawn, velocity, aircraft.orientation, s, burning));
        while (debrisPieces.size() > 24) debrisPieces.remove(0);
        cameraShakeIntensity = Math.max(cameraShakeIntensity, 0.24f);
    }

    private void breakApart(Aircraft aircraft) {
        if (aircraft.destroyedVisual) return;
        AircraftModel asset = aircraft.modelAsset;
        if (asset.glb) {
            if (!aircraft.leftWingDetached) spawnPartDebris(aircraft, asset.glbWingLeft, new Vector3(-3.5f, 0.7f, 0.6f), true);
            if (!aircraft.rightWingDetached) spawnPartDebris(aircraft, asset.glbWingRight, new Vector3(3.5f, 0.7f, 0.6f), true);
            if (!aircraft.tailDetached) spawnPartDebris(aircraft, asset.glbTail, new Vector3(0f, 1.4f, 6.0f), true);
            spawnPartDebris(aircraft, asset.glbBody, new Vector3(0f, 0.6f, 0f), true);
        }
        aircraft.destroyedVisual = true;
    }

    private void updateDebris(float delta) {
        Iterator<DebrisPiece> iterator = debrisPieces.iterator();
        while (iterator.hasNext()) {
            DebrisPiece piece = iterator.next();
            piece.life -= delta;
            piece.velocity.y -= 16f * delta;
            piece.velocity.scl((float)Math.exp(-0.12f * delta));
            piece.position.mulAdd(piece.velocity, delta);
            piece.orientation.mul(attitudeStep.setFromAxis(piece.spinAxis, piece.spinSpeed * delta)).nor();
            piece.smokeTimer -= delta;
            if (piece.burning && piece.smokeTimer <= 0f) {
                piece.smokeTimer = 0.07f + MathUtils.random(0.05f);
                Vector3 drift = new Vector3(piece.velocity).scl(0.14f)
                    .add(MathUtils.random(-2f, 2f), MathUtils.random(0.5f, 3f), MathUtils.random(-2f, 2f));
                explosionParticles.add(new ExplosionParticle(piece.position, drift, explosionSmokeModel,
                    1.5f + MathUtils.random(0.6f), 1.5f + MathUtils.random(0.9f), 0.3f, 1));
                if (MathUtils.random() < 0.7f) {
                    explosionParticles.add(new ExplosionParticle(piece.position, new Vector3(drift).scl(0.5f),
                        explosionFireModel, 0.28f + MathUtils.random(0.2f), 1.2f + MathUtils.random(0.8f), 0f, 0));
                }
                while (explosionParticles.size() > MAX_PARTICLES) explosionParticles.remove(0);
            }
            float ground = TerrainWorld.surfaceHeightAt(piece.position.x, piece.position.z);
            if (piece.position.y < ground + 0.8f) {
                spawnExplosion(piece.position, 0.42f);
                iterator.remove();
                continue;
            }
            if (piece.life <= 0f) iterator.remove();
        }
    }

    private void updateAircraftDamage(float delta) {
        if (player != null && !playerCrashed && !player.destroyedVisual) {
            updateOneAircraftDamage(player, playerVelocity, delta);
        }
        for (Enemy enemy : enemies) {
            if (enemy.active && !enemy.aircraft.destroyedVisual) {
                updateOneAircraftDamage(enemy.aircraft, enemy.velocity, delta);
            }
        }
    }

    private void updateOneAircraftDamage(Aircraft aircraft, Vector3 velocity, float delta) {
        float heavyWing = Math.max(aircraft.leftWingDamage, aircraft.rightWingDamage);
        float smoke = Math.max(aircraft.engineDamage > 0.35f ? aircraft.engineDamage : 0f,
            heavyWing > 0.7f || aircraft.tailDamage > 0.8f ? 0.85f : 0f);
        if (aircraft.tailDetached || aircraft.leftWingDetached || aircraft.rightWingDetached) {
            smoke = Math.max(smoke, 0.95f);
        }
        if (smoke <= 0f) { aircraft.damageSmokeTimer = 0f; return; }
        aircraft.damageSmokeTimer -= delta;
        if (aircraft.damageSmokeTimer > 0f) return;
        aircraft.damageSmokeTimer = MathUtils.lerp(0.14f, 0.045f, smoke);
        aircraft.getOrientation(aircraftRotation);
        float s = aircraft.modelScale * aircraft.modelAsset.glbScale;
        Vector3 offset = new Vector3(MathUtils.random(-0.5f, 0.5f), 0.15f + MathUtils.random(-0.3f, 0.3f), 6.6f)
            .scl(s).rot(aircraftRotation);
        Vector3 smokeOrigin = new Vector3(aircraft.position).add(offset);
        Vector3 drift = new Vector3(velocity).scl(0.22f)
            .add(MathUtils.random(-2.2f, 2.2f), MathUtils.random(0.8f, 3.4f), MathUtils.random(-2.2f, 2.2f));
        explosionParticles.add(new ExplosionParticle(smokeOrigin, drift, explosionSmokeModel,
            1.5f + MathUtils.random(0.7f), (1.1f + MathUtils.random(0.7f)) * Math.max(0.6f, s), 0.4f, 1));
        if (smoke > 0.68f) {
            Vector3 flameOffset = new Vector3(0f, 0.1f, 4.6f).scl(s).rot(aircraftRotation);
            Vector3 flameOrigin = new Vector3(aircraft.position).add(flameOffset);
            Vector3 flameDrift = new Vector3(velocity).scl(0.32f)
                .add(MathUtils.random(-1.5f, 1.5f), MathUtils.random(0f, 2.5f), MathUtils.random(-1.5f, 1.5f));
            explosionParticles.add(new ExplosionParticle(flameOrigin, flameDrift, explosionFireModel,
                0.26f + MathUtils.random(0.18f), (0.95f + MathUtils.random(0.7f)) * Math.max(0.55f, s), 0f, 0));
        }
        while (explosionParticles.size() > MAX_PARTICLES) explosionParticles.remove(0);
    }

    private int registerChain() {
        chain = chainTimer > 0f ? chain + 1 : 1;
        chainTimer = CHAIN_WINDOW_SECONDS;
        return Math.min(chain, MAX_CHAIN);
    }

    private void spawnExplosion(Vector3 origin, float scale) {
        // One expanding fireball, then smoke, fragments and hot sparks.
        explosionParticles.add(new ExplosionParticle(origin, new Vector3(0f, 2.5f, 0f),
            explosionFireModel, 0.68f, 7.2f * scale, 0f, 0));
        explosionParticles.add(new ExplosionParticle(origin, new Vector3(0f, 1.2f, 0f),
            explosionRingModel, 0.55f, 2.6f * scale, 0f, 4));
        for (int i = 0; i < 7; i++) {
            Vector3 kick = new Vector3(MathUtils.random(-5f, 5f), MathUtils.random(2f, 9f),
                MathUtils.random(-5f, 5f));
            explosionParticles.add(new ExplosionParticle(origin, kick, explosionFireModel,
                0.30f + MathUtils.random(0.20f), 1.8f * scale, 0f, 0));
        }
        for (int i = 0; i < 11; i++) {
            Vector3 drift = new Vector3(MathUtils.random(-13f, 13f), MathUtils.random(7f, 19f),
                MathUtils.random(-13f, 13f));
            explosionParticles.add(new ExplosionParticle(origin, drift, explosionSmokeModel,
                1.7f + MathUtils.random(0.9f), MathUtils.random(2.2f, 4.4f) * scale, 0.8f, 1));
        }
        for (int i = 0; i < 16; i++) {
            Vector3 burst = new Vector3(MathUtils.random(-1f, 1f), MathUtils.random(-0.2f, 1f),
                MathUtils.random(-1f, 1f)).nor().scl(MathUtils.random(18f, 64f));
            explosionParticles.add(new ExplosionParticle(origin, burst, explosionDebrisModel,
                1.0f + MathUtils.random(1.0f), MathUtils.random(0.35f, 0.85f) * scale, 21f, 2));
        }
        for (int i = 0; i < 22; i++) {
            Vector3 burst = new Vector3(MathUtils.random(-1f, 1f), MathUtils.random(-0.4f, 1f),
                MathUtils.random(-1f, 1f)).nor().scl(MathUtils.random(30f, 92f));
            explosionParticles.add(new ExplosionParticle(origin, burst, explosionSparkModel,
                0.28f + MathUtils.random(0.48f), 0.45f * scale, 8f, 3));
        }
        while (explosionParticles.size() > 240) explosionParticles.remove(0);
    }

    private void updateExplosions(float delta) {
        Iterator<ExplosionParticle> iterator = explosionParticles.iterator();
        while (iterator.hasNext()) {
            ExplosionParticle particle = iterator.next();
            particle.age += delta;
            if (particle.age >= particle.life) {
                iterator.remove();
                continue;
            }
            particle.position.mulAdd(particle.velocity, delta);
            particle.velocity.y -= particle.gravity * delta;
            particle.velocity.scl((float)Math.exp(-0.18f * delta));
            float progress = particle.age / particle.life;
            float fade = 1f - progress;
            float size = particle.baseSize;
            if (particle.kind == 0) {
                size *= 0.22f + 1.9f * (float)Math.sin(Math.PI * progress);
                setParticleOpacity(particle, 0.92f * fade);
            } else if (particle.kind == 1) {
                size *= 0.72f + progress * 1.55f;
                setParticleOpacity(particle, 0.62f * fade);
            } else if (particle.kind == 3) {
                size *= 0.35f + fade * 0.65f;
                setParticleOpacity(particle, 0.95f * fade);
            } else if (particle.kind == 4) {
                size *= 0.35f + 5.2f * progress;
                setParticleOpacity(particle, 0.88f * fade * fade);
            }
            if (particle.kind == 0 || particle.kind == 1 || particle.kind == 4) {
                billboardFacing.set(camera.direction).scl(-1f).nor();
                particle.orientation.setFromCross(Vector3.Z, billboardFacing);
                particle.instance.transform.idt().translate(particle.position)
                    .rotate(particle.orientation).rotate(Vector3.Z, particle.spriteRotation)
                    .scale(size, size, 1f);
            } else if (particle.kind == 3) {
                particle.instance.transform.idt().translate(particle.position)
                    .rotate(particle.orientation).scale(size, size * 1.8f, size);
            } else {
                particle.instance.transform.idt().translate(particle.position)
                    .rotate(particle.orientation).scale(size, size, size);
            }
        }
        updateDebris(delta);
    }

    private void setParticleOpacity(ExplosionParticle particle, float opacity) {
        BlendingAttribute blend = (BlendingAttribute) particle.instance.materials.get(0)
            .get(BlendingAttribute.Type);
        if (blend != null) blend.opacity = MathUtils.clamp(opacity, 0f, 1f);
    }

    private void updateVaporEffects(float delta) {
        Iterator<VaporParticle> iterator = vaporParticles.iterator();
        while (iterator.hasNext()) {
            VaporParticle particle = iterator.next();
            particle.life -= delta;
            particle.position.mulAdd(particle.drift, delta);
            if (particle.life <= 0f) { iterator.remove(); continue; }
            float fade = MathUtils.clamp(particle.life / particle.maxLife, 0f, 1f);
            BlendingAttribute blend = (BlendingAttribute) particle.instance.materials.get(0)
                .get(BlendingAttribute.Type);
            if (blend != null) blend.opacity = particle.opacity * fade;
            particle.instance.transform.idt().translate(particle.position)
                .rotate(particle.orientation).scale(1.05f, 0.30f + 0.95f * fade, 1.05f);
        }
        if (playerCrashed) return;
        airVelocity.set(playerVelocity).sub(wind);
        float airspeed = airVelocity.len();
        currentMach = airspeed / speedOfSoundAtAltitude(player.position.y);
        player.getOrientation(aircraftRotation);
        inverseAircraftRotation.set(aircraftRotation).inv();
        localAir.set(airVelocity).rot(inverseAircraftRotation);
        float forwardAir = Math.max(1f, -localAir.z);
        float angleOfAttack = Math.abs(MathUtils.atan2(-localAir.y, forwardAir));

        // Condensation starts at moderate speed and also appears under higher
        // angle of attack and turning loads.
        float transonicCondensation = MathUtils.clamp(1f - Math.abs(currentMach - 1.0f) / 0.23f, 0f, 1f);
        float highGCondensation = MathUtils.clamp((gLoad - 3.0f) / 4.0f, 0f, 1f);
        float aoaCondensation = MathUtils.clamp((angleOfAttack - 0.10f) / 0.16f, 0f, 1f)
            * MathUtils.clamp(airspeed / 130f, 0f, 1f);
        vaporConeStrength = Math.max(transonicCondensation,
            Math.max(highGCondensation * 0.48f, aoaCondensation * 0.42f));
        float condensation = Math.max(transonicCondensation,
            Math.max(highGCondensation * 0.36f, aoaCondensation * 0.55f));
        if (condensation < 0.06f || airspeed < 65f) { vaporSpawnAccumulator = 0f; return; }

        vaporDirection.set(airVelocity).nor();
        vaporSpawnAccumulator += delta * (1.5f + 8f * condensation);
        while (vaporSpawnAccumulator >= 1f) {
            vaporSpawnAccumulator -= 1f;
            for (int side = -1; side <= 1; side += 2) {
                for (int section = 0; section < 2; section++) {
                    float span = player.modelAsset.wingSpan * (section == 0 ? 0.39f : 0.31f);
                    float aft = section == 0 ? 1.15f : 0.05f;
                    vaporSpawnOffset.set(side * span, 0.05f, aft)
                        .scl(player.modelScale).rot(aircraftRotation);
                    Vector3 spawn = new Vector3(player.position).add(vaporSpawnOffset);
                    Vector3 drift = new Vector3(wind).scl(0.06f)
                        .mulAdd(vaporDirection, -3.8f - section * 1.2f);
                    vaporParticles.add(new VaporParticle(spawn, vaporDirection, drift,
                        0.24f + 0.52f * condensation));
                }
            }
            while (vaporParticles.size() > 180) vaporParticles.remove(0);
        }
    }

    private void respawnEnemy(Enemy enemy) {
        if (enemy.boss) return;
        player.getOrientation(aircraftRotation);
        player.getForward(forward);
        right.set(Vector3.X).rot(aircraftRotation).nor();
        float distance = MathUtils.random(650f, 1050f);
        float lateral = MathUtils.random(-240f, 240f);
        float altitude = MathUtils.random(-65f, 75f);
        desired.set(player.position).mulAdd(forward, distance).mulAdd(right, lateral);
        desired.y = Math.min(WORLD_CEILING - 25f,
            Math.max(player.position.y + altitude, TerrainWorld.heightAt(desired.x, desired.z) + 52f));
        if (playerAboveClouds()) desired.y = Math.min(desired.y, CLOUD_TOP_ALTITUDE - 140f);
        enemy.modelIndex = (enemy.modelIndex + 1) % enemyAircraftModels.length;
        enemy.aircraft.changeModel(enemyAircraftModels[enemy.modelIndex], enemyAircraftProfiles[enemy.modelIndex]);
        enemy.aircraft.position.set(desired);
        enemy.initialize(player.position);
        enemy.health = 100f;
        enemy.fireTimer = 0.8f + MathUtils.random(0.8f);
        enemy.extendTimer = 0f;
        enemy.respawnTimer = 0f;
        enemy.stalled = false;
        enemy.active = true;
    }

    private float axis(int positive, int negative) {
        return (Gdx.input.isKeyPressed(positive) ? 1f : 0f)
            - (Gdx.input.isKeyPressed(negative) ? 1f : 0f);
    }

    private void fireGun() {
        player.getForward(forward);
        player.getOrientation(aircraftRotation);

        // A gentle convergence assist helps maintain a proper lead at range.
        // It only engages when the selected target is already near the nose;
        // it does not turn the gunsight into an off-axis auto-aim weapon.
        Vector3 firingDirection = new Vector3(forward);
        Enemy aimTarget = selectedTarget();
        if (selectedRemotePilot != null && selectedRemotePilot.secondsSinceUpdate < 8f
            && selectedRemotePilot.health > 0f
            && player.position.dst(selectedRemotePilot.aircraft.position) < 14000f
            && calculateRemoteGunAimPoint(selectedRemotePilot)) {
            gunAimRelativePosition.set(gunAimPoint).sub(player.position);
            if (gunAimRelativePosition.len2() > 0.01f) {
                gunAimRelativePosition.nor();
                float alignment = forward.dot(gunAimRelativePosition);
                float assist = MathUtils.clamp((alignment - 0.56f) / 0.38f, 0f, 1f) * 0.42f;
                firingDirection.lerp(gunAimRelativePosition, assist).nor();
            }
        } else if (aimTarget != null && aimTarget.active
            && player.position.dst(aimTarget.aircraft.position) < 12000f
            && calculateGunAimPoint(aimTarget)) {
            gunAimRelativePosition.set(gunAimPoint).sub(player.position);
            if (gunAimRelativePosition.len2() > 0.01f) {
                gunAimRelativePosition.nor();
                float alignment = forward.dot(gunAimRelativePosition);
                float assist = MathUtils.clamp((alignment - 0.65f) / 0.35f, 0f, 1f) * 0.34f;
                firingDirection.lerp(gunAimRelativePosition, assist).nor();
            }
        }

        multiplayerNetworkOrigin.set(player.position).mulAdd(firingDirection, 4.0f);
        multiplayerNetworkDirection.set(firingDirection);
        sendMultiplayerFire("gun", multiplayerNetworkOrigin, multiplayerNetworkDirection, null);
        Vector3 shotVelocity = new Vector3(firingDirection).scl(GUN_MUZZLE_SPEED)
            .mulAdd(playerVelocity, 0.78f);

        if (player.stats == AircraftStats.P40) {
            float[] gunStations = {-1.80f, -1.25f, -0.70f, 0.70f, 1.25f, 1.80f};
            for (float station : gunStations) {
                Vector3 origin = new Vector3(station, -0.14f, -1.25f)
                    .scl(player.modelScale).rot(aircraftRotation).add(player.position);
                projectiles.add(new Projectile(origin, new Vector3(shotVelocity),
                    true, 1.20f, null, false));
                spawnMuzzleFlash(origin, 0.42f);
            }
            return;
        }

        Vector3 origin = new Vector3(-0.48f, 0.23f, -5.45f)
            .scl(player.modelScale).rot(aircraftRotation).add(player.position);
        projectiles.add(new Projectile(origin, shotVelocity, true,
            7f * player.stats.airToAir * (overdriveTimer > 0f ? 2.2f : 1f), null, false));
        spawnMuzzleFlash(origin, 1.05f);
    }

    private void spawnMuzzleFlash(Vector3 origin, float scale) {
        Vector3 drift = new Vector3(playerVelocity).scl(0.12f);
        explosionParticles.add(new ExplosionParticle(origin, drift,
            explosionFireModel, 0.105f, scale, 0f, 0));
        while (explosionParticles.size() > 240) explosionParticles.remove(0);
    }

    /**
     * Places the cockpit gunsight on the predicted intercept point for the
     * selected hostile. Without a target it defaults to the nose boresight.
     */
    private boolean calculateGunAimPoint(Enemy target) {
        player.getForward(forward);
        gunAimPoint.set(player.position).mulAdd(forward, 260f);
        if (target == null || !target.active) return false;

        gunAimRelativePosition.set(target.aircraft.position).sub(player.position)
            .mulAdd(forward, -3.3f);
        gunAimRelativeVelocity.set(target.velocity).mulAdd(playerVelocity, -0.78f);

        final float gunMuzzleSpeed = GUN_MUZZLE_SPEED;
        float a = gunAimRelativeVelocity.len2() - gunMuzzleSpeed * gunMuzzleSpeed;
        float b = 2f * gunAimRelativePosition.dot(gunAimRelativeVelocity);
        float c = gunAimRelativePosition.len2();
        float discriminant = b * b - 4f * a * c;
        float interceptTime = -1f;

        if (Math.abs(a) < 0.0001f) {
            if (Math.abs(b) > 0.0001f) interceptTime = -c / b;
        } else if (discriminant >= 0f) {
            float root = (float)Math.sqrt(discriminant);
            float t1 = (-b - root) / (2f * a);
            float t2 = (-b + root) / (2f * a);
            if (t1 > 0f) interceptTime = t1;
            if (t2 > 0f && (interceptTime < 0f || t2 < interceptTime)) interceptTime = t2;
        }

        if (interceptTime <= 0f || interceptTime > 6.0f) return false;
        gunAimPoint.set(target.aircraft.position).mulAdd(target.velocity, interceptTime);
        return true;
    }

    private void fireMissile() {
        if (missileCooldown > 0f || !player.stats.armed || player.stats == AircraftStats.P40) return;
        missileCooldown = overdriveTimer > 0f ? 0.55f : MISSILE_COOLDOWN_SECONDS;
        RemotePilot remoteTarget = findRemoteLockTarget();
        Enemy target = remoteTarget == null ? findLockTarget() : null;
        player.getForward(forward);
        Vector3 origin = new Vector3(player.position).mulAdd(forward, 4f);
        Vector3 launchVelocity = new Vector3(forward).scl(250f).mulAdd(playerVelocity, 0.78f);
        Projectile missile = new Projectile(origin, launchVelocity, true,
            58f * player.stats.airToAir, target, true);
        missile.remoteTarget = remoteTarget;
        projectiles.add(missile);
        sendMultiplayerFire("missile", origin, forward, remoteTarget == null ? null : remoteTarget.id);
        showWeaponMessage(remoteTarget != null ? "PILOT LOCK  /  MISSILE AWAY"
            : (target != null ? "LOCKED MISSILE AWAY" : "UNGUIDED MISSILE AWAY"));
        sayFrom("OVERLORD", target != null || remoteTarget != null
            ? CHATTER_MISSILE_LOCKED : CHATTER_MISSILE_FREE);
    }

    private void applyMultiplayerSpawnOffset() {
        if (player == null || multiplayerPlayerId == null || multiplayerPlayerId.isEmpty()) return;
        int hash = multiplayerPlayerId.hashCode() & 0x7fffffff;
        int column = (hash % 9) - 4;
        int row = ((hash / 9) % 9) - 4;
        float x = column * 245f;
        float z = row * 330f;
        float ground = TerrainWorld.surfaceHeightAt(x, z);
        player.position.set(x, Math.max(player.stats.initialAltitude, ground + 420f), z);
        playerVelocity.set(0f, 0f, -speed);
        cameraInitialized = false;
        cameraPositionVelocity.setZero();
    }

    private void showWeaponMessage(String message) {
        weaponMessage = message;
        weaponMessageTimer = 1.6f;
    }

    private static float radioDuration(String text) {
        return MathUtils.clamp(2.6f + text.length() * 0.05f, 3.0f, 6.5f);
    }

    private void say(String speaker, String text) {
        radioQueue.add(new RadioLine(speaker, text, radioDuration(text)));
        while (radioQueue.size > 5) radioQueue.removeIndex(0);
    }

    private void sayFrom(String speaker, String[] pool) {
        if (pool == null || pool.length == 0) return;
        String text = pool[MathUtils.random(pool.length - 1)];
        if (text.equals(radioText) && pool.length > 1) {
            text = pool[(MathUtils.random(pool.length - 2) + 1) % pool.length];
        }
        say(speaker, text);
    }

    private Enemy randomActiveEnemy() {
        Enemy chosen = null;
        int count = 0;
        for (Enemy enemy : enemies) {
            if (!enemy.active || enemy.health <= 0f) continue;
            count++;
            if (MathUtils.random(count - 1) == 0) chosen = enemy;
        }
        return chosen;
    }

    private String callsignOf(Aircraft aircraft) {
        for (Enemy enemy : enemies) {
            if (enemy.aircraft == aircraft) return enemy.callsign;
        }
        return "BANDIT";
    }

    private void updateRadio(float delta) {
        if (radioTimer > 0f) radioTimer -= delta;
        if (radioTimer <= 0f && radioQueue.size > 0) {
            RadioLine next = radioQueue.removeIndex(0);
            radioSpeaker = next.speaker;
            radioText = next.text;
            radioTimer = next.seconds;
        }
        if (!started || playerCrashed || (openWorld != null && openWorld.isOnFoot())) return;
        ambientRadioTimer -= delta;
        if (ambientRadioTimer > 0f) return;
        ambientRadioTimer = MathUtils.random(9f, 17f);
        Enemy enemy = randomActiveEnemy();
        if (enemy != null && MathUtils.random() < 0.74f) sayFrom(enemy.callsign, CHATTER_AMBIENT_ENEMY);
        else sayFrom("OVERLORD", CHATTER_AMBIENT_CONTROL);
    }

    private void drawRadioBackdrop(float width, float height) {
        if (radioTimer <= 0f || radioText.isEmpty()) return;
        float boxW = Math.min(700f, width - 40f);
        float boxY = height * 0.20f;
        shapes.setColor(0.03f, 0.05f, 0.07f, 0.70f);
        shapes.rect(width * 0.5f - boxW * 0.5f, boxY, boxW, 72f);
        if (radioSpeaker.equals("OVERLORD")) shapes.setColor(0.30f, 0.80f, 1f, 0.95f);
        else shapes.setColor(1f, 0.60f, 0.24f, 0.95f);
        shapes.rect(width * 0.5f - boxW * 0.5f, boxY, 4f, 72f);
    }

    private void drawRadio(float width, float height) {
        if (radioTimer <= 0f || radioText.isEmpty()) return;
        boolean friendly = radioSpeaker.equals("OVERLORD");
        float boxW = Math.min(700f, width - 40f);
        float boxY = height * 0.20f;
        float x = width * 0.5f - boxW * 0.5f + 16f;
        float previousScale = font.getData().scaleX;
        font.getData().setScale(0.90f);
        font.setColor(friendly ? new Color(0.55f, 0.88f, 1f, 0.98f) : new Color(1f, 0.72f, 0.34f, 0.98f));
        font.draw(spriteBatch, "RADIO  /  " + radioSpeaker, x, boxY + 57f);
        font.setColor(new Color(0.96f, 0.95f, 0.90f, 1f));
        font.draw(spriteBatch, "\"" + radioText + "\"", x, boxY + 42f, boxW - 30f, Align.left, true);
        font.getData().setScale(previousScale);
    }

    private Enemy selectedTarget() {
        if (selectedTarget == null || !selectedTarget.active || !enemies.contains(selectedTarget)) {
            selectedTarget = null;
            for (Enemy enemy : enemies) {
                if (enemy.active) { selectedTarget = enemy; break; }
            }
        }
        return selectedTarget;
    }

    private void cycleRemoteTarget() {
        List<RemotePilot> available = new ArrayList<>();
        for (RemotePilot pilot : remotePilots.values()) {
            if (pilot.secondsSinceUpdate < 8f && pilot.health > 0f) available.add(pilot);
        }
        if (available.isEmpty()) {
            selectedRemotePilot = null;
            cycleTarget();
            return;
        }
        available.sort((a, b) -> Float.compare(
            player.position.dst2(a.aircraft.position), player.position.dst2(b.aircraft.position)));
        int current = available.indexOf(selectedRemotePilot);
        selectedRemotePilot = available.get((current + 1 + available.size()) % available.size());
        remoteMissileLockTimer = 0f;
        missileLockRemote = null;
        showWeaponMessage("PILOT TARGET  /  " + selectedRemotePilot.name);
    }

    private void cycleTarget() {
        selectedRemotePilot = null;
        missileLockRemote = null;
        remoteMissileLockTimer = 0f;
        if (activeEnemyCount() == 0) { selectedTarget = null; return; }
        int current = enemies.indexOf(selectedTarget());
        for (int offset = 1; offset <= enemies.size(); offset++) {
            Enemy candidate = enemies.get((current + offset + enemies.size()) % enemies.size());
            if (candidate.active) { selectedTarget = candidate; break; }
        }
        missileLockTarget = null;
        missileLockTimer = 0f;
    }

    private int activeCramCount() {
        int count = 0;
        for (CramBattery battery : cramBatteries) if (battery.active) count++;
        return count;
    }

    private int activeEnemyCount() {
        int count = 0;
        for (Enemy enemy : enemies) if (enemy.active) count++;
        return count;
    }

    private Enemy findLockCandidate() {
        Enemy target = selectedTarget();
        if (target == null || !target.active) return null;
        if (playerAboveClouds()) return null;
        player.getForward(forward);
        Vector3 toTarget = new Vector3(target.aircraft.position).sub(player.position);
        float distance = toTarget.len();
        if (distance < 1f || distance > MISSILE_LOCK_RANGE) return null;
        return toTarget.scl(1f / distance).dot(forward) >= MISSILE_LOCK_DOT ? target : null;
    }

    private void updateMissileLock(float delta) {
        Enemy candidate = findLockCandidate();
        if (candidate != missileLockTarget) {
            missileLockTarget = candidate;
            missileLockTimer = 0f;
        }
        if (candidate != null) missileLockTimer = Math.min(MISSILE_LOCK_SECONDS, missileLockTimer + delta);
        else missileLockTimer = 0f;

        RemotePilot remoteCandidate = findRemoteLockCandidate();
        if (remoteCandidate != missileLockRemote) {
            missileLockRemote = remoteCandidate;
            remoteMissileLockTimer = 0f;
        }
        if (remoteCandidate != null) {
            remoteMissileLockTimer = Math.min(MISSILE_LOCK_SECONDS, remoteMissileLockTimer + delta);
        } else remoteMissileLockTimer = 0f;
    }

    private RemotePilot findRemoteLockCandidate() {
        RemotePilot pilot = selectedRemotePilot;
        if (!multiplayerMode || pilot == null || pilot.secondsSinceUpdate > 8f || pilot.health <= 0f) return null;
        player.getForward(forward);
        Vector3 toTarget = new Vector3(pilot.aircraft.position).sub(player.position);
        float distance = toTarget.len();
        if (distance < 1f || distance > MISSILE_LOCK_RANGE * 1.55f) return null;
        return toTarget.scl(1f / distance).dot(forward) >= 0.66f ? pilot : null;
    }

    private RemotePilot findRemoteLockTarget() {
        return missileLockRemote != null && remoteMissileLockTimer >= MISSILE_LOCK_SECONDS
            && findRemoteLockCandidate() == missileLockRemote ? missileLockRemote : null;
    }

    private boolean calculateRemoteGunAimPoint(RemotePilot pilot) {
        Vector3 relativePosition = new Vector3(pilot.aircraft.position).sub(player.position);
        Vector3 relativeVelocity = new Vector3(pilot.velocity).mulAdd(playerVelocity, -0.78f);
        float a = relativeVelocity.len2() - GUN_MUZZLE_SPEED * GUN_MUZZLE_SPEED;
        float b = 2f * relativePosition.dot(relativeVelocity);
        float c = relativePosition.len2();
        float discriminant = b * b - 4f * a * c;
        float time = -1f;
        if (Math.abs(a) < 0.0001f) {
            if (Math.abs(b) > 0.0001f) time = -c / b;
        } else if (discriminant >= 0f) {
            float root = (float)Math.sqrt(discriminant);
            float t1 = (-b - root) / (2f * a);
            float t2 = (-b + root) / (2f * a);
            if (t1 > 0f) time = t1;
            if (t2 > 0f && (time < 0f || t2 < time)) time = t2;
        }
        if (time <= 0f || time > 12f) return false;
        gunAimPoint.set(pilot.aircraft.position).mulAdd(pilot.velocity, time);
        return true;
    }

    private Enemy findLockTarget() {
        return missileLockTarget != null && missileLockTimer >= MISSILE_LOCK_SECONDS
            && findLockCandidate() == missileLockTarget ? missileLockTarget : null;
    }

    private void updateEnemies(float delta) {
        for (Enemy enemy : enemies) {
            if (!enemy.active) {
                enemy.respawnTimer -= delta;
                if (enemy.respawnTimer <= 0f) respawnEnemy(enemy);
                continue;
            }
            Aircraft aircraft = enemy.aircraft;
            enemy.extendTimer = Math.max(0f, enemy.extendTimer - delta);
            if (!enemy.taunted && aircraft.position.dst2(player.position) < 850f * 850f) {
                enemy.taunted = true;
                if (MathUtils.random() < 0.7f) sayFrom(enemy.callsign, CHATTER_ENEMY_OPENING);
            }
            if (enemy.boss) {
                enemy.tauntTimer -= delta;
                if (enemy.tauntTimer <= 0f) {
                    enemy.tauntTimer = 8f + MathUtils.random(5f);
                    sayFrom(enemy.callsign, CHATTER_BARON);
                }
            }

            // Each fighter alternates between a lead pursuit and a brief
            // straight extension after its firing pass, rather than orbiting.
            enemy.orbitDirection.set(playerVelocity.z, 0f, -playerVelocity.x);
            if (enemy.orbitDirection.len2() < 0.0001f) enemy.orbitDirection.set(Vector3.X);
            enemy.orbitDirection.nor().scl(enemy.orbitSide);
            boolean hiddenByClouds = playerAboveClouds();
            if (hiddenByClouds) {
                aircraft.getOrientation(enemy.orientationMatrix);
                enemy.forward.set(0f, 0f, -1f).rot(enemy.orientationMatrix).nor();
                enemy.targetPoint.set(aircraft.position).mulAdd(enemy.forward, 430f)
                    .mulAdd(enemy.orbitDirection, 115f);
                enemy.targetPoint.y = Math.min(aircraft.position.y, CLOUD_TOP_ALTITUDE - 180f);
                enemy.fireTimer = Math.max(enemy.fireTimer, 0.55f);
            } else if (enemy.extendTimer > 0f) {
                aircraft.getOrientation(enemy.orientationMatrix);
                enemy.forward.set(0f, 0f, -1f).rot(enemy.orientationMatrix).nor();
                float extensionDistance = enemy.tactic == 1 ? 340f : (enemy.tactic == 2 ? 190f : 250f);
                float extensionOffset = enemy.tactic == 1 ? 120f : 38f;
                enemy.targetPoint.set(aircraft.position).mulAdd(enemy.forward, extensionDistance)
                    .mulAdd(enemy.orbitDirection, extensionOffset);
            } else {
                float leadTime = enemy.tactic == 1 ? 1.18f : (enemy.tactic == 2 ? 0.62f : 0.90f);
                float lateralOffset = enemy.tactic == 1 ? 145f : (enemy.tactic == 2 ? -62f : 24f);
                enemy.targetPoint.set(player.position).mulAdd(playerVelocity, leadTime)
                    .mulAdd(enemy.orbitDirection, lateralOffset);
                if (enemy.tactic == 2) {
                    // High-cover fighters stay above the merge and dive in once
                    // they have a clean pass instead of following the player down.
                    enemy.targetPoint.y += 155f + 42f * MathUtils.sin(missionTime * 0.63f + enemy.modelIndex);
                } else if (enemy.tactic == 1) {
                    // Flankers vary their vertical entry so the player has to
                    // check more than one part of the sky.
                    enemy.targetPoint.y += 48f * MathUtils.sin(missionTime * 0.91f + enemy.modelIndex * 1.7f);
                }
            }
            enemy.targetDirection.set(enemy.targetPoint).sub(aircraft.position);
            float distance = enemy.targetDirection.len();
            if (distance < 0.001f) continue;
            enemy.targetDirection.scl(1f / distance);

            // Keep pursuers in a safe, flyable slice of air. Pure lead pursuit
            // could point them steeply down at a low player during close passes.
            float dxToTarget = enemy.targetPoint.x - aircraft.position.x;
            float dzToTarget = enemy.targetPoint.z - aircraft.position.z;
            float horizontalRange = (float)Math.sqrt(dxToTarget * dxToTarget + dzToTarget * dzToTarget);
            float maxDive = horizontalRange * 0.095f;
            enemy.targetPoint.y = Math.max(enemy.targetPoint.y, aircraft.position.y - maxDive);
            float terrainFloor = -Float.MAX_VALUE;
            for (int sample = 1; sample <= 4; sample++) {
                float along = sample * 0.25f;
                float sampleX = MathUtils.lerp(aircraft.position.x, enemy.targetPoint.x, along);
                float sampleZ = MathUtils.lerp(aircraft.position.z, enemy.targetPoint.z, along);
                terrainFloor = Math.max(terrainFloor, TerrainWorld.surfaceHeightAt(sampleX, sampleZ) + 105f);
            }
            enemy.targetPoint.y = Math.max(enemy.targetPoint.y, terrainFloor);
            float currentGround = TerrainWorld.surfaceHeightAt(aircraft.position.x, aircraft.position.z);
            float currentAgl = aircraft.position.y - currentGround;
            if (currentAgl < 125f) {
                enemy.targetPoint.y = Math.max(enemy.targetPoint.y,
                    aircraft.position.y + (125f - currentAgl) * 1.65f + 24f);
            }
            if (currentAgl < 72f) {
                enemy.velocity.y = Math.max(enemy.velocity.y, 8f + (72f - currentAgl) * 0.28f);
            }
            // Rebuild the steering vector after changing the pursuit altitude;
            // otherwise the turn controller would still follow the old dive vector.
            enemy.targetDirection.set(enemy.targetPoint).sub(aircraft.position);
            if (enemy.targetDirection.len2() < 0.0001f) continue;
            enemy.targetDirection.nor();

            aircraft.getOrientation(enemy.orientationMatrix);
            enemy.forward.set(0f, 0f, -1f).rot(enemy.orientationMatrix).nor();

            // Bank toward the desired horizontal course. Lift generated by
            // this bank, not scripted lateral motion, creates the actual turn.
            enemy.horizontalForward.set(enemy.forward.x, 0f, enemy.forward.z);
            enemy.horizontalTarget.set(enemy.targetDirection.x, 0f, enemy.targetDirection.z);
            float turnSign = 0f;
            if (enemy.horizontalForward.len2() > 0.0001f && enemy.horizontalTarget.len2() > 0.0001f) {
                enemy.horizontalForward.nor();
                enemy.horizontalTarget.nor();
                turnSign = enemy.horizontalForward.crs(enemy.horizontalTarget).y;
            }
            if (enemy.forward.dot(enemy.targetDirection) < -0.82f && Math.abs(turnSign) < 0.12f) {
                turnSign = enemy.orbitSide;
            }
            float bankLimit = currentAgl < 170f ? 34f : 58f;
            float commandedBank = MathUtils.clamp(turnSign * 68f * aircraft.stats.mobility,
                -bankLimit, bankLimit);
            enemy.desiredOrientation.setFromCross(localForward, enemy.targetDirection);
            enemy.bankRotation.setFromAxis(Vector3.Z, commandedBank);
            enemy.desiredOrientation.mul(enemy.bankRotation);
            float damageControl = 1f - Math.max(aircraft.leftWingDamage, aircraft.rightWingDamage) * 0.30f
                - aircraft.tailDamage * 0.24f - (aircraft.hasWingDetached() ? 0.42f : 0f)
                - (aircraft.tailDetached ? 0.40f : 0f);
            float turnResponse = (0.64f + Math.min(0.72f, enemy.velocity.len() * 0.008f))
                * aircraft.stats.mobility * aircraft.stats.rollControl
                * MathUtils.clamp(damageControl, 0.45f, 1f);
            aircraft.orientation.slerp(enemy.desiredOrientation, Math.min(1f, turnResponse * delta));
            if (aircraft.hasWingDetached()) {
                float spinDirection = aircraft.leftWingDetached ? -1f : 1f;
                aircraft.orientation.mul(attitudeStep.setFromAxis(Vector3.Z, spinDirection * 115f * delta));
            }
            if (aircraft.tailDetached) {
                aircraft.orientation.mul(attitudeStep.setFromAxis(Vector3.X, 55f * delta));
            }
            aircraft.orientation.nor();

            // Each opponent now has its own flight state. Thrust regulates
            // forward speed; lift turns with the bank; gravity always applies.
            aircraft.getOrientation(enemy.orientationMatrix);
            enemy.inverseOrientationMatrix.set(enemy.orientationMatrix).inv();
            enemy.forward.set(0f, 0f, -1f).rot(enemy.orientationMatrix).nor();
            float forwardSpeed = enemy.velocity.dot(enemy.forward);
            float commandedSpeed = 44f * 2.25f * aircraft.stats.speed
                * (1f - aircraft.engineDamage * 0.25f - (aircraft.hasWingDetached() ? 0.20f : 0f));
            enemy.velocity.mulAdd(enemy.forward,
                MathUtils.clamp((commandedSpeed - forwardSpeed) * 0.55f, -22f, 22f) * delta);

            enemy.airVelocity.set(enemy.velocity).sub(wind);
            float airspeed = enemy.airVelocity.len();
            enemy.localAir.set(enemy.airVelocity).rot(enemy.inverseOrientationMatrix);
            float forwardAir = -enemy.localAir.z;
            float angleOfAttack = MathUtils.atan2(-enemy.localAir.y, Math.max(1f, forwardAir));
            // Add back-pressure in a bank to maintain the vertical component
            // of lift, just as a pilot pulls harder to hold altitude in a turn.
            float bankLiftBias = (1f / Math.max(0.42f,
                MathUtils.cos(commandedBank * MathUtils.degreesToRadians)) - 1f) * 0.10f;
            float effectiveAngleOfAttack = angleOfAttack + bankLiftBias;
            float liftCoefficient = MathUtils.clamp((effectiveAngleOfAttack + 0.10f) * 4.0f, -1.55f, 2.0f);
            if (currentAgl < 115f) liftCoefficient = Math.max(liftCoefficient, 0.42f);
            // Enemy stall penalties are temporarily disabled too, so high-AoA
            // manoeuvres remain predictable while the flight model is tuned.
            enemy.stalled = false;

            enemy.liftDirection.set(Vector3.Y).rot(enemy.orientationMatrix).nor();
            enemy.airflowDirection.set(enemy.airVelocity).nor();
            enemy.liftDirection.mulAdd(enemy.airflowDirection,
                -enemy.liftDirection.dot(enemy.airflowDirection));
            if (enemy.liftDirection.len2() > 0.0001f) enemy.liftDirection.nor();
            float enemyDensity = airDensityFactor(aircraft.position.y);
            float enemyLift = aircraft.stats.liftScale * (aircraft.hasWingDetached() ? 0.55f : 1f);
            enemy.velocity.mulAdd(enemy.liftDirection,
                airspeed * airspeed * 0.00072f * liftCoefficient * enemyLift * enemyDensity * delta);

            float drag = (0.00004f * airspeed * airspeed
                + 0.000052f * airspeed * airspeed * liftCoefficient * liftCoefficient)
                * aircraft.stats.dragScale * enemyDensity;
            enemy.velocity.mulAdd(enemy.airVelocity,
                -drag / Math.max(1f, airspeed) * delta);
            enemy.velocity.y -= 9.81f * delta;

            enemy.right.set(Vector3.X).rot(enemy.orientationMatrix).nor();
            float enemySideSlip = enemy.airVelocity.dot(enemy.right);
            float enemySlipDamping = MathUtils.clamp(0.55f + airspeed * 0.0035f, 0.55f, 1.6f);
            enemy.velocity.mulAdd(enemy.right, -enemySideSlip * enemySlipDamping * delta);

            aircraft.position.mulAdd(enemy.velocity, delta);
            float groundHeight = TerrainWorld.surfaceHeightAt(aircraft.position.x, aircraft.position.z);
            if (aircraft.position.y < groundHeight + 2.8f) {
                aircraft.position.y = groundHeight + 2.8f;
                enemy.health = 0f;
            } else if (aircraft.position.y > WORLD_CEILING + 10f) {
                aircraft.position.y = WORLD_CEILING + 10f;
                enemy.velocity.y = Math.min(0f, enemy.velocity.y);
            }
            enemy.velocity.limit(aircraft.stats.maxVelocity);
            if (aircraft.position.dst2(player.position) > ENEMY_DETECTION_RANGE * ENEMY_DETECTION_RANGE) {
                enemy.active = false;
                enemy.respawnTimer = 0.8f;
                continue;
            }

            enemy.fireTimer -= delta;
            float shotLead = enemy.tactic == 1 ? 0.58f : (enemy.tactic == 2 ? 0.24f : 0.40f);
            enemy.shotDirection.set(player.position).mulAdd(playerVelocity, shotLead)
                .sub(aircraft.position);
            float shotDistance = enemy.shotDirection.len();
            if (shotDistance > 0.001f) {
                enemy.shotDirection.scl(1f / shotDistance);
                float noseAlignment = enemy.forward.dot(enemy.shotDirection);
                float firingRange = enemy.tactic == 1 ? 205f : (enemy.tactic == 2 ? 138f : 170f);
                float firingAlignment = enemy.tactic == 1 ? 0.78f : (enemy.tactic == 2 ? 0.91f : 0.86f);
                if (!hiddenByClouds && shotDistance < firingRange
                    && noseAlignment > firingAlignment && enemy.fireTimer <= 0f) {
                    Vector3 origin = new Vector3(aircraft.position).mulAdd(enemy.forward, 3.5f);
                    float muzzleSpeed = enemy.tactic == 1 ? 355f : (enemy.tactic == 2 ? 290f : 330f);
                    float damage = enemy.tactic == 1 ? 5.6f : (enemy.tactic == 2 ? 8.2f : 7f);
                    if (enemy.boss) damage *= 1.18f;
                    Vector3 shotVelocity = new Vector3(enemy.shotDirection).scl(muzzleSpeed)
                        .mulAdd(enemy.velocity, 0.68f);
                    projectiles.add(new Projectile(origin, shotVelocity, false, damage, null, false));
                    enemy.fireTimer = (enemy.tactic == 1
                        ? 0.76f + MathUtils.random(0.32f)
                        : (enemy.tactic == 2 ? 1.48f + MathUtils.random(0.65f)
                        : 1.08f + MathUtils.random(0.72f))) * (enemy.boss ? 0.80f : 1f);
                    enemy.extendTimer = enemy.tactic == 2
                        ? 3.6f + MathUtils.random(1.1f)
                        : 2.55f + MathUtils.random(1.0f);
                    if (MathUtils.random() < 0.18f) sayFrom(enemy.callsign, CHATTER_ENEMY_FIRING);
                }
            }
        }
    }

    private void updateCramBatteries(float delta) {
        if (playerCrashed || playerLanded || playerAboveClouds()) return;
        for (CramBattery battery : cramBatteries) {
            if (!battery.active) continue;
            battery.spinAngle += delta * (battery.burstShots > 0 ? 1760f : 320f);
            battery.cooldown = Math.max(0f, battery.cooldown - delta);
            battery.burstTimer = Math.max(0f, battery.burstTimer - delta);
            battery.flashTimer = Math.max(0f, battery.flashTimer - delta);

            Vector3 muzzle = battery.muzzle.set(battery.position).add(0f, 4.65f, 0f);
            Projectile incomingMissile = null;
            float nearestMissileDistance = 2500f * 2500f;
            for (Projectile candidate : projectiles) {
                if (!candidate.playerOwned || !candidate.missile || candidate.life <= 0f) continue;
                float distance2 = candidate.position.dst2(battery.position);
                if (distance2 < nearestMissileDistance) {
                    nearestMissileDistance = distance2;
                    incomingMissile = candidate;
                }
            }
            battery.targetingMissile = incomingMissile != null;
            if (incomingMissile != null) {
                battery.predicted.set(incomingMissile.position).mulAdd(incomingMissile.velocity, 0.18f);
            } else {
                battery.predicted.set(player.position).mulAdd(playerVelocity, 0.16f);
            }
            battery.aimDirection.set(battery.predicted).sub(muzzle);
            float range = battery.aimDirection.len();
            if (range < 90f || range > 1900f) {
                battery.burstShots = 0;
                continue;
            }
            battery.aimDirection.scl(1f / range);

            boolean blocked = false;
            for (int sample = 1; sample <= 10; sample++) {
                float t = sample / 11f;
                radarContact.set(muzzle).lerp(battery.predicted, t);
                if (radarContact.y < TerrainWorld.surfaceHeightAt(
                    radarContact.x, radarContact.z) + 12f) {
                    blocked = true;
                    break;
                }
            }
            if (blocked) {
                battery.burstShots = 0;
                continue;
            }

            if (battery.burstShots <= 0) {
                if (battery.cooldown > 0f) continue;
                battery.barrelForward.lerp(battery.aimDirection,
                    1f - (float)Math.exp(-4.8f * delta)).nor();
                float alignment = battery.barrelForward.dot(battery.aimDirection);
                if (alignment < 0.992f) continue;
                battery.burstShots = 18;
                battery.burstTimer = 0f;
                battery.cooldown = 1.05f + MathUtils.random(0.25f);
                if (MathUtils.random() < 0.22f) sayFrom("OVERLORD", CHATTER_CRAM_FIRE);
            }

            if (battery.burstTimer <= 0f && battery.burstShots > 0) {
                float spread = 0.0105f + range * 0.0000012f;
                Vector3 shotDirection = new Vector3(battery.barrelForward)
                    .add(MathUtils.random(-spread, spread),
                        MathUtils.random(-spread * 0.65f, spread * 0.65f),
                        MathUtils.random(-spread, spread)).nor();
                Projectile cramRound = new Projectile(new Vector3(muzzle),
                    shotDirection.scl(520f), false, 3.1f, null, false);
                cramRound.cramShot = battery.targetingMissile;
                projectiles.add(cramRound);
                battery.burstShots--;
                battery.burstTimer = 0.055f;
                battery.flashTimer = 0.065f;
            }
        }
    }

    private void updateMissionGuns(float delta) {
        if (!missionOneActive || missionOneComplete || playerCrashed) return;
        for (GroundGun gun : missionGroundGuns) {
            if (!gun.active) continue;
            gun.fireTimer -= delta;
            gun.aimDirection.set(player.position).mulAdd(playerVelocity, 0.28f).sub(gun.position);
            float range = gun.aimDirection.len();
            if (range < 1f) continue;
            gun.aimDirection.scl(1f / range);

            if (range > 1100f || gun.fireTimer > 0f) continue;
            Vector3 muzzle = new Vector3(gun.position).add(0f, 3.2f, 0f)
                .mulAdd(gun.aimDirection, 5.1f);
            boolean blocked = false;
            for (int sample = 1; sample <= 6; sample++) {
                float t = sample / 7f;
                radarContact.set(muzzle).lerp(player.position, t);
                if (radarContact.y < TerrainWorld.surfaceHeightAt(radarContact.x, radarContact.z) + 2.8f) {
                    blocked = true;
                    break;
                }
            }
            if (!blocked) {
                Vector3 shotVelocity = new Vector3(gun.aimDirection).scl(255f)
                    .mulAdd(playerVelocity, 0.22f);
                projectiles.add(new Projectile(muzzle, shotVelocity, false, 6.5f, null, false));
            }
            gun.fireTimer = 1.05f + MathUtils.random(0.55f);
        }
    }

    private void updateProjectiles(float delta) {
        Iterator<Projectile> iterator = projectiles.iterator();
        while (iterator.hasNext()) {
            Projectile projectile = iterator.next();
            if (projectile.remoteVisualOnly) {
                projectile.life -= delta;
                if (projectile.missile && projectile.remoteTarget != null
                    && projectile.remoteTarget.secondsSinceUpdate < 8f) {
                    Vector3 homing = new Vector3(projectile.remoteTarget.aircraft.position)
                        .sub(projectile.position).nor();
                    Vector3 currentDirection = projectile.velocity.nor();
                    Vector3 turnAxis = new Vector3(currentDirection).crs(homing);
                    float angle = (float)Math.acos(MathUtils.clamp(currentDirection.dot(homing), -1f, 1f))
                        * MathUtils.radiansToDegrees;
                    if (turnAxis.len2() > 0.00001f && angle > 0.01f) {
                        currentDirection.rotate(turnAxis.nor(), Math.min(angle, 205f * delta));
                    }
                    projectile.velocity.set(currentDirection).scl(MISSILE_SPEED);
                }
                projectile.previousPosition.set(projectile.position);
                projectile.position.mulAdd(projectile.velocity, delta);
                if (projectile.life <= 0f) iterator.remove();
                continue;
            }
            if (!projectile.playerOwned && playerAboveClouds()) {
                iterator.remove();
                continue;
            }
            projectile.life -= delta;

            if (projectile.missile && projectile.remoteTarget != null
                && projectile.remoteTarget.secondsSinceUpdate < 8f && projectile.remoteTarget.health > 0f) {
                float timeToTarget = Math.min(2.2f,
                    projectile.position.dst(projectile.remoteTarget.aircraft.position) / MISSILE_SPEED * 0.62f);
                Vector3 predictedTarget = new Vector3(projectile.remoteTarget.aircraft.position)
                    .mulAdd(projectile.remoteTarget.velocity, timeToTarget);
                Vector3 homing = predictedTarget.sub(projectile.position).nor();
                Vector3 currentDirection = projectile.velocity.nor();
                Vector3 turnAxis = new Vector3(currentDirection).crs(homing);
                float angle = (float)Math.acos(MathUtils.clamp(currentDirection.dot(homing), -1f, 1f))
                    * MathUtils.radiansToDegrees;
                if (turnAxis.len2() > 0.00001f && angle > 0.01f) {
                    currentDirection.rotate(turnAxis.nor(), Math.min(angle, 235f * delta));
                }
                projectile.velocity.set(currentDirection).scl(MISSILE_SPEED);
            } else if (projectile.missile && projectile.target != null && projectile.target.active) {
                float timeToTarget = Math.min(1.8f, projectile.position.dst(projectile.target.aircraft.position) / MISSILE_SPEED * 0.58f);
                Vector3 predictedTarget = new Vector3(projectile.target.aircraft.position)
                    .mulAdd(projectile.target.velocity, timeToTarget);
                Vector3 homing = predictedTarget.sub(projectile.position).nor();
                Vector3 currentDirection = projectile.velocity.nor();
                Vector3 turnAxis = new Vector3(currentDirection).crs(homing);
                float angle = (float)Math.acos(MathUtils.clamp(currentDirection.dot(homing), -1f, 1f))
                    * MathUtils.radiansToDegrees;
                if (turnAxis.len2() > 0.00001f && angle > 0.01f) {
                    turnAxis.nor();
                    currentDirection.rotate(turnAxis, Math.min(angle, 235f * delta));
                }
                projectile.velocity.set(currentDirection).scl(MISSILE_SPEED);
            } else if (projectile.missile && projectile.target != null) {
                projectile.life = 0f;
            } else if (projectile.missile && projectile.remoteTarget != null
                && (projectile.remoteTarget.health <= 0f || projectile.remoteTarget.secondsSinceUpdate > 8f)) {
                projectile.life = 0f;
            }

            projectile.previousPosition.set(projectile.position);
            projectile.position.mulAdd(projectile.velocity, delta);
            if (projectile.missile && projectile.life > 0f) {
                projectile.trailAccumulator += delta;
                while (projectile.trailAccumulator >= 0.055f) {
                    projectile.trailAccumulator -= 0.055f;
                    projectile.direction.set(projectile.velocity).nor();
                    Vector3 trailPosition = new Vector3(projectile.position)
                        .mulAdd(projectile.direction, -2.0f);
                    Vector3 trailDrift = new Vector3(projectile.velocity).scl(0.12f)
                        .add(wind).add(MathUtils.random(-1.8f, 1.8f),
                            MathUtils.random(-1.0f, 1.8f), MathUtils.random(-1.8f, 1.8f));
                    explosionParticles.add(new ExplosionParticle(trailPosition, trailDrift,
                        explosionSmokeModel, 1.35f + MathUtils.random(0.35f),
                        0.34f + MathUtils.random(0.18f), 0.02f, 1));
                    while (explosionParticles.size() > 240) explosionParticles.remove(0);
                }
            }
            boolean remove = projectile.life <= 0f;
            if (projectile.cramShot && !remove) {
                for (Projectile threat : projectiles) {
                    if (threat == projectile || !threat.playerOwned || !threat.missile || threat.life <= 0f) continue;
                    if (distanceSquaredToSegment(threat.position,
                        projectile.previousPosition, projectile.position) < 12f * 12f) {
                        threat.life = 0f;
                        remove = true;
                        spawnExplosion(threat.position, 0.24f);
                        showWeaponMessage("CRAM INTERCEPT  /  INCOMING MISSILE DESTROYED");
                        break;
                    }
                }
            }

            if (!remove && projectile.playerOwned) {
                if (projectile.remoteTarget != null) {
                    if (distanceSquaredToSegment(projectile.remoteTarget.aircraft.position,
                        projectile.previousPosition, projectile.position) < 34f * 34f) {
                        remove = true;
                        spawnExplosion(projectile.remoteTarget.aircraft.position, 0.78f);
                    }
                } else if (projectile.target != null) {
                    float hitRadius = projectile.missile ? 14f : 19.5f;
                    if (projectile.target.active && distanceSquaredToSegment(
                        projectile.target.aircraft.position, projectile.previousPosition, projectile.position)
                        < hitRadius * hitRadius) {
                        projectile.target.lastHitWasGun = !projectile.missile;
                        projectile.target.health -= projectile.damage / projectile.target.aircraft.stats.defense;
                        applyAircraftImpactDamage(projectile.target.aircraft, projectile.position,
                            projectile.velocity, projectile.damage);
                        remove = true;
                    } else if (!projectile.target.active) {
                        remove = true;
                    }
                } else {
                    for (Enemy enemy : enemies) {
                        float hitRadius = projectile.missile ? 14f : 19.5f;
                        if (enemy.active && distanceSquaredToSegment(
                            enemy.aircraft.position, projectile.previousPosition, projectile.position)
                            < hitRadius * hitRadius) {
                            enemy.lastHitWasGun = !projectile.missile;
                            enemy.health -= projectile.damage / enemy.aircraft.stats.defense;
                            applyAircraftImpactDamage(enemy.aircraft, projectile.position,
                                projectile.velocity, projectile.damage);
                            remove = true;
                            break;
                        }
                    }
                    if (!remove && missionOneActive) {
                        for (GroundGun gun : missionGroundGuns) {
                            if (gun.active && distanceSquaredToSegment(
                                gun.position, projectile.previousPosition, projectile.position) < 13f * 13f) {
                                gun.health -= projectile.damage;
                                remove = true;
                                if (gun.health <= 0f) {
                                    gun.active = false;
                                    missionGunsDestroyed++;
                                    spawnExplosion(gun.position, 1.15f);
                                    showWeaponMessage("BULLSEYE!  /  JARBENDELLER MONITOR DESTROYED");
                                    checkMissionOneComplete();
                                }
                                break;
                            }
                        }
                    }
                }
                if (!remove) {
                    for (CramBattery battery : cramBatteries) {
                        if (!battery.active || distanceSquaredToSegment(
                            battery.position, projectile.previousPosition, projectile.position) > 8.5f * 8.5f) continue;
                        battery.health -= projectile.damage * (projectile.missile ? 2.0f : 1f);
                        remove = true;
                        if (battery.health <= 0f) {
                            battery.active = false;
                            spawnExplosion(battery.position, 1.55f);
                            int cramMultiplier = registerChain();
                            int cramPoints = 450 * cramMultiplier;
                            score += cramPoints;
                            if (MathUtils.random() < 0.6f) sayFrom("OVERLORD", CHATTER_CRAM_DOWN);
                            if (storyMode && !storyComplete) {
                                storyCramKills++;
                                checkStoryProgress();
                            }
                            showWeaponMessage("CRAM DESTROYED  /  AIR DEFENSE SILENCED  +" + cramPoints
                                + (cramMultiplier >= 2 ? "  /  CHAIN x" + cramMultiplier : ""));
                        } else {
                            showWeaponMessage("CRAM BATTERY DAMAGED");
                        }
                        break;
                    }
                }
            } else if (!remove && !projectile.playerOwned
                && distanceSquaredToSegment(player.position,
                    projectile.previousPosition, projectile.position) < 12f) {
                playerHealth = Math.max(0f, playerHealth - projectile.damage / player.stats.defense);
                applyAircraftImpactDamage(player, projectile.position, projectile.velocity,
                    projectile.damage / player.stats.defense);
                remove = true;
            }

            if (remove) iterator.remove();
        }

        for (Enemy enemy : enemies) {
            if (enemy.active && enemy.health <= 0f) {
                if (selectedTarget == enemy) selectedTarget = null;
                if (missileLockTarget == enemy) { missileLockTarget = null; missileLockTimer = 0f; }
                spawnExplosion(enemy.aircraft.position, 0.82f);
                breakApart(enemy.aircraft);
                enemy.active = false;
                enemy.respawnTimer = 2.0f;
                destroyed++;
                totalKills++;
                saveCareerProgress();
                String unlocked = null;
                for (int i = 1; i < PLANE_UNLOCK_KILLS.length; i++) {
                    if (totalKills == PLANE_UNLOCK_KILLS[i]) {
                        unlocked = playerAircraftProfiles[i].name.toUpperCase(java.util.Locale.ROOT);
                        break;
                    }
                }
                int multiplier = registerChain();
                boolean gunKill = enemy.lastHitWasGun;
                int points = 150 * multiplier + (gunKill ? 60 : 0);
                if (enemy.boss) points += 1500;
                score += points;
                if (enemy.boss) {
                    storyBoss = null;
                    slowMoTimer = 2.0f;
                    announce("BARON DOWN!");
                    say("BARON 0", "Nooo! My snacks! Tell my mustache... I loved it...");
                    say("OVERLORD", "BARON VON CRUMB IS DOWN! The skies smell like victory and nachos!");
                    if (storyMode && storyChapter == 3 && !storyComplete) finishStory();
                } else {
                    if (MathUtils.random() < 0.7f) sayFrom("OVERLORD", CHATTER_SPLASH);
                    if (MathUtils.random() < 0.4f) sayFrom(enemy.callsign, CHATTER_DEAD_PILOT);
                    if (multiplier >= 2 && MathUtils.random() < 0.45f) sayFrom("OVERLORD", CHATTER_CHAIN);
                    if (unlocked != null) {
                        say("OVERLORD", "New aircraft unlocked: " + unlocked
                            + "! It still has the last pilot's snacks in it.");
                    }
                    if (MathUtils.random() < 0.36f) {
                        int type = MathUtils.random(PICKUP_SNACK);
                        pickups.add(new Pickup(enemy.aircraft.position,
                            new Vector3(enemy.velocity).scl(0.16f), type));
                    }
                    if (multiplier >= 3 && MathUtils.random() < 0.5f) announce("CHAIN x" + multiplier + "!");
                    else if (MathUtils.random() < 0.45f) announce(gunKill ? "GUN KILL!" : "SPLASH ONE!");
                    if (storyMode && !storyComplete) {
                        storyKills++;
                        checkStoryProgress();
                    }
                }
                String chainText = multiplier >= 2 ? "  /  CHAIN x" + multiplier : "";
                if (enemy.boss) {
                    showWeaponMessage("BARON VON CRUMB DOWN" + chainText + "  +" + points);
                } else if (unlocked != null) {
                    showWeaponMessage("PLANE HIT" + chainText + "  +" + points + "  /  NEW AIRCRAFT UNLOCKED  /  " + unlocked);
                } else {
                    showWeaponMessage("PLANE HIT" + (gunKill ? "  /  GUN KILL" : "") + chainText + "  +" + points);
                }
            }
        }
        if (playerHealth <= 0f && !playerCrashed) crashPlayer(0f);
    }

    /** Returns the squared distance from a target point to a projectile's travelled segment. */
    private float distanceSquaredToSegment(Vector3 point, Vector3 segmentStart, Vector3 segmentEnd) {
        collisionPoint.set(segmentEnd).sub(segmentStart);
        float segmentLengthSquared = collisionPoint.len2();
        if (segmentLengthSquared < 0.0001f) return point.dst2(segmentStart);
        float along = MathUtils.clamp(
            radarContact.set(point).sub(segmentStart).dot(collisionPoint) / segmentLengthSquared,
            0f, 1f);
        collisionPoint.scl(along).add(segmentStart);
        return point.dst2(collisionPoint);
    }

    private void updateCamera(float delta) {
        if (openWorld != null && openWorld.isOnFoot()) {
            openWorld.updateCamera(camera, delta);
            // Rebuild the view/projection matrices after replacing the rolled
            // aircraft camera with the level ground camera. Without this,
            // LibGDX keeps using the previous aircraft attitude matrix.
            camera.viewportWidth = Gdx.graphics.getWidth();
            camera.viewportHeight = Gdx.graphics.getHeight();
            camera.update();
            return;
        }
        player.getForward(cameraForward);

        player.getOrientation(aircraftRotation);
        if (cameraMode != 0) {
            cameraOffset.set(0f, cameraMode == 1 ? 0.32f : 0.18f,
                cameraMode == 1 ? -2.35f : -1.75f).rot(aircraftRotation);
            camera.position.set(player.position).add(cameraOffset);
            camera.direction.set(cameraForward);
            camera.up.set(Vector3.Y).rot(aircraftRotation).nor();
        } else {
            // Keep the chase camera behind the nose, but do not inherit aircraft
            // roll into the camera's up vector. A fully banked aircraft must not
            // turn the entire world upside down in the default follow view.
            float follow = 1f - (float)Math.exp(-10.5f * delta);
            cameraDesiredPosition.set(player.position)
                .mulAdd(cameraForward, -7.1f)
                .add(0f, 2.15f, 0f);
            if (!cameraInitialized) {
                camera.position.set(cameraDesiredPosition);
                cameraPositionVelocity.setZero();
                cameraInitialized = true;
            } else {
                cameraFollowError.set(cameraDesiredPosition).sub(camera.position);
                cameraPositionVelocity.mulAdd(cameraFollowError, 48f * delta);
                cameraPositionVelocity.scl((float)Math.exp(-14f * delta));
                camera.position.mulAdd(cameraPositionVelocity, delta);
            }

            cameraTarget.set(player.position).mulAdd(cameraForward, 1.8f);
            camera.direction.set(cameraTarget).sub(camera.position).nor();
            camera.up.set(Vector3.Y);
        }

        applyCameraShudder();
        camera.fieldOfView = 67f;
        camera.far = 11000f;
        camera.viewportWidth = Gdx.graphics.getWidth();
        camera.viewportHeight = Gdx.graphics.getHeight();
        camera.update();
    }

    private void applyCameraShudder() {
        float intensity = cameraShakeIntensity;
        if (intensity < 0.003f) return;

        cameraRight.set(camera.direction).crs(camera.up).nor();
        cameraScreenUp.set(cameraRight).crs(camera.direction).nor();

        // A multi-frequency, deterministic buffet makes sustained high-G
        // turns visibly shake the view without adding rendering overhead.
        float translation = 0.006f + 0.055f * intensity * intensity;
        float shakeX = (MathUtils.sin(cameraShakeClock * 1.31f)
            + 0.35f * MathUtils.sin(cameraShakeClock * 2.73f)) * translation * intensity;
        float shakeY = (MathUtils.cos(cameraShakeClock * 1.77f)
            + 0.25f * MathUtils.sin(cameraShakeClock * 3.17f)) * translation * 0.72f * intensity;
        camera.position.mulAdd(cameraRight, shakeX).mulAdd(cameraScreenUp, shakeY);

        float angle = 0.025f + 0.30f * intensity * intensity;
        camera.direction.rotate(cameraRight, MathUtils.sin(cameraShakeClock * 1.53f) * angle * intensity);
        camera.direction.rotate(cameraScreenUp, MathUtils.cos(cameraShakeClock * 1.91f) * angle * 0.7f * intensity);
        camera.direction.nor();
        camera.up.rotate(camera.direction, MathUtils.sin(cameraShakeClock * 1.23f) * angle * 0.75f * intensity).nor();
    }


    /**
     * Returns -1 outside seeker awareness, 0 for a weak/approaching solution,
     * 1 for a valid missile seeker cone, and 2 for a completed missile lock.
     */
    private int missileLockBracketTier(Vector3 targetPosition, boolean fullyLocked,
                                       float maximumRange, float minimumAlignment) {
        if (fullyLocked) return 2;
        if (playerAboveClouds() || player == null || player.stats == null
            || !player.stats.armed || player.stats == AircraftStats.P40) return -1;

        player.getForward(forward);
        radarContact.set(targetPosition).sub(player.position);
        float distance = radarContact.len();
        if (distance < 1f || distance > maximumRange * 1.55f) return -1;
        float alignment = radarContact.scl(1f / distance).dot(forward);
        if (distance <= maximumRange && alignment >= minimumAlignment) return 1;
        if (alignment >= 0.34f) return 0;
        return -1;
    }

    private void setMissileBracketColor(int tier) {
        if (tier >= 2) shapes.setColor(new Color(1f, 0.18f, 0.16f, 1f));
        else if (tier == 1) shapes.setColor(new Color(0.24f, 1f, 0.48f, 0.96f));
        else shapes.setColor(new Color(1f, 0.78f, 0.20f, 0.88f));
    }

    private void drawCornerBracket(float x, float y, float halfSize) {
        float arm = halfSize * 0.42f;
        shapes.line(x - halfSize, y - halfSize, x - halfSize + arm, y - halfSize);
        shapes.line(x - halfSize, y - halfSize, x - halfSize, y - halfSize + arm);
        shapes.line(x + halfSize - arm, y - halfSize, x + halfSize, y - halfSize);
        shapes.line(x + halfSize, y - halfSize, x + halfSize, y - halfSize + arm);
        shapes.line(x - halfSize, y + halfSize - arm, x - halfSize, y + halfSize);
        shapes.line(x - halfSize, y + halfSize, x - halfSize + arm, y + halfSize);
        shapes.line(x + halfSize - arm, y + halfSize, x + halfSize, y + halfSize);
        shapes.line(x + halfSize, y + halfSize - arm, x + halfSize, y + halfSize);
    }

    private void drawEnemyMissileBrackets(float width, float height) {
        if (player == null || playerCrashed || enemies.isEmpty()) return;
        shapes.setProjectionMatrix(cameraProjection(width, height));
        shapes.begin(ShapeRenderer.ShapeType.Line);
        for (Enemy enemy : enemies) {
            if (!enemy.active) continue;
            float distance = player.position.dst(enemy.aircraft.position);
            boolean fullyLocked = enemy == missileLockTarget
                && missileLockTimer >= MISSILE_LOCK_SECONDS
                && findLockTarget() == enemy;
            int tier = missileLockBracketTier(enemy.aircraft.position, fullyLocked,
                MISSILE_LOCK_RANGE, MISSILE_LOCK_DOT);
            if (tier < 0) continue;

            targetScreen.set(enemy.aircraft.position).add(0f, 5.2f, 0f);
            radarContact.set(targetScreen).sub(camera.position);
            if (radarContact.dot(camera.direction) <= 0f) continue;
            camera.project(targetScreen);
            if (targetScreen.z < 0f || targetScreen.z > 1f
                || targetScreen.x < 12f || targetScreen.x > width - 12f
                || targetScreen.y < 12f || targetScreen.y > height - 12f) continue;

            setMissileBracketColor(tier);
            float size = MathUtils.clamp(2400f / Math.max(180f, distance), 13f, 31f);
            drawCornerBracket(targetScreen.x, targetScreen.y, size);
            float tick = size * 0.34f;
            shapes.line(targetScreen.x - tick, targetScreen.y, targetScreen.x + tick, targetScreen.y);
            shapes.line(targetScreen.x, targetScreen.y - tick, targetScreen.x, targetScreen.y + tick);
        }
        shapes.end();
    }

    private void drawMultiplayerStatus(float width, float height) {
        spriteBatch.setProjectionMatrix(cameraProjection(width, height));
        spriteBatch.begin();
        font.setColor(new Color(0.68f, 0.94f, 0.78f, 1f));
        font.draw(spriteBatch, "MULTIPLAYER  " + multiplayerStatus + "  /  ROOM  "
            + multiplayerRoom + "  /  PILOTS  " + (remotePilots.size() + 1)
            + "  /  K " + multiplayerKills + "  D " + multiplayerDeaths,
            22f, height - 24f);
        spriteBatch.end();
        drawMultiplayerContacts(width, height);
    }

    private void drawMultiplayerContacts(float width, float height) {
        if (!multiplayerMode || remotePilots.isEmpty()) return;
        shapes.setProjectionMatrix(cameraProjection(width, height));
        shapes.begin(ShapeRenderer.ShapeType.Line);
        for (RemotePilot pilot : remotePilots.values()) {
            if (pilot.secondsSinceUpdate > 8f || pilot.health <= 0f) continue;
            targetScreen.set(pilot.aircraft.position);
            targetScreen.add(0f, pilot.mode == 0 ? 4.5f : (pilot.mode == 2 ? 2.0f : 2.0f), 0f);
            radarContact.set(targetScreen).sub(camera.position);
            if (radarContact.dot(camera.direction) <= 0f) continue;
            camera.project(targetScreen);
            float px = MathUtils.clamp(targetScreen.x, 22f, width - 22f);
            float py = MathUtils.clamp(targetScreen.y, 22f, height - 22f);
            float box = pilot == selectedRemotePilot ? 22f : 14f;
            if (pilot.mode == 0) {
                boolean fullyLocked = pilot == missileLockRemote
                    && remoteMissileLockTimer >= MISSILE_LOCK_SECONDS
                    && findRemoteLockTarget() == pilot;
                int tier = missileLockBracketTier(pilot.aircraft.position, fullyLocked,
                    MISSILE_LOCK_RANGE * 1.55f, 0.66f);
                if (tier >= 0) setMissileBracketColor(tier);
                else shapes.setColor(pilot == selectedRemotePilot
                    ? new Color(1f, 0.72f, 0.25f, 0.98f)
                    : new Color(0.32f, 0.90f, 1f, 0.78f));
            } else {
                shapes.setColor(pilot == selectedRemotePilot
                    ? new Color(1f, 0.72f, 0.25f, 0.98f)
                    : new Color(0.32f, 0.90f, 1f, 0.78f));
            }
            if (targetScreen.x >= 12f && targetScreen.x <= width - 12f
                && targetScreen.y >= 12f && targetScreen.y <= height - 12f
                && targetScreen.z >= 0f && targetScreen.z <= 1f) {
                shapes.line(px - box, py - box, px - box * 0.45f, py - box);
                shapes.line(px - box, py - box, px - box, py - box * 0.45f);
                shapes.line(px + box * 0.45f, py - box, px + box, py - box);
                shapes.line(px + box, py - box, px + box, py - box * 0.45f);
                shapes.line(px - box, py + box, px - box * 0.45f, py + box);
                shapes.line(px - box, py + box, px - box, py + box * 0.45f);
                shapes.line(px + box * 0.45f, py + box, px + box, py + box);
                shapes.line(px + box, py + box, px + box, py + box * 0.45f);
            } else {
                shapes.line(px - 6f, py - 5f, px, py + 7f);
                shapes.line(px, py + 7f, px + 6f, py - 5f);
                shapes.line(px + 6f, py - 5f, px - 6f, py - 5f);
            }
        }
        shapes.end();

        spriteBatch.begin();
        font.getData().setScale(0.82f);
        for (RemotePilot pilot : remotePilots.values()) {
            if (pilot.secondsSinceUpdate > 8f || pilot.health <= 0f) continue;
            targetScreen.set(pilot.aircraft.position)
                .add(0f, pilot.mode == 0 ? 5.5f : 2.5f, 0f);
            radarContact.set(targetScreen).sub(camera.position);
            if (radarContact.dot(camera.direction) <= 0f) continue;
            camera.project(targetScreen);
            float px = MathUtils.clamp(targetScreen.x + 20f, 5f, width - 145f);
            float py = MathUtils.clamp(targetScreen.y + 18f, 18f, height - 5f);
            if (pilot == selectedRemotePilot) font.setColor(new Color(1f, 0.78f, 0.36f, 1f));
            else font.setColor(new Color(0.58f, 0.91f, 1f, 0.96f));
            float range = player == null ? 0f : player.position.dst(pilot.aircraft.position) / 1000f;
            font.draw(spriteBatch, pilot.name + "  " + String.format(java.util.Locale.ROOT, "%.1f KM", range)
                + "  " + (int)pilot.health + "%", px, py);
        }
        font.getData().setScale(1.05f);
        spriteBatch.end();
    }

    private void sendMultiplayerFire(String weapon, Vector3 origin, Vector3 direction, String targetId) {
        if (!multiplayerMode || multiplayer == null || !multiplayer.isConnected()) return;
        Vector3 normalized = new Vector3(direction).nor();
        String message = "{\"type\":\"fire\",\"weapon\":\"" + weapon
            + "\" ,\"x\":" + origin.x + ",\"y\":" + origin.y
            + ",\"z\":" + origin.z + ",\"dx\":" + normalized.x
            + ",\"dy\":" + normalized.y + ",\"dz\":" + normalized.z
            + (targetId == null ? "" : ",\"targetId\":\"" + targetId + "\"") + "}";
        multiplayer.send(message);
    }

    private void updateMultiplayer(float delta) {
        if (multiplayer == null || !multiplayerMode) return;

        if (!multiplayer.isConnected()) {
            multiplayerReconnectTimer -= delta;
            if (multiplayerReconnectTimer <= 0f) {
                multiplayer.connect();
                multiplayerReconnectTimer = 3.5f;
            }
        }

        String incoming = multiplayer.poll();
        if (incoming != null && !incoming.isEmpty()) {
            String[] messages = incoming.split("\\n");
            for (String message : messages) {
                if (message.isEmpty()) continue;
                try {
                    handleMultiplayerMessage(multiplayerJsonReader.parse(message));
                } catch (RuntimeException ignored) {
                    // Malformed or stale packets never interrupt local simulation.
                }
            }
        }
        multiplayerStatus = multiplayer.status();

        Iterator<Map.Entry<String, RemotePilot>> iterator = remotePilots.entrySet().iterator();
        while (iterator.hasNext()) {
            RemotePilot pilot = iterator.next().getValue();
            pilot.secondsSinceUpdate += delta;
            if (pilot.secondsSinceUpdate > 8f) {
                if (selectedRemotePilot == pilot) selectedRemotePilot = null;
                if (missileLockRemote == pilot) missileLockRemote = null;
                openWorld.removeRemotePlayer(pilot.id);
                iterator.remove();
                continue;
            }
            float blend = 1f - (float)Math.exp(-13f * delta);
            pilot.aircraft.position.lerp(pilot.targetPosition, blend);
            pilot.aircraft.orientation.slerp(pilot.targetOrientation, blend).nor();
            pilot.yaw = MathUtils.lerpAngleDeg(pilot.yaw, pilot.targetYaw, blend);
        }

        if (multiplayerRespawnTimer >= 0f) {
            multiplayerRespawnTimer -= delta;
            if (multiplayerRespawnTimer <= 0f && multiplayer.isConnected()) {
                multiplayer.send("{\"type\":\"respawn\"}");
                multiplayerRespawnTimer = -1f;
            }
        }

        multiplayerSendTimer -= delta;
        if (multiplayer.isConnected() && multiplayerSendTimer <= 0f && player != null) {
            int mode = openWorld.getNetworkMode();
            Quaternion q = new Quaternion();
            float yaw = 0f;
            if (mode == 0) {
                multiplayerNetworkPosition.set(player.position);
                q.set(player.orientation);
                player.getForward(forward);
                yaw = MathUtils.atan2(forward.x, -forward.z) * MathUtils.radiansToDegrees;
            } else {
                openWorld.getNetworkPosition(multiplayerNetworkPosition);
                yaw = openWorld.getNetworkYaw();
                q.setFromAxis(Vector3.Y, yaw);
            }
            String state = "{\"type\":\"state\",\"x\":" + multiplayerNetworkPosition.x
                + ",\"y\":" + multiplayerNetworkPosition.y + ",\"z\":" + multiplayerNetworkPosition.z
                + ",\"qx\":" + q.x + ",\"qy\":" + q.y + ",\"qz\":" + q.z
                + ",\"qw\":" + q.w + ",\"plane\":" + playerAircraftIndex
                + ",\"mode\":" + mode + ",\"yaw\":" + yaw + "}";
            multiplayer.send(state);
            multiplayerSendTimer = 0.05f;
        }
    }

    private void handleMultiplayerMessage(JsonValue message) {
        String type = message.getString("type", "");
        if ("welcome".equals(type)) {
            multiplayerPlayerId = message.getString("id", "");
            multiplayerSpawnAssigned = true;
            applyMultiplayerSpawnOffset();
            JsonValue players = message.get("players");
            if (players != null) {
                for (JsonValue playerValue = players.child; playerValue != null; playerValue = playerValue.next) {
                    updateRemotePilot(playerValue);
                }
            }
        } else if ("join".equals(type) || "state".equals(type)) {
            JsonValue remote = message.get("player");
            if (remote != null) updateRemotePilot(remote);
        } else if ("leave".equals(type)) {
            String id = message.getString("id", "");
            remotePilots.remove(id);
            openWorld.removeRemotePlayer(id);
            if (selectedRemotePilot != null && selectedRemotePilot.id.equals(id)) selectedRemotePilot = null;
            if (missileLockRemote != null && missileLockRemote.id.equals(id)) missileLockRemote = null;
        } else if ("shot".equals(type)) {
            String weapon = message.getString("weapon", "gun");
            Vector3 origin = new Vector3(message.getFloat("x", 0f),
                message.getFloat("y", 0f), message.getFloat("z", 0f));
            Vector3 direction = new Vector3(message.getFloat("dx", 0f),
                message.getFloat("dy", 0f), message.getFloat("dz", -1f)).nor();
            if ("pistol".equals(weapon)) {
                openWorld.addRemotePistolShot(origin, direction);
            } else {
                boolean missile = "missile".equals(weapon);
                float projectileSpeed = missile ? MISSILE_SPEED : GUN_MUZZLE_SPEED;
                Projectile visual = new Projectile(origin,
                    new Vector3(direction).scl(projectileSpeed), false, 0f, null, missile);
                visual.remoteVisualOnly = true;
                visual.life = missile ? 26f : 9.5f;
                String targetId = message.getString("targetId", "");
                visual.remoteTarget = remotePilots.get(targetId);
                projectiles.add(visual);
                while (projectiles.size() > 180) projectiles.remove(0);
            }
        } else if ("miss".equals(type)) {
            if (message.getString("shooterId", "").equals(multiplayerPlayerId)) {
                showWeaponMessage("MISSILE EVADED  /  TARGET BROKE LOCK");
            }
        } else if ("hit".equals(type)) {
            String targetId = message.getString("targetId", "");
            float health = message.getFloat("health", 100f);
            if (targetId.equals(multiplayerPlayerId)) {
                String weaponName = message.getString("weapon", "WEAPON").toUpperCase(java.util.Locale.ROOT);
                float damage = message.getFloat("damage", 0f);
                if (openWorld != null && openWorld.isOnFoot()) {
                    openWorld.applyRemoteDamage(damage);
                    if (openWorld.getHealth() <= 0f && multiplayerRespawnTimer < 0f) {
                        multiplayerRespawnTimer = 3.0f;
                    }
                } else {
                    playerHealth = MathUtils.clamp(health, 0f, playerMaxHealth);
                    showWeaponMessage("HIT BY PLAYER  /  " + weaponName
                        + "  /  " + (int)playerHealth + "% HEALTH");
                    if (playerHealth <= 0f && multiplayerRespawnTimer < 0f) {
                        playerCrashed = true;
                        spawnExplosion(player.position, 1.8f);
                        multiplayerRespawnTimer = 3.0f;
                    }
                }
            } else {
                RemotePilot target = remotePilots.get(targetId);
                if (target != null) target.health = health;
            }
        } else if ("kill".equals(type)) {
            String shooterId = message.getString("shooterId", "");
            String targetId = message.getString("targetId", "");
            if (shooterId.equals(multiplayerPlayerId)) {
                multiplayerKills++;
                showWeaponMessage("PLANE HIT");
            }
            if (targetId.equals(multiplayerPlayerId)) {
                multiplayerDeaths++;
                showWeaponMessage("AIRCRAFT LOST  /  RESPAWNING");
            }
        } else if ("respawn".equals(type)) {
            JsonValue respawned = message.get("player");
            if (respawned != null) {
                String id = respawned.getString("id", "");
                if (id.equals(multiplayerPlayerId)) {
                    multiplayerRespawnTimer = -1f;
                    startSandbox();
                    showWeaponMessage("RESPAWNED  /  RETURN TO THE FIGHT");
                } else updateRemotePilot(respawned);
            }
        }
    }

    private void updateRemotePilot(JsonValue value) {
        String id = value.getString("id", "");
        if (id.isEmpty() || id.equals(multiplayerPlayerId)) return;
        float x = value.getFloat("x", 0f);
        float y = value.getFloat("y", 0f);
        float z = value.getFloat("z", 0f);
        float qx = value.getFloat("qx", 0f);
        float qy = value.getFloat("qy", 0f);
        float qz = value.getFloat("qz", 0f);
        float qw = value.getFloat("qw", 1f);
        if (!Float.isFinite(x) || !Float.isFinite(y) || !Float.isFinite(z)
            || !Float.isFinite(qx) || !Float.isFinite(qy)
            || !Float.isFinite(qz) || !Float.isFinite(qw)) return;

        int plane = MathUtils.clamp(value.getInt("plane", 0), 0, playerAircraftModels.length - 1);
        RemotePilot pilot = remotePilots.get(id);
        if (pilot == null) {
            pilot = new RemotePilot(id, plane, x, y, z);
            remotePilots.put(id, pilot);
            if (selectedRemotePilot == null) selectedRemotePilot = pilot;
        } else if (pilot.planeIndex != plane) {
            pilot.aircraft.changeModel(playerAircraftModels[plane], playerAircraftProfiles[plane]);
            pilot.planeIndex = plane;
        }
        float sampleTime = MathUtils.clamp(pilot.secondsSinceUpdate, 0.05f, 0.50f);
        pilot.velocity.set(x, y, z).sub(pilot.targetPosition).scl(1f / sampleTime);
        pilot.velocity.limit(1100f);
        pilot.targetPosition.set(x, y, z);
        pilot.targetOrientation.set(qx, qy, qz, qw);
        if (pilot.targetOrientation.len2() < 0.0001f) pilot.targetOrientation.idt();
        else pilot.targetOrientation.nor();
        pilot.mode = value.getInt("mode", 0);
        pilot.targetYaw = value.getFloat("yaw", 0f);
        pilot.health = MathUtils.clamp(value.getFloat("health", pilot.health), 0f, 100f);
        pilot.kills = value.getInt("kills", pilot.kills);
        pilot.deaths = value.getInt("deaths", pilot.deaths);
        pilot.name = value.getString("name", pilot.name);
        pilot.secondsSinceUpdate = 0f;
    }

    private final class RemotePilot {
        final String id;
        final Aircraft aircraft;
        final Vector3 targetPosition = new Vector3();
        final Vector3 velocity = new Vector3();
        final Quaternion targetOrientation = new Quaternion();
        String name;
        float health = 100f;
        int kills;
        int deaths;
        int planeIndex;
        int mode;
        float yaw;
        float targetYaw;
        float secondsSinceUpdate;

        RemotePilot(String id, int planeIndex, float x, float y, float z) {
            this.id = id;
            this.planeIndex = planeIndex;
            this.name = "PILOT-" + id.substring(0, Math.min(4, id.length())).toUpperCase(java.util.Locale.ROOT);
            targetPosition.set(x, y, z);
            aircraft = new Aircraft(false, new Vector3(x, y, z),
                playerAircraftModels[planeIndex], 1f, playerAircraftProfiles[planeIndex]);
        }
    }

    private void drawHud() {
        float width = Gdx.graphics.getWidth();
        float height = Gdx.graphics.getHeight();
        if (openWorld != null && openWorld.isOnFoot()) {
            drawOpenWorldHud(width, height);
            drawMultiplayerStatus(width, height);
            return;
        }
        player.getForward(forward);
        player.getOrientation(aircraftRotation);
        aircraftUp.set(Vector3.Y).rot(aircraftRotation).nor();
        right.set(Vector3.X).rot(aircraftRotation).nor();
        float headingDegrees = MathUtils.atan2(forward.x, -forward.z) * MathUtils.radiansToDegrees;
        if (headingDegrees < 0f) headingDegrees += 360f;
        float pitchDegrees = MathUtils.asin(MathUtils.clamp(forward.y, -1f, 1f)) * MathUtils.radiansToDegrees;
        float bankDegrees = MathUtils.atan2(-right.y, aircraftUp.y) * MathUtils.radiansToDegrees;
        float groundHeight = TerrainWorld.surfaceHeightAt(player.position.x, player.position.z);
        float altitudeAgl = Math.max(0f, player.position.y - groundHeight);
        boolean pullUpWarning = !playerCrashed && (altitudeAgl < 55f
            || (altitudeAgl < 165f && playerVelocity.y < -8f));
        Enemy target = selectedTarget();
        RemotePilot remoteTarget = multiplayerMode && selectedRemotePilot != null
            && selectedRemotePilot.secondsSinceUpdate < 8f && selectedRemotePilot.health > 0f
            ? selectedRemotePilot : null;
        float targetDistance = remoteTarget != null ? player.position.dst(remoteTarget.aircraft.position)
            : (target == null ? -1f : player.position.dst(target.aircraft.position));
        boolean locked = findLockTarget() != null || findRemoteLockTarget() != null;
        String targetName = remoteTarget != null ? remoteTarget.name
            : (target == null ? "NONE" : target.aircraft.stats.name);
        String cameraName = cameraMode == 0 ? "CHASE" : (cameraMode == 1 ? "COCKPIT" : "HUD");
        float radarRange = radarScaleIndex == 0 ? 1000f : (radarScaleIndex == 1 ? 4000f
            : (radarScaleIndex == 2 ? 10000f : 20000f));
        String radarRangeLabel = radarScaleIndex == 0 ? "1.0" : (radarScaleIndex == 1 ? "4.0"
            : (radarScaleIndex == 2 ? "10.0" : "20.0"));

        if (steamVisionOpacity > 0.01f) {
            Gdx.gl.glEnable(GL20.GL_BLEND);
            Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
            shapes.setProjectionMatrix(cameraProjection(width, height));
            shapes.begin(ShapeRenderer.ShapeType.Filled);
            shapes.setColor(new Color(0.82f, 0.89f, 0.93f, steamVisionOpacity));
            shapes.rect(0f, 0f, width, height);
            shapes.end();
            Gdx.gl.glDisable(GL20.GL_BLEND);
        }

        if (radioTimer > 0f && !radioText.isEmpty()) {
            shapes.setProjectionMatrix(cameraProjection(width, height));
            shapes.begin(ShapeRenderer.ShapeType.Filled);
            drawRadioBackdrop(width, height);
            shapes.end();
        }
        spriteBatch.setProjectionMatrix(cameraProjection(width, height));
        spriteBatch.begin();
        font.setColor(Color.WHITE);
        font.draw(spriteBatch, "CRIMSON SKIES  /  " + player.stats.name + "  /  "
            + (multiplayerMode ? "MULTIPLAYER DOGFIGHT" : (storyMode
                ? "OPERATION 02 - THE BARON'S LAST SNACK" : (missionOneActive
                ? "MISSION 01 - JARBENDELLER" : "FREE FLIGHT TEST AREA"))),
            22f, height - 24f);
        font.setColor(new Color(0.65f, 0.86f, 0.96f, 1f));
        font.draw(spriteBatch, storyMode
            ? "SCORE  " + score + "      " + storyObjectiveText()
                + "      DESTROYED  " + destroyed
                + (chain >= 2 ? "      CHAIN  x" + Math.min(chain, MAX_CHAIN) + "  "
                    + String.format(java.util.Locale.ROOT, "%.1f", Math.max(0f, chainTimer)) + "S" : "")
            : (missionOneActive
            ? "TUNNELS  " + missionTunnelsCleared + "/" + MISSION_ONE_TUNNEL_COUNT
                + "    /    MONITORS  " + missionGunsDestroyed + "/" + MISSION_ONE_GUN_COUNT
                + "    /    JARBENDELLER MINING CO."
            : "SCORE  " + score + "      HOSTILES  " + activeEnemyCount()
                + "      CRAM SITES  " + activeCramCount()
                + "      DESTROYED  " + destroyed + "      CAREER KILLS  " + totalKills
                + (chain >= 2 ? "      CHAIN  x" + Math.min(chain, MAX_CHAIN) + "  "
                    + String.format(java.util.Locale.ROOT, "%.1f", Math.max(0f, chainTimer)) + "S" : "")),
            22f, height - 49f);
        if (multiplayerMode) {
            font.setColor(new Color(0.68f, 0.94f, 0.78f, 1f));
            font.draw(spriteBatch, "ROOM  " + multiplayerRoom + "  /  " + multiplayerStatus
                + "  /  PILOTS  " + (remotePilots.size() + 1) + "  /  K " + multiplayerKills
                + "  D " + multiplayerDeaths,
                22f, height - 96f);
        }
        if (playerAboveClouds()) {
            font.setColor(new Color(0.95f, 0.84f, 0.62f, 1f));
            font.draw(spriteBatch, "ABOVE CLOUD DECK  /  RADAR SHADOW  /  HOSTILE FIGHTERS CANNOT TRACK YOU",
                22f, height - 74f);
        } else if (steamVisionOpacity > 0.12f) {
            font.setColor(new Color(0.95f, 0.91f, 0.78f, 1f));
            font.draw(spriteBatch, "VOLCANIC STEAM  /  VISIBILITY "
                + (int)((1f - steamVisionOpacity) * 100f) + "%  /  CLEAR THE PLUME",
                22f, height - 74f);
        }
        font.draw(spriteBatch, "HDG  " + String.format(java.util.Locale.ROOT, "%03.0f", headingDegrees)
            + "    SPD  " + (int)(speed * 3.6f) + " KM/H    M " + String.format(java.util.Locale.ROOT, "%.2f", currentMach)
            + "    AGL  " + (int)altitudeAgl + " M"
            + "    PITCH  " + String.format(java.util.Locale.ROOT, "%+.0f", pitchDegrees) + "°"
            + "    BANK  " + String.format(java.util.Locale.ROOT, "%+.0f", bankDegrees) + "°",
            width - 510f, height - 28f);
        font.draw(spriteBatch, "AGL  " + (int)altitudeAgl + " M ABOVE GROUND",
            width - 205f, height - 76f);
        font.draw(spriteBatch, "GEAR  " + (gearDeployment > 0.92f ? "DOWN"
            : (gearDeployment < 0.08f ? "UP" : (landingGearDown ? "EXTENDING" : "RETRACTING")))
            + (playerLanded ? (bellyLanding ? "  /  BELLY SKID" : "  /  RUNWAY") : ""),
            22f, height - 76f);
        font.draw(spriteBatch, "THR  " + (int)throttle + "%"
            + (throttle >= 100f ? "  A/B" : "")
            + "    G  " + String.format(java.util.Locale.ROOT, "%.1f", gLoad)
            + "    DMG  " + (int)(100f - playerHealth) + "%", width - 350f, height - 52f);
        String weaponControls = player.stats == AircraftStats.P40
            ? "GUNS  X  /  P-40 WING BATTERY"
            : (!player.stats.armed ? "UNARMED AIRCRAFT  /  RECON OR TRAINING PROFILE"
                : "GUN  X     MSL  Z / INF     AUTO-RELOAD " + String.format(java.util.Locale.ROOT, "%.1f", missileCooldown) + "S");
        font.draw(spriteBatch, (overdriveTimer > 0f
            ? "OVERDRIVE " + String.format(java.util.Locale.ROOT, "%.1f", overdriveTimer) + "S     " : "")
            + weaponControls
            + "     TARGET  " + (multiplayerMode ? "TAB PILOT / Y AI" : "TAB")
            + "     RADAR  M [" + radarRangeLabel + "]     LEVEL  P     VIEW  C [" + cameraName + "]",
            22f, 27f);
        font.setColor(new Color(0.58f, 0.76f, 0.84f, 1f));
        font.draw(spriteBatch, playerLanded
            ? "F  EXIT AIRCRAFT    S  TAKEOFF POWER + ROTATE    A/D + Q/E  TAXI STEER    SPACE  BRAKE    G  GEAR"
            : "W/S PITCH    A/D ROLL    Q/E YAW    SHIFT/CTRL THROTTLE    G GEAR    SPACE BRAKE (GROUND)    R RESET",
            22f, 49f);
        font.setColor(locked ? new Color(0.35f, 1f, 0.7f, 1f)
            : (stalled ? new Color(1f, 0.45f, 0.28f, 1f) : new Color(0.65f, 0.86f, 0.96f, 1f)));
        if (weaponMessageTimer > 0f) {
            font.setColor(new Color(1f, 0.86f, 0.42f, 1f));
            font.draw(spriteBatch, weaponMessage, 22f, 76f);
        } else if (storyMode) {
            font.draw(spriteBatch, storyComplete
                ? "OPERATION 02 COMPLETE  /  THE SNACKS ARE FREE  /  FREE FLIGHT ON"
                : "OBJECTIVE  /  " + STORY_OBJECTIVES[storyChapter], 22f, 76f);
        } else if (missionOneActive) {
            font.draw(spriteBatch, missionOneComplete
                ? "OPERATION COMPLETE  /  JARBENDELLER'S MINING OPERATION DISABLED"
                : (missionTunnelsCleared < MISSION_ONE_TUNNEL_COUNT
                    ? "FLIGHT TEST  /  THREAD THREE LOW TUNNELS, THEN DESTROY THE MONITORS"
                    : "OBJECTIVE  /  DESTROY THE FIVE JARBENDELLER HYDRAULIC MONITORS"),
                22f, 76f);
        } else if (stalled) {
            font.draw(spriteBatch, "STALL WARNING  /  EASE THE NOSE DOWN AND RECOVER AIRSPEED", 22f, 76f);
        } else if (remoteTarget != null) {
            String lockText = findRemoteLockTarget() != null ? "MISSILE LOCK"
                : (missileLockRemote == remoteTarget
                    ? "ACQUIRING  " + (int)(100f * remoteMissileLockTimer / MISSILE_LOCK_SECONDS) + "%"
                    : "LEAD ASSIST  /  TAB NEXT PILOT");
            font.draw(spriteBatch, "PILOT  " + targetName + "   RNG  " + (int)targetDistance
                + " M   HEALTH  " + (int)remoteTarget.health + "%   " + lockText, 22f, 76f);
        } else if (target == null) {
            font.draw(spriteBatch, "NO HOSTILE CONTACTS  /  SCANNING", 22f, 76f);
        } else {
            String lockText = locked ? "MISSILE LOCK" : (missileLockTarget == target
                ? "ACQUIRING  " + (int)(100f * missileLockTimer / MISSILE_LOCK_SECONDS) + "%"
                : "SEEKING  /  ALIGN NOSE AND CLOSE RANGE");
            font.draw(spriteBatch, "TGT  " + targetName + "   RNG  " + (int)targetDistance
                + "   " + lockText, 22f, 76f);
        }
        if (pullUpWarning) {
            font.setColor(new Color(1f, 0.18f, 0.12f, 1f));
            font.draw(spriteBatch, "PULL UP  /  TERRAIN", width * 0.5f - 76f, height * 0.76f);
        }
        if (playerCrashed) {
            font.setColor(new Color(1f, 0.34f, 0.22f, 1f));
            font.draw(spriteBatch, "AIRCRAFT DESTROYED  /  IMPACT " + (int)crashImpactSpeed + " M/S",
                width * 0.5f - 150f, height * 0.5f + 28f);
            font.setColor(Color.WHITE);
            font.draw(spriteBatch, "PRESS R TO RESTART FLIGHT", width * 0.5f - 112f, height * 0.5f - 2f);
        }
        if (missionOneActive) {
            font.setColor(new Color(1f, 0.35f, 0.30f, 1f));
            font.draw(spriteBatch, "RED SQUARES  MONITORS    RED BOXES  TUNNELS", 22f, 245f);
        }
        if (storyBoss != null && storyBoss.active) {
            font.setColor(new Color(1f, 0.72f, 0.34f, 1f));
            font.draw(spriteBatch, "BARON VON CRUMB  /  CRIMSON SUPER-JET", 0f, height - 126f, width, Align.center, false);
        }
        if (announceTimer > 0f && !announceText.isEmpty()) {
            font.getData().setScale(1.9f);
            font.setColor(1f, 0.86f, 0.38f, MathUtils.clamp(announceTimer / 0.5f, 0f, 1f));
            font.draw(spriteBatch, announceText, 0f, height * 0.62f, width, Align.center, false);
            font.getData().setScale(1.05f);
        }
        drawRadio(width, height);
        spriteBatch.end();

        shapes.setProjectionMatrix(cameraProjection(width, height));
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        shapes.setColor(new Color(0.08f, 0.12f, 0.16f, 0.82f));
        shapes.rect(22f, height - 101f, 180f, 8f);
        shapes.setColor(playerHealth > 30f ? new Color(0.2f, 0.85f, 0.65f, 1f)
            : new Color(1f, 0.28f, 0.2f, 1f));
        shapes.rect(22f, height - 101f, 180f * (playerHealth / playerMaxHealth), 8f);
        shapes.setColor(new Color(0.08f, 0.12f, 0.16f, 0.82f));
        shapes.rect(width - 350f, height - 69f, 180f, 7f);
        shapes.setColor(new Color(0.95f, 0.72f, 0.28f, 1f));
        shapes.rect(width - 350f, height - 69f, 180f * (throttle / 80f), 7f);
        float targetFill = targetDistance < 0f ? 0f : MathUtils.clamp(1f - targetDistance / (MISSILE_LOCK_RANGE * 1.55f), 0f, 1f);
        shapes.setColor(new Color(0.08f, 0.12f, 0.16f, 0.82f));
        shapes.rect(width * 0.5f - 90f, 28f, 180f, 5f);
        shapes.setColor(locked ? new Color(0.3f, 1f, 0.65f, 1f) : new Color(0.95f, 0.62f, 0.25f, 1f));
        shapes.rect(width * 0.5f - 90f, 28f, 180f * targetFill, 5f);
        if (storyBoss != null && storyBoss.active) {
            float barW = Math.min(420f, width * 0.42f);
            float barX = width * 0.5f - barW * 0.5f, barY = height - 120f;
            shapes.setColor(new Color(0.08f, 0.04f, 0.05f, 0.88f));
            shapes.rect(barX, barY, barW, 13f);
            shapes.setColor(new Color(0.95f, 0.22f, 0.18f, 1f));
            shapes.rect(barX, barY, barW * MathUtils.clamp(storyBoss.health / bossMaxHealth, 0f, 1f), 13f);
            shapes.setColor(new Color(1f, 0.78f, 0.32f, 0.95f));
            shapes.rect(barX, barY + 13f, barW, 2f);
        }
        // Speed streaks rush past the corners at high throttle or during overdrive.
        float cruiseMax = Math.max(1f, 2.10f * 80f * player.stats.speed);
        float speedFactor = MathUtils.clamp((speed - 0.80f * cruiseMax) / (0.20f * cruiseMax), 0f, 1f);
        if (overdriveTimer > 0f) speedFactor = Math.max(speedFactor, 0.5f);
        if (!playerCrashed && speedFactor > 0.02f) {
            float cx = width * 0.5f, cy = height * 0.52f;
            float reach = Math.max(width, height) * 0.62f;
            for (int i = 0; i < 26; i++) {
                float noise = (float)Math.sin(i * 12.9898f) * 43758.5453f;
                float ang = (noise - (float)Math.floor(noise)) * MathUtils.PI2;
                float phase = (missionTime * (1.7f + (i % 5) * 0.21f) + i * 0.37f) % 1f;
                float r1 = MathUtils.lerp(0.55f, 0.98f, phase) * reach;
                float r2 = r1 + 30f + 70f * speedFactor;
                float cos = MathUtils.cos(ang), sin = MathUtils.sin(ang);
                if (overdriveTimer > 0f) shapes.setColor(1f, 0.72f, 0.3f, 0.30f * speedFactor);
                else shapes.setColor(0.85f, 0.95f, 1f, 0.26f * speedFactor);
                shapes.rectLine(cx + cos * r1, cy + sin * r1, cx + cos * r2, cy + sin * r2, 2.2f);
            }
        }
        shapes.end();

        // AC04-inspired altitude tape on the right edge.
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        float tapeX = width - 30f, tapeY = height * 0.32f, tapeH = height * 0.36f;
        shapes.setColor(new Color(0.08f, 0.12f, 0.16f, 0.72f));
        shapes.rect(tapeX, tapeY, 8f, tapeH);
        shapes.setColor(new Color(0.25f, 0.82f, 0.95f, 1f));
        shapes.rect(tapeX - 4f, tapeY + MathUtils.clamp(altitudeAgl / 600f, 0f, 1f) * tapeH - 2f, 16f, 4f);
        shapes.end();

        // Expanded heading-up mission map. Objectives remain visible even when
        // they are outside the normal aircraft radar range (edge-clamped markers).
        float radarX = 112f, radarY = 166f, radarRadius = 78f;
        inverseAircraftRotation.set(aircraftRotation).inv();

        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        shapes.setColor(new Color(0.012f, 0.035f, 0.052f, 0.84f));
        shapes.circle(radarX, radarY, radarRadius + 7f, 48);
        shapes.setColor(new Color(0.035f, 0.085f, 0.095f, 0.88f));
        shapes.circle(radarX, radarY, radarRadius, 48);
        shapes.end();
        Gdx.gl.glDisable(GL20.GL_BLEND);

        shapes.begin(ShapeRenderer.ShapeType.Line);
        shapes.setColor(new Color(0.28f, 0.72f, 0.78f, 0.82f));
        shapes.circle(radarX, radarY, radarRadius, 48);
        shapes.setColor(new Color(0.18f, 0.47f, 0.52f, 0.60f));
        shapes.circle(radarX, radarY, radarRadius * 0.66f, 40);
        shapes.circle(radarX, radarY, radarRadius * 0.33f, 32);
        shapes.line(radarX - radarRadius, radarY, radarX + radarRadius, radarY);
        shapes.line(radarX, radarY - radarRadius, radarX, radarY + radarRadius);
        shapes.line(radarX - radarRadius * 0.70f, radarY - radarRadius * 0.70f,
            radarX + radarRadius * 0.70f, radarY + radarRadius * 0.70f);
        shapes.line(radarX - radarRadius * 0.70f, radarY + radarRadius * 0.70f,
            radarX + radarRadius * 0.70f, radarY - radarRadius * 0.70f);

        // Small compass ticks make the heading-up orientation easier to read.
        shapes.setColor(new Color(0.50f, 0.78f, 0.79f, 0.78f));
        for (int tick = 0; tick < 36; tick++) {
            float angle = MathUtils.PI2 * tick / 36f;
            float outer = radarRadius + 3f;
            float inner = outer - (tick % 3 == 0 ? 7f : 3f);
            shapes.line(radarX + MathUtils.cos(angle) * inner,
                radarY + MathUtils.sin(angle) * inner,
                radarX + MathUtils.cos(angle) * outer,
                radarY + MathUtils.sin(angle) * outer);
        }

        // Downtown is always available as a navigation point, even in free flight.
        radarContact.set(TerrainWorld.cityCenterX(), player.position.y, TerrainWorld.cityCenterZ())
            .sub(player.position).rot(inverseAircraftRotation);
        float cityDx = radarContact.x / radarRange * radarRadius;
        float cityDy = -radarContact.z / radarRange * radarRadius;
        float cityMarkerDistance = (float)Math.sqrt(cityDx * cityDx + cityDy * cityDy);
        if (cityMarkerDistance > radarRadius - 10f) {
            float edgeScale = (radarRadius - 10f) / Math.max(0.001f, cityMarkerDistance);
            cityDx *= edgeScale;
            cityDy *= edgeScale;
        }
        float cityMarkerX = radarX + cityDx;
        float cityMarkerY = radarY + cityDy;
        shapes.setColor(new Color(0.84f, 0.56f, 1f, 0.98f));
        shapes.rect(cityMarkerX - 4.5f, cityMarkerY - 4.5f, 9f, 9f);
        shapes.circle(cityMarkerX, cityMarkerY, 7f, 12);

        // CRAM sites are fixed air-defence contacts. Their amber diamonds
        // remain clipped to the radar edge when outside the selected range.
        for (CramBattery battery : cramBatteries) {
            if (!battery.active) continue;
            radarContact.set(battery.position).sub(player.position).rot(inverseAircraftRotation);
            float dx = radarContact.x / radarRange * radarRadius;
            float dy = -radarContact.z / radarRange * radarRadius;
            float distance = (float)Math.sqrt(dx * dx + dy * dy);
            if (distance > radarRadius - 7f) {
                float scale = (radarRadius - 7f) / Math.max(0.001f, distance);
                dx *= scale;
                dy *= scale;
            }
            float rx = radarX + dx, ry = radarY + dy;
            shapes.setColor(new Color(1f, 0.68f, 0.20f, 0.98f));
            shapes.rect(rx - 3.8f, ry - 3.8f, 7.6f, 7.6f);
            shapes.line(rx - 6f, ry, rx, ry + 6f);
            shapes.line(rx, ry + 6f, rx + 6f, ry);
            shapes.line(rx + 6f, ry, rx, ry - 6f);
            shapes.line(rx, ry - 6f, rx - 6f, ry);
        }

        // Hostile aircraft remain separate from ground-objective contacts.
        for (Enemy enemy : enemies) {
            if (!enemy.active) continue;
            radarContact.set(enemy.aircraft.position).sub(player.position).rot(inverseAircraftRotation);
            float rx = radarX + radarContact.x / radarRange * radarRadius;
            float ry = radarY - radarContact.z / radarRange * radarRadius;
            float dx = rx - radarX, dy = ry - radarY;
            if (dx * dx + dy * dy <= radarRadius * radarRadius) {
                shapes.setColor(enemy == target ? new Color(1f, 0.88f, 0.28f, 1f)
                    : new Color(1f, 0.32f, 0.25f, 1f));
                shapes.circle(rx, ry, enemy == target ? 4.5f : 3.2f, 10);
            }
        }
        if (multiplayerMode) {
            for (RemotePilot pilot : remotePilots.values()) {
                if (pilot.secondsSinceUpdate > 8f || pilot.health <= 0f) continue;
                radarContact.set(pilot.aircraft.position).sub(player.position).rot(inverseAircraftRotation);
                float dx = radarContact.x / radarRange * radarRadius;
                float dy = -radarContact.z / radarRange * radarRadius;
                float distance = (float)Math.sqrt(dx * dx + dy * dy);
                if (distance > radarRadius - 6f) {
                    float scale = (radarRadius - 6f) / Math.max(0.001f, distance);
                    dx *= scale;
                    dy *= scale;
                }
                float px = radarX + dx, py = radarY + dy;
                shapes.setColor(pilot == remoteTarget ? new Color(1f, 0.74f, 0.26f, 1f)
                    : new Color(0.32f, 0.90f, 1f, 0.98f));
                shapes.circle(px, py, pilot == remoteTarget ? 5.8f : 4.1f, 10);
                shapes.line(px - 6f, py, px + 6f, py);
                shapes.line(px, py - 6f, px, py + 6f);
            }
        }

        if (missionOneActive) {
            // Draw the three low-level flight gates and connect the remaining
            // checkpoints into a simple route. Cleared gates turn green.
            float previousX = radarX, previousY = radarY;
            for (int i = 0; i < MISSION_ONE_TUNNEL_COUNT; i++) {
                float tunnelZ = MISSION_TUNNEL_Z[i];
                float tunnelX = TerrainWorld.miningChannelCenterX(tunnelZ);
                radarContact.set(tunnelX, player.position.y, tunnelZ)
                    .sub(player.position).rot(inverseAircraftRotation);
                float dx = radarContact.x / radarRange * radarRadius;
                float dy = -radarContact.z / radarRange * radarRadius;
                float distance = (float)Math.sqrt(dx * dx + dy * dy);
                if (distance > radarRadius - 9f) {
                    float scale = (radarRadius - 9f) / Math.max(0.001f, distance);
                    dx *= scale;
                    dy *= scale;
                }
                float rx = radarX + dx, ry = radarY + dy;
                shapes.setColor(i < missionTunnelsCleared
                    ? new Color(0.28f, 0.88f, 0.57f, 0.96f)
                    : (i == missionTunnelsCleared
                        ? new Color(1f, 0.72f, 0.22f, 1f)
                        : new Color(0.35f, 0.82f, 0.94f, 0.92f)));
                if (i >= missionTunnelsCleared) {
                    shapes.line(previousX, previousY, rx, ry);
                    previousX = rx;
                    previousY = ry;
                }
                shapes.circle(rx, ry, 6.0f, 4);
                shapes.line(rx - 4f, ry, rx + 4f, ry);
                shapes.line(rx, ry - 4f, rx, ry + 4f);
            }

            // Red square contacts are the five hydraulic monitors that must
            // be destroyed. Keep them on the map edge when outside its scale.
            for (int i = 0; i < missionGroundGuns.size(); i++) {
                GroundGun gun = missionGroundGuns.get(i);
                if (!gun.active) continue;
                radarContact.set(gun.position).sub(player.position).rot(inverseAircraftRotation);
                float dx = radarContact.x / radarRange * radarRadius;
                float dy = -radarContact.z / radarRange * radarRadius;
                float distance = (float)Math.sqrt(dx * dx + dy * dy);
                if (distance > radarRadius - 8f) {
                    float scale = (radarRadius - 8f) / Math.max(0.001f, distance);
                    dx *= scale;
                    dy *= scale;
                }
                float rx = radarX + dx, ry = radarY + dy;
                shapes.setColor(new Color(1f, 0.16f, 0.14f, 1f));
                shapes.rect(rx - 4.8f, ry - 4.8f, 9.6f, 9.6f);
                shapes.line(rx - 8f, ry - 8f, rx - 3f, ry - 8f);
                shapes.line(rx + 3f, ry - 8f, rx + 8f, ry - 8f);
                shapes.line(rx - 8f, ry + 8f, rx - 3f, ry + 8f);
                shapes.line(rx + 3f, ry + 8f, rx + 8f, ry + 8f);
            }
        }

        // Player symbol: nose points toward the top of this heading-up map.
        shapes.setColor(new Color(0.45f, 0.96f, 1f, 1f));
        shapes.line(radarX, radarY + 7f, radarX - 6f, radarY - 5f);
        shapes.line(radarX, radarY + 7f, radarX + 6f, radarY - 5f);
        shapes.line(radarX - 6f, radarY - 5f, radarX + 6f, radarY - 5f);
        shapes.line(radarX - 9f, radarY, radarX - 5f, radarY);
        shapes.line(radarX + 5f, radarY, radarX + 9f, radarY);
        shapes.end();

        spriteBatch.begin();
        font.getData().setScale(0.78f);
        font.setColor(new Color(0.68f, 0.91f, 0.93f, 1f));
        font.draw(spriteBatch, missionOneActive ? "MISSION MAP  /  HEADING UP" : "RADAR  /  HEADING UP",
            radarX - 74f, radarY + radarRadius + 24f);
        font.setColor(new Color(0.92f, 0.94f, 0.91f, 0.92f));
        font.draw(spriteBatch, radarRangeLabel + " KM", radarX + radarRadius - 28f,
            radarY + radarRadius + 24f);
        font.setColor(new Color(0.84f, 0.56f, 1f, 1f));
        float cityDistanceKm = Vector3.dst(player.position.x, player.position.y, player.position.z,
            TerrainWorld.cityCenterX(), TerrainWorld.cityGroundLevel(), TerrainWorld.cityCenterZ()) / 1000f;
        font.draw(spriteBatch, "DOWNTOWN  " + String.format(java.util.Locale.ROOT, "%.1f KM", cityDistanceKm),
            radarX - 74f, radarY + radarRadius + 7f);
        if (missionOneActive) {
            font.setColor(new Color(1f, 0.36f, 0.31f, 1f));
            font.draw(spriteBatch, "RED  MONITORS  " + missionGunsDestroyed + "/"
                + MISSION_ONE_GUN_COUNT, radarX - 74f, radarY - radarRadius - 13f);
            font.setColor(new Color(0.42f, 0.86f, 0.94f, 1f));
            font.draw(spriteBatch, "GATES  " + missionTunnelsCleared + "/"
                + MISSION_ONE_TUNNEL_COUNT, radarX + 37f, radarY - radarRadius - 13f);
        }
        font.getData().setScale(1.05f);
        spriteBatch.end();

        drawMissionTargetBoxes(width, height);
        drawEnemyMissileBrackets(width, height);
        if (multiplayerMode) drawMultiplayerContacts(width, height);

        // Keep the lead/boresight reticle visible in all three camera modes.
        boolean hasLeadSolution = remoteTarget != null
            ? calculateRemoteGunAimPoint(remoteTarget) : calculateGunAimPoint(target);
        targetScreen.set(gunAimPoint);
        camera.project(targetScreen);
        if (targetScreen.z > 0f && targetScreen.x > 8f && targetScreen.x < width - 8f
            && targetScreen.y > 8f && targetScreen.y < height - 8f) {
            float reticleX = targetScreen.x;
            float reticleY = targetScreen.y;
            shapes.begin(ShapeRenderer.ShapeType.Line);
            shapes.setColor(hasLeadSolution ? new Color(1f, 0.76f, 0.24f, 0.96f)
                : new Color(0.36f, 0.92f, 1f, 0.92f));
            shapes.circle(reticleX, reticleY, 8f, 16);
            shapes.line(reticleX - 18f, reticleY, reticleX - 10f, reticleY);
            shapes.line(reticleX + 10f, reticleY, reticleX + 18f, reticleY);
            shapes.line(reticleX, reticleY - 18f, reticleX, reticleY - 10f);
            shapes.line(reticleX, reticleY + 10f, reticleX, reticleY + 18f);
            shapes.line(reticleX - 3f, reticleY, reticleX + 3f, reticleY);
            shapes.line(reticleX, reticleY - 3f, reticleX, reticleY + 3f);
            shapes.end();
        }




        // World-space red boxes identify every remaining monitor and tunnel.
        if (missionOneActive && !missionOneComplete) {
            shapes.begin(ShapeRenderer.ShapeType.Line);
            shapes.setColor(new Color(1f, 0.16f, 0.13f, 0.96f));
            for (GroundGun gun : missionGroundGuns) {
                if (!gun.active) continue;
                targetScreen.set(gun.position).add(0f, 13f, 0f);
                radarContact.set(targetScreen).sub(camera.position);
                if (radarContact.dot(camera.direction) <= 0f) continue;
                camera.project(targetScreen);
                if (targetScreen.z <= 0f || targetScreen.x < -40f || targetScreen.x > width + 40f
                    || targetScreen.y < -40f || targetScreen.y > height + 40f) continue;
                float box = MathUtils.clamp(2100f / Math.max(80f, player.position.dst(gun.position)), 10f, 26f);
                shapes.rect(targetScreen.x - box, targetScreen.y - box, box * 2f, box * 2f);
                shapes.line(targetScreen.x - box - 5f, targetScreen.y,
                    targetScreen.x - box + 3f, targetScreen.y);
                shapes.line(targetScreen.x + box - 3f, targetScreen.y,
                    targetScreen.x + box + 5f, targetScreen.y);
            }
            // The three tunnel passages are marked in order; the next is larger.
            for (int i = missionTunnelsCleared; i < MISSION_ONE_TUNNEL_COUNT; i++) {
                float tz = MISSION_TUNNEL_Z[i];
                float tx = TerrainWorld.miningChannelCenterX(tz);
                float ty = TerrainWorld.surfaceHeightAt(tx, tz) + 42f;
                targetScreen.set(tx, ty, tz);
                radarContact.set(targetScreen).sub(camera.position);
                if (radarContact.dot(camera.direction) <= 0f) continue;
                camera.project(targetScreen);
                if (targetScreen.z <= 0f || targetScreen.x < -40f || targetScreen.x > width + 40f
                    || targetScreen.y < -40f || targetScreen.y > height + 40f) continue;
                float box = i == missionTunnelsCleared ? 27f : 17f;
                shapes.setColor(new Color(1f, 0.16f, 0.13f, i == missionTunnelsCleared ? 1f : 0.62f));
                shapes.rect(targetScreen.x - box, targetScreen.y - box, box * 2f, box * 2f);
            }
            shapes.end();
        }

        drawAceThreeHud(width, height, headingDegrees, pitchDegrees, bankDegrees,
            targetName, targetDistance, locked);
        if (Gdx.input.isKeyJustPressed(Input.Keys.R)) startSandbox();
    }

    private void drawAceThreeHud(float width, float height, float headingDegrees,
                                  float pitchDegrees, float bankDegrees,
                                  String targetName, float targetDistance, boolean locked) {
        float cx = width * 0.5f;
        float cy = height * 0.52f;
        float roll = -bankDegrees * MathUtils.degreesToRadians;
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);

        float tapeWidth = Math.min(330f, width * 0.34f);
        float tapeX = cx - tapeWidth * 0.5f;
        float tapeY = height - 92f;
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        shapes.setColor(new Color(0.012f, 0.045f, 0.060f, 0.76f));
        shapes.rect(tapeX, tapeY - 8f, tapeWidth, 42f);
        shapes.setColor(new Color(0.18f, 0.78f, 0.87f, 0.70f));
        shapes.rect(cx - 1.2f, tapeY - 9f, 2.4f, 44f);
        shapes.end();

        shapes.begin(ShapeRenderer.ShapeType.Line);
        shapes.setColor(new Color(0.26f, 0.86f, 0.92f, 0.88f));
        for (int tick = -6; tick <= 6; tick++) {
            float x = cx + tick * (tapeWidth / 14f);
            float tickHeight = tick % 2 == 0 ? 13f : 7f;
            shapes.line(x, tapeY + 13f, x, tapeY + 13f - tickHeight);
        }

        // Pitch ladder banks with the airframe; the aircraft reference stays fixed.
        shapes.setColor(new Color(0.28f, 0.86f, 0.90f, 0.78f));
        for (int mark = -30; mark <= 30; mark += 10) {
            if (mark == 0) continue;
            float dy = (pitchDegrees - mark) * 2.55f;
            if (Math.abs(dy) > height * 0.23f) continue;
            float half = mark % 20 == 0 ? 27f : 16f;
            float dx = half * (float)Math.cos(roll);
            float dyRoll = half * (float)Math.sin(roll);
            shapes.line(cx - dx, cy + dy - dyRoll, cx + dx, cy + dy + dyRoll);
            shapes.line(cx - dx, cy + dy - dyRoll, cx - dx + 5f, cy + dy - dyRoll - 4f);
            shapes.line(cx + dx, cy + dy + dyRoll, cx + dx - 5f, cy + dy + dyRoll + 4f);
        }
        shapes.setColor(new Color(0.28f, 0.90f, 0.95f, 0.96f));
        shapes.line(cx - 36f, cy, cx - 11f, cy);
        shapes.line(cx + 11f, cy, cx + 36f, cy);
        shapes.line(cx - 36f, cy, cx - 36f, cy - 7f);
        shapes.line(cx + 36f, cy, cx + 36f, cy - 7f);
        shapes.line(cx - 5f, cy, cx + 5f, cy);
        shapes.line(cx, cy - 5f, cx, cy + 5f);

        float frameX = width * 0.16f, frameY = height * 0.15f;
        shapes.setColor(new Color(0.18f, 0.73f, 0.82f, 0.42f));
        shapes.line(frameX, frameY, frameX + 22f, frameY);
        shapes.line(frameX, frameY, frameX, frameY + 18f);
        shapes.line(width - frameX, frameY, width - frameX - 22f, frameY);
        shapes.line(width - frameX, frameY, width - frameX, frameY + 18f);
        shapes.line(frameX, height - frameY, frameX + 22f, height - frameY);
        shapes.line(frameX, height - frameY, frameX, height - frameY - 18f);
        shapes.line(width - frameX, height - frameY, width - frameX - 22f, height - frameY);
        shapes.line(width - frameX, height - frameY, width - frameX, height - frameY - 18f);
        shapes.end();

        float panelW = 230f, panelH = 104f;
        float panelX = width - panelW - 24f, panelY = 176f;
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        shapes.setColor(new Color(0.012f, 0.040f, 0.055f, 0.78f));
        shapes.rect(panelX, panelY, panelW, panelH);
        shapes.end();
        shapes.begin(ShapeRenderer.ShapeType.Line);
        shapes.setColor(new Color(0.22f, 0.76f, 0.84f, 0.72f));
        shapes.rect(panelX, panelY, panelW, panelH);
        shapes.line(panelX, panelY + panelH - 23f, panelX + panelW, panelY + panelH - 23f);
        shapes.end();

        spriteBatch.begin();
        font.getData().setScale(0.76f);
        font.setColor(new Color(0.34f, 0.90f, 0.94f, 1f));
        font.draw(spriteBatch, "TACTICAL DISPLAY  /  FCS", panelX + 11f, panelY + panelH - 7f);
        font.setColor(locked ? new Color(1f, 0.76f, 0.27f, 1f)
            : new Color(0.77f, 0.91f, 0.92f, 1f));
        String range = targetDistance < 0f ? "---" : String.format(java.util.Locale.ROOT,
            "%.2f KM", targetDistance / 1000f);
        font.draw(spriteBatch, "TRACK  " + (locked ? "LOCK" : "SEARCH"),
            panelX + 11f, panelY + 61f);
        font.draw(spriteBatch, "TGT  " + targetName + "   RNG  " + range,
            panelX + 11f, panelY + 42f);
        boolean hasGun = player.stats.armed;
        boolean hasMissileRail = player.stats.armed && player.stats != AircraftStats.P40;
        font.setColor(new Color(0.40f, 0.88f, 0.89f, 1f));
        font.draw(spriteBatch, "GUN  " + (hasGun ? "READY" : "N/A")
            + "     MSL  " + (hasMissileRail ? "INF" : "N/A"),
            panelX + 11f, panelY + 23f);
        font.setColor(hasMissileRail
            ? (missileCooldown <= 0.02f ? new Color(0.32f, 1f, 0.70f, 1f)
                : new Color(1f, 0.72f, 0.27f, 1f))
            : new Color(0.60f, 0.72f, 0.75f, 1f));
        String missileState = !hasMissileRail ? "NO MISSILE RAILS"
            : (missileCooldown <= 0.02f ? "MISSILE  READY"
                : "MISSILE  RELOAD  " + String.format(java.util.Locale.ROOT, "%.1f", missileCooldown) + "S");
        font.draw(spriteBatch, missileState, panelX + 11f, panelY + 6f);
        font.getData().setScale(1.05f);
        spriteBatch.end();

        spriteBatch.begin();
        font.getData().setScale(0.72f);
        font.setColor(new Color(0.84f, 0.94f, 0.92f, 0.98f));
        for (int tick = -3; tick <= 3; tick++) {
            int bearing = Math.floorMod(Math.round(headingDegrees) + tick * 10, 360);
            if (tick == 0 || tick % 2 == 0) {
                font.draw(spriteBatch, String.format(java.util.Locale.ROOT, "%03d", bearing),
                    cx + tick * (tapeWidth / 7f) - 10f, tapeY + 30f);
            }
        }
        font.draw(spriteBatch, "HDG", cx - 12f, tapeY - 13f);
        font.draw(spriteBatch, "PITCH  " + String.format(java.util.Locale.ROOT, "%+.0f", pitchDegrees)
            + "    BANK  " + String.format(java.util.Locale.ROOT, "%+.0f", bankDegrees),
            cx - 88f, cy - 52f);
        font.getData().setScale(1.05f);
        spriteBatch.end();
        Gdx.gl.glDisable(GL20.GL_BLEND);
    }

    private void drawOpenWorldHud(float width, float height) {
        shapes.setProjectionMatrix(cameraProjection(width, height));
        openWorld.drawMinimap(shapes, width, height);
        if (radioTimer > 0f && !radioText.isEmpty()) {
            shapes.begin(ShapeRenderer.ShapeType.Filled);
            drawRadioBackdrop(width, height);
            shapes.end();
        }

        spriteBatch.setProjectionMatrix(cameraProjection(width, height));
        spriteBatch.begin();
        font.getData().setScale(1.02f);
        font.setColor(Color.WHITE);
        font.draw(spriteBatch, "CRIMSON SKIES  /  " + openWorld.getRegionName(), 22f, height - 28f);
        font.setColor(new Color(0.66f, 0.88f, 0.93f, 1f));
        font.draw(spriteBatch, openWorld.getStatusName()
            + "    /    CASH  $" + openWorld.getCash()
            + "    /    HEALTH  " + (int)openWorld.getHealth() + "%"
            + "    /    AMMO  " + openWorld.getAmmoDisplay()
            + "    /    PEOPLE  " + openWorld.getNearbyPedestrianCount()
            + "    /    WILDLIFE  " + openWorld.getNearbyAnimalCount(),
            22f, height - 55f);
        int stars = openWorld.getWantedStars();
        String wanted = "WANTED  ";
        for (int i = 0; i < 5; i++) wanted += i < stars ? "* " : "- ";
        font.setColor(stars > 0 ? new Color(1f, 0.28f, 0.20f, 1f)
            : new Color(0.76f, 0.80f, 0.81f, 1f));
        font.draw(spriteBatch, wanted, 22f, height - 84f);
        font.setColor(new Color(0.88f, 0.89f, 0.84f, 0.96f));
        font.draw(spriteBatch, openWorld.isDriving()
            ? "W / S  DRIVE     A / D  STEER     SPACE  BRAKE     B  REFUEL $50     F  EXIT VEHICLE"
            : "MOUSE  LOOK     W / S  FORWARD / BACK     A / D  STRAFE     R  SPRINT     Q / E  TURN     CTRL  CROUCH     SPACE  JUMP     RMB  AIM     Z  FIRE     G  RELOAD     F  VEHICLE",
            22f, 28f);
        if (!openWorld.getMessage().isEmpty()) {
            font.setColor(new Color(1f, 0.70f, 0.35f, 1f));
            font.draw(spriteBatch, openWorld.getMessage(), 22f, 112f);
        }
        if (openWorld.isDriving()) {
            font.setColor(new Color(0.94f, 0.94f, 0.86f, 1f));
            font.draw(spriteBatch, "SPEED  " + (int)openWorld.getSpeedKph() + " KM/H"
                + "    FUEL  " + openWorld.getFuelPercent() + "%",
                width - 360f, 28f);
        } else {
            font.setColor(new Color(0.62f, 0.83f, 0.91f, 0.94f));
            font.draw(spriteBatch, "STAMINA", 22f, height - 128f);
        }
        drawRadio(width, height);
        font.setColor(Color.WHITE);
        font.getData().setScale(1.05f);
        spriteBatch.end();

        shapes.begin(ShapeRenderer.ShapeType.Filled);
        shapes.setColor(new Color(0.025f, 0.035f, 0.040f, 0.88f));
        shapes.rect(22f, height - 112f, 176f, 8f);
        shapes.setColor(openWorld.getHealth() > 30f
            ? new Color(0.24f, 0.83f, 0.57f, 0.96f)
            : new Color(1f, 0.25f, 0.18f, 0.98f));
        shapes.rect(22f, height - 112f,
            176f * MathUtils.clamp(openWorld.getHealth() / 100f, 0f, 1f), 8f);
        if (!openWorld.isDriving()) {
            shapes.setColor(new Color(0.025f, 0.035f, 0.040f, 0.88f));
            shapes.rect(22f, height - 142f, 176f, 6f);
            shapes.setColor(new Color(0.28f, 0.70f, 0.96f, 0.96f));
            shapes.rect(22f, height - 142f,
                176f * MathUtils.clamp(openWorld.getStamina() / 100f, 0f, 1f), 6f);
        }
        shapes.end();

        // Small unobtrusive aiming reticle for the actual on-foot sidearm.
        if (!openWorld.isDriving()) {
            shapes.begin(ShapeRenderer.ShapeType.Line);
            shapes.setColor(new Color(1f, 0.86f, 0.54f, 0.88f));
            float cx = width * 0.5f, cy = height * 0.52f;
            shapes.line(cx - 8f, cy, cx - 3f, cy);
            shapes.line(cx + 3f, cy, cx + 8f, cy);
            shapes.line(cx, cy - 8f, cx, cy - 3f);
            shapes.line(cx, cy + 3f, cx, cy + 8f);
            shapes.end();
        }
    }

    /** Draw screen-space objective boxes directly over the active mine monitors. */
    private void drawMissionTargetBoxes(float width, float height) {
        if (!missionOneActive || missionOneComplete) return;

        shapes.begin(ShapeRenderer.ShapeType.Line);
        for (int i = 0; i < missionGroundGuns.size(); i++) {
            GroundGun gun = missionGroundGuns.get(i);
            if (!gun.active) continue;

            targetScreen.set(gun.position).add(0f, 13f, 0f);
            radarContact.set(targetScreen).sub(camera.position);
            if (radarContact.dot(camera.direction) <= 0f) continue;

            camera.project(targetScreen);
            if (targetScreen.x < 8f || targetScreen.x > width - 8f
                || targetScreen.y < 8f || targetScreen.y > height - 8f) continue;

            float distance = player.position.dst(gun.position);
            float box = MathUtils.clamp(26f - distance * 0.0018f, 13f, 25f);
            float x = targetScreen.x, y = targetScreen.y;
            shapes.setColor(new Color(1f, 0.19f, 0.15f, 0.96f));
            shapes.rect(x - box, y - box, box * 2f, box * 2f);
            float corner = Math.min(9f, box * 0.48f);
            shapes.line(x - box - 3f, y - box, x - box + corner, y - box);
            shapes.line(x - box, y - box, x - box, y - box + corner);
            shapes.line(x + box - corner, y - box, x + box + 3f, y - box);
            shapes.line(x + box, y - box, x + box, y - box + corner);
            shapes.line(x - box - 3f, y + box, x - box + corner, y + box);
            shapes.line(x - box, y + box - corner, x - box, y + box);
            shapes.line(x + box - corner, y + box, x + box + 3f, y + box);
            shapes.line(x + box, y + box - corner, x + box, y + box);
        }
        shapes.end();

        spriteBatch.begin();
        font.getData().setScale(0.82f);
        for (int i = 0; i < missionGroundGuns.size(); i++) {
            GroundGun gun = missionGroundGuns.get(i);
            if (!gun.active) continue;

            targetScreen.set(gun.position).add(0f, 13f, 0f);
            radarContact.set(targetScreen).sub(camera.position);
            if (radarContact.dot(camera.direction) <= 0f) continue;
            camera.project(targetScreen);
            if (targetScreen.x < 8f || targetScreen.x > width - 105f
                || targetScreen.y < 8f || targetScreen.y > height - 8f) continue;

            font.setColor(new Color(1f, 0.38f, 0.32f, 0.98f));
            font.draw(spriteBatch, "MONITOR " + (i + 1),
                targetScreen.x + 18f, targetScreen.y + 4f);
        }
        font.getData().setScale(1.05f);
        spriteBatch.end();
    }

    private com.badlogic.gdx.math.Matrix4 cameraProjection(float width, float height) {
        return new com.badlogic.gdx.math.Matrix4().setToOrtho2D(0f, 0f, width, height);
    }

    private void rebuildLowResolutionBuffer(int screenWidth, int screenHeight) {
        if (screenWidth <= 0 || screenHeight <= 0) return;
        if (lowResolutionBuffer != null) {
            lowResolutionBuffer.dispose();
            lowResolutionBuffer = null;
        }
        // Render close to the display's native resolution. The old 480x270
        // buffer made aircraft, tracers and terrain edges look blocky.
        // Cap very large displays at 1920x1080 to keep framebuffer use sensible.
        float scale = Math.min(1f, Math.min(1920f / screenWidth, 1080f / screenHeight));
        lowResolutionWidth = Math.max(320, Math.round(screenWidth * scale));
        lowResolutionHeight = Math.max(240, Math.round(screenHeight * scale));
        lowResolutionBuffer = new FrameBuffer(Pixmap.Format.RGBA8888,
            lowResolutionWidth, lowResolutionHeight, true);
        lowResolutionBuffer.getColorBufferTexture().setFilter(
            Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
    }

    @Override
    public void resize(int width, int height) {
        rebuildLowResolutionBuffer(width, height);
        if (camera != null && height > 0) {
            camera.viewportWidth = width;
            camera.viewportHeight = height;
            camera.update();
        }
    }

    @Override
    public void dispose() {
        modelBatch.dispose();
        spriteBatch.dispose();
        if (lowResolutionBuffer != null) lowResolutionBuffer.dispose();
        shapes.dispose();
        font.dispose();
        if (playerAircraftModels != null) for (AircraftModel model : playerAircraftModels) model.dispose();
        if (cloudFormationModel != null) cloudFormationModel.dispose();
        cloudInstances.clear();
        if (terrainWorld != null) terrainWorld.dispose();
        if (openWorld != null) openWorld.dispose();
        playerBulletModel.dispose();
        enemyBulletModel.dispose();
        missileModel.dispose();
        missileFlameModel.dispose();
        missileCoreModel.dispose();
        if (vaporConeModel != null) vaporConeModel.dispose();
        if (vaporStreakModel != null) vaporStreakModel.dispose();
        if (explosionFireModel != null) explosionFireModel.dispose();
        if (explosionSmokeModel != null) explosionSmokeModel.dispose();
        if (explosionDebrisModel != null) explosionDebrisModel.dispose();
        if (explosionFireTexture != null) explosionFireTexture.dispose();
        if (explosionSmokeTexture != null) explosionSmokeTexture.dispose();
        if (sunsetSkyDomeModel != null) sunsetSkyDomeModel.dispose();
        if (sunsetSkyTexture != null) sunsetSkyTexture.dispose();
        if (explosionSparkModel != null) explosionSparkModel.dispose();
        if (landingStrutModel != null) landingStrutModel.dispose();
        if (landingWheelModel != null) landingWheelModel.dispose();
        if (damageMarkModel != null) damageMarkModel.dispose();
        if (missionGunBaseModel != null) missionGunBaseModel.dispose();
        if (missionGunBarrelModel != null) missionGunBarrelModel.dispose();
        if (cramBaseModel != null) cramBaseModel.dispose();
        if (cramBarrelModel != null) cramBarrelModel.dispose();
        if (bossModel != null) bossModel.dispose();
        if (explosionRingModel != null) explosionRingModel.dispose();
        if (pickupModels != null) for (Model model : pickupModels) model.dispose();
    }

    private static final class AirframeShape {
        final float length, wingSpan, rootChord, tipChord, sweep, wingY;
        final float tailSpan, tailChord, tailSweep, engineSpacing;
        final float bodyWidth, bodyHeight, tailCant;
        final int engineCount, tailCount;
        final boolean canards, propeller, highWing, longChines;
        final Color paint, trim;

        AirframeShape(float length, float wingSpan, float rootChord, float tipChord,
                      float sweep, float wingY, float tailSpan, float tailChord,
                      float tailSweep, float engineSpacing, int engineCount, int tailCount,
                      boolean canards, boolean propeller, boolean highWing,
                      float bodyWidth, float bodyHeight, float tailCant, boolean longChines,
                      Color paint, Color trim) {
            this.length=length; this.wingSpan=wingSpan; this.rootChord=rootChord;
            this.tipChord=tipChord; this.sweep=sweep; this.wingY=wingY;
            this.tailSpan=tailSpan; this.tailChord=tailChord; this.tailSweep=tailSweep;
            this.engineSpacing=engineSpacing; this.engineCount=engineCount; this.tailCount=tailCount;
            this.canards=canards; this.propeller=propeller; this.highWing=highWing;
            this.bodyWidth=bodyWidth; this.bodyHeight=bodyHeight; this.tailCant=tailCant;
            this.longChines=longChines; this.paint=paint; this.trim=trim;
        }
    }

    private static final class AircraftStats {
        static final AircraftStats F16 = new AircraftStats("F-16",0.98f,1.00f,0.95f,1.00f,1.00f,1.00f,
            1.00f,1.00f,1.00f,1.00f,1.00f,260f,0.56f,650f,92f,44f,15000f,true,false,
            new AirframeShape(16.0f,11.0f,4.7f,1.55f,2.65f,-0.08f,5.2f,2.1f,1.7f,1.55f,1,1,false,false,false,1.0f,0.95f,0f,false,
                new Color(0.43f,0.49f,0.54f,1f),new Color(0.70f,0.74f,0.77f,1f)));
        static final AircraftStats F14 = new AircraftStats("F-14",0.92f,1.08f,0.90f,0.82f,1.02f,1.08f,
            0.86f,0.78f,0.88f,0.96f,1.10f,245f,0.58f,650f,90f,44f,14500f,true,false,
            new AirframeShape(19.1f,19.5f,6.1f,2.1f,5.1f,-0.08f,7.0f,2.25f,2.2f,1.5f,2,2,false,false,false,1.05f,1.02f,0.35f,false,
                new Color(0.40f,0.48f,0.57f,1f),new Color(0.76f,0.78f,0.80f,1f)));
        static final AircraftStats F15 = new AircraftStats("F-15",1.12f,1.12f,1.03f,0.92f,1.00f,1.05f,
            0.90f,0.84f,0.78f,1.03f,0.92f,300f,0.58f,650f,95f,46f,16000f,true,false,
            new AirframeShape(19.4f,13.0f,4.8f,1.7f,3.6f,-0.08f,6.1f,2.0f,1.6f,1.4f,2,2,false,false,false,1.05f,1.0f,0.42f,false,
                new Color(0.59f,0.62f,0.65f,1f),new Color(0.80f,0.82f,0.84f,1f)));
        static final AircraftStats F22 = new AircraftStats("F-22",1.08f,1.17f,1.00f,0.99f,1.16f,1.08f,
            1.02f,0.98f,0.90f,1.02f,0.96f,285f,0.59f,700f,102f,48f,18000f,true,false,
            new AirframeShape(18.9f,13.6f,5.25f,1.45f,4.75f,-0.12f,5.9f,2.15f,2.7f,1.65f,2,2,false,false,false,1.10f,0.92f,0.72f,true,
                new Color(0.28f,0.34f,0.39f,1f),new Color(0.58f,0.64f,0.68f,1f)));
        static final AircraftStats F35 = new AircraftStats("F-35",0.99f,1.10f,1.12f,0.88f,1.14f,1.15f,
            0.90f,0.80f,0.82f,0.94f,0.96f,250f,0.58f,700f,92f,44f,15500f,true,false,
            new AirframeShape(15.7f,10.7f,5.0f,1.9f,3.3f,-0.10f,4.6f,1.9f,1.9f,0f,1,1,false,false,false,1.16f,0.98f,0.25f,true,
                new Color(0.43f,0.47f,0.51f,1f),new Color(0.70f,0.73f,0.76f,1f)));
        static final AircraftStats FA18 = new AircraftStats("F/A-18",0.98f,1.06f,1.10f,0.94f,1.06f,1.03f,
            0.98f,0.92f,1.02f,1.02f,1.00f,255f,0.57f,650f,90f,44f,15000f,true,false,
            new AirframeShape(17.1f,12.3f,5.0f,1.8f,2.9f,-0.10f,5.3f,1.9f,1.9f,1.42f,2,2,false,false,false,1.08f,1.0f,0.40f,false,
                new Color(0.46f,0.51f,0.56f,1f),new Color(0.78f,0.81f,0.84f,1f)));
        static final AircraftStats MIG29 = new AircraftStats("MiG-29",1.06f,1.10f,0.88f,0.94f,0.95f,0.96f,
            0.96f,0.94f,0.96f,1.00f,1.00f,275f,0.58f,650f,95f,45f,15500f,true,false,
            new AirframeShape(17.3f,11.4f,5.0f,1.65f,3.7f,-0.06f,5.5f,1.95f,1.7f,1.35f,2,2,false,false,false,1.08f,1.0f,0.32f,false,
                new Color(0.43f,0.50f,0.60f,1f),new Color(0.72f,0.77f,0.81f,1f)));
        static final AircraftStats TYPHOON = new AircraftStats("TYPHOON",1.12f,1.15f,1.06f,1.10f,1.08f,1.00f,
            1.08f,1.12f,1.04f,1.02f,0.98f,285f,0.56f,650f,98f,46f,15500f,true,false,
            new AirframeShape(16.0f,11.0f,4.55f,1.55f,3.95f,-0.06f,4.8f,1.8f,2.0f,1.28f,2,1,true,false,false,0.96f,0.94f,0f,false,
                new Color(0.54f,0.59f,0.64f,1f),new Color(0.78f,0.81f,0.83f,1f)));
        static final AircraftStats RAFALE = new AircraftStats("RAFALE",1.05f,1.10f,1.02f,1.04f,1.02f,1.00f,
            1.04f,1.06f,1.05f,1.00f,1.02f,270f,0.56f,650f,94f,45f,14500f,true,false,
            new AirframeShape(15.3f,10.9f,4.65f,1.65f,3.65f,-0.06f,4.8f,1.8f,2.0f,1.22f,2,1,true,false,false,0.98f,0.94f,0f,false,
                new Color(0.56f,0.59f,0.62f,1f),new Color(0.80f,0.82f,0.84f,1f)));
        static final AircraftStats GRIPEN = new AircraftStats("GRIPEN",0.99f,1.02f,0.94f,1.16f,0.94f,0.91f,
            1.08f,1.16f,1.12f,1.04f,0.98f,235f,0.53f,650f,91f,44f,15000f,true,false,
            new AirframeShape(14.1f,8.4f,4.15f,1.28f,3.45f,-0.02f,4.2f,1.7f,1.8f,0f,1,1,true,false,false,0.90f,0.88f,0f,false,
                new Color(0.40f,0.48f,0.55f,1f),new Color(0.73f,0.77f,0.80f,1f)));
        static final AircraftStats SU27 = new AircraftStats("Su-27",1.10f,1.13f,1.00f,0.86f,1.13f,1.12f,
            0.94f,0.78f,0.86f,1.02f,1.05f,295f,0.62f,700f,98f,46f,15500f,true,false,
            new AirframeShape(21.9f,14.7f,5.65f,1.85f,4.25f,-0.08f,6.7f,2.2f,1.7f,1.58f,2,2,false,false,false,1.15f,1.05f,0.34f,false,
                new Color(0.38f,0.50f,0.62f,1f),new Color(0.76f,0.82f,0.86f,1f)));
        static final AircraftStats P40 = new AircraftStats("P-40 WARHAWK",0.72f,0.50f,0.90f,0.64f,0.88f,1.08f,
            0.72f,0.58f,0.92f,1.08f,1.24f,165f,0.74f,520f,80f,50f,8800f,true,false,
            new AirframeShape(9.7f,11.38f,3.25f,1.18f,0.90f,-0.18f,4.0f,1.45f,0.55f,0f,1,1,false,true,false,1.10f,1.00f,0f,false,
                new Color(0.26f,0.36f,0.22f,1f),new Color(0.78f,0.70f,0.32f,1f)));
        static final AircraftStats T6 = new AircraftStats("T-6 TEXAN",0.58f,0.0f,0.0f,0.58f,0.94f,0.84f,
            0.70f,0.55f,0.88f,1.05f,1.36f,105f,0.70f,520f,70f,56f,5200f,false,false,
            new AirframeShape(9.7f,12.8f,2.55f,1.05f,0.45f,1.32f,3.8f,1.35f,0.55f,0f,1,1,false,true,true,0.78f,0.72f,0f,false,
                new Color(0.74f,0.57f,0.19f,1f),new Color(0.91f,0.78f,0.33f,1f)));
        static final AircraftStats SR71 = new AircraftStats("SR-71 BLACKBIRD",6.10f,0f,0f,0.28f,1.15f,1.35f,
            0.23f,0.15f,0.18f,0.22f,0.82f,1080f,0.90f,7200f,520f,55f,26000f,false,true,
            new AirframeShape(32.7f,16.94f,12.2f,2.25f,10.3f,-0.08f,4.8f,2.1f,4.1f,5.3f,2,2,false,false,false,1.22f,0.56f,0.68f,true,
                new Color(0.105f,0.12f,0.14f,1f),new Color(0.30f,0.34f,0.38f,1f)));
        // Pure delta-wing French interceptor: broad root chord and near-zero
        // tip chord create a strong triangular planform from the top view.
        static final AircraftStats MIRAGE2000 = new AircraftStats("MIRAGE 2000",1.02f,1.08f,0.96f,1.08f,0.98f,0.98f,
            1.05f,1.15f,1.06f,1.04f,0.98f,275f,0.55f,670f,94f,46f,15500f,true,false,
            new AirframeShape(14.4f,9.4f,8.0f,0.18f,7.15f,-0.08f,1.8f,0.72f,1.3f,0f,1,1,false,false,false,0.95f,0.92f,0f,false,
                new Color(0.49f,0.55f,0.61f,1f),new Color(0.82f,0.85f,0.86f,1f)));
        // Saab 35's distinctive compound/double-delta wing and single fin.
        static final AircraftStats DRAKEN = new AircraftStats("SAAB 35 DRAKEN",0.98f,1.00f,0.82f,1.00f,0.94f,0.96f,
            1.00f,1.08f,1.10f,1.03f,1.02f,255f,0.56f,640f,91f,45f,14500f,true,false,
            new AirframeShape(15.3f,9.8f,7.0f,0.30f,5.45f,-0.08f,1.55f,0.66f,1.0f,0f,1,1,false,false,false,0.96f,0.88f,0f,false,
                new Color(0.37f,0.46f,0.53f,1f),new Color(0.76f,0.80f,0.83f,1f)));
        // F-106-inspired high-speed delta interceptor: fast but less nimble.
        static final AircraftStats F106 = new AircraftStats("F-106 DELTA DART",1.16f,1.12f,0.70f,0.78f,0.91f,1.10f,
            0.88f,0.84f,0.92f,1.00f,0.94f,305f,0.59f,740f,104f,50f,17500f,true,false,
            new AirframeShape(17.6f,11.9f,9.0f,0.22f,8.2f,-0.08f,1.35f,0.60f,1.1f,0f,1,1,false,false,false,1.08f,1.02f,0f,false,
                new Color(0.56f,0.60f,0.63f,1f),new Color(0.85f,0.86f,0.82f,1f)));
        // Baron Von Crumb's crimson super-fighter uses the procedural builder.
        static final AircraftStats BARON = new AircraftStats("BARON X",1.25f,1.25f,1.0f,1.22f,1.15f,1.35f,
            1.16f,1.18f,1.20f,1.02f,0.90f,340f,0.74f,800f,110f,50f,19000f,true,false,
            new AirframeShape(21.0f,14.6f,6.2f,2.0f,5.6f,-0.10f,6.3f,2.3f,2.2f,1.5f,2,2,false,false,false,1.2f,1.05f,0.55f,true,
                new Color(0.46f,0.05f,0.07f,1f),new Color(0.96f,0.74f,0.24f,1f)));

        final String name;
        final float speed, airToAir, airToGround, mobility, stability, defense;
        final float pitchControl, rollControl, yawControl, liftScale, dragScale;
        final float maxVelocity, modelScale, initialAltitude, initialSpeed, initialThrottle, maxAltitude;
        final boolean armed, isBlackbird;
        final AirframeShape shape;

        AircraftStats(String name,float speed,float airToAir,float airToGround,float mobility,
                      float stability,float defense,float pitchControl,float rollControl,float yawControl,
                      float liftScale,float dragScale,float maxVelocity,float modelScale,float initialAltitude,
                      float initialSpeed,float initialThrottle,float maxAltitude,boolean armed,boolean isBlackbird,
                      AirframeShape shape) {
            this.name=name; this.speed=speed; this.airToAir=airToAir; this.airToGround=airToGround;
            this.mobility=mobility; this.stability=stability; this.defense=defense;
            this.pitchControl=pitchControl; this.rollControl=rollControl; this.yawControl=yawControl;
            this.liftScale=liftScale; this.dragScale=dragScale; this.maxVelocity=maxVelocity;
            this.modelScale=modelScale; this.initialAltitude=initialAltitude; this.initialSpeed=initialSpeed;
            this.initialThrottle=initialThrottle; this.maxAltitude=maxAltitude; this.armed=armed;
            this.isBlackbird=isBlackbird; this.shape=shape;
        }
    }

    private static final class AircraftModel {
        final Model airframe, aileron, tailControl, rudder, propeller;
        final Model glbBody, glbWingLeft, glbWingRight, glbTail;
        final AirframeShape shape;
        final float wingSpan, length, tailSpan, glbScale;
        final boolean hasPropeller, glb;

        AircraftModel(Model airframe,Model aileron,Model tailControl,Model rudder,Model propeller,
                      AirframeShape shape,boolean hasPropeller,
                      Model glbBody,Model glbWingLeft,Model glbWingRight,Model glbTail) {
            this.airframe=airframe; this.aileron=aileron; this.tailControl=tailControl;
            this.rudder=rudder; this.propeller=propeller; this.shape=shape;
            this.wingSpan=shape.wingSpan; this.length=shape.length; this.tailSpan=shape.tailSpan;
            this.hasPropeller=hasPropeller;
            this.glbBody=glbBody; this.glbWingLeft=glbWingLeft;
            this.glbWingRight=glbWingRight; this.glbTail=glbTail;
            this.glb=glbBody!=null;
            this.glbScale=shape.length/16f;
        }

        void dispose() {
            if(airframe!=null)airframe.dispose();
            if(aileron!=null)aileron.dispose();
            if(tailControl!=null)tailControl.dispose();
            if(rudder!=null)rudder.dispose();
            if(propeller!=null)propeller.dispose();
            if(glbBody!=null)glbBody.dispose();
            if(glbWingLeft!=null)glbWingLeft.dispose();
            if(glbWingRight!=null)glbWingRight.dispose();
            if(glbTail!=null)glbTail.dispose();
        }
    }

    private final class DamageMark {
        final Vector3 localPosition;
        final Vector3 localNormal;
        final float size;
        final float rotation;
        final ModelInstance instance;

        DamageMark(Vector3 localPosition, Vector3 localNormal, float size) {
            this.localPosition = new Vector3(localPosition);
            this.localNormal = new Vector3(localNormal);
            this.size = size;
            rotation = MathUtils.random(-180f, 180f);
            instance = new ModelInstance(damageMarkModel);
        }
    }

    private final class Aircraft {
        final Vector3 position;
        final boolean hostile;
        final float modelScale;
        final Quaternion orientation = new Quaternion();
        final List<DamageMark> damageMarks = new ArrayList<>();
        final ModelInstance[] landingStruts;
        final ModelInstance[] landingWheels;
        final ModelInstance[] engineFlames = new ModelInstance[2];
        final ModelInstance[] engineCores = new ModelInstance[2];
        AircraftModel modelAsset;
        ModelInstance visual;
        ModelInstance glbBodyInstance;
        ModelInstance glbWingLeftInstance;
        ModelInstance glbWingRightInstance;
        ModelInstance glbTailInstance;
        ModelInstance leftAileron;
        ModelInstance rightAileron;
        ModelInstance leftTailControl;
        ModelInstance rightTailControl;
        ModelInstance rudder;
        ModelInstance propeller;
        AircraftStats stats;
        float leftElevonDeflection;
        float rightElevonDeflection;
        float tailDeflection;
        float rudderDeflection;
        float leftWingDamage;
        float rightWingDamage;
        float tailDamage;
        float fuselageDamage;
        float engineDamage;
        float damageSmokeTimer;
        boolean leftWingDetached;
        boolean rightWingDetached;
        boolean tailDetached;
        boolean destroyedVisual;

        Aircraft(boolean hostile, Vector3 position, AircraftModel source,
                 float modelScale, AircraftStats stats) {
            this.hostile = hostile;
            this.position = new Vector3(position);
            this.modelScale = modelScale;
            this.stats = stats;
            // Every aircraft is created in a known, level attitude. Do not
            // inherit any attitude from a previous aircraft or menu preview.
            this.orientation.idt();
            configureVisual(source);
            for (int i = 0; i < engineFlames.length; i++) {
                engineFlames[i] = new ModelInstance(missileFlameModel);
                engineCores[i] = new ModelInstance(missileCoreModel);
            }
            landingStruts = new ModelInstance[] {
                new ModelInstance(landingStrutModel), new ModelInstance(landingStrutModel),
                new ModelInstance(landingStrutModel)
            };
            landingWheels = new ModelInstance[] {
                new ModelInstance(landingWheelModel), new ModelInstance(landingWheelModel),
                new ModelInstance(landingWheelModel)
            };
        }

        void changeModel(AircraftModel source, AircraftStats replacementStats) {
            stats = replacementStats;
            configureVisual(source);
            resetDamage();
        }

        void resetDamage() {
            damageMarks.clear();
            leftWingDamage = rightWingDamage = tailDamage = fuselageDamage = 0f;
            engineDamage = 0f;
            damageSmokeTimer = 0f;
            leftWingDetached = rightWingDetached = false;
            tailDetached = false;
            destroyedVisual = false;
        }

        private void configureVisual(AircraftModel source) {
            modelAsset = source;
            if (source.glb) {
                glbBodyInstance = new ModelInstance(source.glbBody);
                glbWingLeftInstance = source.glbWingLeft == null ? null : new ModelInstance(source.glbWingLeft);
                glbWingRightInstance = source.glbWingRight == null ? null : new ModelInstance(source.glbWingRight);
                glbTailInstance = source.glbTail == null ? null : new ModelInstance(source.glbTail);
                visual = null;
                leftAileron = rightAileron = leftTailControl = rightTailControl = null;
                rudder = null;
                propeller = null;
                return;
            }
            visual = new ModelInstance(source.airframe);
            glbBodyInstance = glbWingLeftInstance = glbWingRightInstance = glbTailInstance = null;
            leftAileron = new ModelInstance(source.aileron);
            rightAileron = new ModelInstance(source.aileron);
            leftTailControl = new ModelInstance(source.tailControl);
            rightTailControl = new ModelInstance(source.tailControl);
            rudder = new ModelInstance(source.rudder);
            propeller = source.hasPropeller ? new ModelInstance(source.propeller) : null;
        }

        void detachWing(boolean leftSide) {
            if (leftSide) leftWingDetached = true;
            else rightWingDetached = true;
        }

        void detachTail() {
            tailDetached = true;
        }

        boolean hasWingDetached() {
            return leftWingDetached || rightWingDetached;
        }

        void addDamageMark(Vector3 localPosition, Vector3 localNormal, float size) {
            if (damageMarks.size() >= 18) damageMarks.remove(0);
            damageMarks.add(new DamageMark(localPosition, localNormal, size));
        }

        void getOrientation(Matrix4 out) {
            out.idt().rotate(orientation);
        }

        void getForward(Vector3 out) {
            getOrientation(aircraftRotation);
            out.set(0f, 0f, -1f).rot(aircraftRotation).nor();
        }

        void animateControlSurfaces(float leftDeflection, float rightDeflection,
                                    float stabilatorDeflection, float rudderDeflection) {
            leftElevonDeflection = leftDeflection * (1f - leftWingDamage * 0.68f);
            rightElevonDeflection = rightDeflection * (1f - rightWingDamage * 0.68f);
            tailDeflection = stabilatorDeflection * (1f - tailDamage * 0.6f);
            this.rudderDeflection = rudderDeflection * (1f - tailDamage * 0.7f);
        }

        private void renderControlSurfaces(ModelBatch batch) {
            float scale = modelScale;
            AirframeShape shape = modelAsset.shape;

            // Aircraft nose points toward -Z. Interpolate the wing's actual
            // leading edge and chord at the aileron's spanwise station, then
            // place the flap just inside the trailing edge.
            float aileronX = shape.wingSpan * 0.34f;
            float wingFraction = MathUtils.clamp(
                aileronX / Math.max(0.5f, shape.wingSpan * 0.5f), 0.52f, 0.88f);
            float wingLeadingZ = -shape.length * 0.10f + shape.sweep * wingFraction;
            float wingChord = MathUtils.lerp(shape.rootChord, shape.tipChord, wingFraction);
            float aileronZ = wingLeadingZ + wingChord - 0.27f;
            float aileronY = shape.wingY + 0.13f;

            if (!leftWingDetached) {
                leftAileron.transform.idt().translate(position).rotate(orientation)
                    .scale(scale, scale, scale).translate(-aileronX, aileronY, aileronZ)
                    .rotate(Vector3.X, leftElevonDeflection);
                batch.render(leftAileron, environment);
            }
            if (!rightWingDetached) {
                rightAileron.transform.idt().translate(position).rotate(orientation)
                    .scale(scale, scale, scale).translate(aileronX, aileronY, aileronZ)
                    .rotate(Vector3.X, rightElevonDeflection);
                batch.render(rightAileron, environment);
            }

            // Elevators follow the aft edge of each horizontal tailplane too;
            // this matters especially on long-swept tails and the SR-71.
            float tailX = shape.tailSpan * 0.27f;
            float tailFraction = MathUtils.clamp(
                tailX / Math.max(0.5f, shape.tailSpan * 0.5f), 0.50f, 0.82f);
            float tailLeadingZ = shape.length * 0.30f + shape.tailSweep * tailFraction;
            float tailChord = MathUtils.lerp(shape.tailChord,
                shape.tailChord * 0.46f, tailFraction);
            float tailZ = tailLeadingZ + tailChord - 0.32f;
            float tailY = 0.055f;

            leftTailControl.transform.idt().translate(position).rotate(orientation)
                .scale(scale, scale, scale).translate(-tailX, tailY, tailZ)
                .rotate(Vector3.X, tailDeflection);
            rightTailControl.transform.idt().translate(position).rotate(orientation)
                .scale(scale, scale, scale).translate(tailX, tailY, tailZ)
                .rotate(Vector3.X, tailDeflection);
            batch.render(leftTailControl, environment);
            batch.render(rightTailControl, environment);

            rudder.transform.idt().translate(position).rotate(orientation)
                .scale(scale, scale, scale).translate(0f, 1.08f, shape.length * 0.31f)
                .rotate(Vector3.Y, rudderDeflection);
            batch.render(rudder, environment);

            if (propeller != null) {
                propeller.transform.idt().translate(position).rotate(orientation)
                    .scale(scale, scale, scale)
                    .translate(0f, 0f, -shape.length * 0.525f)
                    .rotate(Vector3.Z, missionTime * 1720f);
                batch.render(propeller, environment);
            }
        }

        private void renderLandingGear(ModelBatch batch) {
            float extension = gearDeployment;
            if (hostile || extension <= 0.025f) return;
            float track = Math.max(1.15f, modelAsset.wingSpan * 0.135f);
            float frontZ = -modelAsset.length * 0.37f;
            float rearZ = modelAsset.length * 0.12f;
            float[] gearX = {0f, -track, track};
            float[] gearZ = {frontZ, rearZ, rearZ};

            for (int i = 0; i < 3; i++) {
                renderedPoint.set(gearX[i], -0.47f * extension, gearZ[i])
                    .scl(modelScale).rot(aircraftRotation).add(position);
                landingStruts[i].transform.idt().translate(renderedPoint)
                    .rotate(orientation)
                    .scale(modelScale, modelScale * 0.82f * extension, modelScale);
                batch.render(landingStruts[i], environment);

                renderedPoint.set(gearX[i], -0.94f * extension, gearZ[i])
                    .scl(modelScale).rot(aircraftRotation).add(position);
                landingWheels[i].transform.idt().translate(renderedPoint)
                    .rotate(orientation).rotate(wheelAxisRotation)
                    .scale(modelScale, modelScale, modelScale);
                batch.render(landingWheels[i], environment);
            }
        }

        private void renderDamageMarks(ModelBatch batch) {
            float markScale = modelScale * (modelAsset.glb ? modelAsset.glbScale : 1f);
            for (DamageMark mark : damageMarks) {
                renderedPoint.set(mark.localPosition).scl(markScale).rot(aircraftRotation).add(position);
                renderedNormal.set(mark.localNormal).rot(aircraftRotation).nor();
                renderedPoint.mulAdd(renderedNormal, 0.045f * markScale);
                if (renderedNormal.y < -0.999f) renderedRotation.setFromAxis(Vector3.X, 180f);
                else renderedRotation.setFromCross(Vector3.Y, renderedNormal);
                mark.instance.transform.idt().translate(renderedPoint)
                    .rotate(renderedRotation).rotate(Vector3.Y, mark.rotation)
                    .scale(mark.size * markScale, 0.24f * markScale, mark.size * markScale);
                batch.render(mark.instance, environment);
            }
        }

        void render(ModelBatch batch) {
            if (destroyedVisual) return;
            getOrientation(aircraftRotation);
            if (modelAsset.glb) {
                renderGlbParts(batch);
            } else {
                visual.transform.idt().translate(position).rotate(orientation)
                    .scale(modelScale, modelScale, modelScale);
                batch.render(visual, environment);
                renderControlSurfaces(batch);
            }
            renderLandingGear(batch);
            renderDamageMarks(batch);
            renderEngineFlames(batch);
        }

        private void renderGlbParts(ModelBatch batch) {
            float s = modelScale * modelAsset.glbScale;
            if (glbBodyInstance != null) {
                glbBodyInstance.transform.idt().translate(position).rotate(orientation).scale(s, s, s);
                batch.render(glbBodyInstance, environment);
            }
            if (glbWingLeftInstance != null && !leftWingDetached) {
                glbWingLeftInstance.transform.idt().translate(position).rotate(orientation).scale(s, s, s);
                batch.render(glbWingLeftInstance, environment);
            }
            if (glbWingRightInstance != null && !rightWingDetached) {
                glbWingRightInstance.transform.idt().translate(position).rotate(orientation).scale(s, s, s);
                batch.render(glbWingRightInstance, environment);
            }
            if (glbTailInstance != null && !tailDetached) {
                glbTailInstance.transform.idt().translate(position).rotate(orientation).scale(s, s, s);
                batch.render(glbTailInstance, environment);
            }
        }

        private void renderEngineFlames(ModelBatch batch) {
            AirframeShape shape = modelAsset.shape;
            // Piston aircraft use a propeller and must not emit jet exhaust.
            if (shape.propeller || (!hostile && (!started || playerCrashed || openWorld.isOnFoot()))) return;

            boolean blackbird = stats.isBlackbird;
            float power = hostile
                ? 0.76f + 0.12f * MathUtils.sin(missionTime * 1.7f + position.x * 0.01f)
                : MathUtils.clamp(throttle / 80f, 0.12f, 1f);
            float afterburner = hostile
                ? 0.28f + 0.12f * MathUtils.sin(missionTime * 1.1f + position.z * 0.008f)
                : MathUtils.clamp((throttle - 54f) / 26f, 0f, 1f);
            float flicker = 0.90f + 0.10f * MathUtils.sin(missionTime * 31f + position.x * 0.07f);
            float plumeLength = (2.0f + power * 2.1f + afterburner * 3.6f) * flicker;
            float plumeWidth = (blackbird ? 1.65f : 1.12f) * (0.92f + afterburner * 0.16f);
            float nozzleY = blackbird ? -0.02f : shape.wingY - 0.05f;
            // Exhaust exits at the aft end of the fuselage, not halfway
            // down the engine nacelle.
            float nozzleZ = shape.length * 0.50f;
            float outerOpacity = MathUtils.clamp(0.30f + power * 0.28f + afterburner * 0.30f, 0.25f, 0.90f);
            float coreOpacity = MathUtils.clamp(0.42f + power * 0.30f + afterburner * 0.24f, 0.35f, 0.96f);

            for (int i = 0; i < shape.engineCount && i < engineFlames.length; i++) {
                float engineX = shape.engineCount == 1 ? 0f
                    : (i == 0 ? -shape.engineSpacing * 0.5f : shape.engineSpacing * 0.5f);
                float localNozzleZ = nozzleZ + (i * 0.17f);
                float localLength = plumeLength * (0.96f + 0.04f * MathUtils.sin(missionTime * 23f + i * 2.1f));

                BlendingAttribute outerBlend = (BlendingAttribute)engineFlames[i].materials.get(0)
                    .get(BlendingAttribute.Type);
                if (outerBlend != null) outerBlend.opacity = outerOpacity;
                BlendingAttribute coreBlend = (BlendingAttribute)engineCores[i].materials.get(0)
                    .get(BlendingAttribute.Type);
                if (coreBlend != null) coreBlend.opacity = coreOpacity;

                // The cone's +Y tip points aft along local +Z. Its wide base
                // stays at the nozzle while the narrow flame stretches behind it.
                renderedPoint.set(engineX, nozzleY, localNozzleZ + localLength * 0.5f)
                    .scl(modelScale).rot(aircraftRotation).add(position);
                engineFlames[i].transform.idt().translate(renderedPoint).rotate(orientation)
                    .rotate(Vector3.X, 90f)
                    .scale(plumeWidth, localLength / 2.65f, plumeWidth);
                batch.render(engineFlames[i], environment);

                float coreLength = localLength * 0.76f;
                renderedPoint.set(engineX, nozzleY, localNozzleZ + coreLength * 0.5f)
                    .scl(modelScale).rot(aircraftRotation).add(position);
                engineCores[i].transform.idt().translate(renderedPoint).rotate(orientation)
                    .rotate(Vector3.X, 90f)
                    .scale(plumeWidth * 0.46f, coreLength / 1.85f, plumeWidth * 0.46f);
                batch.render(engineCores[i], environment);
            }
        }
    }

    private final class CramBattery {
        final Vector3 position;
        final Vector3 muzzle = new Vector3();
        final Vector3 predicted = new Vector3();
        final Vector3 flashPosition = new Vector3();
        final Vector3 aimDirection = new Vector3(0f, 0f, -1f);
        final Vector3 barrelForward = new Vector3(0f, 0f, -1f);
        final Quaternion barrelOrientation = new Quaternion();
        final ModelInstance baseInstance = new ModelInstance(cramBaseModel);
        final ModelInstance barrelInstance = new ModelInstance(cramBarrelModel);
        final int index;
        float health = 320f;
        float cooldown = 0.45f;
        float burstTimer;
        float flashTimer;
        float spinAngle;
        int burstShots;
        boolean targetingMissile;
        boolean active = true;
        final ModelInstance flashInstance = new ModelInstance(explosionSparkModel);

        CramBattery(Vector3 position, int index) {
            this.position = new Vector3(position);
            this.index = index;
        }

        void render(ModelBatch batch) {
            baseInstance.transform.idt().translate(position.x, position.y + 1.65f, position.z);
            batch.render(baseInstance, environment);

            muzzle.set(position).add(0f, 4.65f, 0f);
            barrelOrientation.setFromCross(Vector3.Y, barrelForward);
            Vector3 center = new Vector3(muzzle).mulAdd(barrelForward, 4.1f);
            barrelInstance.transform.idt().translate(center)
                .rotate(barrelOrientation).rotate(Vector3.Y, spinAngle);
            batch.render(barrelInstance, environment);
            if (flashTimer > 0f) {
                flashPosition.set(muzzle).mulAdd(barrelForward, 8.5f);
                flashInstance.transform.idt().translate(flashPosition)
                    .rotate(barrelOrientation)
                    .scale(0.45f + flashTimer * 7f, 0.60f, 0.45f + flashTimer * 7f);
                batch.render(flashInstance, environment);
            }
        }
    }

    private final class GroundGun {
        final Vector3 position;
        final Vector3 aimDirection = new Vector3(0f, 0f, -1f);
        final Quaternion barrelOrientation = new Quaternion();
        final ModelInstance baseInstance = new ModelInstance(missionGunBaseModel);
        final ModelInstance barrelInstance = new ModelInstance(missionGunBarrelModel);
        float health = 88f;
        float fireTimer = 0.7f + MathUtils.random(0.8f);
        boolean active = true;

        GroundGun(Vector3 position) {
            this.position = new Vector3(position);
        }

        void render(ModelBatch batch) {
            baseInstance.transform.idt().translate(position.x, position.y + 1.7f, position.z);
            batch.render(baseInstance, environment);

            barrelOrientation.setFromCross(Vector3.Y, aimDirection);
            Vector3 barrelCenter = new Vector3(position).add(0f, 3.1f, 0f)
                .mulAdd(aimDirection, 3.3f);
            barrelInstance.transform.idt().translate(barrelCenter).rotate(barrelOrientation);
            batch.render(barrelInstance, environment);
        }
    }

    private static final class RadioLine {
        final String speaker;
        final String text;
        final float seconds;

        RadioLine(String speaker, String text, float seconds) {
            this.speaker = speaker;
            this.text = text;
            this.seconds = seconds;
        }
    }

    private final class DebrisPiece {
        final ModelInstance instance;
        final Vector3 position = new Vector3();
        final Vector3 velocity = new Vector3();
        final Quaternion orientation = new Quaternion();
        final Vector3 spinAxis = new Vector3();
        final float scale;
        final float spinSpeed;
        final boolean burning;
        float life = 5.5f;
        float smokeTimer;

        DebrisPiece(Model model, Vector3 position, Vector3 velocity, Quaternion orientation,
                    float scale, boolean burning) {
            instance = new ModelInstance(model);
            this.position.set(position);
            this.velocity.set(velocity);
            this.orientation.set(orientation);
            this.scale = scale;
            this.burning = burning;
            spinAxis.set(MathUtils.random(-1f, 1f), MathUtils.random(-1f, 1f), MathUtils.random(-1f, 1f));
            if (spinAxis.len2() < 0.01f) spinAxis.set(1f, 0.4f, 0.2f);
            spinAxis.nor();
            spinSpeed = MathUtils.random(90f, 260f);
        }
    }

    private final class ExplosionParticle {
        final Vector3 position;
        final Vector3 velocity;
        final Quaternion orientation = new Quaternion();
        final ModelInstance instance;
        final float life;
        final float baseSize;
        final float gravity;
        final int kind;
        final float spriteRotation;
        float age;

        ExplosionParticle(Vector3 origin, Vector3 impulse, Model model,
                          float lifetime, float size, float gravity, int kind) {
            position = new Vector3(origin);
            velocity = new Vector3(impulse);
            orientation.setFromCross(Vector3.Y, velocity.len2() > 0.001f ? velocity : Vector3.Y);
            instance = new ModelInstance(model);
            life = lifetime;
            baseSize = size;
            this.gravity = gravity;
            this.kind = kind;
            spriteRotation = MathUtils.random(-180f, 180f);
            if (kind == 0 || kind == 1 || kind == 3 || kind == 4) {
                setParticleOpacity(this, kind == 0 ? 0.92f : (kind == 4 ? 0.85f : 0.68f));
            }
            instance.transform.idt().translate(position).rotate(orientation).scale(size, size, size);
        }
    }

    private final class VaporParticle {
        final Vector3 position;
        final Vector3 drift;
        final Quaternion orientation = new Quaternion();
        final ModelInstance instance;
        final float maxLife;
        final float opacity;
        float life;

        VaporParticle(Vector3 spawn, Vector3 direction, Vector3 driftVelocity, float strength) {
            position = new Vector3(spawn);
            drift = new Vector3(driftVelocity);
            opacity = MathUtils.clamp(strength, 0.12f, 0.70f);
            orientation.setFromCross(Vector3.Y, direction);
            maxLife = 1.65f + MathUtils.random(0.48f);
            life = maxLife;
            instance = new ModelInstance(vaporStreakModel);
            instance.transform.idt().translate(position).rotate(orientation);
        }
    }

    private final class Enemy {
        final Aircraft aircraft;
        final Vector3 velocity = new Vector3();
        final Vector3 targetPoint = new Vector3();
        final Vector3 targetDirection = new Vector3();
        final Vector3 orbitDirection = new Vector3();
        final Vector3 forward = new Vector3();
        final Vector3 horizontalForward = new Vector3();
        final Vector3 horizontalTarget = new Vector3();
        final Vector3 airVelocity = new Vector3();
        final Vector3 localAir = new Vector3();
        final Vector3 airflowDirection = new Vector3();
        final Vector3 liftDirection = new Vector3();
        final Vector3 right = new Vector3();
        final Vector3 shotDirection = new Vector3();
        final Matrix4 orientationMatrix = new Matrix4();
        final Matrix4 inverseOrientationMatrix = new Matrix4();
        final Quaternion desiredOrientation = new Quaternion();
        final Quaternion bankRotation = new Quaternion();
        final float orbitSide;
        final int tactic;
        String callsign;
        float health;
        float fireTimer = 0.8f + MathUtils.random(0.8f);
        float extendTimer;
        float respawnTimer;
        float tauntTimer = 6f;
        int modelIndex;
        boolean active = true;
        boolean stalled;
        boolean lastHitWasGun;
        boolean taunted;
        boolean boss;

        Enemy(Aircraft aircraft, int index) {
            this.aircraft = aircraft;
            modelIndex = index % enemyAircraftModels.length;
            orbitSide = (index % 2 == 0) ? -1f : 1f;
            tactic = Math.floorMod(index, 4);
            callsign = ENEMY_CALLSIGNS[index % ENEMY_CALLSIGNS.length];
            health = 100f;
        }

        void initialize(Vector3 target) {
            targetDirection.set(target).sub(aircraft.position).nor();
            aircraft.orientation.setFromCross(localForward, targetDirection);
            velocity.set(targetDirection).scl(118f);
        }
    }

    private final class Pickup {
        final Vector3 position;
        final Vector3 velocity = new Vector3();
        final int type;
        final float life = 24f;
        final ModelInstance instance;
        float age;

        Pickup(Vector3 position, Vector3 velocity, int type) {
            this.position = new Vector3(position);
            this.velocity.set(velocity).limit(30f);
            this.type = type;
            instance = new ModelInstance(pickupModels[type]);
        }
    }

    private final class Projectile {
        final Vector3 position;
        final Vector3 previousPosition;
        final Vector3 velocity;
        final boolean playerOwned;
        final float damage;
        final Enemy target;
        final ModelInstance instance;
        final ModelInstance flameInstance;
        final ModelInstance coreFlameInstance;
        final Quaternion orientation = new Quaternion();
        final Vector3 direction = new Vector3();
        final Vector3 flamePosition = new Vector3();
        float life;

        final boolean missile;
        boolean cramShot;
        boolean remoteVisualOnly;
        RemotePilot remoteTarget;
        float trailAccumulator;

        Projectile(Vector3 position, Vector3 velocity, boolean playerOwned, float damage,
                   Enemy target, boolean missile) {
            this.position = new Vector3(position);
            previousPosition = new Vector3(position);
            this.velocity = new Vector3(velocity);
            this.playerOwned = playerOwned;
            this.damage = damage;
            this.target = target;
            this.missile = missile;
            life = missile ? 26.0f : (playerOwned ? 9.5f : 2.8f);
            instance = new ModelInstance(missile ? missileModel : (playerOwned ? playerBulletModel : enemyBulletModel));
            flameInstance = missile ? new ModelInstance(missileFlameModel) : null;
            coreFlameInstance = missile ? new ModelInstance(missileCoreModel) : null;
        }
    }
}
