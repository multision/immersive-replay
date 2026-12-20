# Immersive Replay

Makes [Replay Mod](https://modrinth.com/mod/replaymod) recordings work with
[Immersive Portals](https://modrinth.com/mod/immersiveportals). Portals, the worlds behind them and camera paths
through them play back and export correctly.

It is a client-side mod. Nothing is needed on the server, and it does nothing while Replay Mod is not in use.

![A camera path follows the recorded player through a nether portal](docs/media/showcase_nether_portal.gif)

## What it does

| Area | Without this mod | With this mod |
|---|---|---|
| Recorded player after crossing a portal | stays in the world the camera is in, at the other world's coordinates | moves to the world it was really in |
| Spectating the recorded player | the view shows the wrong world after a crossing | the camera follows through portals and teleports |
| Seeking backwards | the camera is thrown back to the dimension the recording started in | the camera stays in its dimension when that world exists at the new time |
| Camera path through a portal | the next keyframe is applied in the wrong world | the path continues into the destination in one smooth move |
| Video export with a portal in view | can hang forever | completes, with the chunks behind portals built in every frame |

## Supported versions

| Loader | Minecraft | Immersive Portals | Replay Mod |
|---|---|---|---|
| Fabric | 1.17 to 1.21.1 | the official mod, and the "Continued" and "Updated" forks on 1.20.1 and 1.21.1 | official Replay Mod |
| Forge | 1.20.1 | official Forge build 3.0.7, or the fork bundled with Dreamshift | [ReForgedPlay](https://github.com/ferriarnus/ReForgedPlay) 0.3.2 |

The Fabric release is one universal jar. It contains a build for every supported Minecraft version, and Fabric
Loader loads the one that fits the game.

Each build accepts the Immersive Portals and Replay Mod version it was built for, or a newer one for the same
Minecraft version. It refuses to load otherwise, because it mixes into their internals.

Not supported: Minecraft 1.16.5, Minecraft 26 and NeoForge.

More about the Forge build: [docs/FORGE.md](docs/FORGE.md). Changelog: [docs/CHANGELOG_0.1.0.md](docs/CHANGELOG_0.1.0.md).

## Install

Put the jar in `mods/` together with Immersive Portals, Replay Mod and Fabric API. There is no config screen.

Install it **before recording**. Recordings made without it still open, but the recorded player can be in the
wrong world for a few seconds after each portal crossing, and on Immersive Portals 4 and newer the replay cannot
tell which world the player was in at all.

Video export to MP4 needs ffmpeg, as with plain Replay Mod.

## Using it

Record and replay as usual.

**Camera paths across portals.** Fly the camera through the portal while placing keyframes, with one keyframe
before the portal and one after it. The path between them goes through the portal. A keyframe placed in another
world without flying through a portal (for example while spectating) is a hard cut.

**Quick Mode** cannot be used with Immersive Portals recordings. The mod shows a warning if you switch it on.

## Dreamshift

Works with [Dreamshift](https://modrinth.com/mod/dreamshift) on 1.20.1. Slippages show up in the replay with the
Dreamspace visible behind them, the recorded player slips through, and the camera can slip through as well.

![Dreamshift: the player slips through a slippage into the Dreamspace](docs/media/showcase_dreamshift_slippage.gif)

Two things to know when filming:

- Slippages are one way. The camera can go in but not back out. Seek, or spectate the player, to get back.
- Right after a slippage is used up, the Dreamspace has no terrain for about 0.7 seconds. That is in the
  recording. Keep the camera outside until the player has arrived, or cut around that moment.

## Recording format

The replay stays a normal `.mcpr`. Two additions, both namespaced and versioned:

- An `immersive_replay:player_dim` custom payload inside `recording.tmcpr` (a version byte, then the dimension
  id). It is written when Replay Mod spawns its copy of the recorded player and at every portal crossing.
- `immersive_replay/camera_anchors.json`, written when camera keyframes are created. It stores which dimension
  each keyframe belongs to.

A replay recorded with this mod still opens without it. The extra payload is ignored. Camera paths that cross
portals will not play correctly without the mod.

## Known limitations

- Quick Mode is not supported for Immersive Portals recordings. Replay Mod's Quick Mode rebuilds the world from
  vanilla packets, and Immersive Portals sends nearly everything inside its own wrapper packet.
- A replay can only show what the recording client received. Chunks behind a portal that were never loaded are
  not in the file.
- Camera paths follow portals that only move you. Portals that rotate, scale or mirror are not handled for paths.
- After a seek, the camera is moved to the recorded player if the world it was in has nothing loaded at the new
  time.
- Not tested: shaders, panoramic and stereoscopic export, multiplayer servers, Windows and Linux.
- The Forge build was tested in a development client only, not in a real Forge installation.

## Switches

JVM properties, for troubleshooting:

| Property | Effect |
|---|---|
| `-Dimmersive_replay.disable=true` | load nothing |
| `-Dimmersive_replay.debug=true` | log packet routing, camera path frames and Dreamshift cache updates |
| `-Dimmersive_replay.noRemoteForceLoad=true` | do not force chunk loading for worlds behind portals during export |

## Building

```bash
./gradlew build
```

builds the Fabric 1.20.1 jar in `build/libs/` and runs the unit tests. Needs JDK 17.

```bash
scripts/build-universal.sh
```

builds every target listed in `versions/universal.txt` and packs the universal Fabric jar into `build/libs/`.
Needs JDK 17 and JDK 21, and zsh.

To build one target by hand, run `./gradlew -p versions/<target> build`. In a fresh checkout the first run of a
target fails once while it unpacks nested jars. Run it again.

```bash
./gradlew -p forge build
```

builds the Forge 1.20.1 jar in `forge/build/libs/`. It needs three mod jars that are not in this repository.
See [docs/FORGE.md](docs/FORGE.md).

### Layout

- `src/` is the shared source. The root build compiles it for Fabric 1.20.1.
- `versions/<target>/` is one small Gradle build per Minecraft version. Each applies `versions/common.gradle`
  and compiles `src/` plus the overlays named in its `gradle.properties`.
- `versions/overlays/<name>/` holds the files that differ for a Minecraft or Immersive Portals version. A file
  in an overlay replaces the file with the same path in `src/`.
- `forge/` is the Forge build. It compiles the same `src/`.
- `scripts/new-version.sh` creates a new `versions/<target>/` directory.

The `1.20.1-ipu6` target is built against the "Updated" Immersive Portals fork, which is not on a Maven
repository. Download its jar and convert it once:

```bash
python3 scripts/devjar.py immersive-portals-updated-6.4.1-mc1.20.1.jar refs/jars/forks/dev/ipu-6.4.1-mc1.20.1.jar
```

## License

GPL-3.0-or-later, because the mod is built against Replay Mod, which is GPL-3.0-or-later. Immersive Portals is
Apache-2.0. No source from either project is copied into this one.
