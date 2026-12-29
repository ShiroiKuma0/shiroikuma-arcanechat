#!/usr/bin/env bash
# 白い熊 ArcaneChat - the one build. Run it UNSANDBOXED, from anywhere.
#
#   tools/shiroikuma/build.sh              Java and resources only (the prebuilt core in libs/)
#   tools/shiroikuma/build.sh --native     also rebuild the Rust core (after a sync; long)
#   tools/shiroikuma/build.sh --new-base   first build on a new upstream tag: the counter is 000
#
# It raises BUILD_NUMBER and FORK_VERSION_CODE in gradle.properties (both are committed with the
# next commit), builds the signed foss release for arm64-v8a and copies it to
# ~/tmp/shiroikuma-arcanechat_<version>_arm64-v8a.apk. An older build is never overwritten.
#
# Two things the build needs in the tree are put there for its duration only and taken out
# again, so that the tree stays clean: the longer download timeout of the Gradle wrapper, and
# upstream's rebrand (scripts/rebrand.sh rewrites about 80 strings and help files in place).
# Signing reads the five DC_RELEASE_* values from the gitignored keystore.properties.
set -euo pipefail

ROOT=$(cd "$(dirname "$0")/../.." && pwd)
cd "$ROOT"
NATIVE=0; NEWBASE=0
for a in "$@"; do
  case "$a" in
    --native) NATIVE=1 ;;
    --new-base) NEWBASE=1 ;;
    *) echo "unknown argument: $a" >&2; exit 2 ;;
  esac
done

export ANDROID_HOME=/home/shiroikuma/android-sdk ANDROID_SDK_ROOT=/home/shiroikuma/android-sdk
export ANDROID_NDK_ROOT="$ANDROID_HOME/ndk/27.0.12077973"      # = ndkVersion in build.gradle
export JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64
export PATH="$JAVA_HOME/bin:$PATH"
[ -f "$HOME/.cargo/env" ] && . "$HOME/.cargo/env"

[ -f keystore.properties ] || { echo "keystore.properties is missing (see CLAUDE.md, Signing)" >&2; exit 1; }
trim() { local t="$1"; t="${t#"${t%%[![:space:]]*}"}"; printf '%s' "${t%"${t##*[![:space:]]}"}"; }
while IFS='=' read -r key value; do
  key=$(trim "$key"); value=$(trim "$value")
  case "$key" in
    DC_RELEASE_*) export "ORG_GRADLE_PROJECT_$key=$value" ;;   # read by Gradle as -P properties
  esac
done < keystore.properties
for key in STORE_FILE STORE_PASSWORD KEY_ALIAS_FDROID KEY_ALIAS_GPLAY KEY_PASSWORD; do
  v="ORG_GRADLE_PROJECT_DC_RELEASE_$key"
  [ -n "${!v:-}" ] || { echo "keystore.properties lacks DC_RELEASE_$key" >&2; exit 1; }
done

# --- the two numbers
old=$(sed -n 's/^BUILD_NUMBER=//p' gradle.properties)
code=$(sed -n 's/^FORK_VERSION_CODE=//p' gradle.properties)
[ -n "$old" ] && [ -n "$code" ] || { echo "BUILD_NUMBER or FORK_VERSION_CODE is missing in gradle.properties" >&2; exit 1; }
if [ "$NEWBASE" = 1 ]; then n=000; else n=$(printf '%03d' $((10#$old + 1))); fi
code=$((code + 1))
upstream=$(sed -n 's/^ *versionName "\([^"]*\)" *$/\1/p' build.gradle | head -1)
version="$upstream+$n"
out="$HOME/tmp/shiroikuma-arcanechat_${version}_arm64-v8a.apk"
[ ! -e "$out" ] || { echo "$out exists already - a build is never overwritten" >&2; exit 1; }
sed -i "s/^BUILD_NUMBER=.*/BUILD_NUMBER=$n/; s/^FORK_VERSION_CODE=.*/FORK_VERSION_CODE=$code/" gradle.properties
echo ">>> building $version (version code $code)"

# --- what the build puts into the tree, and takes out again
keep=$(mktemp -d)
before=$(git diff --name-only)
restore() {
  # files the build dirtied go back to the commit; files that were being worked on get back
  # the text they had
  git diff --name-only | grep -E '(^|/)strings\.xml$|^src/main/assets/help/|^gradle/wrapper/gradle-wrapper\.properties$' |
    while read -r f; do
      if [ -f "$keep/$f" ]; then cp "$keep/$f" "$f"; else git checkout -- "$f"; fi
    done
  rm -rf "$keep"
}
trap restore EXIT
printf '%s\n' "$before" | grep -E '(^|/)strings\.xml$|^src/main/assets/help/|^gradle/wrapper/gradle-wrapper\.properties$' |
  while read -r f; do mkdir -p "$keep/$(dirname "$f")"; cp "$f" "$keep/$f"; done || true

sed -i 's/^networkTimeout=.*/networkTimeout=600000/' gradle/wrapper/gradle-wrapper.properties
if [ "$NATIVE" = 1 ]; then
  rustup target add aarch64-linux-android --toolchain "$(cat scripts/rust-toolchain)"
  scripts/ndk-make.sh arm64-v8a            # runs scripts/rebrand.sh itself
else
  sh scripts/rebrand.sh
fi

./gradlew assembleFossRelease -PABI_FILTER=arm64-v8a --console=plain --warning-mode none \
    -Pandroid.javaCompile.suppressSourceTargetDeprecationWarning=true

apk=$(ls build/outputs/apk/foss/release/*-"$version".apk)
cp -n "$apk" "$out"
aapt2=$(ls "$ANDROID_HOME"/build-tools/*/aapt2 | sort -V | tail -1)
"$aapt2" dump badging "$out" | sed -n 1p
echo ">>> $out"
