# Microsoft Account + Multiplayer Modes

## Approved configuration

- Minecraft: Java Edition 1.21.11
- Loader: Fabric
- Runtime: Java 21
- AI identity: a separate Minecraft Java player session
- Account provider: Microsoft only
- Multiplayer modes: Co-Player and Independent AI
- Existing `/ai <message>` command and OpenAI/Local chat providers must remain compatible.

## Important identity separation

There are three separate identities:

1. **ChatGPT/OpenAI identity** — provides the conversation or model API. It is not a Minecraft login.
2. **Human Minecraft identity** — the player's own account. The connector must not read or reuse its password, access token, or game session.
3. **AI Minecraft identity** — a separate Microsoft account with its own eligible Minecraft Java profile and permission to join the target server.

The AI account must be explicitly connected by its owner. Never ask the user to paste a password, access token, refresh token, or session token into chat, a Minecraft command, or a repository.

## Account architecture

```text
Account UI / Setup
    |
    v
Microsoft Public-Client Sign-in
    |  Device Code or Authorization Code + PKCE,
    |  depending on the approved app registration and platform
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

### Account states

- `NOT_CONFIGURED`
- `AUTH_REQUIRED`
- `AUTH_PENDING`
- `PROFILE_VALIDATING`
- `READY`
- `TOKEN_REFRESH_REQUIRED`
- `REAUTH_REQUIRED`
- `ERROR`
- `DISCONNECTED`

Only `READY` accounts may be used to request a multiplayer connection.

### Microsoft integration constraints

- Register a public/native client application; do not embed a client secret in the mod.
- The sign-in application must support personal Microsoft accounts and the required Minecraft/Xbox sign-in permissions.
- Microsoft OAuth success alone does not prove that Xbox or Minecraft Services authentication will succeed.
- Minecraft Services access and application approval/eligibility must be verified before claiming end-to-end account support.
- Do not invent a client ID or bypass Microsoft/Xbox/Minecraft service restrictions.
- Keep tokens out of logs, chat, crash reports, mod configuration exports, and Git.
- Store refresh/access credentials only in an encrypted OS-protected credential store or a dedicated secured backend vault. Do not send Minecraft credentials to the OpenAI API or MCP tools.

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

The bot gateway must use a real authenticated Minecraft Java client session and obey server authentication, whitelist, permission, anti-cheat, and server rules. No protocol or server-rule bypass is allowed.

For an integrated single-player world, the owner must open the world to LAN or host a server before a second client can join. A remote server must permit the AI account.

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

Both modes use the same AI account and bot session manager. Switching modes changes the behavior policy, not the Minecraft identity.

## Join request lifecycle

```text
IDLE
  -> REQUESTED
  -> WAITING_FOR_USER_APPROVAL
  -> CHECKING_ACCOUNT
  -> CHECKING_SERVER
  -> CONNECTING
  -> JOINED
  -> DISCONNECTING
  -> IDLE
```

Failure states include `AUTH_REQUIRED`, `PROFILE_NOT_ELIGIBLE`, `SERVER_UNREACHABLE`, `VERSION_MISMATCH`, `MOD_MISMATCH`, `JOIN_REJECTED`, and `ERROR`.

The backend may report **joined** only after a real server/client join event is observed. A successful OAuth response or a connection attempt is not a successful multiplayer join.

## First implementation milestones

1. **Compatibility spike:** select and test a dedicated Minecraft 1.21.11 client/bot implementation; verify login, chat signing, server join/leave, reconnect, and Fabric/mod compatibility.
2. **Microsoft account foundation:** implement sign-in initiation, polling/callback, Xbox/Minecraft profile validation, secure token persistence, logout, and reauthentication. Do not ship placeholder authentication.
3. **Account API:** expose account status and profile metadata without exposing credentials.
4. **Join session API:** implement request, approval, connect, status, disconnect, and audit events.
5. **Co-Player mode:** implement the human-directed behavior policy.
6. **Independent AI mode:** implement user-approved goals, bounded actions, pause/stop, and progress updates.
7. **End-to-end tests:** local test server, authenticated online server, rejected joins, expired credentials, version/mod mismatch, disconnect, and reconnect.

## Configuration still required

Before the Microsoft sign-in implementation can be completed, the project owner must register/confirm the public-client application and verify the required Xbox/Minecraft service access. The application client ID is configuration, not a secret; no client secret belongs in the client or repository. Never commit real account tokens or credentials.
