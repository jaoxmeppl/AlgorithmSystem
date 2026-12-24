# Algorithm Lab

Eine lokale Website, auf der du Algorithmen Schritt für Schritt bei der Arbeit zusehen kannst. Zu jedem Schritt steht
dabei, was passiert und warum. Gerechnet wird in Java, der Browser zeigt nur an. Es werden keine Bibliotheken gebraucht.

![Startseite mit den acht Menüpunkten](docs/startseite.png)

## Voraussetzungen

- Ein Java JDK ab Version 17. Prüfen kannst du das mit `java -version` und `javac -version`.
- Ein aktueller Browser

## Starten

```
git clone https://github.com/jaoxmeppl/AlgorithmSystem.git
cd AlgorithmSystem
javac -encoding UTF-8 -d out -sourcepath src src/algosystem/app/Main.java
java -cp out algosystem.app.Main
```

Die Befehle sind unter Windows, Linux und macOS gleich. Danach öffnet sich <http://127.0.0.1:8080>. Mit `--no-browser`
am Ende des letzten Befehls wird nur die Adresse angezeigt. Beenden kannst du das Programm über Menüpunkt 8 oder mit
Strg+C.

In VS Code: „Extension Pack for Java“ installieren, Ordner öffnen, F5 drücken.

## Die acht Menüpunkte

1. **Algorithmen visualisieren (ASCII-Diagramm):** jeder Schritt als Textdiagramm, zum Kopieren und Speichern
2. **Benchmark-Vergleich:** misst Zeit und Vergleiche bei wachsender Datenmenge, mit Diagramm und Export
3. **AVL-Baum-Demo:** Einfügen, Löschen, Suchen und alle vier Drehungen
4. **Min-Heap-Demo:** derselbe Heap als Baum und als Array
5. **Graph-Algorithmen:** BFS, DFS und Dijkstra auf Vorlagen oder einem eigenen Graphen
6. **Suchalgorithmen:** sieben Verfahren, auch zwei nebeneinander
7. **Komplexitätsübersicht:** alle Algorithmen im Vergleich und wie ihr Aufwand wächst
8. **Beenden:** stoppt das Java-Programm

Tasten in jeder Demo: Leertaste spielt ab, Pfeiltasten blättern, Pos1 und Ende springen.

## Sicherheit und Datenschutz

Der Server ist nur vom eigenen Rechner aus erreichbar und baut keine Verbindungen nach außen auf. Gespeichert werden nur
Design, Animationsschalter und ob die Einführung schon lief, und das nur im Browser. Mehr dazu in
[SECURITY.md](SECURITY.md).

GitHub Pages allein kann das Projekt nicht ausführen, weil der Java-Teil auf dem eigenen Rechner laufen muss.

## Aufbau

```
Browser (web/)  --JSON-->  web  -->  search, structures, graph, benchmark
                            |                    |
                            +---->  ascii        +---->  core (Trace, Step, Limits)
```

| Paket | Aufgabe |
|---|---|
| `core` | gemeinsame Typen: Schritte, Grenzwerte, Meldungen |
| `search`, `structures`, `graph` | die Algorithmen, ohne Ein- und Ausgabe |
| `benchmark` | Testdaten, Zeitmessung und Auswertung |
| `ascii` | macht aus einem Schritt ein Textdiagramm |
| `web` | Server, Sicherheitsprüfungen, JSON |
| `app` | Start und Optionen |
| `test` | alle Tests |

Ein Algorithmus läuft einmal komplett in Java und zeichnet dabei jeden Schritt als vollständiges Bild der Daten auf. Der
Browser spielt diese Liste vor und zurück. Alle sichtbaren Texte stehen in `web/lang/de.json`.

## Einen Suchalgorithmus hinzufügen

1. In `search` eine Klasse schreiben, die `SearchAlgorithm` umsetzt. Alle Vergleiche laufen über `SearchTrace`.
2. Die Klasse in `SearchAlgorithm.all()` eintragen.
3. In `web/lang/de.json` die Texte `algo.<id>.…`, `bench.<id>` und die Erklärungen der Schritte ergänzen.
4. Tests starten. Die Zufallstests prüfen den neuen Algorithmus automatisch mit. In `SearchTests.effort` fehlt dann noch
   sein Grenzwert, und in `WebTests` steigt die Anzahl der Algorithmen um eins.

Suche, ASCII-Ansicht, Benchmark und Komplexitätsübersicht übernehmen ihn von selbst.

## Tests

```
javac -encoding UTF-8 -d out -sourcepath src src/algosystem/app/Main.java
java -cp out algosystem.app.Main --test
```

## Wenn etwas nicht klappt

| Problem | Lösung |
|---|---|
| `javac` wird nicht gefunden | Ein JDK ab Version 17 installieren und das Terminal neu öffnen |
| Port 8080 ist belegt | Das andere Programm beenden, oft ist es ein zweites Algorithm Lab |
| Ordner `web` nicht gefunden | Beide Befehle im Hauptordner ausführen, in dem `src` und `web` liegen |
| Die Seite sagt, das Programm läuft nicht mehr | Den `java`-Befehl neu starten und die Seite neu laden |

## Bekannte Grenzen

- Demos: höchstens 32 Zahlen im Array, 63 Knoten im Baum oder Heap, 15 Knoten und 60 Kanten im Graphen
- Benchmark: höchstens 200.000 Werte, bei Graphen 20.000 Knoten, und 60 Sekunden pro Messung
- Zeiten hängen vom Rechner ab. `TreeSet` und `PriorityQueue` speichern Objekte, der eigene AVL-Baum einfache Zahlen.
  Das beeinflusst den Vergleich.
- Sortieralgorithmen und das frühere Konsolenmenü sind nicht enthalten.
