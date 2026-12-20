#!/bin/zsh
# Builds every per-Minecraft-version Fabric jar (versions/<mc>/) and packs them into one "universal" jar:
#
#   build/libs/immersive-replay-<version>-universal-fabric.jar
#
# The universal jar contains no code of its own. It is a Fabric mod (id immersive_replay_universal) whose
# fabric.mod.json lists the per-version jars as nested jars; each of those is the mod immersive_replay for exactly
# one Minecraft version (its fabric.mod.json depends on that version), so Fabric Loader loads the one that matches
# the running game and ignores the rest.
#
# usage: scripts/build-universal.sh [--skip-build] [version dirs...]      (default: all of versions/*/ that are listed
#        in versions/universal.txt)
set -e
cd "$(dirname "$0")/.."
ROOT=$PWD
skip=0; if [[ $1 == --skip-build ]]; then skip=1; shift; fi
if (( $# )); then list=("$@"); else list=(${(f)"$(grep -vE '^\s*(#|$)' versions/universal.txt)"}); fi
version=$(sed -n 's/^mod_version=//p' gradle.properties)

stage=build/universal; rm -rf "$ROOT/build/universal"; mkdir -p $stage/META-INF/jars build/libs
jars=()
for v in $list; do
  dir=versions/$v
  [[ -f $dir/gradle.properties ]] || { echo "no such version build: $dir" >&2; exit 1; }
  release=$(sed -n 's/^java_release=//p' $dir/gradle.properties); release=${release:-17}
  jdk=17; (( release > 17 )) && jdk=$release
  if (( ! skip )); then
    echo "== building $v (JDK $jdk)"
    # The first build of a target in a fresh checkout unpacks the nested jars of Immersive Portals and Replay Mod
    # while Gradle is configuring, which Loom rejects once. The second attempt finds them unpacked.
    JAVA_HOME=$(/usr/libexec/java_home -v $jdk) ./gradlew -p $dir remapJar -q --console=plain 2>/dev/null ||
      JAVA_HOME=$(/usr/libexec/java_home -v $jdk) ./gradlew -p $dir remapJar -q --console=plain
  fi
  mc=$(sed -n 's/^minecraft_version=//p' $dir/gradle.properties)
  suffix=$(sed -n 's/^jar_suffix=//p' $dir/gradle.properties)
  jar=$dir/build/libs/immersive-replay-$version+mc$mc$suffix.jar
  [[ -f $jar ]] || { echo "missing $jar" >&2; exit 1; }
  cp $jar $stage/META-INF/jars/
  jars+=("${jar:t}")
done

{
  print '{'
  print '  "schemaVersion": 1,'
  print '  "id": "immersive_replay_universal",'
  print "  \"version\": \"$version\","
  print '  "name": "Immersive Replay (all versions)",'
  print '  "description": "Replay Mod compatibility for Immersive Portals. This jar carries one build per supported Minecraft version; Fabric Loader loads the one that matches the game.",'
  print '  "authors": ["multision"],'
  print '  "license": "GPL-3.0-or-later",'
  print '  "icon": "assets/immersive_replay_universal/icon.png",'
  print '  "environment": "client",'
  print '  "jars": ['
  for (( i = 1; i <= $#jars; i++ )); do
    print -n "    { \"file\": \"META-INF/jars/${jars[i]}\" }"; (( i < $#jars )) && print ',' || print
  done
  print '  ],'
  print '  "depends": {'
  print '    "fabricloader": ">=0.14.25",'
  print '    "immersive_replay": "*"'
  print '  }'
  print '}'
} > $stage/fabric.mod.json
cp LICENSE $stage/LICENSE_immersive-replay
mkdir -p $stage/assets/immersive_replay_universal; cp src/main/resources/assets/immersive_replay/icon.png $stage/assets/immersive_replay_universal/icon.png

out=build/libs/immersive-replay-$version-universal-fabric.jar
rm -f $out
(cd $stage && zip -q -r -X "$ROOT/$out" fabric.mod.json LICENSE_immersive-replay assets META-INF)
echo "built $out with ${#jars} nested builds:"; printf '  %s\n' $jars
