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
  local rc_number=0
  local existing_tag
  local existing_number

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

  # Allocate the next RC tag number independently of Android version codes.
  # Include all existing tags, even those not reachable from this commit,
  # so a previously published RC number is never reused.
  while IFS= read -r existing_tag; do
    if [[ "$existing_tag" =~ ^v${version//./\\.}-rc\.([0-9]+)$ ]]; then
      existing_number="${BASH_REMATCH[1]}"

      if (( ${#existing_number} > 4 )); then
        echo "Existing release candidate number is too large: $existing_tag" >&2
        exit 1
      fi

      existing_number=$((10#$existing_number))

      if (( existing_number > rc_number )); then
        rc_number="$existing_number"
      fi
    fi
  done < <(git tag --list "v${version}-rc.*")

  if (( rc_number >= 9998 )); then
    echo "Release candidate sequence exhausted for ${version}."
    exit 1
  fi

  rc_number=$((rc_number + 1))

  write_output release true
  write_output needs_pr false
  write_output version "${version}-rc.${rc_number}"
  write_output base_version "$version"
  write_output build_number "$rc_number"
  write_output rc_number "$rc_number"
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

  last_nightly_number="${latest_nightly_tag##*.}"

  if (( ${#last_nightly_number} > 4 )); then
    echo "Existing nightly build number is too large: $latest_nightly_tag"
    exit 1
  fi

  last_nightly_number=$((10#$last_nightly_number))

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

  # Nightly tag numbering is independent of candidate tag numbering.
  build_number=$((last_nightly_number + 1))

  if (( build_number > 9998 )); then
    echo "Nightly tag sequence exhausted for ${declared_version}."
    exit 1
  fi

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
