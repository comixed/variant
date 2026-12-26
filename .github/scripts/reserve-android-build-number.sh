#!/usr/bin/env bash
#
# SPDX-License-Identifier: GPL-3.0-or-later
#
# Reserves a unique Android version-code sequence for a marketing
# version using a Git tag created through the GitHub API.
#
set -euo pipefail

VERSION="${1:?Usage: reserve-android-build-number.sh MAJOR.MINOR.PATCH [COMMIT_SHA]}"
OUTPUT="${GITHUB_OUTPUT:?GITHUB_OUTPUT must be set}"
SHA="${2:-${GITHUB_SHA:-}}"

if [[ -z "$SHA" ]]; then
  echo "GITHUB_SHA or a commit SHA argument is required." >&2
  exit 1
fi

REPOSITORY="${GITHUB_REPOSITORY:?GITHUB_REPOSITORY must be set}"
GH_TOKEN="${GH_TOKEN:?GH_TOKEN must be set}"

if [[ ! "$VERSION" =~ ^(0|[1-9][0-9]*)\.(0|[1-9][0-9]*)\.(0|[1-9][0-9]*)$ ]]; then
  echo "Invalid Android marketing version: $VERSION" >&2
  exit 1
fi

if [[ ! "$SHA" =~ ^[0-9a-fA-F]{40,64}$ ]]; then
  echo "Invalid Git commit SHA: $SHA" >&2
  exit 1
fi

# Calculate the Android versionCode from its marketing version and
# sequence. Sequence 9999 is reserved for stable promotion.
calculate_android_version_code() {
  local sequence="$1"
  local major minor patch version_code

  IFS=. read -r major minor patch <<< "$VERSION"

  # Keep arithmetic within safely bounded integer components.
  if (( ${#major} > 2 || ${#minor} > 2 || ${#patch} > 2 )); then
    echo "Android version components exceed supported limits: $VERSION" >&2
    exit 1
  fi

  if (( major > 20 || minor > 99 || patch > 99 ||
        sequence < 1 || sequence > 9998 )); then
    echo "Android version components or sequence exceed supported limits." >&2
    exit 1
  fi

  version_code=$((major * 100000000 + minor * 1000000 + patch * 10000 + sequence))

  if (( version_code > 2100000000 )); then
    echo "Android versionCode exceeds the Play Store limit: ${version_code}" >&2
    exit 1
  fi

  printf '%s' "$version_code"
}

# Seed the allocation from existing builds created before reservation
# tags were introduced.
#
# Historical nightly tags used their suffix plus one as the Android
# sequence. Historical RC tags used their suffix directly.
max_number=0

while IFS= read -r existing_tag; do
  existing_number=

  if [[ "$existing_tag" =~ ^v${VERSION//./\\.}-nightly\.([0-9]+)$ ]]; then
    existing_number="${BASH_REMATCH[1]}"

    if (( ${#existing_number} > 4 )); then
      echo "Existing nightly number is too large: $existing_tag" >&2
      exit 1
    fi

    existing_number=$((10#$existing_number + 1))
  elif [[ "$existing_tag" =~ ^v${VERSION//./\\.}-rc\.([0-9]+)$ ]]; then
    existing_number="${BASH_REMATCH[1]}"

    if (( ${#existing_number} > 4 )); then
      echo "Existing candidate number is too large: $existing_tag" >&2
      exit 1
    fi

    existing_number=$((10#$existing_number))
  elif [[ "$existing_tag" =~ ^android-build-v${VERSION//./\\.}-([0-9]+)$ ]]; then
    existing_number="${BASH_REMATCH[1]}"

    if (( ${#existing_number} > 4 )); then
      echo "Existing Android reservation is too large: $existing_tag" >&2
      exit 1
    fi

    existing_number=$((10#$existing_number))
  fi

  if [[ -n "$existing_number" ]] && (( existing_number > max_number )); then
    max_number="$existing_number"
  fi
done < <(
  git tag --list "v${VERSION}-nightly.*" \
    --list "v${VERSION}-rc.*" \
    --list "android-build-v${VERSION}-*"
)

# Create the reservation tag through GitHub's API. If another workflow
# wins the race for the same number, detect the existing ref and retry.
for attempt in {1..20}; do
  build_number=$((max_number + 1))

  if (( build_number > 9998 )); then
    echo "Android build-number sequence exhausted for ${VERSION}." >&2
    echo "Sequence 9999 is reserved for the stable release." >&2
    exit 1
  fi

  version_code="$(calculate_android_version_code "$build_number")"
  tag="android-build-v${VERSION}-${build_number}"

  if gh api \
    --method POST \
    "repos/${REPOSITORY}/git/refs" \
    -f "ref=refs/tags/${tag}" \
    -f "sha=${SHA}" >/dev/null 2>&1; then

    {
      printf 'android_build_number=%s\n' "$build_number"
      printf 'android_version_code=%s\n' "$version_code"
    } >> "$OUTPUT"

    echo "Reserved Android build number ${build_number} for ${VERSION}."
    echo "Android versionCode: ${version_code}"
    echo "Reservation tag: ${tag}"
    echo "Commit: ${SHA}"
    exit 0
  fi

  # A competing workflow may have reserved this number first.
  if gh api "repos/${REPOSITORY}/git/ref/tags/${tag}" >/dev/null 2>&1; then
    max_number="$build_number"
    continue
  fi

  echo "Could not reserve Android build number ${build_number}." >&2
  echo "GitHub did not create the tag, and the tag does not already exist." >&2
  exit 1
done

echo "Could not reserve an Android build number after 20 attempts." >&2
exit 1
