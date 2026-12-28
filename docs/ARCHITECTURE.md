# Minecraft AI Connector — Project Architecture

## Repository boundaries

This repository owns the **Minecraft AI Connector Fabric Mod** and its small AI chat backend.

The separate [Minecraft AI ChatGPT Plugin](https://github.com/SJLauncherDev/Minecraft-AI-ChatGPT-Plugin) owns the MCP server and the future headless multiplayer bot service. Do not add MCP server code or the headless bot runtime to this Fabric Mod repository.

## Fabric Mod — Single Player chat

```text
Minecraft Java 1.21.11 + Fabric
  └─ Minecraft AI Connector
       ├─ /ai <message> client command
       ├─ Minimal game-context capture
       └─ HTTP backend client
              |
              v
       FastAPI AI chat backend
         ├─ OpenAI Responses API provider
         └─ Ollama-compatible local provider
```

The current mod sends a player's message and basic context (dimension, position, health, hunger) to the backend. It displays the AI response in Minecraft chat.

The current mod does not yet control movement, inventory, block placement, mining, or combat. Those capabilities require explicit Fabric game adapters, typed actions, permission checks, and a global stop control.

## ChatGPT MCP Plugin — separate repository

The Plugin repository owns:
- MCP tools for Minecraft Java server status.
- Host and port parsing for server addresses.
- The isolated Java 21 Minecraft 1.21.11 bot-client compatibility module.
- Future Microsoft Device Code authentication and protected token storage.
- Future owner-authorized Offline profiles, bot session lifecycle, and multiplayer behavior modes.

The Plugin and Mod are independent projects. A documented, authenticated API may connect them later, but neither repository should depend on the other's build.

## Multiplayer identity and modes

The multiplayer AI must be a second, independent Minecraft Java client session. It must not impersonate the human player's Fabric client or reuse the human player's Minecraft session.

Account targets:
- **Microsoft:** interactive Device Code sign-in, Minecraft profile/entitlement validation, and protected token storage.
- **Offline:** only for an explicitly authorized private/test server whose operator confirms offline-mode authentication. Offline identity is not proof of ownership.

Mode targets:
- **Co-Player:** follows the human player's requests.
- **Independent AI:** works toward user-approved goals with bounded actions and pause/stop controls.

Both modes use the same separate AI identity/session. Switching modes changes behavior policy, not account identity.

## Truthful session state

A server status response is not a login. A successful TCP connection is not a login. A configured account is not a login.

The Plugin may report `JOINED` only after its real client session receives the server's login/join confirmation. It must report authentication rejection, version mismatch, disconnect, and timeout distinctly. Never silently downgrade Microsoft authentication to Offline.

## Security

- Keep OpenAI API keys on the Mod backend, not in the Fabric JAR.
- Keep Microsoft credentials/tokens in a protected store in the Plugin service, never in chat, game commands, logs, or Git.
- Do not reuse the human player's Minecraft credentials.
- Do not bypass online authentication, whitelist, bans, anti-cheat, permissions, or server rules.
- Require explicit authorization before connecting an AI identity or performing consequential gameplay actions.
- Remote services require authenticated HTTPS, authorization, rate limits, audit logs, and a stop/disconnect control.
