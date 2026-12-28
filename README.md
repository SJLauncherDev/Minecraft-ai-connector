# Minecraft AI Connector

An AI co-player connector mod for Minecraft Java Edition **1.21.11**, built with Fabric and Java 21.

- **Mod name:** Minecraft AI Connector
- **Mod ID:** `minecraft_ai_connector`
- **Java package:** `com.eka.connector`
- **Repository:** [Minecraft-ai-connector](https://github.com/SJLauncherDev/Minecraft-ai-connector)

## Current status

- [x] Fabric mod project
- [x] Client-side `/ai <message>` command
- [x] Backend service with OpenAI Responses API support
- [x] Optional local AI provider through Ollama-compatible chat API
- [x] Backend model-list endpoint for OpenAI and local providers
- [x] API key kept on the backend, outside the mod
- [ ] Test the complete mod-to-backend connection
- [ ] In-game settings screen for provider and model selection
- [ ] Universal configuration for different launchers
- [ ] AI player profile and persistent memory
- [ ] Observe the Minecraft world and perform gameplay actions
- [ ] Multiplayer co-player mode
- [ ] Independent AI mode
- [ ] Minecraft Bedrock Edition support (future)

## ChatGPT Plugin (MCP) and Single Player Mod

The project now includes an initial ChatGPT MCP server alongside the existing Fabric mod.

- MCP tools: connector health, Minecraft AI chat, and Java server status ping.
- Multiplayer bot login/join is **not implemented yet**; the status tool does not join a server.
- Fabric mod: existing `/ai <message>` command for Single Player conversations.
- AI-controlled Single Player movement/actions are not implemented yet.

See [ChatGPT MCP and Mod setup](docs/CHATGPT_MCP_AND_MOD.md) for local setup, connection requirements, and current limitations.

## Launcher compatibility target

The mod targets Fabric and is intended to work in compatible launchers, including SJ Launcher, PojavLauncher, Zalith Launcher, Prism Launcher, MultiMC, and the official Minecraft Launcher. Each launcher and platform must be tested separately; compatibility is not yet certified.

## Requirements

- Minecraft Java Edition 1.21.11
- Fabric Loader and Fabric API
- Java 21 for running the mod
- Python 3.10+ for the backend
- For OpenAI: an OpenAI API key with API access enabled
- For Local AI: an Ollama-compatible local server and at least one downloaded model

## Run the backend

Open a terminal in the repository:

```bash
cd backend
python -m venv .venv
```

Activate the virtual environment, then install dependencies:

```bash
# Windows
.venv\\Scripts\\activate

# macOS / Linux
source .venv/bin/activate

pip install -r requirements.txt
```

### OpenAI provider

Set the API key only on the backend machine:

```bash
# macOS / Linux
export OPENAI_API_KEY="your_api_key"

# Windows PowerShell
$env:OPENAI_API_KEY="your_api_key"
```

Optional model default:

```bash
export OPENAI_MODEL="your-accessible-api-model"
```

### Local AI provider

Start your local Ollama-compatible server and make sure the chosen model is already available. Configure the backend if needed:

```bash
export LOCAL_AI_BASE_URL="http://127.0.0.1:11434"
export LOCAL_AI_MODEL="llama3.2"
```

Local AI does not require an OpenAI API key and does not incur OpenAI API token charges. Model downloads and the computer hardware required to run them are separate requirements.

Start the backend:

```bash
uvicorn app:app --host 0.0.0.0 --port 8000
```

Health check: `http://127.0.0.1:8000/health`.

List models:
- OpenAI: `GET /models?provider=openai`
- Local: `GET /models?provider=local`

Keep the backend on a trusted network. Before public hosting, add player authentication, request limits, abuse protection, and HTTPS. Do not expose an unauthenticated backend to the public internet.

## Configure the mod

Default backend endpoint:

```
http://127.0.0.1:8000/chat
```

Optional JVM properties:

```
-Dminecraftaiconnector.backendUrl=http://YOUR_BACKEND_HOST:8000/chat
-Dminecraftaiconnector.provider=local
-Dminecraftaiconnector.model=llama3.2
```

Use `provider=openai` for the OpenAI API. Omit the model property to use the backend's configured default. The backend host must be reachable from the device running Minecraft; on Android, `127.0.0.1` refers to the Android device itself, not another computer on your Wi-Fi network.

In Minecraft:

```
/ai Hello! What should we do in this world?
```

The response is shown in the in-game chat.

## Security and billing

- Never put an OpenAI API key in the mod, a public repository, or a Minecraft client.
- ChatGPT subscriptions and OpenAI API billing are separate; a ChatGPT Free account does not provide general free API usage.
- Local AI avoids OpenAI API token charges, but requires a local AI server and suitable hardware.
- The current provider/model selection uses JVM properties; an in-game settings screen is not implemented yet.
