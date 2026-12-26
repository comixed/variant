#!/usr/bin/env bash
#
# SPDX-License-Identifier: GPL-3.0-or-later
#
# Reserves a unique iOS build number for a marketing version using
# a Git tag created through the GitHub API.
#
set -euo pipefail

VERSION="${1:?Usage: reserve-ios-build-number.sh MAJOR.MINOR.PATCH [COMMIT_SHA]}"
OUTPUT="${GITHUB_OUTPUT:?GITHUB_OUTPUT must be set}"
SHA="${2:-${GITHUB_SHA:-}}"

if [[ -z "$SHA" ]]; then
  echo "GITHUB_SHA or a commit SHA argument is required." >&2
  exit 1
fi

REPOSITORY="${GITHUB_REPOSITORY:?GITHUB_REPOSITORY must be set}"
GH_TOKEN="${GH_TOKEN:?GH_TOKEN must be set}"

if [[ ! "$VERSION" =~ ^(0|[1-9][0-9]*)\.(0|[1-9][0-9]*)\.(0|[1-9][0-9]*)$ ]]; then
  echo "Invalid iOS marketing version: $VERSION" >&2
  exit 1
fi

if [[ ! "$SHA" =~ ^[0-9a-fA-F]{40,64}$ ]]; then
  echo "Invalid Git commit SHA: $SHA" >&2
  exit 1
fi

# Find the highest build number from existing reservations and
# historical nightly and release-candidate tags.
#
# Historical nightly tags used their suffix plus one as the iOS
# build number. Historical release-candidate tags used their suffix.
max_number=0

while IFS= read -r existing_tag; do
  existing_number=

  if [[ "$existing_tag" =~ ^v${VERSION//./\\.}-nightly\.([0-9]+)$ ]]; then
    existing_number="${BASH_REMATCH[1]}"

    if (( ${#existing_number} > 18 )); then
      echo "Existing nightly number is too large: $existing_tag" >&2
      exit 1
    fi

    existing_number=$((10#$existing_number + 1))
  elif [[ "$existing_tag" =~ ^v${VERSION//./\\.}-rc\.([0-9]+)$ ]]; then
    existing_number="${BASH_REMATCH[1]}"

    if (( ${#existing_number} > 18 )); then
      echo "Existing candidate number is too large: $existing_tag" >&2
      exit 1
    fi

    existing_number=$((10#$existing_number))
  elif [[ "$existing_tag" =~ ^ios-build-v${VERSION//./\\.}-([0-9]+)$ ]]; then
    existing_number="${BASH_REMATCH[1]}"

    if (( ${#existing_number} > 18 )); then
      echo "Existing iOS reservation is too large: $existing_tag" >&2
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
    --list "ios-build-v${VERSION}-*"
)

# Create the reservation tag through GitHub's API. Unlike a normal
# git push, the API rejects an already-existing ref even when it
# points to the same SHA. This makes allocation safe when workflows
# run concurrently.
for attempt in {1..20}; do
  build_number=$((max_number + 1))

  if (( build_number > 999999999999999999 )); then
    echo "iOS build-number sequence exhausted for ${VERSION}." >&2
    exit 1
  fi

  tag="ios-build-v${VERSION}-${build_number}"

  if gh api \
    --method POST \
    "repos/${REPOSITORY}/git/refs" \
    -f "ref=refs/tags/${tag}" \
    -f "sha=${SHA}" >/dev/null 2>&1; then

    printf 'ios_build_number=%s\n' "$build_number" >> "$OUTPUT"

    echo "Reserved iOS build number ${build_number} for ${VERSION}."
    echo "Reservation tag: ${tag}"
    echo "Commit: ${SHA}"
    exit 0
  fi

  # A competing workflow may have reserved this number first.
  if gh api "repos/${REPOSITORY}/git/ref/tags/${tag}" >/dev/null 2>&1; then
    max_number="$build_number"
    continue
  fi

  echo "Could not reserve iOS build number ${build_number}." >&2
  echo "GitHub did not create the tag, and the tag does not already exist." >&2
  exit 1
done

echo "Could not reserve an iOS build number after 20 attempts." >&2
exit 1
