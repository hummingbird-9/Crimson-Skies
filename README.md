# Crimson Skies

Crimson Skies is an original, lightweight 3D arcade flight-combat game built in Java with libGDX. It takes inspiration from the readable flight handling, dogfighting, target acquisition and compact combat HUD of **Ace Combat 04**, while using original game code and locally bundled CC0 aircraft models.

The project shares one Java game core between a desktop LWJGL3 launcher and browser builds through **gdx-teavm**, including the WebAssembly GC target.

## Current playable test area

The game opens in a career hangar. Choose an unlocked aircraft and press Enter to launch an endless free-flight combat sortie; Escape returns to the hangar.

- Seventeen flyable aircraft cover modern multirole fighters, variable-sweep and stealth jets, classic prop aircraft, the SR-71 and three dedicated delta-wing interceptors: Mirage 2000, Saab 35 Draken and F-106 Delta Dart. The delta aircraft have distinct triangular / double-delta wing planforms and different speed, roll and agility profiles. The SR-71 is a dedicated procedural Blackbird with twin engine nacelles, canted fins and a tandem two-seat canopy.
- A radio chatter overlay sits above the lower HUD and serves lines from OVERLORD (mission control) and from enemy pilots with their own callsigns. Lines cover takeoff, landings, crashes, pull-up warnings, gun and missile fire, hits, wing and tail shears, engine fires, kills, kill chains, CRAM fire, new aircraft unlocks, on-foot antics, car drifts and jumps, occasional ambient banter, and enemies taunting you when you get close. Many lines are deliberately ridiculous.
- **Story mode — Operation 02: The Baron's Last Snack.** A four-chapter comedy campaign: shoot down five goons, destroy three CRAM sites, shoot down six heavy fighters, then beat the boss ace **Baron Von Crumb** in his crimson procedural super-jet, who taunts you over the radio during the fight. The HUD shows the chapter, objective progress (or the Baron's health bar), and big centred announcements for chapter changes, splash kills and victory. Victory pays +5000 and the sandbox continues afterwards.
- **Baron Von Crumb in free flight too.** After six kills in one free-flight sortie the Baron arrives with a boss health bar, slow-motion entrance, unique taunts and a +1500 score bounty.
- **Dropped pickups.** Shot-down bandits sometimes leave a glowing orb: green **repair** kits restore airframe health, orange **overdrive** orbs double gun damage and speed up missile reloads for 12 seconds, and gold **snack** orbs pay +250 points. Orbs float, spin, and drift toward the player like a magnet.
- Arcade presentation extras: slow motion on boss arrival and boss kills, speed streak lines at high throttle and during overdrive, explosion shockwave rings, and sparse stars in the upper sunset sky.
- The enemy roster rotates through fourteen fighter types, including the Mirage 2000, Draken and F-106, with individual aircraft performance profiles.
- Player and enemy fighters use quaternion attitude, velocity, thrust, aerodynamic lift and drag, gravity, wind and throttle response. Aerodynamic stall penalties remain temporarily disabled. Flight speed and control rates are deliberately restrained, while the air-velocity direction turns smoothly toward the nose without throwing away speed. Automatic lift trim keeps the slower cruise speed airborne; the F-16 also animates its aileron/elevon, stabilator and rudder controls.
- Fourteen hostile aircraft enter each free-flight or mission engagement instead of the old three-plane skirmish. They perform lead-pursuit attack passes, extend after firing and recycle through the distinct enemy roster after being destroyed, crashing or drifting out of range.
- Forward guns, selected-target cycling, a wider timed missile-lock cone, and more responsive velocity-leading missile seekers. Missile supply is unlimited, with a short automatic reload cooldown between launches; guns also have unlimited ammunition.
- CRAM point-defence batteries ring the defended areas. Their six-barrel guns slew toward aircraft and incoming missiles, fire dense bursts, and can be destroyed by guns or missiles. CRAM sites can intercept player missiles before they reach a target.
- AC04-inspired heading-up radar, selectable radar scales, target brackets, target range and lock progress, heading/speed/height-above-ground/throttle/damage readouts, plus an active CRAM-site count. A terrain-proximity PULL UP warning appears at low altitude, especially during a descent.
- The seeded, continuous noise-map world includes streamed terrain chunks, rolling lowlands, large mountain ridges, volcanic cones with lava craters and smoke, meandering rivers, pine forests, coastal shelves, broad sandy beaches, shoreline surf and an ocean plane. A shared biome classifier identifies coast, plains, forest, highlands, volcanic ridges, riverlands and the mining district. A generated nearest-filtered 64×64 ground tile adds a chunky late-90s texture treatment.
- Terrain and sea-level water are collision surfaces. Press **G** to extend/retract compact custom three-wheel landing gear. A stable touchdown rolls out and decelerates; hold **S** to add power and gently rotate for takeoff, or **Space** for wheel brakes. Driving off a sharp terrain edge releases the wheels for a low-speed glide rather than snapping to lower ground. Belly and hard landings scrape/damage the fuselage.
- The flight model includes a Mach readout and visible wingtip/inboard condensation streaks at moderate speeds, angle of attack or during turns, with a restrained shock cone nearer transonic conditions. Aircraft destruction produces textured fire and expanding smoke clouds, sparks and tumbling fragments; missiles leave a continuous exhaust plume and smoke trail, while gun tracers use bright elongated cores with an emissive glow.
- Guns fire brighter, longer directional tracers with brief muzzle flashes at the aircraft's gun stations. Projectile impacts leave scorch/dent marks and damage the struck component. Aircraft are built from separate body, wing and tail parts, so damage is modular: hit wings degrade roll authority and can shear off, the tail can be blasted away, and engine hits cut thrust and start a fire and smoke trail. Detached parts tumble away as burning debris that trails smoke and explodes on terrain impact. Losing one wing costs lift and drag; losing both is fatal.
- Enemy and CRAM kills build a timed kill chain. Each kill inside the chain window raises the score multiplier up to x8, and gun kills add a bonus. The HUD shows the active chain and its remaining time.
- Chase, cockpit and HUD camera views, plus a level-off autopilot. Cockpit/HUD views show a gun boresight or target lead reticle; the chase view keeps the screen clear. Enemies spawn farther away, stay visible out to 2.2 km, can be tracked on radar out to 2.8 km and can be missile-locked beyond 1 km.
- The sandbox continues after enemies are eliminated. A fatal player crash freezes the flight until **R** restarts the test area.

The art and rendering keep a low-poly late-90s aircraft-game look with warm sunset lighting and atmospheric distance fog, but the world is now rendered at or near native display resolution (capped at 1920×1080) with linear filtering instead of the old 480×270 nearest-filtered upscale. Terrain is generated in nearby chunks, with shared projectile and explosion meshes to keep memory use bounded on low-power hardware. The HUD combines an AC3-inspired heading ribbon, rolling pitch ladder, tactical target panel and heading-up radar. The player starts high above the nearby ridges to give room to dive, climb and maneuver.

## Controls

| Key | Action |
| --- | --- |
| W / S | Pitch down / up |
| A / D | Roll left / right |
| Q / E | Yaw left / right (fine heading correction) |
| Left Shift / Left Ctrl | Increase / decrease throttle |
| X | Fire guns from the port-side nose cannon |
| Z | Fire a guided missile with lock, or an unguided missile without lock; unlimited supply, 1.25-second reload cooldown |
| B | Display the unlimited-missile / automatic-reload status |
| Tab | Cycle selected enemy |
| M | Cycle radar range |
| P | Toggle level-off autopilot |
| C | Cycle chase, cockpit and HUD views |
| 1–8 | Select F-16, F-14, F-15, F-22, F-35, F/A-18, MiG-29 or Typhoon |
| 9 / 0 / F / H / J / K / L / U / O | Select the remaining aircraft, including Mirage 2000, Draken and F-106 |
| G | Extend / retract landing gear / reload sidearm on foot |
| Space (on ground) | Wheel brakes |
| R | Sprint on foot / reset the test area after a crash |
| T | Exit the aircraft after landing |
| Esc | Return to the hangar / start screen |
| Left / Right (hangar) | Select an unlocked aircraft |
| Enter / Space (hangar) | Start flight |

The control layout follows the broad Normal-mode pattern of AC04: pitch and roll are the primary flight axes, while yaw is reserved for slower corrections. Holding A or D progressively accelerates the roll; releasing the key rapidly brakes the spin, and pressing the opposite direction arrests the current roll before reversing. Visible aircraft contacts use yellow brackets while approaching seeker alignment, green when inside missile-lock range and cone, and red when a full lock is acquired. Control authority and animated control-surface deflection have been increased for sharper manoeuvres. During a turn, the velocity vector is steered toward the aircraft's nose while preserving its magnitude, preventing the aircraft from continuing backwards and losing all its speed. Automatic lift trim and the low-altitude recovery assist help maintain flight during pull-ups. The stall system remains disabled while the flight model is being tuned. The chase camera sits closer to the aircraft, and high-G manoeuvres produce a stronger camera shake.

## Build

Requires JDK 17 or newer. The included Gradle wrapper downloads the pinned Gradle version automatically.

Run the desktop game:

```sh
./gradlew :desktop:run
```

Build the browser WebAssembly GC target:

```sh
./gradlew :web:gdx_teavm_web_wasm_build
```

Build the JavaScript browser target as a compatibility option:

```sh
./gradlew :web:gdx_teavm_web_js_build
```

To run the web development server, use the corresponding `gdx_teavm_web_wasm_run` or `gdx_teavm_web_js_run` task. If a task name differs in a future plugin release, list the generated tasks with `./gradlew :web:tasks --all`.

The browser build needs a browser with WebGL 2 and WebAssembly GC support. The JavaScript target is included as a fallback for browsers that do not support the Wasm GC runtime.

## Direction

The current priority is to make the sandbox flight and combat feel good before building out the campaign. Planned systems include a hangar, aircraft upgrades, mission briefings, timed/score-based objectives, return-to-base rearming, ground targets, special weapons, audio, and more original environments.

Aircraft and mission data will remain in the shared Java core so desktop and web builds stay in sync.

## Downtown ground sandbox

The free-flight world includes the low-poly downtown district with a street grid, mid-rise blocks, a civic park, sidewalk lamps, civilian traffic and a dense pedestrian population. Farther out, six biome-selected rural settlements—Breakwater, Pinewatch, Dry Creek, Eagle Pass, Ashford Camp and Riverbend—use distinct house palettes, dirt roads, small water towers, residents and parked cars. The wider countryside has roaming deer, foxes/coyotes, wild boar, mountain goats/bighorn sheep and beavers/river otters, selected for forest, plains, coastal, volcanic, highland and riverland habitats. Each village has a distinct landmark silhouette: lighthouse, fire lookout, windmill, stone pass arch, mining smelter or footbridge. Terrain streaming follows the on-foot character or driven car instead of remaining centred on the parked aircraft. The 3D world uses a smooth, high-resolution framebuffer while keeping the world geometry intentionally low-poly.

Land the aircraft and press **T** to get out. Downtown is marked in purple on the flight radar. On foot, use **W/S** to walk, **A/D** to turn, **Q/E** to strafe, hold **R** to sprint (Left Shift also works), hold **Ctrl** to crouch and press **Space** to jump. Press **V** near a pedestrian to talk; hold the right mouse button to aim the sidearm with a tighter over-the-shoulder camera and reduced spread. The camera has movement bob, animated player limbs and a sidearm aiming reticle. Press **F** beside a civilian car to take it, then use **W/S** to accelerate/reverse, **A/D** to steer, and **Space** for the handbrake. Cars use textured GLB models with separate steerable wheels and spring suspension: the body heaves, squats and leans on its springs while each wheel follows the terrain, and handbrake turns lower lateral grip so the car can drift. Long drifts and jumps off crests pay cash bonuses. Press **F** again to leave the car, or walk back to the parked aircraft and press **F** to return to flying.

Pedestrians stroll locally around their home blocks and settlements with animated arm and leg strides, then panic and flee when threatened. Nearby residents can be spoken to with **V** for local hints and short ambient dialogue. **X** throws a punch; **Z** fires a visible sidearm with moving tracer rounds and a muzzle flash; **G** reloads; and **B** buys first aid for $100. **R** consumes stamina while sprinting; stamina recovers when walking or resting. Damaging civilians or stealing vehicles raises a wanted level and brings police cruisers into the chase. Deer, foxes/coyotes, boar and mountain goats/bighorn sheep roam their habitats and flee from the player. Green cash bundles are scattered around downtown and award $50 each when collected. Two fuel stations are marked in gold on the minimap; player-driven cars consume fuel and can be refilled there for $50 with **B**. The minimap shows cars, pedestrians, animals, rural settlements, police, cash and fuel stations. Flight radar marks active CRAM sites with amber diamonds.

## Model credits

All bundled models are dedicated under **CC0 1.0 Universal** and are loaded by a small custom GLB reader in `core/src/main/java/com/hummingbird/crimsonskies/ModelLoader.java`, so the desktop and TeaVM browser builds share the same assets.

- **mint.gg** free 3D models (`https://mint.gg/free-3d-models`): F-15 (`modern-fighter-jet`), F-22 (`low-poly-fighter-jet`), F-35 (`stealth-fighter-jet`), P-40 and T-6. Each realistic single-mesh model was resized to 512×512 textures and simplified with gltf-transform, then split into body, wing and tail parts for modular damage.
- **Zuujis CC0 aircraft pack** (`https://github.com/zuujis-cc0/free-game-assets-aircraft`): F-14, F-16, F/A-18, MiG-29, Rafale, Gripen, Su-27 and Typhoon, rewritten into body, wing and tail parts.
- **Zuujis CC0 cars and vehicles pack** (`https://github.com/zuujis-cc0/free-game-assets`): six cars (`bluehour`, `broadside`, `longnote`, `quickstep`, `skipjack`, `windshift`), simplified with gltf-transform and split into a body and four wheel parts with pivots.
- The SR-71 Blackbird, Mirage 2000, Draken and F-106 remain procedural. The rebuild pipeline lives in `tools/prep_models.py`; simplify and resize steps are documented at the top of that script.

Licenses: `assets/licenses/AIRCRAFT-MODELS-CC0.txt` and `assets/licenses/CAR-MODELS-CC0.txt`.


## Operation 01 — Hydraulic Front

The title hangar now offers **Free Flight** and **Operation 01: Hydraulic Front** (press Tab to switch the selected operation). The mission takes place in a valley scarred by Meridian Mineral's hydraulic mining: washed-out channels, tailings berms, settling ponds and abandoned high-pressure monitor rigs replace the normal forested ground. Fly the cut corridors, stay clear of the spoil ridges, and destroy the five armed gun emplacements.

Aircraft keys in development builds: 1–8, 9, 0, F, H, J, K, L, U and O; the arrow keys cycle the full roster. The roster includes distinct meshes for the F-16, F-14, F-15, F-22, F-35, F/A-18, MiG-29, Typhoon, Rafale, Gripen, Su-27, Mirage 2000, Saab 35 Draken and F-106 Delta Dart, plus the P-40, T-6 and SR-71. Procedural livery tiles add panel seams and subtle service/camouflage markings; the stock fixed gear meshes are hidden in favour of the animated custom landing gear.

Runway controls: after touchdown the throttle is reduced and the aircraft rolls out. Hold **S** to add takeoff power and rotate once there is enough runway speed; hold **Space** to brake. **G** still controls gear deployment.


## Game modes

The title screen cycles between four modes with **Tab**:

- **Free Flight** — the open flight range with enemy aircraft, CRAM sites, dropped pickups and the Baron Von Crumb boss encounter after six kills.
- **Story** — Operation 02: The Baron's Last Snack, a four-chapter comedy storyline ending in the boss fight against Baron Von Crumb.
- **Missions** — Operation 01 and its existing hydraulic-mining objectives.
- **Multiplayer** — a shared Cloudflare room with player-versus-player combat.

Press **Enter** or **Space** to start the selected mode. Aircraft can still be changed with the arrow keys or the number / letter shortcuts shown on the hangar screen.

## Multiplayer (WebAssembly GC)

The browser build connects to a Cloudflare Durable Object WebSocket room when Multiplayer is selected. The default room is `public`; choose a private room code in the page URL:

```text
https://YOUR-GAME-URL/?room=RED-SQUAD
```

Share the exact same URL (including the room code) with friends. Room codes accept letters, numbers, underscores and hyphens, up to 32 characters. Rooms support up to 16 connected pilots.

Multiplayer synchronizes aircraft and ground-player movement, selected aircraft, health, and pilot names. The room validates aircraft gunfire, pistol hits, and missile locks, broadcasts tracers and missiles, tracks kills and deaths, and supports automatic respawns. Aircraft target selection uses **Tab** to cycle other pilots and **Y** to cycle local AI. The radar can scale to 20 km with **M**; remote pilots receive screen brackets and range/name labels to make distant contacts easier to find. Long-range gun lead assistance and wider missile lock cones help with distant targets.

On foot, movement is camera-relative: **W/S** move forward/back, **A/D** strafe, and the mouse controls the camera. Hold **R** or **Shift** to sprint, **Ctrl** to crouch, **Space** to jump, **right mouse** to aim, and **Z** to fire. **Q/E** turn, **G** reloads, **X** punches, and **F** interacts with cars or the parked aircraft. The on-foot camera uses a shoulder view and mouse-look; click the game canvas and allow pointer lock when the browser asks.

The multiplayer relay is deployed at `crimson-skies-multiplayer.humming6ird-9.workers.dev`. Its Worker source and Wrangler configuration live under `cloudflare/`. The WebAssembly GC client uses TeaVM JSO to access the browser's native WebSocket API. The desktop launcher remains offline by default.

The current room relay is authoritative for hit validation, health and score changes, but movement snapshots are client-reported rather than a fully server-simulated flight model. This is a lightweight multiplayer dogfight foundation, not a cheat-proof competitive server.
