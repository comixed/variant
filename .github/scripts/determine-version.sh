#!/usr/bin/env bash
set -euo pipefail

MODE="${1:?Usage: determine-version.sh nightly|stable}"
OUTPUT="${GITHUB_OUTPUT:?GITHUB_OUTPUT must be set}"
SHA="${GITHUB_SHA:?GITHUB_SHA must be set}"
BRANCH="${GITHUB_REF_NAME:?GITHUB_REF_NAME must be set}"

write_output() {
  printf '%s=%s\n' "$1" "$2" >> "$OUTPUT"
}

skip_release() {
  write_output release false
  write_output needs_pr false
  exit 0
}

read_build_version() {
  awk -F= '
    $1 ~ /^[[:space:]]*buildVersion[[:space:]]*$/ {
      sub(/^[^=]*=/, "")
      gsub(/[[:space:]]/, "")
      value = $0
    }
    END { print value }
  ' gradle.properties
}

calculate_android_version_code() {
  local version="$1"
  local sequence="$2"
  local major minor patch

  IFS=. read -r major minor patch <<< "$version"

  if (( major > 20 || minor > 99 || patch > 99 )); then
    echo "Version components exceed the Android versionCode scheme: $version"
    exit 1
  fi

  if (( sequence < 1 || sequence > 9999 )); then
    echo "Android versionCode sequence must be between 1 and 9999: $sequence"
    exit 1
  fi

  local version_code=$(( \
    major * 100000000 + \
    minor * 1000000 + \
    patch * 10000 + \
    sequence \
  ))

  if (( version_code > 2100000000 )); then
    echo "Android versionCode exceeds Android's maximum: $version_code"
    exit 1
  fi

  printf '%s' "$version_code"
}

if [[ "$MODE" == "nightly" ]]; then
  declared_version="$(read_build_version)"
  declared_version="${declared_version%-SNAPSHOT}"

  if [[ ! "$declared_version" =~ ^[0-9]+\.[0-9]+\.[0-9]+$ ]]; then
    echo "gradle.properties must declare buildVersion=MAJOR.MINOR.PATCH-SNAPSHOT"
    exit 1
  fi

  latest_tag="$(
    git tag --merged "$SHA" \
      --list 'v*-nightly.*' \
      --sort=-version:refname |
      sed -n '1p'
  )"

  if [[ -z "$latest_tag" ]]; then
    echo "No nightly baseline tag reachable from main."
    exit 1
  fi

  if [[ ! "$latest_tag" =~ ^v([0-9]+\.[0-9]+\.[0-9]+)-nightly\.([0-9]+)$ ]]; then
    echo "Invalid nightly baseline tag: $latest_tag"
    exit 1
  fi

  base_version="${BASH_REMATCH[1]}"
  last_number="${BASH_REMATCH[2]}"

  if [[ "$declared_version" != "$base_version" ]]; then
    echo "Version mismatch:"
    echo "  gradle.properties: $declared_version"
    echo "  latest nightly tag: $base_version"
    echo "Update the development version and create a new baseline tag."
    exit 1
  fi

  qualifying_commits="$(
    git log "$latest_tag..$SHA" --format='%s' |
      grep -Ec '^(feat|fix)(\([^)]*\))?(!)?: ' || true
  )"

  if [[ "$qualifying_commits" -eq 0 ]]; then
    echo "No feat: or fix: commits since $latest_tag."
    echo "No nightly release needed."
    skip_release
  fi

  echo "Found $qualifying_commits qualifying feat:/fix: commits since $latest_tag."

  build_number=$((last_number + 1))

  if (( build_number > 9998 )); then
    echo "Nightly build number exceeds the reserved Android versionCode range."
    exit 1
  fi

  version="${base_version}-nightly.${build_number}"
  android_version_code="$(
    calculate_android_version_code "$base_version" "$build_number"
  )"

  write_output release true
  write_output needs_pr false
  write_output version "$version"
  write_output base_version "$base_version"
  write_output build_number "$build_number"
  write_output android_version_code "$android_version_code"
  write_output prerelease true

  exit 0
fi

if [[ "$MODE" != "stable" ]]; then
  echo "Unknown mode: $MODE"
  exit 1
fi

if [[ ! "$BRANCH" =~ ^release/([0-9]+)\.([0-9]+)$ ]]; then
  echo "Invalid stable release branch: $BRANCH"
  echo "Expected release/MAJOR.MINOR"
  exit 1
fi

major="${BASH_REMATCH[1]}"
minor="${BASH_REMATCH[2]}"
prefix="${major}.${minor}"

latest_stable_tag="$(
  git tag --merged "$SHA" \
    --list "v${prefix}.*" \
    --sort=-version:refname |
    grep -E "^v${major}\.${minor}\.[0-9]+$" |
    sed -n '1p' || true
)"

if [[ -n "$latest_stable_tag" ]]; then
  anchor_tag="$latest_stable_tag"
  last_patch="${latest_stable_tag##*.}"
  next_patch=$((last_patch + 1))
else
  anchor_tag="$(
    git tag --merged "$SHA" \
      --list "v${prefix}.0-nightly.*" \
      --sort=-version:refname |
      sed -n '1p'
  )"

  if [[ -z "$anchor_tag" ]]; then
    echo "No nightly baseline found for $BRANCH."
    exit 1
  fi

  next_patch=0
fi

commits_since_tag="$(git rev-list "$anchor_tag..$SHA" --count)"

if [[ "$commits_since_tag" -eq 0 ]]; then
  echo "No commits since $anchor_tag. No stable release needed."
  skip_release
fi

version="${prefix}.${next_patch}"
build_number=$((next_patch + 1))
android_version_code="$(
  calculate_android_version_code "$version" 9999
)"

current_gradle_version="$(read_build_version)"
current_gradle_version="${current_gradle_version%-SNAPSHOT}"

current_ios_versions="$(
  sed -nE \
    's/.*MARKETING_VERSION = ([^;]+);.*/\1/p' \
    iosVariant/Variant.xcodeproj/project.pbxproj |
    sort -u |
    paste -sd, -
)"

release_commit="chore(release): prepare ${version}"

if git log --format=%s "$anchor_tag..$SHA" |
    grep -Fxq "$release_commit"; then
  release_commit_found=true
else
  release_commit_found=false
fi

if [[ "$current_gradle_version" == "$version" &&
      "$current_ios_versions" == "$version" &&
      "$release_commit_found" == true ]]; then
  needs_pr=false
else
  needs_pr=true
fi

write_output release true
write_output needs_pr "$needs_pr"
write_output version "$version"
write_output base_version "$version"
write_output build_number "$build_number"
write_output android_version_code "$android_version_code"
write_output prerelease false
