# ykfabio Challenges

Minecraft plugin project for Folia 26.3 (Java 25).

## Current implementation (0.4.0)

- `/challenges [page]` opens a paginated inventory menu.
- The menu catalogue is sourced from the configured BastiGHG channel catalogue.
- Every entry links to its source video.
- The starter catalogue currently contains 26 entries; it is not claimed to be a complete review of every upload.
- Descriptions are conservative title-based summaries, not complete transcriptions of video rules.
- `/admin` grants a persistent admin rank on the configured activation server and toggles the local admin mode.
- Admin-only plugin permissions are explicitly disabled by default, including for operators; they are attached only while admin mode is active.
- Players with a stored admin rank automatically receive admin mode on the configured lobby server.
- Admin ranks are stored in the shared MariaDB `network_players` table.

## Configuration

Configure a unique `server.id` on each Folia server. Set `admin.activation-server` to the one server where an operator may grant/toggle an admin rank. Set `admin.lobby-server` to the lobby's ID.

Configure MariaDB credentials in `database` on every server. All servers must use the same database and table prefix. Never leave the password as `CHANGE_ME`.

## Build

Requirements:
- JDK 25
- Gradle 9.1 or newer

Run:

```bash
gradle clean build
```

The JAR is created in `build/libs/ykfabio-challenges-0.4.0.jar`.

## Not yet implemented

Team management, shared team backpacks, spectator tools, cross-server player transfer, a shared timer, and coordinated world reset are not implemented in this version. No commands for those functions are registered. In particular, a safe multi-server reset needs a Velocity-side coordinator and a tested server restart/world-regeneration process.

A successful CI build confirms compilation only. Live Folia and MariaDB tests are still required before production use.
