# Account Providers + Multiplayer Modes

## Approved configuration

- Minecraft: Java Edition 1.21.11
- Loader: Fabric
- Runtime: Java 21
- AI identity: a separate Minecraft Java player session
- Account providers: Microsoft and Offline (restricted to authorized offline-mode servers)
- Multiplayer modes: Co-Player and Independent AI
- Existing `/ai <message>` command and OpenAI/Local chat providers must remain compatible.

## Identity separation

There are three separate identities:

1. **ChatGPT/OpenAI identity** — provides conversation or model API access. It is not a Minecraft login.
2. **Human Minecraft identity** — the player's own account. The connector must not read or reuse its password, access token, refresh token, or game session.
3. **AI Minecraft identity** — a separately configured account/profile used by the AI player session.

The AI identity must be configured with its owner's authorization. Never ask the user to paste a password, access token, refresh token, or session token into chat, a Minecraft command, or a repository. Never reuse the human player's Minecraft session as the AI identity.

## Account provider model

Use a provider abstraction so the session manager does not confuse identity configuration with server authentication:

- `AccountProvider`: `MICROSOFT` or `OFFLINE`.
- `MicrosoftAccountProvider`: performs the supported Microsoft/Xbox/Minecraft authentication flow.
- `OfflineAccountProvider`: supplies a configured offline profile identity only; it does not authenticate ownership.
- `AccountProfileManager`: stores and reports non-secret profile metadata and provider status.
- `MultiplayerAuthPolicy`: enforces the authentication mode explicitly required by the target server.
- `AIPlayerSessionManager`: creates and controls the separate AI player session after all checks pass.

### Provider compatibility

| Provider | Allowed server authentication | Identity assurance |
|---|---|---|
| Microsoft | Authenticated online-mode servers that accept the AI account | Validated through Microsoft, Xbox, and Minecraft Services |
| Offline | Only a server explicitly configured by its owner for offline-mode access | Username/profile identity is not proof of account ownership and may be spoofed |

An Offline profile must never be presented as Microsoft-authenticated, premium, or proof of ownership. Offline-mode servers have weaker identity guarantees. Use only a private/test server or another server where the owner has explicitly authorized this AI identity; configure server-side whitelist and permissions where available.

Offline support does **not** permit joining an authenticated online-mode server without valid Microsoft/Minecraft authentication. Do not bypass authentication, whitelist, anti-cheat, bans, permissions, or server rules. Never silently downgrade a Microsoft login attempt to Offline mode.

## Microsoft account flow

```text
Account UI / Setup
    |
    v
Microsoft Public-Client Sign-in
    |  Device Code or Authorization Code + PKCE,
    |  depending on approved app registration and platform
    v
Microsoft OAuth Token Handler
    |
    v
Xbox / XSTS / Minecraft Services authentication
    |
    v
Minecraft Java profile + entitlement validation
    |
    v
Encrypted Account Vault
    |
    v
AI Player Session Manager
```

Constraints:

- Register a public/native client application; do not embed a client secret in the mod.
- Support personal Microsoft accounts and the required Minecraft/Xbox sign-in permissions.
- Microsoft OAuth success alone does not prove Xbox or Minecraft Services authentication will succeed.
- Verify Minecraft Services access and application eligibility before claiming end-to-end support.
- Do not invent a client ID or bypass Microsoft/Xbox/Minecraft service restrictions.
- Keep tokens out of logs, chat, crash reports, mod configuration exports, and Git.
- Store credentials only in an encrypted OS-protected credential store or dedicated secured backend vault. Never send Minecraft credentials to the OpenAI API or MCP tools.

## Offline account flow

```text
Account UI / Setup
    |
    v
Offline Profile Configuration
    |  User-selected display name
    |  No OAuth, password, or ownership validation
    v
Offline Profile Metadata
    |
    v
Explicit Server Auth-Policy Check
    |  Must be OFFLINE_AUTH_ALLOWED
    v
AI Player Session Manager
```

Constraints:

- Offline mode is an identity configuration for an authorized offline-mode server, not a login or account-verification system.
- Do not request or store a Microsoft password, token, or other account secret for this provider.
- Do not fabricate a secure globally unique identity. Use only the offline identity behavior documented by the selected Minecraft client/protocol library and target server; document that offline identities can be impersonated.
- The user/server operator must explicitly authorize the configured profile on the target private/test server.
- The server's own offline-mode setting and access controls determine whether the connection is permitted. The connector must not change server settings or weaken authentication.
- If server authentication mode is unknown, reject the connection request and ask for operator confirmation; never assume Offline mode is acceptable.

## Account states

Common states:

- `NOT_CONFIGURED`
- `READY`
- `DISCONNECTED`
- `ERROR`

Microsoft-specific states:

- `AUTH_REQUIRED`
- `AUTH_PENDING`
- `PROFILE_VALIDATING`
- `TOKEN_REFRESH_REQUIRED`
- `REAUTH_REQUIRED`
- `PROFILE_NOT_ELIGIBLE`

Offline-specific states:

- `OFFLINE_PROFILE_CONFIGURED`
- `SERVER_AUTH_POLICY_REQUIRED`
- `OFFLINE_SERVER_NOT_ALLOWED`

Only a provider-ready profile with a compatible, explicitly verified server authentication policy may proceed to a connection request. Offline profile configuration alone is not evidence that a server will accept the player.

## Separate-player multiplayer architecture

The AI is a **second Minecraft client session**, not a fake player inside the human player's Fabric client.

```text
ChatGPT / Local AI
      |
      v
SJ AI Backend + Join Approval
      |
      v
AI Account Manager
      |---- Microsoft provider
      |---- Offline provider
      v
Server Authentication Policy Check
      |
      v
Bot Gateway / Dedicated Java Client Process
      |
      v
Target Minecraft Server
      |
      +---- Human player
      |
      +---- SJ AI player
```

The bot gateway must use a real Minecraft Java client session and obey server authentication, whitelist, permission, anti-cheat, and server rules. No protocol or server-rule bypass is allowed.

For an integrated single-player world, the owner must open the world to LAN or host a server before a second client can join. The server operator must explicitly permit the AI identity and the selected authentication mode.

## Multiplayer modes

### Co-Player

- AI joins as its own player.
- Receives only approved, minimal game observations.
- Responds to the human player's requests and cooperates on shared goals.
- Does not perform consequential actions without the configured permission/confirmation policy.

### Independent AI

- AI joins as its own player.
- Works on a user-approved goal independently.
- Uses a bounded action plan and periodic progress reporting.
- Stops or pauses on user command, permission loss, server disconnect, or safety limits.

Both modes use the same AI account and bot session manager. Switching modes changes the behavior policy, not the Minecraft identity. Either mode can use Microsoft or Offline only when the selected provider is compatible with the target server's explicitly configured authentication policy.

## Join request lifecycle

```text
IDLE
  -> REQUESTED
  -> WAITING_FOR_USER_APPROVAL
  -> CHECKING_ACCOUNT_PROVIDER
  -> CHECKING_SERVER_AUTH_POLICY
  -> CHECKING_SERVER
  -> CONNECTING
  -> JOINED
  -> DISCONNECTING
  -> IDLE
```

Failure states include `AUTH_REQUIRED`, `PROFILE_NOT_ELIGIBLE`, `OFFLINE_SERVER_NOT_ALLOWED`, `SERVER_AUTH_POLICY_UNKNOWN`, `SERVER_UNREACHABLE`, `VERSION_MISMATCH`, `MOD_MISMATCH`, `JOIN_REJECTED`, and `ERROR`.

The backend may report **joined** only after a real server/client join event is observed. A configured profile, successful OAuth response, or connection attempt is not a successful multiplayer join.

## First implementation milestones

1. **Compatibility spike:** select and test a dedicated Minecraft 1.21.11 client/bot implementation; verify Microsoft login, documented offline-mode behavior, chat signing, server join/leave, reconnect, and Fabric/mod compatibility.
2. **Account provider interfaces:** define provider-neutral account/profile contracts and provider-specific readiness checks.
3. **Microsoft account foundation:** implement sign-in initiation, polling/callback, Xbox/Minecraft profile validation, secure token persistence, logout, and reauthentication. Do not ship placeholder authentication.
4. **Offline profile foundation:** implement profile configuration and strict server-policy gating. Do not claim ownership validation or allow connections to online-mode servers.
5. **Account API:** expose provider, status, and non-secret profile metadata without exposing credentials.
6. **Join session API:** implement request, approval, provider/server-policy checks, connect, status, disconnect, and audit events.
7. **Co-Player mode:** implement the human-directed behavior policy.
8. **Independent AI mode:** implement user-approved goals, bounded actions, pause/stop, and progress updates.
9. **End-to-end tests:** test an authenticated online-mode server with Microsoft, an owner-authorized offline-mode private test server with Offline, rejected authentication-policy combinations, expired credentials, version/mod mismatch, disconnect, and reconnect.

## Configuration still required

Before Microsoft sign-in can be completed, the project owner must register/confirm the public-client application and verify required Xbox/Minecraft service access. The application client ID is configuration, not a secret; no client secret belongs in the client or repository.

Before Offline connections can be enabled, the server operator must explicitly confirm that the target server is configured for offline-mode authentication and authorize the AI profile. Unknown or conflicting server policy must fail closed.

Never commit real account tokens, credentials, or private server secrets.
