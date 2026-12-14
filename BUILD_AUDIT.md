# ykfabio Challenges 0.2.1 – Prüfbericht

## Prüfungen, die in dieser Umgebung erfolgreich waren
- Java-Quelldateien wurden statisch auf Syntax geprüft.
- `plugin.yml` und `config.yml` wurden als YAML geparst.
- Die Commands wurden auf registrierte Handler geprüft.
- Der einzige Challenge-Katalog-Endpunkt ist `https://challenge-plugin.de/challenges/`.
- Folia-Abhängigkeit ist auf `dev.folia:folia-api:[26.3.build,)` gesetzt; Java-Toolchain ist 25.

## Nicht durchführbar
- Kein vollständiger Gradle-Build und kein erzeugtes JAR.
- Kein echter Starttest auf Folia 26.3.
- Keine echte MariaDB-Verbindung.
- Kein echter Velocity-Test.
- Der Website-Parser wurde nicht gegen den vollständigen rohen HTML-Response im Serverprozess getestet.

## Bekannte Funktionslücken
1. Die Challenge-Karten und Originalbeschreibungen werden angezeigt; individuelle Spielmechaniken der Challenges sind nicht implementiert.
2. Spectator-Teleport, Inventar-Viewer und Vanish funktionieren nur innerhalb desselben Folia-Backends.
3. `/reset` speichert einen Reset-Auftrag und archiviert Weltordner beim nächsten Start; Server müssen manuell im Hosting-Panel neu gestartet werden.
4. Gleichzeitiges Bearbeiten desselben Team-Backpacks auf mehreren Backends ist nicht durch einen verteilten Lock geschützt.
5. `/msg` wird nicht von diesem Plugin bereitgestellt.

## Ergebnis
Das Projekt ist nicht als produktionsbereit bestätigt. Vor Livebetrieb sind ein Gradle-Build mit JDK 25 sowie Tests auf einem separaten Folia-/Velocity-/MariaDB-Testnetz erforderlich.
