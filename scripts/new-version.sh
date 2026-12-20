#!/bin/zsh
# usage: scripts/new-version.sh <dir name> <minecraft> <fabric api> <immersive portals modrinth version> <ip dep> <replay mod version> <overlays> [minecraft dep] [java release]
# Creates versions/<dir name>/ (its own Gradle build using versions/common.gradle).
cd "$(dirname "$0")/.."
d=versions/$1; mkdir -p $d
cat > $d/settings.gradle <<EOT
pluginManagement {
    repositories {
        maven { url "https://maven.fabricmc.net/" }
        gradlePluginPortal()
    }
}
rootProject.name = "immersive-replay-mc$1"
EOT
cat > $d/build.gradle <<'EOT'
plugins {
    id "fabric-loom" version "1.7.4"
}
apply from: "../common.gradle"
EOT
cat > $d/gradle.properties <<EOT
org.gradle.jvmargs=-Xmx3G -Dfile.encoding=UTF-8
mod_version=0.1.0
maven_group=dev.multision
archives_base_name=immersive-replay

minecraft_version=$2
loader_version=${LOADER:-0.14.25}
fabric_api_version=$3
immersive_portals_version=$4
replaymod_version=$6

minecraft_dep=${8:-$2}
immersive_portals_dep=$5
replaymod_dep=$6
java_release=${9:-17}
overlays=$7
EOT
echo "created $d"
