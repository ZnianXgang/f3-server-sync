# Integrated Server Debug Info Port

Integrated Server Debug Info Port is a Fabric mod that makes integrated-server-only F3 debug information available to remote clients. The server samples the requested values and sends them to clients that install the mod; clients then render those values in the existing vanilla debug entries.

## Features

- Server-authoritative values for the F3 entries that vanilla only fills from an integrated `ServerLevel`.
- Works with dedicated servers and with non-host clients connected to an integrated server (for example, a LAN world).
- Reuses the vanilla debug-entry toggles, ordering, and group layout.
- Sends requests only for enabled entries while a remote world is active; no traffic is generated for singleplayer hosts or when F3 is not using supported entries.
- Falls back to vanilla behavior when the server does not have the mod, does not pass protocol negotiation, or no fresh snapshot is available.
- Validates protocol version, section counts, array lengths, and coordinates before using network data.

## Supported F3 entries

| Debug entry ID | Shared data |
|---|---|
| `tps` | Uses `Integrated` for an integrated server and the quoted server brand for a dedicated server, followed by smoothed tick time, target tick time, and the `frozen`, `frozen - stepping`, or `sprinting` state. The vanilla `Packets` line is retained. |
| `chunk_generation_stats` | Server-side density-function samples from `NoiseGeneratorSettings.debug_functions`, multi-noise biome climate classifications, and `Blending: Old` when applicable. |
| `chunk_load_status` | Server-side chunk status grid centered on the requesting player's chunk, rendered with the vanilla loading-screen palette. |
| `entity_spawn_counts` | Spawnable chunk count and all eight `MobCategory` counts from the server's last spawn state. |
| `local_difficulty` | Effective local difficulty and special multiplier from server difficulty, world clock, chunk inhabited time, and moon brightness. |
| `chunk_source_stats` | Appends `Server Chunks` and `Server Entities` to the existing client statistics. |
| `player_position` | Adds the `Forced Chunks` count when the server's forced-chunk set is non-empty. |
| `heightmap` | Server values for `(WG) Surface`, `(WG) Ocean Floor`, and `Ocean Floor`, plus client/server comparison values when a synced heightmap differs. |
| `visualize_chunks_on_server` | Client chunk presence combined with server ticket level, generation status, persisted status, and full chunk status for a 25 x 25 chunk area. |

## Requirements

| Component | Version |
|---|---|
| Minecraft: Java Edition | 26.4.x |
| Fabric Loader | ≥ 0.20.1 |
| Fabric API | ≥ 0.170.1+26.4.1 |

The mod must be installed on both the server and every client that should receive the additional debug data.

## Installation & Usage

1. Download or build mod jar.
2. Put the jar in the `mods` directory of the server and of each client.
3. Install Fabric API and Fabric Loader on both sides.
4. Start the server and join with the modded client.

The server does not need an operator or command to serve snapshots. A singleplayer host keeps using the vanilla local path and does not request a snapshot from itself.

## Configuration

The mod has no separate configuration file. Enable or disable entries directly through the in-game debug screen options; the mod follows their enabled state.

## How it works

### Client

- A client tick handler collects the enabled state of the supported debug entries.
- Before requesting snapshots, the client negotiates the protocol version through the handshake payloads. A rejected handshake, a missing handshake channel, or no response within 5 seconds disables synchronization for that connection, so the client falls back to vanilla.
- While at least one supported entry is enabled, the client sends a request immediately when the enabled-entry mask, dimension, camera block position, or player chunk changes. If those values are unchanged, it sends at most one request every 4 ticks. A moving camera can therefore produce up to one request per tick; accepted server samples are capped at one per player per 50 ms.
- A request contains the client dimension, camera block position, the player's center chunk, and a bitmask of enabled entries.
- Incoming snapshots are cached per connection and discarded when they are stale, when the dimension changes, or when F3 stops using every supported entry. Heightmap comparisons read both client and server heights at the snapshot's recorded camera position.

### Server

- A play-channel receiver requires an accepted protocol handshake, then samples only the requested fields on the server thread. Requests from clients that have not completed the handshake are ignored.
- Samples are computed at the camera position supplied by the client, so the values follow the camera entity rather than the server player's feet.
- Requests are validated for world coordinate bounds, and accepted samples are limited to one per player per 50 ms. Unsubscribing does not reset this window; handshake and rate-limit state are cleared on disconnect.
- If the client reports that no supported entry is enabled, the server performs no sampling and keeps no subscription state; the client stops requesting and discards its snapshot.

### Client integration

`DebugScreenOverlayMixin` redirects debug-entry lookup and wraps the vanilla entry when a remote connection is active. The wrapper delegates to vanilla unless a fresh snapshot contains the relevant bit. This keeps the original entry implementation in charge of ordering, visibility, and the fields that are already available remotely.

`ChunkDebugRendererMixin` supplies the non-host branch of `visualize_chunks_on_server`. The singleplayer path still runs the vanilla renderer.

### Network payloads

| Payload ID | Direction | Purpose |
|---|---|---|
| `integrated-server-debug-info-port:debug_handshake` | Client to server | Announces the client's protocol version before a subscription is negotiated. |
| `integrated-server-debug-info-port:debug_handshake_response` | Server to client | Returns the server's protocol version and whether the client's handshake was accepted. |
| `integrated-server-debug-info-port:debug_request` | Client to server | Subscription, camera position, player center chunk, and enabled-entry bitmask. |
| `integrated-server-debug-info-port:debug_snapshot` | Server to client | Protocol version, optional sections selected by the request bitmask, and all values needed to render the enabled entries. |

Before any snapshot request, the client and server must agree on the protocol version; a mismatch is answered and the client disables synchronization for that connection. Snapshots still carry a protocol version and defensive copies of every array and list. The encoder caps generation facts at 64 and truncates strings to the same limits used by the decoder; snapshots with invalid fixed-size sections are rejected before a packet is sent. The decoder checks optional-section counts, grid lengths, mob-category count bounds, and the fixed chunk-debug area size.

## Building

Requirements: JDK 25 and an internet connection for the first Gradle dependency resolution.

```powershell
.\gradlew.bat build
```

On Linux or macOS:

```bash
./gradlew build
```

Artifacts are written to `build/libs/`; install the jar without the `-sources` suffix.

## Testing

`build` depends on `check`, which runs the `codecTest` and `logicTest` verification tasks. Both are plain-main Java programs rather than JUnit suites. `codecTest` round-trips snapshots with all sections and sparse flags, verifies that oversized generation facts and strings are bounded, checks that malformed fixed-size sections are rejected before sending, and round-trips the handshake payloads. `logicTest` verifies that unsubscribing does not reset a player's rate-limit window while a disconnect does, and covers protocol string truncation.

```powershell
.\gradlew.bat codecTest
.\gradlew.bat logicTest
```

## Project structure

```text
integrated-server-debug-info-port/
+-- build.gradle.kts
+-- gradle.properties
+-- settings.gradle.kts
+-- gradle/wrapper/
+-- src/
|   +-- main/
|   |   +-- java/me/znianxgang/integratedserverdebuginfoport/
|   |   |   +-- IntegratedServerDebugInfoPort.java
|   |   |   +-- debug/
|   |   +-- resources/
|   |       +-- fabric.mod.json
|   +-- client/
|   |   +-- java/me/znianxgang/integratedserverdebuginfoport/client/
|   |   |   +-- IntegratedServerDebugInfoPortClient.java
|   |   |   +-- debug/
|   |   |   +-- mixin/
|   |   +-- resources/integrated-server-debug-info-port.client.mixins.json
|   +-- test/
|       +-- java/me/znianxgang/integratedserverdebuginfoport/debug/DebugCodecTest.java
+-- LICENSE
+-- README.md
```

## Scope and limitations

- Only the normal release debug path is synchronized. Debug data that requires manual JVM flags is not included: `MC_DEBUG_SHOW_SERVER_DEBUG_VALUES` (server biome, light, and looked-at block/fluid state) and `MC_DEBUG_SHOW_LOCAL_SERVER_ENTITY_HIT_BOXES` (server entity hitboxes).
- Generic debug fields that already work on remote servers, client-only debug entries, and F3 charts are left to vanilla.
- On a LAN host, the host client still uses the vanilla singleplayer path; LAN guests receive snapshots from the host's server-side handler.

## Security considerations

Installing the mod on a server exposes the synchronized debug values to any client that has the mod installed. There is no operator permission check. Some values are derived from world generation and server state, so treat them as server information you are intentionally sharing. Requests require a compatible protocol handshake and are rate-limited and coordinate-bounded, but this mod is intended for trusted or development servers rather than as a hardened public-server feature.

## License

This project is available under the MIT License. See [`LICENSE`](LICENSE).
