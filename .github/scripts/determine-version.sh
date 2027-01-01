#!/usr/bin/env bash
#
# SPDX-License-Identifier: GPL-3.0-or-later
#
set -euo pipefail

MODE="${1:?Usage: determine-version.sh nightly|candidate}"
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
  sed -nE \
    's/^buildVersion=((0|[1-9][0-9]*)\.(0|[1-9][0-9]*)\.(0|[1-9][0-9]*)(-SNAPSHOT)?)$/\1/p' \
    gradle.properties
}

next_build_number() {
  local version="$1"
  local escaped_version="${version//./\\.}"
  local tag
  local number
  local highest_number=0

  # Include both release-tag families and the historical platform
  # reservation tags. The latter provide the migration baseline only.
  while IFS= read -r tag; do
    if [[ "$tag" =~ ^v${escaped_version}-(nightly|rc)\.([0-9]+)$ ]]; then
      number="${BASH_REMATCH[2]}"
    elif [[ "$tag" =~ ^(android|ios)-build-v${escaped_version}-([0-9]+)$ ]]; then
      number="${BASH_REMATCH[2]}"
    else
      continue
    fi

    if (( ${#number} > 4 )); then
      echo "Existing build sequence is too large: $tag" >&2
      exit 1
    fi

    number=$((10#$number))

    if (( number > 9998 )); then
      echo "Existing prerelease sequence is out of range: $tag" >&2
      exit 1
    fi

    if (( number > highest_number )); then
      highest_number="$number"
    fi
  done < <(
    git tag --list \
      "v${version}-nightly.*" \
      "v${version}-rc.*" \
      "android-build-v${version}-*" \
      "ios-build-v${version}-*"
  )

  if (( highest_number >= 9998 )); then
    echo "Prerelease build sequence exhausted for ${version}." >&2
    exit 1
  fi

  printf '%s\n' "$((highest_number + 1))"
}

determine_candidate_version() {
  if [[ ! "$BRANCH" =~ ^release/v(0|[1-9][0-9]*)$ ]]; then
    echo "Invalid candidate release branch: $BRANCH"
    echo "Expected release/vMAJOR"
    exit 1
  fi

  local major="${BASH_REMATCH[1]}"
  local latest_stable_tag
  local anchor_tag
  local commits_since_anchor
  local commit_messages
  local feature_count
  local version
  local build_number

  latest_stable_tag="$(
    git tag --merged "$SHA" \
      --list "v${major}.*" \
      --sort=-version:refname |
      grep -E "^v${major}\.(0|[1-9][0-9]*)\.(0|[1-9][0-9]*)$" |
      sed -n '1p' || true
  )"

  if [[ -n "$latest_stable_tag" ]]; then
    anchor_tag="$latest_stable_tag"

    commits_since_anchor="$(
      git rev-list "$anchor_tag..$SHA" --count
    )"

    if [[ "$commits_since_anchor" -eq 0 ]]; then
      echo "No commits since $anchor_tag. No candidate release needed."
      skip_release
    fi

    IFS=. read -r major minor patch <<< "${latest_stable_tag#v}"

    feature_count="$(
      git log "$anchor_tag..$SHA" --format='%s' |
        grep -Ec '^feat(\([^)]*\))?: ' || true
    )"

    if (( feature_count > 0 )); then
      minor=$((minor + 1))
      patch=0
    else
      patch=$((patch + 1))
    fi

    version="${major}.${minor}.${patch}"
  else
    anchor_tag="$(
      git tag --merged "$SHA" \
        --list "v${major}.0.0-nightly.*" \
        --sort=version:refname |
        sed -n '1p'
    )"

    if [[ -z "$anchor_tag" ]]; then
      echo "No nightly baseline found for release major $major."
      exit 1
    fi

    commits_since_anchor="$(
      git rev-list "$anchor_tag..$SHA" --count
    )"

    if [[ "$commits_since_anchor" -eq 0 ]]; then
      echo "No commits since $anchor_tag. No candidate release needed."
      skip_release
    fi

    version="${major}.0.0"
  fi

  # Reject breaking changes on every release branch, including the
  # first candidate release when no stable tag exists yet.
  commit_messages="$(git log "$anchor_tag..$SHA" --format='%s%n%b')"

  if grep -Eq \
    '^([[:alnum:]_-]+(\([^)]*\))?)!:' <<< "$commit_messages" ||
    grep -Eq '(^|[[:space:]])BREAKING CHANGE:|(^|[[:space:]])BREAKING-CHANGE:' \
      <<< "$commit_messages"; then
    echo "Breaking changes are not allowed on $BRANCH."
    echo "Breaking changes intended for the next major version belong on main."
    exit 1
  fi

  # Nightly and RC tags share one prerelease build sequence.
  build_number="$(next_build_number "$version")"

  write_output release true
  write_output needs_pr false
  write_output version "${version}-rc.${build_number}"
  write_output base_version "$version"
  write_output build_number "$build_number"
  write_output rc_number "$build_number"
  write_output prerelease true
}

if [[ "$MODE" == "nightly" ]]; then
  declared_version="$(read_build_version)"
  declared_version="${declared_version%-SNAPSHOT}"

  if [[ -z "$declared_version" ]]; then
    echo "Unable to determine buildVersion from gradle.properties."
    exit 1
  fi

  latest_nightly_tag="$(
    git tag --merged "$SHA" \
      --list "v${declared_version}-nightly.*" \
      --sort=-version:refname |
      sed -n '1p'
  )"

  if [[ -z "$latest_nightly_tag" ]]; then
    echo "No nightly baseline found for ${declared_version}."
    exit 1
  fi

  commits_since_tag="$(
    git rev-list "${latest_nightly_tag}..${SHA}" --count
  )"

  if [[ "$commits_since_tag" -eq 0 ]]; then
    echo "No commits since ${latest_nightly_tag}. No nightly release needed."
    skip_release
  fi

  commit_messages="$(
    git log "${latest_nightly_tag}..${SHA}" --format='%s'
  )"

  if ! grep -Eq '^(feat|fix)(\([^)]*\))?: ' <<< "$commit_messages"; then
    echo "No feat or fix commits since ${latest_nightly_tag}. No nightly release needed."
    skip_release
  fi

  build_number="$(next_build_number "$declared_version")"

  write_output release true
  write_output needs_pr false
  write_output version "${declared_version}-nightly.${build_number}"
  write_output base_version "$declared_version"
  write_output build_number "$build_number"
  write_output prerelease true
  exit 0
fi

if [[ "$MODE" == "candidate" ]]; then
  determine_candidate_version
  exit 0
fi

echo "Unknown mode: $MODE"
exit 1