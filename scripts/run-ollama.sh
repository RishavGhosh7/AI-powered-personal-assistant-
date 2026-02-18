#!/usr/bin/env bash
# Start Ollama or run ollama commands. Uses system Ollama (install from https://ollama.com).
# For Chat, the backend expects Ollama at OLLAMA_BASE_URL (default http://localhost:11434).
set -e
if ! command -v ollama &>/dev/null; then
  echo "Ollama not found. Install from https://ollama.com (e.g. brew install ollama)."
  exit 1
fi
exec ollama "$@"
