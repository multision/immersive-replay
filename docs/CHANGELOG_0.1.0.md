# Changelogs for 0.1.0

Paste the matching block into the changelog field of each file.

## Fabric (immersive-replay-0.1.0-universal-fabric.jar)

### 0.1.0

First release.

One jar for Minecraft 1.17 to 1.21.1. It loads the right build for your game version by itself.

- The recorded player is shown in the correct world after walking through a portal.
- Portals are see-through in replays, with the other side updating as it did while recording.
- The free camera can fly through portals, and spectating a player follows them through.
- Camera paths can cross portals in one smooth move.
- Jumping in the timeline gives the same result as playing straight through.
- Video rendering works with portals on screen and with camera paths that cross them.
- Works with the official Immersive Portals, and with the "Continued" and "Updated" forks on 1.20.1 and 1.21.1.
- Works with Dreamshift on 1.20.1.

Requires Immersive Portals, Replay Mod and Fabric API. Client side only.

Known issues:

- Quick Mode of Replay Mod is not supported with Immersive Portals recordings.
- Camera paths do not follow portals that rotate, scale or mirror.
- Minecraft 1.16.5 and Minecraft 26 are not supported.

## Forge (immersive-replay-forge-0.1.0+mc1.20.1.jar)

### 0.1.0

First release, for Forge 1.20.1.

- The recorded player is shown in the correct world after walking through a portal.
- Portals are see-through in replays, with the other side updating as it did while recording.
- The free camera can fly through portals, and spectating a player follows them through.
- Camera paths can cross portals in one smooth move.
- Jumping in the timeline gives the same result as playing straight through.
- Video rendering works with portals on screen and with camera paths that cross them.
- Works with Dreamshift.

Requires Immersive Portals for Forge and ReForgedPlay. Client side only.

Known issues:

- Quick Mode is not supported with Immersive Portals recordings.
- Camera paths do not follow portals that rotate, scale or mirror.
- Only Forge 1.20.1 is supported. NeoForge is not.
