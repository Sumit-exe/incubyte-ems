#!/usr/bin/env bash
# Prints one line for each problem with the live site, and nothing when all is well.
# Needs WEB_URL and API_URL. Retries first, because free hosting can take minutes to wake.
set -uo pipefail

attempts=${ATTEMPTS:-6}
pause=${PAUSE_SECONDS:-30}

# fetch <address> <text the answer must contain>: prints the answer
fetch() {
  local answer
  for ((i = 1; i <= attempts; i++)); do
    if answer=$(curl -fsS --max-time 30 "$1" 2>/dev/null) && [[ $answer == *"$2"* ]]; then
      printf '%s' "$answer"
      return 0
    fi
    ((i < attempts)) && sleep "$pause"
  done
  return 1
}

fetch "$WEB_URL/" '<div id="root">' >/dev/null || echo "- The website does not open: $WEB_URL"

if ! fetch "$API_URL/health" '"status":"UP"' >/dev/null; then
  echo "- The API or its database is down: $API_URL/health"
elif ! status=$(fetch "$API_URL/status" '"errorsInLastHour":'); then
  echo "- The API does not report its errors: $API_URL/status"
else
  errors=$(grep -oE '[0-9]+' <<<"$status" | head -1)
  ((errors == 0)) || echo "- The API had $errors unexpected error(s) in the last hour. Details are in its Render log."
fi
exit 0
