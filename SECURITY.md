# Sicherheit

Algorithm Lab ist nur für die Nutzung auf dem eigenen Rechner gedacht. Bitte stelle es nicht ins Internet.

- Der Server hört nur auf `127.0.0.1`, Port 8080. Andere Geräte im Netzwerk erreichen ihn nicht.
- Anfragen mit fremdem `Host` oder `Origin` werden abgelehnt.
- Jede ändernde Anfrage braucht ein zufälliges Token, das bei jedem Start neu entsteht. Es steht nie in einer Datei oder im Protokoll.
- Eingaben werden auf dem Server geprüft und sind in Größe und Umfang begrenzt.
- Es gibt keine Konten, keine Datenbank, keine Telemetrie und keine Verbindungen nach außen.

## Eine Schwachstelle melden

Bitte melde Schwachstellen über den Reiter „Security“ dieses Repositorys und nicht in einem öffentlichen Issue.
Schreib keine Passwörter oder Tokens in die Meldung.
