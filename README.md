# ykfabio Challenges

**Version:** 0.4.2  
**Author:** ykfabio  
**Branding:** Made by ykfabio

Minecraft plugin foundation for Folia 26.3, built with Java 25.

## Implemented in this build

- `/challenges [page]` opens a paginated inventory menu.
- The menu catalogue is bundled in the plugin JAR and loaded locally without a runtime web request.
- Each catalogue entry includes a source video URL.
- The bundled catalogue currently contains 26 entries. It is not a verified complete list of every BastiGHG challenge.
- `/admin` toggles the invoking player's admin mode on the configured activation server.
- `/admin <Spieler>` grants a permanent admin rank to an online player and stores it in MariaDB.
- The target must be online and the command sender needs `ykfabio.admin.activation` (default: operators).
- Players with a stored admin rank automatically receive admin mode on the configured lobby server.
- Admin-only permissions are attached temporarily and removed when admin mode is disabled or the player leaves.
- MariaDB stores admin rank state and the project has shared database schema foundations for later features.
- The plugin JAR contains `Made by ykfabio` in its manifest and logs this branding at startup.

## Not implemented yet

This version is **not the complete network plugin**. The following requested features are not implemented and their commands are not registered:

- `/reset` with proxy coordination and safe world regeneration
- `/spec` tools, inventory inspection, vanish and spectator controls
- `/gm`, `/send`, `/remove`
- `/teams`, `/bp`
- `/timer`, `/time`, `/setting`, `/find`, `/msg`
- Velocity companion plugin and cross-server messaging/transfer
- Multi-server challenge assignment and complete shared-state runtime logic

Do not install this version expecting those features to work.

## Backend configuration

Install this Paper/Folia JAR on each backend, not on Velocity. Set a unique `server.id` and the correct `server.role` in each backend's `plugins/ykfabioChallenges/config.yml`.

Example IDs:
- Lobby: `lobby`, role `lobby`
- Challenge servers: `challenge-1` through `challenge-4`, role `challenge`

All backends must use the same MariaDB database and table prefix. Configure the database host, port, name, username and password in each backend config. Replace `CHANGE_ME` with a secure password. Keep the password private.

The default Hikari pool size is 8 per backend. For 5 Paper/Folia backends this can allow up to 40 pooled connections, before any Velocity-side or other application connections are counted. The MariaDB server's connection limit must be sized accordingly.

## Build and verification

Requirements:
- JDK 25
- Gradle 9.1+

Build with:

```bash
gradle --no-daemon clean build
```

The plugin JAR is written to `build/libs/ykfabio-challenges-0.4.1.jar`.

CI compiles the project and uploads the JAR and source package. A successful CI build verifies compilation and packaging; it does not prove live compatibility with a running Folia network or MariaDB instance.
