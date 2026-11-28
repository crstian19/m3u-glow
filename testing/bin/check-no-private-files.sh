#!/usr/bin/env bash
# Fails when a commit's tree contains files that stay private.
#
# The public repository ships code only. Agent guides (AGENTS.md and similar files, tool
# folders at the root, docs/ai/, docs/plans/) and the logo sources under branding/ live in
# the private mirror, whose main branch merges this one. The check uses allowlists so it
# does not need to name every tool.
#
# Usage: check-no-private-files.sh [commit]   (default: HEAD)
set -euo pipefail

commit="${1:-HEAD}"
allowed_root_dot='^[.](github|gitignore|gitmodules|gitattributes|editorconfig|idea)(/|$)'
upper_md='(^|/)[A-Z][A-Z_-]*[.]md$'
allowed_upper_md='(^|/)(README|ROADMAP|CHANGELOG|CONTRIBUTING|SECURITY|LICENSE|CODE_OF_CONDUCT)[.]md$'

found="$(
  git ls-tree -r --name-only "$commit" | awk \
    -v dot="$allowed_root_dot" -v up="$upper_md" -v okup="$allowed_upper_md" '
      /^branding\// { print; next }
      /^\./ && $0 !~ dot { print; next }
      $0 ~ up && $0 !~ okup { print; next }
      /^docs\/(ai|plans)\// { print }
    '
)"
if [[ -n "$found" ]]; then
  echo "Private files found in $commit; they belong to the private mirror only:" >&2
  printf '  %s\n' $found >&2
  exit 1
fi
echo "No private files in $commit."
