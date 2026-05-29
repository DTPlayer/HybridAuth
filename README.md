# HybridAuth

HybridAuth is an experimental Paper plugin for hybrid Minecraft authentication.
It lets a server accept offline/cracked players while still protecting usernames
registered in Mojang or Ely.by.

## What it does

- Checks whether a joining username exists in Mojang or Ely.by.
- Requires a valid premium/Ely.by session for protected usernames.
- Allows unregistered usernames to join with an offline UUID.
- Applies verified UUIDs and skin textures to the Paper player profile.
- Drops chat session updates for non-premium profiles to avoid invalid secure chat data.

## Requirements

- Paper `1.21.1`
- Java `21`
- Server access to Mojang and Ely.by authentication endpoints

The plugin is intended for servers running in offline mode:

```properties
online-mode=false
```

## Build

```bash
./gradlew :paper:build
```

The built plugin jar will be in:

```text
paper/build/libs/
```

## Installation

1. Build the project.
2. Copy `hybridauth-paper-*.jar` to the server `plugins/` directory.
3. Make sure the server uses `online-mode=false`.
4. Restart the server.

No commands or configuration files are currently provided.

## Status

This project is in early development. It currently targets Paper `1.21.1` and
uses internal Minecraft/Paper login classes, so compatibility with other server
versions is not guaranteed.