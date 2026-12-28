# Minecraft AI Connector

A ChatGPT-powered AI connector mod for Minecraft Java Edition **1.21.11**, built with Fabric and Java 21.

- **Mod name:** Minecraft AI Connector
- **Mod ID:** `minecraft_ai_connector`
- **Java package:** `com.eka.connector`
- **Repository:** [Minecraft-ai-connector](https://github.com/SJLauncherDev/Minecraft-ai-connector)

## Current status

- [x] Fabric mod project
- [x] Client-side `/ai <message>` command
- [x] Backend service using the OpenAI Responses API
- [x] API key kept on the backend, outside the mod
- [ ] Test the complete mod-to-backend connection
- [ ] Universal configuration for different launchers
- [ ] AI player profile and persistent memory
- [ ] Observe the Minecraft world and perform gameplay actions
- [ ] Multiplayer co-player mode
- [ ] Independent AI mode
- [ ] Minecraft Bedrock Edition support (future)

## Launcher compatibility target

The mod targets Fabric and is intended to work in compatible launchers, including SJ Launcher, PojavLauncher, Zalith Launcher, Prism Launcher, MultiMC, and the official Minecraft Launcher. Each launcher and platform must be tested separately; compatibility is not yet certified.

## Requirements

- Minecraft Java Edition 1.21.11
- Fabric Loader and Fabric API
- Java 21 for running the mod
- Python 3.10+ for the backend
- An OpenAI API key with API access enabled

## Run the backend locally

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

Set the API key as an environment variable. Do not paste it into Minecraft or commit it to Git:

```bash
# macOS / Linux
export OPENAI_API_KEY="your_api_key"

# Windows PowerShell
$env:OPENAI_API_KEY="your_api_key"
```

Start the backend:

```bash
uvicorn app:app --host 127.0.0.1 --port 8000
```

Health check: `http://127.0.0.1:8000/health`.

## Use the mod

The current build uses Java 25 for the Fabric Loom build environment and produces a mod targeting Java 21.

Default backend endpoint:

```
http://127.0.0.1:8000/chat
```

Set a different endpoint with this JVM property:

```
-Dminecraftaiconnector.backendUrl=https://your-backend.example/chat
```

In Minecraft:

```
/ai Hello! What should we do in this world?
```

The response is shown in the in-game chat.

## Security

- Never put an OpenAI API key in the mod, a public repository, or a Minecraft client.
- The local development backend binds to `127.0.0.1`.
- Before public hosting, add player authentication, request limits, abuse protection, and HTTPS.
- OpenAI API usage may be billed separately from a ChatGPT subscription.
