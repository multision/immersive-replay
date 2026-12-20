# Forge build

The addon also builds for Forge 1.20.1. It is the same code as the Fabric addon (one shared source tree, two
small loader entry classes) built against a Forge port of each mod.

Everything on this page was run in a Forge **development** client (architectury-loom). The release jar was built
and inspected but **not started in a real Forge installation**; see "Not verified".

## Versions

| Component | Version | Notes |
|---|---|---|
| Minecraft / Java | 1.20.1 / 17 | |
| Forge | 1.20.1-47.2.1 | the version Dreamshift builds against |
| Replay Mod port | [ReForgedPlay](https://github.com/ferriarnus/ReForgedPlay) 0.3.2, branch `1.20.1`, commit `ce84410` | unofficial; mod id `reforgedplaymod`. Built from source for these tests; a downloaded release jar was not tested. |
| Immersive Portals, official Forge port | 3.0.7 (`immersive-portals-3.0.7-all.jar`, "Immersive Portals for (Neo)Forge" on Modrinth) | needs Cloth Config |
| Immersive Portals, Dreamshift's fork | 5.2.0 (`immersive-portals-5.2.0-mc1.20.1-forge.jar` from Dreamshift's `forge/vendor/`) | the jar Dreamshift's Forge build bundles |
| Dreamshift (optional) | 0.2.2-hotfix, Forge | requires Immersive Portals `[5.2.0,5.3.0)`, so it cannot be combined with 3.0.7 |

Official Replay Mod has no Forge build for 1.20.1. Other Forge ports (Recordium, ReForgedPlay-Fix) target other
game versions and were not looked at further.

## Install

`mods/` of a Forge 1.20.1 instance:

1. ReForgedPlay 0.3.2
2. Either Immersive Portals for Forge 3.0.7 plus Cloth Config, or Dreamshift (which brings its fork)
3. `immersive-replay-forge-0.1.0+mc1.20.1.jar` (from `forge/build/libs/` after `./gradlew -p forge build`)

Client only; nothing is needed on the server.

## What is different on Forge

**1. ReForgedPlay and Forge Immersive Portals do not start together.** Both redirect the same call in the
particle renderer. On Fabric, Immersive Portals' redirect wins and Replay Mod's is skipped with a warning. With
the Forge ports the order is reversed, and Immersive Portals marks its redirect as required, so the game stops
while loading with

```text
Critical injection failure: Redirector redirectBuildGeometry(...) in imm_ptl.mixins.json:client.particle.MixinParticleEngine
```

The addon removes Replay Mod's `MixinParticleManager` from its mixin config before it is applied
(`mixin/ImmersiveReplayMixinPlugin`), which gives the Fabric outcome. That mixin only turns particles toward
the camera in omnidirectional (ODS) export, so ODS exports lose that; nothing else uses it. Mixin offers no
public way to do this, so the plugin reaches into Mixin's config object by reflection. If that ever fails it
logs an error and the crash above follows. This runs even with `-Dimmersive_replay.disable=true`, because
otherwise the game cannot start; `-Dimmersive_replay.keepReplayParticleMixin=true` turns it off to reproduce
the crash.

**2. Forge Immersive Portals uses different packet channels.** Dimension sync and teleport confirmation go
through two Forge channels (`iputil:messages`, `imm_ptl_core:messages`) instead of one payload id per message.
The recorded-player tracking reads both forms. The redirect wrapper (`imm_ptl:rd`) is the same on both loaders.

**3. Forge does not list the bundle delimiter packet under the play protocol.** The addon treated every
non-play packet as "a new connection starts" and so forgot the recorded player's dimension at every bundle.
Fixed for both loaders.

**4. ReForgedPlay's replay sender has a different super class** (`ChannelDuplexHandler`). The packet hook no
longer names the super class.

**5. Dreamshift's packets are wrapped by Architectury on Forge** (`architectury:network`, real id first). The
slippage integration unwraps them. Before this fix the integration emptied Dreamshift's slippage cache on Forge.

All 29 Immersive Portals members the addon uses have the same signatures in Fabric 3.3.9, Forge 3.0.7 and the
5.2.0 fork (compared with `javap`).

## Problems in the Forge mods that the addon does not fix

- **Adding a dimension at runtime disconnects the client** with both Forge Immersive Portals builds
  (`RuntimeException: Missing Dimension 7` → "Server sent an invalid packet"). The dimension list is applied on
  the client thread, while the next packet, which refers to the new dimension, is decoded on the network thread
  first. This is in live play, with the addon disabled too. Dreamshift's Forge build carries
  its own fix (`ImmersivePortalsDimensionIdReadMixin`), so with Dreamshift installed it does not happen.

## Not verified

- **A real Forge installation.** The release jar contains the Forge-named references (checked: refmap and
  bytecode use `m_…`/`f_…` names, `mods.toml`, `MixinConfigs` manifest entry), but it was never loaded by an
  installed Forge. Installing Forge means downloading and running its installer, which was not done.
- Dreamshift's Forge jar was run with its nested jars removed and the same fork jar placed next to it, because
  the dev client cannot load nested Forge jars. Dreamshift as shipped (jar-in-jar) was not run.
- A released ReForgedPlay jar (the tests used a build of the same source).
- Dynamic dimensions without Dreamshift and Quick Mode: not run on Forge.
- Embeddium / Rubidium / Oculus.
- Playing a Fabric recording on Forge or the other way round.
- Everything listed as not tested for Fabric (shaders, ODS, ffmpeg presets, multiplayer, Windows, Linux).

## Building

```bash
./gradlew -p forge build
```

`forge/` is its own Gradle build (architectury-loom 1.6.422) that compiles the shared sources in `src/`. It
expects the mod jars in `refs/jars/forge/` (not in the repository): `reforgedplaymod-1.20.1-0.3.2.jar`,
`immersive-portals-3.0.7-all.jar`, `mixinextras-forge-0.4.1.jar`.
