# Bot Client Compatibility Spike

## Scope

Evaluate a separate Minecraft Java client session for Minecraft Java Edition 1.21.11, Fabric-side integration, Microsoft account authentication, and explicitly authorized offline-mode test servers.

This is a research decision record, not an implementation. No bot client, account provider, or multiplayer join feature is added by this document.

## Findings

### MCProtocolLib — primary protocol candidate

Upstream: https://github.com/GeyserMC/MCProtocolLib

- The upstream project describes MCProtocolLib as a Java library for communicating with Minecraft clients and servers and explicitly lists custom bots/clients as a use case.
- The upstream project is MIT-licensed.
- The upstream 1.21.11 codec change is commit `a6b077e482062d7ab4a53dfb1563f9912c305e4c`.
- At that exact commit, `MinecraftCodec.CODEC` declares Minecraft `1.21.11` and protocol version `774`.
- The corresponding protocol module version is `1.21.11-SNAPSHOT`.
- Its client example demonstrates a client session, a login event, chat packet handling, disconnect handling, and an offline-mode constructor.
- `MinecraftProtocol(String username)` is documented in source as an offline-mode login constructor. Its implementation creates a profile with a random UUID. This behavior must be tested against the target server and must not be treated as a stable account identity or proof of ownership.
- MCProtocolLib's current upstream default codec has since moved beyond 1.21.11. Do not blindly use the latest snapshot/default codec for this project. Pin and verify a 1.21.11-compatible artifact/source revision during the prototype.

Useful upstream references:
- Repository: https://github.com/GeyserMC/MCProtocolLib
- 1.21.11 codec revision: https://github.com/GeyserMC/MCProtocolLib/commit/a6b077e482062d7ab4a53dfb1563f9912c305e4c
- 1.21.11 codec source: https://github.com/GeyserMC/MCProtocolLib/blob/a6b077e482062d7ab4a53dfb1563f9912c305e4c/protocol/src/main/java/org/geysermc/mcprotocollib/protocol/codec/MinecraftCodec.java

### MinecraftAuth — Microsoft authentication candidate

Upstream: https://github.com/RaphiMC/MinecraftAuth

- The library documents Microsoft sign-in for Minecraft Java and Bedrock, device-code login, token lifecycle management, and token serialization.
- MCProtocolLib's 1.21.11 example already references MinecraftAuth as its authentication dependency.
- The example shown at that revision uses a username/password credential service. SJ must not copy that pattern or request a password in chat or a Minecraft command.
- Prototype only a supported public-client device-code or other approved interactive flow. Keep credentials in a protected store and out of logs, game chat, OpenAI requests, and Git.

## Provisional architecture decision

Use the following as the prototype direction, subject to successful tests:

- **Protocol/client session:** MCProtocolLib, pinned to a revision/artifact that demonstrably uses Minecraft 1.21.11 protocol 774.
- **Microsoft sign-in/token lifecycle:** MinecraftAuth, using an approved interactive flow and secure token storage.
- **Runtime boundary:** a separate Java client process/service controlled by the SJ backend. Do not impersonate a second player inside the human player's Fabric client.
- **Offline profile:** only for a private/test server whose operator explicitly confirms offline-mode authentication and authorizes the AI profile. Offline identity is not authenticated account ownership and can be impersonated.
- **Policy:** never silently downgrade Microsoft authentication to Offline; never bypass online-mode authentication, whitelist, permissions, anti-cheat, bans, or server rules.

This is a candidate selection for a prototype, not a claim that login or multiplayer has already been implemented or tested.

## Required compatibility tests before dependency integration

1. Build the pinned MCProtocolLib revision with the project's supported Java runtime and record the exact dependency coordinates and transitive dependency/license inventory.
2. Verify status ping and protocol negotiation against a clean Minecraft Java 1.21.11 test server (protocol 774).
3. Verify Microsoft device-code sign-in with a separately authorized AI Minecraft account; validate Xbox/Minecraft profile and entitlement before connection.
4. Verify a join and leave on an authenticated online-mode test server using that Microsoft account.
5. Verify Offline profile connection only on an owner-controlled offline-mode private test server. Confirm the server's actual player identity behavior and document the random-UUID/offline-profile implications before treating it as a reusable profile.
6. Verify chat receive/send, chat signing requirements, timestamps, acknowledgements, and server rejection behavior on 1.21.11. Do not assume a packet example alone proves signed-chat interoperability.
7. Verify disconnect events, server transfer behavior, timeout, reconnect, duplicate session prevention, and a user-triggered stop.
8. Verify that the bot session runs independently of the Fabric client's game loop and that the existing `/ai <message>` and OpenAI/Local chat providers remain unchanged.
9. Record server logs and client test results with tokens and personal data redacted.

## Exit criteria

The compatibility spike is complete only when the test matrix above has recorded results, the dependency revision is pinned, licensing is reviewed, and both account-provider paths pass only against their compatible server authentication modes.

Until then, do not add MCProtocolLib or MinecraftAuth to the mod's production dependencies and do not advertise the AI player as join-capable.
