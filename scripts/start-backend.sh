#!/usr/bin/env bash
# Run from project root. Loads .env and starts the backend so VAPID/Google keys are available.
set -e
cd "$(dirname "$0")/.."
if [ -f .env ]; then
  while IFS= read -r line || [ -n "$line" ]; do
    line="${line%%#*}"
    line="${line#"${line%%[![:space:]]*}"}"
    line="${line%"${line##*[![:space:]]}"}"
    [ -z "$line" ] && continue
    if [[ "$line" =~ ^([A-Za-z_][A-Za-z0-9_]*)=(.*)$ ]]; then
      key="${BASH_REMATCH[1]}"
      val="${BASH_REMATCH[2]}"
      val="${val#\"}"; val="${val%\"}"
      export "$key=$val"
    fi
  done < .env
fi
# Use 8081 if SERVER_PORT not set (matches frontend and GOOGLE_REDIRECT_URI)
export SERVER_PORT="${SERVER_PORT:-8081}"
cd backend
exec mvn spring-boot:run
