#!/usr/bin/env bash
# Creates one commit per changed, added, or deleted file.
# Run from anywhere inside the repository:  bash commit_per_file.sh
set -euo pipefail

cd "$(git rev-parse --show-toplevel)"

while IFS= read -r -d '' entry; do
  status="${entry:0:2}"
  path="${entry:3}"

  if [[ "$status" == "??" || "$status" == *A* ]]; then
    verb="Add"
  elif [[ "$status" == *D* ]]; then
    verb="Remove"
  else
    verb="Update"
  fi

  message="$verb $path"

  git add -A -- "$path"
  git commit -m "$message" -- "$path"
done < <(git status --porcelain -z -uall)

echo "Done. Check the result with: git log --oneline -n 20"
