# ykfabio Challenges

Minecraft network plugin project for Folia 26.3 with a Velocity proxy and shared MariaDB.

## Source package

The current source package is `ykfabio-challenges-source.zip` (version 0.2.1). It contains the Gradle project, plugin sources, configuration, README and build audit.

## Build

- JDK 25
- Gradle 9.1 or newer
- Run `gradle clean build`

## Important status

This version has passed static source/YAML checks, but has not yet been verified by a full Gradle build or live Folia, Velocity and MariaDB runtime tests. The build audit documents known functional gaps. Challenge-specific gameplay mechanics are not fully implemented in this core version.

Challenge catalogue source: https://challenge-plugin.de/challenges/
