# ykfabio Challenges 0.4.0 – Prüfbericht

## Geprüfter Stand

- Die Hauptklasse in `plugin.yml` stimmt mit der Java-Klasse überein.
- `/challenges [page]` ist registriert und besitzt einen Handler.
- Das Challenge-Menü blockiert Klicks und Drag-Vorgänge in seinem Inventar.
- Die Katalogdatei wird ohne Netzwerkzugriff aus dem Plugin-JAR geladen.
- Leere Felder, doppelte Namen und nicht unterstützte Quell-URLs werden beim Laden abgewiesen.
- Java-Toolchain ist 25; die deklarierte Server-API ist Folia 26.3.
- `/admin` ist als eigener Befehl registriert.
- Die Admin-Berechtigungen haben `default: false`; Operatoren erhalten Admin-Befehlsrechte nicht automatisch.
- Der Adminmodus erteilt die Berechtigungen über eine temporäre PermissionAttachment und entfernt sie beim Ausschalten oder Verlassen des Servers.
- Ein Admin-Rang wird in MariaDB gespeichert. Auf dem konfigurierten Lobby-Server wird er beim Beitritt automatisch aktiviert.
- Datenbankabfragen laufen in einem eigenen Executor und werden nicht synchron im Spieler-Event ausgeführt.
- Tabellenpräfix, Datenbankname, Host und Port werden vor dem Aufbau der Verbindung validiert.

## Konfiguration erforderlich

- Auf allen Folia-Servern muss `server.id` eindeutig gesetzt sein.
- `admin.activation-server` muss auf genau die gewünschte Aktivierungsserver-ID zeigen.
- `admin.lobby-server` muss der Lobby-ID entsprechen.
- Alle Server müssen dieselbe MariaDB und denselben Tabellenpräfix verwenden.
- Das Passwort `CHANGE_ME` muss ersetzt werden. Ohne gültige Datenbank sind Admin-Ränge und die automatische Lobby-Aktivierung nicht verfügbar.

## Noch nicht implementiert

- Teamverwaltung und gemeinsamer Team-Backpack
- Spectator-Inventar, Teleport und netzwerkweites Vanish
- Velocity-Serverwechsel und Proxy-seitige Spieleraktionen
- Gemeinsamer Timer
- Netzwerkweiter Reset und sichere Welt-Neugenerierung
- Laufzeitlogik für die übrigen vorbereiteten Datenbanktabellen

Diese Funktionen werden nicht als fertige Befehle registriert. Für Serverwechsel, serverübergreifende Online-Spieleraktionen und sicheren Reset wird eine echte Velocity-Integration benötigt.

## Verifikation

Ein grüner CI-Build bestätigt nur, dass Gradle den Code kompilieren und das JAR erstellen konnte. Er beweist keinen Livebetrieb auf Folia, Velocity oder MariaDB. Vor dem Produktionseinsatz sind Tests auf mindestens zwei Folia-Servern mit derselben MariaDB erforderlich.
