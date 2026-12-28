# SJ-ChatGPT-AI

A ChatGPT-powered AI co-player project for Minecraft Java Edition **1.21.11**, built with Fabric and Java 21.

## Current status

- [x] Initial Fabric mod project
- [x] Client-side `/ai <message>` command
- [x] Backend service using the OpenAI Responses API
- [x] API key kept on the backend, outside the mod
- [ ] Test the complete mod-to-backend connection
- [ ] AI player profile and persistent memory
- [ ] Observe the Minecraft world and perform gameplay actions
- [ ] Multiplayer co-player mode
- [ ] Independent AI mode
- [ ] Minecraft Bedrock Edition support (future)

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

Start the local backend:

```bash
uvicorn app:app --host 127.0.0.1 --port 8000
```

The backend health check is available at `http://127.0.0.1:8000/health`.

## Use the mod

Build the mod with Java 25 for the current Fabric Loom build setup; the produced mod targets Java 21.

By default, the mod sends requests to:

```
http://127.0.0.1:8000/chat
```

To use another backend address, launch Minecraft with this JVM system property:

```
-Dsjchatgptai.backendUrl=https://your-backend.example/chat
```

Then enter this command in Minecraft:

```
/ai Hello! What should we do in this world?
```

The AI response will appear in the in-game chat.

## Security notes

- Never put an OpenAI API key in the mod, a public repository, or a Minecraft client.
- The included backend is a local development example bound to `127.0.0.1`.
- Before public hosting, add player authentication, request limits, abuse protection, and HTTPS.
- OpenAI API usage may be billed separately from a ChatGPT subscription.

## Project direction

The first target is Minecraft Java Edition with Fabric. Bedrock support may be explored after the Java version is working.
