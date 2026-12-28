# Minecraft AI Connector — Architecture

## Approved product decisions

- Minecraft Java Edition 1.21.11
- Fabric mod, Java 21
- AI join mode: **Separate Player**
- Integrations: **MCP-compatible external tools + Minecraft Fabric Mods**
- Existing `/ai <message>` command and OpenAI/Local provider support must remain working.

## Core architecture

```text
Minecraft human player
  └─ Fabric connector mod
       ├─ Chat UI / conversation client
       ├─ Game Context Bridge
       ├─ Mod Capability Registry
       └─ Secure backend client
              │ HTTPS / authenticated WebSocket
              ▼
       Minecraft AI Connector backend
         ├─ Conversation Manager
         ├─ AI Orchestrator (OpenAI / Local)
         ├─ MCP Client + Plugin Registry
         ├─ Tool Permission Manager
         ├─ AI Player Session Manager
         └─ Bot Gateway
                │
                ▼
       Separate headless Minecraft Java client
         └─ Joins the same server as a distinct player
```

## Separate-player design

A separate AI player is a second Minecraft client session. It is not a fake player created inside the human player's Fabric client. The bot gateway must run a distinct client process/session and connect to the same multiplayer server.

For an integrated single-player world, the world must be opened to LAN (or hosted as a server) before a second client can join. For a remote server, the server must permit the bot account and its connection. The connector must never bypass server authentication, whitelist, anti-cheat, or server rules.

The exact bot-client implementation is an engineering spike, not yet selected. Before choosing a protocol library, verify Minecraft 1.21.11 protocol support, Microsoft authentication flow, chat signing requirements, reconnect behavior, and compatibility with the target server. Do not store Microsoft passwords or session tokens in the mod or source repository.

## Chat and join flow

1. User asks in chat: "Will you join my Minecraft world?"
2. AI responds conversationally and explains that it can join once the world/server is ready.
3. Backend checks server address/session availability and the configured bot identity.
4. Backend asks for explicit confirmation before connecting the separate player.
5. Bot Gateway starts or connects the separate client session.
6. AI reports success only after the server confirms the bot has joined.
7. Conversation continues with the AI receiving permitted game observations and issuing allow-listed actions.

Never claim that the AI has joined before a successful server-side join confirmation.

## Plugin and mod integration

### External plugins / tools
- Use MCP-compatible servers and explicitly configured API adapters.
- Provide a registry with enable/disable, health status, declared capabilities, and per-tool permissions.
- Treat tool output as untrusted data; it cannot override system instructions or permission policy.
- Do not assume ChatGPT app-connected services or legacy ChatGPT plugins are automatically available to the OpenAI API. Each external service needs its own authorized MCP connection or API credentials configured outside the Minecraft client.
- Keep secrets on the backend; never put provider or service credentials in the mod JAR.

### Minecraft mods
- Detect installed Fabric mods and their declared integration capabilities where possible.
- Integrate only through documented APIs or explicit adapters; a mod being installed does not automatically make all of its features callable by AI.
- Expose narrow, typed capabilities rather than arbitrary Java execution.
- Require user confirmation for consequential actions and enforce server permissions.

## Security boundaries

- The backend authenticates the human connector and bot session.
- Use HTTPS for remote backend connections and authenticated WebSocket only where real-time events require it.
- Keep OpenAI and third-party API keys server-side.
- Use least-privilege tool scopes, allow-lists, rate limits, audit logs, and a global stop/disconnect control.
- Never expose an unauthenticated public backend.
- Respect server rules, account terms, privacy, and other players' consent.

## Delivery phases

1. **Architecture + compatibility spike** — document the separate-client design and verify 1.21.11 bot-client options.
2. **Conversation/session foundation** — conversation IDs, persistent history, streaming, and backend authentication without breaking `/ai`.
3. **MCP/plugin manager** — configure and test one harmless read-only MCP tool first.
4. **Fabric mod capability bridge** — discover declared adapters and expose safe read-only world context.
5. **Separate AI player prototype** — connect a dedicated bot session to a local test server and verify actual join/leave events.
6. **Gameplay action system** — allow-listed actions, confirmation gates, rate limits, and stop control.
7. **End-to-end testing** — test single-player LAN, dedicated server, reconnect, denied permissions, and provider failures.

## Current implementation status

The repository currently contains a Fabric client command and a FastAPI chat backend with OpenAI Responses API and an Ollama-compatible local provider. It does **not** yet contain a separate bot client, MCP client, plugin manager, mod capability registry, or in-game ChatGPT-style chat screen. The existing build must remain green while these are added incrementally.
