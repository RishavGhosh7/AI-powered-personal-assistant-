# Ollama setup for Chat (macOS / any)

The Chat feature uses Ollama for local AI. The backend talks to it at `OLLAMA_BASE_URL` (default `http://localhost:11434`).

## Install Ollama

Install from [ollama.com](https://ollama.com) or:

```bash
brew install ollama
```

Start the server (once):

```bash
ollama serve
# or as a service: brew services start ollama
```

Pull a model and use Chat:

```bash
ollama pull mistral
```

Then start your app’s backend; Chat will use Ollama at `http://localhost:11434`.

## MLX crash on some Macs

If the Homebrew Ollama build crashes with something like  
`NSRangeException: index 0 beyond bounds for empty array` (Metal/MLX), try:

- Using an older Ollama version, or
- Building Ollama from source with MLX disabled (see [Ollama GitHub](https://github.com/ollama/ollama)).

The app only needs the HTTP API; any Ollama server reachable at `OLLAMA_BASE_URL` will work.
