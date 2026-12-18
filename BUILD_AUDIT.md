# ykfabio Challenges 0.4.2 – Build audit

## Changes in 0.4.2

- Removed the `/admin toggles own mode; /admin <Spieler> grants a permanent rank to an online player.n` now accepts no arguments and can only affect the invoking player.
- Updated the project version and artifact names.
- Kept creator attribution in plugin metadata, startup log and JAR manifest.
- Fixed the CI source artifact path so the downloaded source artifact contains the project tree directly rather than an extra nested ZIP.

## Verified from source

- Main class in `plugin.yml` matches `YkfabioChallenges`.
- `/admin toggles own mode; /admin <Spieler> grants a permanent rank to an online player.nd `/challenges` are declared in `plugin.yml` and registered by the main class.
- `/challenges [page]` validates its page argument and opens the bundled catalogue menu.
- Menu click and drag handlers cancel interaction with the menu inventory.
- Catalogue entries are checked for required fields, unique names and HTTPS YouTube URLs.
- Java toolchain/release is 25; the declared server API is Folia 26.3.
- Admin-only permission nodes are default-deny and are attached only while local admin mode is active.
- Admin ranks are stored in MariaDB; the lobby loads stored admin state on player join.
- Database work is executed asynchronously through a dedicated executor.
- Database prefix, host, port and database name are validated before connection setup.
- JAR metadata includes `Implementation-Vendor: ykfabio` and `Made-By: ykfabio`.

## Not verified by this build

- Live execution on a Folia 26.3 server.
- MariaDB credentials, connectivity, failover or connection-limit behavior in the user's hosting environment.
- Any Velocity integration or cross-server behavior.
- The complete requested command set and network-wide reset.
- Complete accuracy/completeness of all challenge names and descriptions.

## Not implemented

The current build does not implement `/reset`, `/spec`, `/gm`, `/send`, `/remove`, `/teams`, `/bp`, `/timer`, `/time`, `/setting`, `/find` or `/msg`. There is no Velocity companion JAR. Those features must not be treated as available.

## Release rule

A green CI run confirms compilation and packaging only. Production use still requires live testing on the target Folia version and a real MariaDB instance.
