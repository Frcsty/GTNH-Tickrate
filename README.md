<div align="center">

# GTNH Tickrate

**Vanilla's `/tick` command, backported to Minecraft 1.7.10 and built for GT New Horizons.**

Change the tick rate, freeze the world, step through it tick by tick, or sprint through hours of progress in minutes.

[![Build](https://github.com/Frcsty/GTNH-Tickrate/actions/workflows/build-and-test.yml/badge.svg)](https://github.com/Frcsty/GTNH-Tickrate/actions/workflows/build-and-test.yml)
[![Release](https://img.shields.io/github/v/release/Frcsty/GTNH-Tickrate?label=release)](https://github.com/Frcsty/GTNH-Tickrate/releases/latest)
![Minecraft](https://img.shields.io/badge/Minecraft-1.7.10-62b47a)
![Forge](https://img.shields.io/badge/Forge-10.13.4.1614-e04e14)
![GTNH](https://img.shields.io/badge/GT%20New%20Horizons-2.9.0-3c78d8)
[![License: MIT](https://img.shields.io/badge/License-MIT-yellow.svg)](LICENSE)

</div>

---

## Features

- **The full vanilla `/tick` toolset**: `query`, `rate`, `freeze`, `unfreeze`, `step` and `sprint`, with vanilla's messages and time units.
- **Freezing that understands GTNH.** Machines, AE2 autocrafting, GT cables, EnderIO conduits and more stop, while players keep moving.
- **Open-ended sprints.** `/tick sprint start` runs until you say `stop`, then reports how fast the server went.
- **A live TPS overlay** (`/tick overlay`) with colour-coded TPS and ms per tick in the corner of your screen.
- **The client follows the server's rate**, so at 100 TPS you move, mine and animate faster too, not just the world around you.
- **Per-dimension lag report** with `/tick query dimensions`.
- **Safe at any speed**: keepalives and autosaves run on real time, so low rates don't kick players and high rates don't save every second.

## Commands

All subcommands need permission level 3 (op). `/tickrate` is an alias for `/tick`.

| Command | What it does |
|---|---|
| `/tick query` | State, target rate, average ms per tick, and P50 / P95 / P99 over the last 100 ticks |
| `/tick query dimensions` | The 10 slowest loaded dimensions |
| `/tick rate <1-10000>` | Sets the target ticks per second (default 20) |
| `/tick freeze` | Freezes the world; players keep moving |
| `/tick unfreeze` | Resumes the world |
| `/tick step [time]` | While frozen, runs `time` ticks (default 1) and freezes again |
| `/tick step stop` | Cancels a step |
| `/tick sprint <time>` | Runs `time` ticks as fast as the server can, then reports the speed |
| `/tick sprint start` | Sprints until `/tick sprint stop` |
| `/tick sprint stop` | Ends a sprint and reports ticks per second and ms per tick |
| `/tick overlay` | Toggles the live TPS overlay for yourself |

**Time** is a number of ticks, or a number with a unit: `20t`, `5s` (20 ticks each), `1d` (24000 ticks), `0.5d`.

```mermaid
stateDiagram-v2
    direction LR
    Running --> Frozen: freeze
    Frozen --> Running: unfreeze
    Frozen --> Stepping: step
    Stepping --> Frozen: done / step stop
    Running --> Sprinting: sprint
    Frozen --> Sprinting: sprint
    Sprinting --> Running: done / sprint stop
    Sprinting --> Frozen: done / sprint stop (if it was frozen)
```

## Live overlay

`/tick overlay` adds a small panel to the top-left corner. It updates once a second and stays hidden while F3 is open.

```
 TPS    99.8 / 100.0
 MSPT    8.4 ms
 Frozen
```

| Line | Shows | Colours |
|---|---|---|
| **TPS** | Ticks the server actually ran in the last second, against the target (`/ sprint` while sprinting) | green ≥ 95 % of target, yellow ≥ 75 %, red below |
| **MSPT** | Average time per tick over the last 100 ticks | green within the tick budget, yellow up to 1.5×, red beyond |
| *state* | `Frozen`, `Frozen - stepping` or `Sprinting`, only when relevant | |

Only players allowed to use `/tick` can turn it on, and it switches off on its own if that permission is lost.

## Freezing

While frozen, the world stands still but you don't: walk, fly, build and open inventories as usual.

<details>
<summary><b>What stops and what keeps running</b></summary>

| Stops | Keeps running |
|---|---|
| World time and the day/night cycle | Players, and anything they ride or carry |
| Weather and sleeping through the night | Chunk loading and sending chunks to players |
| Mob spawning, non-player entities, lightning | Networking, chat and commands |
| Scheduled and random block ticks (redstone, crops, fluids) | `ServerTickEvent` for mods that only do housekeeping there |
| Villages and block events (pistons, note blocks) | ServerUtilities scheduled tasks (backups, restarts) |
| **Every tile entity**, so every GT machine | Autosaves |
| `WorldTickEvent` (GT pollution, IC2 energy net, Forestry multiblocks, ...) | |
| AE2 grids: autocrafting, interfaces, import/export and storage buses | |
| GT managed cables and pipes, GT wireless EU hatches | |
| EnderIO conduits and capacitor banks | |
| OpenComputers robots, Botania force relays, Thaumic Tinkerer potion effects | |

On clients with the mod, mobs, machines, particles, weather and the sky hold perfectly still instead of jittering between ticks.

</details>

## Installation

1. Download `gtnhtick-<version>.jar` from [Releases](https://github.com/Frcsty/GTNH-Tickrate/releases/latest).
2. Put it in the `mods` folder of the **server and every client**. In singleplayer, your client's `mods` folder is enough.
3. That's it. The only dependency is UniMixins, which GTNH already includes.

| Installed on | Result |
|---|---|
| Server and client | Everything works |
| Server only | Commands work; clients stay at 20 TPS and frozen mobs may stutter |
| Client only | Nothing happens; the server decides the tick rate |

Like vanilla, nothing is saved: every server start runs at 20 TPS, unfrozen.

## Compatibility

Built against **GT New Horizons 2.9.0**. Every mixin is set to fail loudly at startup rather than silently misbehave.

<details>
<summary><b>Mods with special handling</b></summary>

| Mod | Handling |
|---|---|
| Applied Energistics 2 | Grid updates paused while frozen |
| GregTech 5 Unofficial (GT++, BartWorks, TecTech) | Managed cables/pipes and wireless EU hatches paused |
| EnderIO | Conduit and capacitor bank networks paused |
| OpenComputers | Robots paused (computer cases freeze as tile entities) |
| Botania, Thaumic Tinkerer | Force relays and potion effects paused |
| ServerUtilities | Scheduled tasks keep running; backups still follow autosaves; watchdog and pause-when-empty unaffected |
| Hodgepodge | Configurable autosave interval respected; simulation distance compatible |
| Angelica, GTNHLib, ArchaicFix | Patches to the same code chain cleanly |

The tick handlers of these mods were also checked and need nothing: AE2 Fluid Crafting, EnderStorage, Logistics Pipes, BuildCraft, Railcraft, Forestry, Galacticraft, Blood Magic, Thaumic Energistics, Tinkers' Construct, OpenBlocks, Avaritia, Translocators, ProjectRed and NewHorizonsCoreMod.

</details>

## Configuration

`config/gtnhtick.cfg` decides which mod tick handlers pause while frozen. Entries are `fully.qualified.Class#method` (`Class$` for Scala objects, `Outer$Inner` for nested classes).

```cfg
freeze {
    # ServerTickEvent handlers skipped while frozen
    S:serverTickHandlersToFreeze <
        gregtech.common.misc.WirelessNetworkManager#onServerTick
        crazypants.enderio.conduit.ConduitNetworkTickHandler#onServerTick
        ...
     >

    # WorldTickEvent handlers that still run while frozen (all others are skipped)
    S:worldTickHandlersToKeep <
        serverutils.lib.data.Universe#onTickEvent
     >
}
```

## Differences from vanilla

| | Vanilla 1.20.3+ | GTNH Tickrate |
|---|---|---|
| Client above 20 TPS | Capped at 20 | Follows the server's rate |
| Open-ended sprint | No | `/tick sprint start` |
| Live overlay | No | `/tick overlay` |
| Per-dimension report | No | `/tick query dimensions` |
| Mod-aware freezing | n/a | AE2, GT, EnderIO, OpenComputers and more |

## Known limitations

- A sprint can only go as fast as your server can tick. At 8 ms per tick that's about 125 TPS.
- Closed-source mods (Thaumcraft, IC2, Witchery, Extra Utilities, Draconic Evolution) weren't reviewed. IC2's energy net runs on `WorldTickEvent`, so it freezes.
- Galacticraft's space station fall-to-planet teleport pauses while frozen.
- Mod timers that count ticks (for example ServerUtilities' pause-when-empty) speed up and slow down with the rate.
- The server processes input once per tick, so very low rates feel laggy, as in vanilla.

## Building

```sh
./gradlew build
```

The jar is `build/libs/gtnhtick-<version>.jar` (not the `-dev` or `-sources` one). The version comes from the latest git tag, or from the `VERSION` environment variable.

Code is formatted with [palantir-java-format](https://github.com/palantir/palantir-java-format) through Spotless; run `./gradlew spotlessApply` before committing (the build fails on unformatted code).

Implementation notes are in [DESIGN.md](DESIGN.md).

## License

[MIT](LICENSE) © 2026 Frcsty
