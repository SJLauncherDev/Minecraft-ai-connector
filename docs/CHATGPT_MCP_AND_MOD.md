# Minecraft AI Connector Mod and ChatGPT Plugin

These are two independent projects. This repository contains the **Fabric Mod and its AI chat backend only**.

## 1. Minecraft AI Connector — Fabric Mod

- Minecraft Java Edition 1.21.11
- Fabric Loader / Fabric API
- Java 21
- Package: `com.eka.connector`
- In-game `/ai <message>` command
- Backend providers: OpenAI Responses API or an Ollama-compatible local AI server

The Fabric mod does not contain an MCP server. The ChatGPT MCP implementation is maintained in the separate repository below.

## 2. Separate ChatGPT Plugin

[Minecraft AI ChatGPT Plugin](https://github.com/SJLauncherDev/Minecraft-AI-ChatGPT-Plugin)

That repository owns the MCP server, Minecraft server status tools, and the future headless multiplayer bot service. The bot client compatibility probe is maintained there too; it is not bundled into the Fabric mod.

## 3. Multiplayer design

The AI multiplayer player must be a second, independent Minecraft Java client session. It must not impersonate the human player's client or reuse the human player's credentials.

Planned account options:
- **Microsoft:** interactive Device Code sign-in, Minecraft profile/entitlement validation, and protected token storage.
- **Offline:** only for a server whose owner explicitly authorizes the AI profile and confirms offline-mode authentication.

Planned modes:
- **Co-Player:** follows the human player's requests.
- **Independent AI:** works toward a user-approved goal with pause/stop controls.

These account and multiplayer features are not implemented in the Fabric mod. The plugin must report a successful join only after a real server-side login/join event is observed. A status ping or connection attempt is never proof of a join.

## Security

- Never put Microsoft passwords, OAuth tokens, or API keys in chat, commands, logs, or Git.
- Never reuse the human player's Minecraft session for the AI identity.
- Do not bypass online authentication, whitelist, bans, anti-cheat, permissions, or server rules.
- Keep remote backends behind authenticated HTTPS and enforce explicit authorization.
