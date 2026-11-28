#!/usr/bin/env bash
# Fails when a commit's tree contains agent guides.
#
# The public repository ships code only. Agent guides (AGENTS.md and similar files, tool
# folders at the root, docs/ai/, docs/plans/) live in the private mirror, whose main branch
# merges this one. The check uses allowlists so it does not need to name every tool.
#
# Usage: check-no-agent-guides.sh [commit]   (default: HEAD)
set -euo pipefail

commit="${1:-HEAD}"
allowed_root_dot='^[.](github|gitignore|gitmodules|gitattributes|editorconfig|idea)(/|$)'
upper_md='(^|/)[A-Z][A-Z_-]*[.]md$'
allowed_upper_md='(^|/)(README|ROADMAP|CHANGELOG|CONTRIBUTING|SECURITY|LICENSE|CODE_OF_CONDUCT)[.]md$'

found="$(
  git ls-tree -r --name-only "$commit" | awk \
    -v dot="$allowed_root_dot" -v up="$upper_md" -v okup="$allowed_upper_md" '
      /^\./ && $0 !~ dot { print; next }
      $0 ~ up && $0 !~ okup { print; next }
      /^docs\/(ai|plans)\// { print }
    '
)"
if [[ -n "$found" ]]; then
  echo "Agent guides found in $commit; they belong to the private mirror only:" >&2
  printf '  %s\n' $found >&2
  exit 1
fi
echo "No agent guides in $commit."
