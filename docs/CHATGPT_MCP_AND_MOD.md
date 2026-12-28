# ChatGPT Plugin (MCP) and Fabric Mod

Minecraft AI Connector has two separate integration paths.

## 1. ChatGPT MCP server

The MCP server exposes these tools:

- `connector_status`: checks whether the existing AI backend is running.
- `ask_minecraft_ai`: sends a Minecraft question to the configured OpenAI or local provider.
- `check_minecraft_server`: performs a Minecraft Java status ping. It does **not** log in or join.

The MCP server uses the official Python MCP SDK and Streamable HTTP transport.

### Requirements

- Python 3.11+
- Dependencies from `backend/requirements.txt`
- The existing FastAPI backend running on port 8000

### Start locally

Terminal 1 — existing AI backend:

```bash
cd backend
python -m pip install -r requirements.txt
uvicorn app:app --host 127.0.0.1 --port 8000
```

Terminal 2 — MCP server:

```bash
cd backend
python mcp_server.py
```

Development MCP endpoint:

```
http://127.0.0.1:8001/mcp
```

Optional environment settings:

- `MINECRAFT_AI_BACKEND_URL`: backend base URL; default `http://127.0.0.1:8000`.
- `MCP_HOST`: bind host; default `127.0.0.1`.
- `MCP_PORT`: MCP port; default `8001`.
- `MINECRAFT_ALLOW_PRIVATE_SERVERS=true`: allow status checks to private/LAN addresses. Enable only on a trusted development machine.

### ChatGPT connection

ChatGPT custom MCP connections require a reachable HTTPS endpoint or a supported secure tunnel. Do not expose this development server directly to the public internet: this initial version is localhost-only and does not yet implement production OAuth/Bearer authentication, per-user authorization, or deployment hardening.

ChatGPT custom MCP connection availability depends on the ChatGPT plan, workspace permissions, and client. Current OpenAI guidance lists custom MCP server connections for Business and Enterprise/Edu on ChatGPT web; direct custom MCP connections are not supported on mobile. Check current account/workspace availability before attempting connection.

## 2. Fabric mod — Single Player

The existing Fabric mod remains the Single Player integration:

- Minecraft Java 1.21.11
- Fabric Loader / Fabric API
- Java 21
- Existing `/ai <message>` command
- Existing backend and OpenAI/local provider support

The mod currently sends basic player/world context to the AI backend. It does not yet give the AI control of the player, inventory, movement, blocks, or combat. Those capabilities need explicit, permissioned game adapters and must be implemented separately.

## 3. Multiplayer without a Minecraft mod

The intended Multiplayer path is a separate headless Minecraft Java Bot Client controlled through MCP. The bot client must authenticate with its own authorized Minecraft account and join only servers that permit it.

**Not implemented yet:** Microsoft Device Code authentication, secure bot-account token storage, player login, join/leave tools, in-game bot chat, and verified join/disconnect events. The current `check_minecraft_server` tool is status-only. It must never report that the AI joined.

## Safety and privacy

- Never paste Microsoft passwords, access tokens, refresh tokens, or OpenAI API keys into ChatGPT chat or Minecraft commands.
- Keep API keys and bot credentials on the backend / protected credential store.
- Do not bypass online authentication, server allowlists, bans, anti-cheat, or server rules.
- Add authenticated HTTPS, authorization, rate limits, audit logs, and user confirmation before enabling remote join or gameplay write actions.
