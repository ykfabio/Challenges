# ykfabio Challenges

Minecraft plugin project for Folia 26.3 (Java 25).

## Current implementation (0.3.0)

- `/challenges [page]` opens a paginated inventory menu.
- The menu catalogue is sourced only from videos published on BastiGHG's official YouTube channel.
- Every entry links to its source video.
- The current starter catalogue contains 26 formats found so far; it is not claimed to be a complete review of every upload on the channel.
- Descriptions are conservative summaries of the verified video titles. They are **not** presented as a complete transcription of each video's rules.

## Build

Requirements:
- JDK 25
- Gradle 9.1 or newer

Run:

```bash
gradle clean build
```

The JAR is created in `build/libs/ykfabio-challenges-0.3.0.jar`.

## Important status

This is a working catalogue foundation, not the finished network plugin. The previously planned network features (teams, shared backpacks, spectator tools, cross-server transfer, timer, coordinated reset, and MariaDB-backed state) are not implemented in this version. They are not registered as usable commands until their handlers exist.

A successful CI build checks compilation only. Live Folia, Velocity, and MariaDB tests are still required before production use.
