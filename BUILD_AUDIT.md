# ykfabio Challenges 0.3.0 – Prüfbericht

## Repository-Prüfung

- Die in `plugin.yml` angegebene Hauptklasse ist vorhanden.
- `/challenges [page]` ist registriert und besitzt einen Command-Handler.
- Der Menü-Listener blockiert das Verschieben von Items in das GUI.
- Die Katalogdatei wird ohne Netzwerkzugriff aus dem Plugin-JAR geladen.
- Doppelte Namen, leere Felder und nicht zu YouTube gehörende Quell-URLs werden beim Laden abgewiesen.
- Die Katalogeinträge verweisen auf Videos von BastiGHG; die vorherige Quelle `challenge-plugin.de` wird nicht mehr verwendet.
- Java-Toolchain: 25. Folia-API: 26.3.

## Einschränkung der Challenge-Auswertung

Die aufgenommenen Formate sind anhand von BastiGHG-Videoseiten und Kanal-Metadaten zugeordnet. Die vollständigen Regeln wurden nicht für jedes Video vollständig transkribiert oder manuell im Video geprüft. Deshalb sind die Beschreibungen ausdrücklich als titelbasierte Kurzbeschreibungen gekennzeichnet. Die Liste ist noch keine nachweislich vollständige Auswertung aller Videos des Kanals.

## Noch nicht implementiert

- Teamverwaltung und gemeinsamer Team-Backpack
- Spectator-Inventar, Teleport und netzwerkweites Vanish
- Velocity-Serverwechsel
- Gemeinsamer Timer
- Netzwerkweiter Reset und sichere Welt-Neugenerierung
- MariaDB-gestützte Laufzeitlogik

Diese Funktionen werden nicht als Plugin-Befehle registriert.

## Build-Status

GitHub Actions führt `gradle clean build` aus und speichert das JAR als Artefakt. Ein erfolgreicher CI-Build bestätigt die Kompilierung, aber keinen Livebetrieb auf Folia, Velocity oder MariaDB.
