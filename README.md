# Minecraft AI Connector

An AI co-player connector mod for Minecraft Java Edition **1.21.11**, built with Fabric and Java 21.

- **Mod name:** Minecraft AI Connector
- **Mod ID:** `minecraft_ai_connector`
- **Java package:** `com.eka.connector`
- **Repository:** [Minecraft-ai-connector](https://github.com/SJLauncherDev/Minecraft-ai-connector)

## License

Original project code owned by SJLauncherDev in this repository is licensed under the **Minecraft AI Connector License (MACL) v1.0**. See [LICENSE](LICENSE) for the complete terms.

Commercial use, modification, redistribution, and sale are permitted when the license is followed. **Attribution to Minecraft AI Connector / SJLauncherDev is mandatory** when distributing the Software or modified versions. Modified distributions must identify their changes. Third-party components remain under their respective licenses; MACL does not relicense them.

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
- [x] Minecraft player UUID identity and inventory snapshot reporting
- [x] Persistent memory sync when inventory changes and periodic player-state refreshes (requires configured memory endpoint/token)
- [x] Capture and sync the live Brigadier command tree advertised by the connected server (permission-scoped)
- [ ] Chest contents and crafting-specific event capture
- [ ] AI player profile UI
- [ ] Observe the Minecraft world and perform gameplay actions
- [ ] Multiplayer co-player mode
- [ ] Independent AI mode
- [ ] Minecraft Bedrock Edition support (future)

## ChatGPT conversation integration

The Fabric mod can be discussed from ChatGPT through the separate **Minecraft AI ChatGPT Plugin** when that MCP app is connected and enabled. In ChatGPT, ask **“What is Minecraft AI Connector?”** or **“How do I connect Minecraft AI Connector with ChatGPT?”** The MCP app provides a dedicated information tool that explains the relationship and links to both repositories. This does not mean the Fabric mod itself is automatically installed as a ChatGPT app, and ChatGPT cannot control the Minecraft game unless the relevant backend/client features are implemented and connected.

## Related project: ChatGPT MCP Plugin

The ChatGPT integration is maintained as a **separate project and repository**. This repository contains the Fabric mod only.

- [Minecraft AI ChatGPT Plugin](https://github.com/SJLauncherDev/Minecraft-AI-ChatGPT-Plugin) — standalone MCP server for ChatGPT integration and future multiplayer bot services.
- [Plugin README and setup](https://github.com/SJLauncherDev/Minecraft-AI-ChatGPT-Plugin#readme)
- This repository — Fabric mod for in-game AI, including the `/ai <message>` command.

The two projects communicate through the authenticated memory snapshot endpoint when configured; neither is required to build the other.

AI-controlled Single Player movement/actions and multiplayer co-player features are not implemented yet.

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

Required model selection (use a model ID returned by the `/models?provider=openai` endpoint):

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

The `/chat` and `/models` endpoints require a shared Bearer token configured as `MINECRAFT_AI_BACKEND_TOKEN` on the backend and `-Dminecraftaiconnector.backendToken=...` in the Minecraft launcher. Requests are rate-limited per source IP (default 30 requests per minute per protected endpoint; configure with `BACKEND_RATE_LIMIT_PER_MINUTE`). `/health` remains public and returns no secrets. Use HTTPS for any traffic outside a trusted local network. The built-in rate limiter is process-local; deployments with multiple workers or instances should also enforce limits at the reverse proxy or hosting gateway.

## Privacy and memory sync controls

All outbound Minecraft memory fields are **off by default**. The client stores these choices in `config/minecraft-ai-connector-privacy.json` and exposes in-game client commands:

- `/aiprivacy` — show current privacy settings.
- `/aiprivacy memory on|off` — master switch for background memory snapshots.
- `/aiprivacy inventory on|off` — allow or block inventory data.
- `/aiprivacy coordinates on|off` — allow or block player coordinates.
- `/aiprivacy history on|off` — allow or block game-state details and the live command tree.

The master Memory Sync switch must be on before background snapshots are sent. Each category is independently opt-in. Turning Memory Sync off stops further background snapshots; it does not delete data already stored by the MCP server. The `/ai` request sends only the inventory and game-context categories individually enabled above. The settings file is local to the Minecraft client; it does not contain authentication tokens.

## Configure the mod

Default backend endpoint:

```
http://127.0.0.1:8000/chat
```

Optional JVM properties:

```
-Dminecraftaiconnector.backendUrl=http://YOUR_BACKEND_HOST:8000/chat
-Dminecraftaiconnector.backendToken=YOUR_BACKEND_ACCESS_TOKEN
-Dminecraftaiconnector.provider=local
-Dminecraftaiconnector.model=llama3.2
```

Use `provider=openai` for the OpenAI API. Omit the model property to use the backend's configured default. The backend host must be reachable from the device running Minecraft; on Android, `127.0.0.1` refers to the Android device itself, not another computer on your Wi-Fi network.

Set `MINECRAFT_AI_BACKEND_TOKEN` in the backend environment to a long, randomly generated secret (at least 32 random bytes). Use the exact same value in `minecraftaiconnector.backendToken`. Do not commit or share the token. Rotate it by changing both values together. The backend rejects `/chat` and `/models` requests when the token is missing or incorrect.

### Connect inventory memory to the hosted ChatGPT MCP service

The separate Render service accepts inventory snapshots at:

```
https://minecraft-ai-chatgpt-plugin.onrender.com/memory/snapshot
```

Configure these JVM properties in the Minecraft launcher's Java arguments:

```
-Dminecraftaiconnector.memoryUrl=https://minecraft-ai-chatgpt-plugin.onrender.com/memory/snapshot
-Dminecraftaiconnector.memoryToken=YOUR_RENDER_MEMORY_TOKEN
```

Get the token from the Render service's private environment settings (`MINECRAFT_AI_MEMORY_TOKEN`). Never put the real token in this repository, a public issue, screenshots, or chat. Keep it private and only configure it in a trusted local launcher profile. If it is exposed, rotate it in Render and update the launcher configuration.

The mod already sends the required `Authorization: Bearer` header. Each snapshot includes inventory plus current dimension, coordinates, health, hunger, and experience level; the plugin stores these as player-state game events so ChatGPT can restore recent context. Snapshots are sent when inventory changes and at least every 200 game ticks while connected. The mod also reads the connected server's Brigadier command tree and includes bounded command names, nested paths, and executable flags in the same authenticated snapshot. The ChatGPT plugin exposes these through `search_live_minecraft_commands`; the result reflects commands advertised to that player and may omit commands hidden by server permissions. The tool only searches command metadata and does not execute commands. The human player must first link their Minecraft UUID through the ChatGPT MCP tools. The separate AI player identity record is stored by the plugin, but it is not yet connected to an authenticated in-world bot.

**Important separation:** the Render MCP service provides ChatGPT tools and the authenticated `/memory/snapshot` endpoint. It does **not** provide the Fabric mod's `/chat` API. Keep `minecraftaiconnector.backendUrl` pointed at a separately running/deployed instance of this repository's `backend/app.py` service if you want the in-game `/ai` command. Do not point `backendUrl` at the MCP `/mcp` endpoint.

**Persistence note:** configure Neon/PostgreSQL on the ChatGPT MCP service for persistent hosted memory. Do not assume local SQLite files on an ephemeral hosting service survive restarts or redeploys.

In Minecraft:

```
/ai Hello! What should we do in this world?
```

The response is shown in the in-game chat. When the persistent memory endpoint and token are configured, the mod also sends a snapshot whenever the player's inventory changes. The server links snapshots to the Minecraft UUID after the player has created and confirmed their AI memory account through the connected MCP tools. The token must be supplied at runtime and is not embedded in the JAR.

## Security and billing

- Never put an OpenAI API key in the mod, a public repository, or a Minecraft client.
- ChatGPT subscriptions and OpenAI API billing are separate; a ChatGPT Free account does not provide general free API usage.
- Local AI avoids OpenAI API token charges, but requires a local AI server and suitable hardware.
- The current provider/model selection uses JVM properties; an in-game settings screen is not implemented yet.
