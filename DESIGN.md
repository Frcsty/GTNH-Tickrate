# GTNH Tick — design

Vanilla-style `/tick` (1.20.3+) for Minecraft 1.7.10 / GT New Horizons.
modid `gtnhtick`, based on GTNH ExampleMod1.7.10 (RFG buildscript, UniMixins + MixinExtras, GTNHLib mixin loader).

## Decisions (agreed)

| Topic | Decision |
|---|---|
| Location | Standalone mod |
| Command | `/tick` + alias `/tickrate`, op level 3 |
| Frozen mod tick events | `WorldTickEvent` suppressed; `ServerTickEvent` kept; targeted hooks for big offenders |
| Client | Full sync (rate, frozen entities, world time, particles). Server-only install still works. Client tick rate follows the server rate uncapped (changed from vanilla's 20 cap at the user's request after in-pack testing) |
| Persistence | None. Reset to 20 TPS / unfrozen on start, like vanilla |
| Autosave | Wall-clock based while rate != 20 |

## 1. Feature parity with vanilla

| Vanilla | GTNH Tick |
|---|---|
| `/tick query` | state (normal/frozen/stepping/sprinting), target rate, avg MSPT vs target, P50/P95/P99 over last 100 ticks (`MinecraftServer.tickTimeArray`), optional per-dimension breakdown (`worldTickTimes`) |
| `/tick rate <1.0..10000.0>` | same range, synced to clients |
| `/tick freeze` / `unfreeze` | same semantics (section 3) |
| `/tick step [time]` / `step stop` | only while frozen, default 1 tick |
| `/tick sprint <time>` / `sprint stop` | unfreezes for the duration, restores afterwards, cancels step (and vice versa), mutes "Can't keep up", prints ticks/s and ms/tick on completion |
| time args `20t` `5s` `1d` | same parser, tab completion for subcommands |

## 2. Server tick loop (`MinecraftServer.run`)

Vanilla 1.7.10 hardcodes 50 ms per tick (`while (l > 50L)`, `Thread.sleep(Math.max(1L, 50L - l))`, 2000 ms catch-up cap).

Approach: **virtual clock** instead of rewriting the loop.
- `@WrapOperation` on `MinecraftServer.getSystemTimeMillis()` inside `run` returns a virtual time that advances at `rate / 20` of real time
  (nanoTime based, rebased whenever the rate changes so nothing jumps). The loop keeps its 50 "ms" per tick, which now means one tick at the target rate.
- `@ModifyArg` on `Thread.sleep` converts the remaining virtual ms back to real ms.
- Sprint: virtual time is forced ahead so every loop iteration owes ticks; the sleep is skipped. One batch per iteration keeps the loop
  (and ServerUtilities' watchdog, which reads time on each iteration) responsive.

Why not `@ModifyConstant(50L)`: millisecond precision only (30 TPS would become 30.3, anything above 1000 TPS impossible).
Why not `@Overwrite`/`@Redirect`: ServerUtilities already `@Redirect`s `getSystemTimeMillis` in `run`, Angelica `@Surround`s `run`,
GTNHLib injects at `run` HEAD/RETURN. `@WrapOperation` chains with all of these.

## 3. Freeze

Server, per world (`WorldServer.tick` / `World.updateEntities`), gated individually like vanilla:

| System | 1.7.10 location | Frozen |
|---|---|---|
| World + total time | `WorldServer.tick` incrementTotalWorldTime / setWorldTime | stopped |
| Sleep skip-night | `WorldServer.tick` areAllPlayersAsleep | stopped |
| Weather | `World.tick` → updateWeather | stopped |
| Mob spawning | `animalSpawner.findChunksForSpawning` | stopped |
| Scheduled block ticks | `tickUpdates(false)` | stopped |
| Random ticks, lightning, snow/ice | `func_147456_g` | stopped |
| Villages / sieges | `villageCollectionObj.tick`, `villageSiegeObj.tick` | stopped |
| Block events (pistons, note blocks) | `func_147488_Z` | stopped |
| Non-player entities, weather entities | `World.updateEntities` → `updateEntity(Entity)` | stopped |
| Tile entities (incl. every GT machine) | `World.updateEntities` → `TileEntity.updateEntity()` | stopped |
| Players, their mounts, their riders | same | **keep ticking** |
| Chunk load/unload, player chunk map, entity tracker, network, ChunkIO | various | **keep running** |
| Time sync packet (every 20 ticks) | `updateTimeLightAndEntities` | keeps sending the frozen time |

Entity/TE gating uses `@WrapOperation` on the `updateEntity` / `TileEntity.updateEntity()` calls in `World.updateEntities`,
the same pattern Hodgepodge's simulation distance uses, so it chains with Hodgepodge (WrapOperation) and Angelica (Redirect on TE update).

Step: a counter of remaining ticks; while > 0 the gates are open, then the state is frozen again.

### Mod tick events while frozen

- `WorldTickEvent` (START/END): not posted. Covers e.g. GT pollution, AE2 crafting job simulation and AE2 world call queues, IC2 energy net.
- `ServerTickEvent`: still posted, except for listeners on a denylist (config, by handler class).
  Implemented in FML's `ASMEventHandler` (it already records target + owning mod), so no per-mod mixins are needed for whole handlers.
- Targeted mixins only where one handler mixes infrastructure and simulation:
  - AE2 `appeng.hooks.TickHandler.onTick` SERVER/END: skip `Grid.update()` loop (crafting CPUs, interfaces, storage buses), keep the rest.
  - GT `GTProxy.onServerTickEvent`: skip `BaseMetaPipeEntity.tickManagedCables()` (GT's non-ticking cables are driven from here, not by their TE).
  - GT `WirelessNetworkManager.onServerTick` (wireless EU hatches pulling energy): denylist entry.
- Default denylist is curated after surveying the remaining big mods (EnderIO conduit networks, Logistics Pipes, Thaumcraft, BuildCraft, Railcraft,
  Forestry, OpenComputers) — sources not yet checked.

## 4. Client

Sync: one packet `{rate, frozen, stepTicksLeft, sprinting}` on change and on login. Client keeps its own `TickState` (separate instance from the
integrated server's).

| System | Hook | Behaviour |
|---|---|---|
| Client tick rate | `Minecraft.timer.ticksPerSecond` (accessor) | `min(rate, 20)` like vanilla; reset to 20 on disconnect |
| Entities (except local player, its mount/rider) | `World.updateEntities` gates (client side of the same mixin) | frozen |
| Tile entity animations | same | frozen |
| World time | `WorldClient.tick` time increments | frozen |
| Particles | `EffectRenderer.updateEffects`, random display ticks | frozen |
| Render interpolation | `@ModifyVariable` HEAD of `RenderManager.renderEntityStatic`, `TileEntityRendererDispatcher.renderTileEntity`, `EffectRenderer.renderParticles/renderLitParticles`, `World.getCelestialAngle` | frozen things render with partialTicks = 1.0 (vanilla does the same), otherwise world-time based TESR animations saw-tooth every frame |

Method-HEAD hooks are used on purpose: Angelica replaces large parts of `RenderGlobal`, but still calls these methods.

Without the mod on the client: server works, the client just runs at 20 TPS and sees stuttering/frozen entities from server updates.

## 5. Compatibility findings (checked against sources in `reference/`)

| Area | Mods touching it | Plan |
|---|---|---|
| `MinecraftServer.run` | ServerUtilities (Redirect getSystemTimeMillis, watchdog init), Angelica (@Surround), GTNHLib (HEAD/RETURN) | WrapOperation virtual clock, compatible |
| Autosave `tickCounter % 900` in `MinecraftServer.tick` | Hodgepodge `@ModifyConstant(900)` (configurable interval), ServerUtilities injects after `saveAllWorlds` for backups | MixinExtras `@Expression("this.tickCounter % ? == 0")` + `@ModifyExpressionValue`: matches whether 900 is a constant or Hodgepodge's call; when rate != 20 the condition becomes "wall-clock interval elapsed" (interval = configured ticks × 50 ms). Backups keep firing |
| `World.updateEntities` | Hodgepodge (WrapOperation entity/TE, Redirect removeAll), Angelica (Redirect TE update), ArchaicFix (Redirect removeAll) | WrapOperation, compatible |
| `WorldServer.tick` / `tickUpdates` | Hodgepodge simulation distance, ArchaicFix | gate at call sites in `WorldServer.tick`, not inside `tickUpdates` |
| Client `Timer` | ArchaicFix (time sync adjustment in `updateTimer`) | we only change `ticksPerSecond`, compatible |
| `/tick`, `/tickrate` names | none of the cloned mods register them | warn on collision at server start |
| Watchdog (ServerUtilities `max-tick-time`) | measures time between loop iterations | sleep is capped at 50 ms real so low rates never look like a hang |

## 6. Known 1.7.10 pitfalls handled

1. **Keepalive**: server sends keepalive every 40 *ticks*; client read timeout is 20 *seconds* (`NetworkManager` `ReadTimeoutHandler(20)`).
   Below 2 TPS idle clients would time out. Fix: keepalive and time sync sent on a wall-clock schedule (every 2 s real) when rate < 20.
2. **Packet processing** happens once per tick (`networkTick` inside `updateTimeLightAndEntities`): input latency grows at low rates. Same as vanilla, accepted.
3. **"Can't keep up"**: 2000 ms cap and the `k / 50` message are in virtual ms, so they stay correct per rate; muted during sprint.
4. **Tick-based mod timers** (ServerUtilities pause-when-empty, notification timers, etc.) scale with the rate. Accepted, documented.
5. **Integrated server**: separate server/client `TickState`; Esc-pause keeps working (IntegratedServer.tick).

## 7. Phases

1. Server core: TickState, command, virtual clock, freeze/step/sprint, query.
2. Client sync.
3. Compat: event policy, AE2/GT hooks, keepalive, autosave, survey of remaining mods for the default denylist.
4. Polish: F3 line, per-dimension query, config file, README.

## Status

- Phase 1 (server core) done. Verified on a headless dev server (`run/phase1-test.sh`, console-driven):
  measured 200 ticks/10 s at rate 20, 1003/10.03 s at 100, 51/10.13 s at 5 (vanilla `/debug`);
  world time unchanged over 6 s frozen; `step 40` advanced exactly 40; sprint report; all error paths.
  Not yet verified with a player connected (players ticking while frozen, mounts) — needs a client, phase 2.
- Phase 2 (client sync) built: `TickStateMessage {rate, frozen, stepping, sprinting}` on channel `gtnhtick`, sent on every
  state change, when a step ends, and on login. Client applies it on the client thread, sets `Timer.ticksPerSecond` to
  `min(rate, 20)`, resets to 20/unfrozen on connect and disconnect. Client freeze: entities (except players and their
  mounts/riders), tile entities, weather, world time (`WorldClient.tick`), particle ticks and random display particles;
  frozen entities, tile entities, particles, sky angle and rain/thunder render at partialTicks = 1.
  Steps are server-driven (client runs normally while the server reports `stepping`). Server regression test passes.
  Client behaviour verified by the user in a dev client (runClient checklist).
- Phase 3 (compat) built:
  - Per-handler tick event policy (mixins on FML `ASMEventHandler` and GTNHLib `StaticASMEventHandler`), config
    `config/gtnhtick.cfg` category `freeze`:
    - `serverTickHandlersToFreeze` (ServerTickEvent handlers skipped while frozen), defaults:
      GT `WirelessNetworkManager#onServerTick`, EnderIO `ConduitNetworkTickHandler#onServerTick` (conduits + cap banks),
      OpenComputers `EventHandler$#onServerTick` (robots), Botania `BlockPistonRelay$EventHandler#tickEndWrapper`,
      Thaumic Tinkerer `PotionEffectHandlerServer#onTickServer`.
    - `worldTickHandlersToKeep` (WorldTickEvent handlers still called while frozen), default:
      ServerUtilities `Universe#onTickEvent` (scheduled backups/restarts).
  - Targeted late mixins: AE2 `Grid.update()` and GT `BaseMetaPipeEntity.tickManagedCables()` cancelled while frozen.
  - Keepalive every 2 s real time at any rate (`onNetworkTick` 40-tick constant scaled to `rate * 2`).
  - Autosave: MixinExtras expression on `tickCounter % ? == 0` (works with Hodgepodge's interval); real-time interval
    while rate != 20 or sprinting.
  - Mixin configs use `defaultRequire: 1` so a missed injection fails loudly.
  - Verified on the dev server: rate 100 saved 2x in 100 s (44.6 s apart; tick-based would be 11x), a 300k tick sprint
    saved 0x (tick-based ~330x), rate 20 saved every 45 s as vanilla.
  - Survey: all ServerTickEvent/WorldTickEvent handlers in Hodgepodge, ServerUtilities, GTNHLib, AE2, AE2FC, GT5U
    (incl. GT++, BartWorks, TecTech), EnderIO, EnderStorage, LogisticsPipes, BuildCraft, Railcraft, Forestry,
    OpenComputers, Galacticraft, Botania, BloodMagic, ThaumicEnergistics, ThaumicTinkerer, TiCon, OpenBlocks, Avaritia,
    Translocators, ProjectRed, NewHorizonsCoreMod. Everything else found is infrastructure (packet flushing, task
    queues, player-only effects) and keeps running.
  - Not verifiable without the full pack / a client: AE2 and GT hooks, GTNHLib handler policy, keepalive.
  - Known limitations while frozen: closed-source mods (Thaumcraft, IC2, Witchery, Extra Utilities, Draconic
    Evolution) not surveyed; IC2's energy net runs on WorldTickEvent so it is frozen. Galacticraft's space station
    "fall to planet" teleport runs on WorldTickEvent, so it is paused too. OpenComputers' scheduled callbacks wait for
    unfreeze. Tick-counted mod timers (e.g. ServerUtilities pause-when-empty) scale with the rate.
- Phase 4 (polish) built: F3 line on the client while not at 20 TPS / running normally ("Tick rate: 5.0 TPS, frozen");
  `/tick query dimensions` (10 slowest loaded dimensions from Forge's `worldTickTimes`); README; version from git tags
  or `VERSION` env var (`VERSION=0.1.0 ./gradlew build` gives `gtnhtick-0.1.0.jar`). Server-verified: dimension list,
  40 TPS = 201 ticks / 5 s, step while frozen. F3 line not verified in a client.
