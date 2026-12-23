#!/usr/bin/env bash
# Keeps one open issue while the file of problems is not empty. Needs GH_TOKEN, GH_REPO and OWNER.
set -euo pipefail

title="Live site has a problem"
problems=$(<"$1")
open=$(gh issue list --state open --limit 100 --json number,title \
  --jq "map(select(.title == \"$title\"))[0].number // empty")

if [[ -n $problems && -z $open ]]; then
  gh issue create --title "$title" --assignee "$OWNER" --body "$problems

This issue closes by itself when a later check finds no problem."
elif [[ -n $problems ]]; then
  echo "Already reported in issue $open:"
  echo "$problems"
elif [[ -n $open ]]; then
  gh issue close "$open" --comment "The live site is working again."
else
  echo "The live site is working."
fi
