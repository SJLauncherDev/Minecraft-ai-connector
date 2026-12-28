# SJ-ChatGPT-AI

A real ChatGPT-powered AI player for Minecraft Java Edition. The project starts with a small Fabric mod for Minecraft **1.21.11** and Java **21**, with the goal of letting an AI communicate and eventually play alongside human players.

## Current status

- [x] Initial Fabric mod project
- [x] `/ai <message>` test command
- [ ] Secure connection to a real ChatGPT model through a backend service
- [ ] AI player profile and persistent memory
- [ ] Follow, explore, and basic gameplay actions
- [ ] Multiplayer co-player mode
- [ ] Independent AI mode
- [ ] Minecraft Bedrock Edition support (future)

The current `/ai` command is only a local setup test. It does **not** contact ChatGPT yet.

## Requirements

- Minecraft Java Edition 1.21.11
- Fabric Loader
- Fabric API
- Java 21

## Build

Use a Java 21 JDK and Gradle, then run:

```bash
gradle build
```

The mod JAR will be generated in `build/libs/`.

## Security

A real ChatGPT connection will use a separate backend service. Never put an OpenAI API key in the public mod source, a Minecraft client, or a committed configuration file.

## Project direction

The first target is Minecraft Java Edition with Fabric. Bedrock Edition support may be explored after the Java version is working.
