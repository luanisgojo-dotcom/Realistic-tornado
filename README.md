# Realistic Tornadoes

A Fabric mod for **Minecraft 1.21.11**. Thunderstorms can spawn tornadoes rated **EF0 to EF5** on the Enhanced Fujita scale. Each one forms, peaks, thins into a rope and dissipates. While it lives it drifts across the land, pulls in mobs and dropped items, hurts anything caught outside, and strips weak blocks.

It is tuned for phones. The default **phone** preset is designed for Zalith Launcher and other Android Java launchers.

## Commands

| Command | What it does |
|---|---|
| `/tornado spawn` | Random strength, weighted like real storms (EF0 and EF1 common, EF5 rare) |
| `/tornado spawn <0-5>` | Spawns a specific EF rating |
| `/tornado clear` | Removes all active tornadoes |

## How tornadoes behave

| EF | Typical wind | Damage per hit inside the core | Lifetime | Strips blocks up to hardness |
|---|---|---|---|---|
| EF0 | 75 mph | none | 20–40 s | 0.05 (flowers, grass tufts) |
| EF1 | 98 mph | 0.5 | 40–80 s | 0.25 (leaves, saplings) |
| EF2 | 123 mph | 1 | 80–150 s | 0.7 (dirt, grass, sand, gravel) |
| EF3 | 150 mph | 2 | 2.5–4 min | 2.5 (wood, stone, bricks) |
| EF4 | 183 mph | 3 | 4–6 min | 6 (iron, doors, most stone types) |
| EF5 | 230 mph | 4 | 5–8 min | everything breakable, bedrock excepted |

Realism features:

- **Life cycle:** the funnel builds for the first 12% of its life, holds its peak, then thins into a rope before it vanishes.
- **Shape:** narrow at the ground, wide at the cloud base, with a wall-cloud ring and a dusty debris base.
- **Wind:** entities in reach are swirled, pulled inward and lifted. You take no fall damage while inside the funnel, and it sets you down gently near the top.
- **Shelter:** anything under a roof, such as a house or basement, takes no wind damage.
- **Storms:** tornadoes form during thunderstorms in the Overworld, 160–260 blocks from a random player. Most head toward players.
- **Warnings:** an action-bar warning when one forms, and a second one when it gets within 90 blocks.

## Phone optimisation (the `phone` preset)

- At most **2** tornadoes at a time.
- Full simulation and particles only within **96 blocks** of a player. Farther away, a tornado just drifts.
- Particles update every 3 ticks, about 19 spawns per update.
- Entity checks run every 3 ticks, inside the funnel's bounding box only.
- Block stripping checks 3 blocks per tick at full strength.
- The funnel is 60% of full size.
- Items from destroyed blocks are off.
- No custom models, shaders or render code. Particles and sounds only, which avoids GPU and translation-layer trouble on phones.

## Config

Created on first run at `config/realistic-tornadoes.properties` in your game folder.

| Key | Default | Meaning |
|---|---|---|
| `quality` | `phone` | `phone`, `balanced` or `high`. Sets all performance values. |
| `natural-spawns` | `true` | Storms can form tornadoes on their own. |
| `spawn-chance-per-minute` | `0.03` | Chance per in-game minute while thundering. |
| `entity-damage` | `true` | Wind hurts living things in the funnel. |
| `block-damage` | `true` | Tornadoes strip blocks. |
| `drop-debris` | `false` | Destroyed blocks drop their items. |
| `max-tornadoes` | preset | Override the simultaneous tornado cap. |
| `size-scale` | preset (`0.6` on phone) | `1.0` gives a full-size funnel. Use it on a stronger device. |

## Install on a phone (Zalith)

1. Get the jar (see **Build** below).
2. In Zalith, set up a Fabric profile for Minecraft **1.21.11** and use a **Java 21** runtime.
3. Copy `realistic-tornadoes-1.0.0.jar` and the matching Fabric API jar (`fabric-api-0.141.7+1.21.11.jar`) into the `mods` folder of that game instance.
4. Launch, open or create a world, and type `/tornado spawn 3`.

## Build

Phones can't run Gradle, so build elsewhere:

- **GitHub (no PC setup):** push this folder to a GitHub repository. The included workflow builds it on every push and makes the jar available as the **Artifacts** download. Use `realistic-tornadoes-1.0.0.jar`, not the `-sources` jar.
- **PC:** install a JDK 21 or newer, then run `./gradlew build` (Windows: `gradlew.bat build`). The jar is in `build/libs/`.

## Known limits

- **Not yet run in the game.** The code targets Minecraft 1.21.11 Yarn mappings and has been syntax-checked, but it hasn't been compiled against the real game or tested in Zalith.
- **Particle visuals.** The funnel is convincing but not a 3D model. A mesh renderer would look better, but it's the piece most likely to break on phone GPUs, so it comes after a working build.
- **Not included yet:** waterspouts, rain curtains, lightning and warning sirens.
- **Commands are open to everyone.** Before using this on a shared server, add a permission check to `TornadoCommand`.

## License

CC0-1.0 (from the template). See `LICENSE`.
