# Bot Client Spike

This isolated Java 21 subproject begins the Minecraft Java 1.21.11 bot-client compatibility work without adding bot networking dependencies to the Fabric mod JAR.

## Current capability

The first probe performs only the Minecraft server status handshake. It reports the server version and protocol, then checks for Minecraft 1.21.11 / protocol 774.

It does **not** authenticate, log in, spawn a player, or join a world. No Microsoft or Offline credentials are accepted by this tool.

## Run

From the repository root:

```bash
gradle :bot-client-spike:run --args="localhost 25565"
```

Omit the port to use 25565.

## Dependency

The spike uses the MCProtocolLib 1.21.11 snapshot line from OpenCollab. Snapshot artifacts can change; pin and record a tested immutable revision before production integration. The source compatibility reference is:

https://github.com/GeyserMC/MCProtocolLib/commit/a6b077e482062d7ab4a53dfb1563f9912c305e4c

## Next test gates

1. Compile this isolated module with Java 21.
2. Run the status probe against an owner-controlled 1.21.11 test server and verify protocol 774.
3. Add a separate authenticated Microsoft test only after an approved interactive sign-in and secure credential storage are designed.
4. Test Offline identity only against an owner-controlled offline-mode private test server, with explicit authorization.
5. Confirm actual login, chat, join, disconnect, and stop events before advertising a playable AI co-player.
