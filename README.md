# Vault Keeper

[![CI](https://gh.ali360.cloudns.ch/philli999/vault-keeper/actions/workflows/ci.yml/badge.svg)](https://gh.ali360.cloudns.ch/philli999/vault-keeper/actions/workflows/ci.yml)

**Vault Keeper macht aus den [Obsidian](https://obsidian.md)-Notizen eines Spielleiters eine Web-App für den Spieltisch: mit Suche, Beziehungsgraph und einem Initiative-Tracker, den die Spieler live auf ihren eigenen Geräten mitverfolgen.**

Die Notizen bleiben in Obsidian. Vault Keeper liest sie nur und zeigt jede Änderung nach etwa einer Sekunde im Browser an.

![Eine Notiz in Obsidian speichern, eine Sekunde später ist sie in Vault Keeper aktualisiert](docs/live-sync.gif)

## Funktionen

| | |
| --- | --- |
| **Notizen und Suche**<br>NPCs, Orte, Fraktionen, Monster und Sessions als Karten, mit gerendertem Markdown, Wikilinks, Backlinks und Volltextsuche. | ![Notizliste](docs/notes.png) |
| **Live-Sync**<br>Ändert sich eine Datei im Vault, aktualisieren sich Liste, Notiz und Graph im Browser von selbst, ohne Neuladen. | ![Detailansicht einer Notiz](docs/note-detail.png) |
| **Initiative-Tracker**<br>Der Spielleiter führt den Kampf mit Schaden, Heilung, Zuständen und Rückgängig. Die Spieler sehen auf `/play` eine eigene Ansicht: Versteckte Gegner fehlen, und statt der Trefferpunkte eines Gegners sehen sie nur, wie angeschlagen er ist. | ![Initiative-Tracker](docs/combat.png) |
| **Graph**<br>Jede Notiz ein Knoten, jeder Link eine Kante, gefärbt nach Kategorie, mit Filter, Suche und Hervorheben der Nachbarn. | ![Graph-Ansicht](docs/graph.png) |

Hell und dunkel folgen dem Betriebssystem. Die Bilder zeigen den mitgelieferten Demo-Vault, eine kleine erfundene Kampagne rund um das Dorf Dornbach.

## Ausprobieren

Voraussetzung ist nur Docker.

```bash
git clone https://gh.ali360.cloudns.ch/philli999/vault-keeper.git
cd vault-keeper
cp .env.example .env          # Windows-Eingabeaufforderung: copy .env.example .env
docker compose -f compose.prod.yaml up --build
```

Danach unter http://localhost:8080 mit `dm` / `demo` anmelden. Die Spieleransicht liegt unter http://localhost:8080/play.

Für einen eigenen Vault in der `.env` den Pfad `VAULT_DIR` ändern. Notizen ohne die Felder aus der [Konvention](demo-vault/README.md) werden trotzdem angezeigt, nur ohne Kategorie.

## Architektur

```mermaid
flowchart LR
    O[Obsidian] -->|Syncthing| V[(Vault-Ordner)]
    V -->|WatchService| P[Parser]
    P --> S[VaultService]
    S --> DB[(PostgreSQL)]
    S -->|STOMP über WebSocket| B[Angular]
    DB -->|REST| B
```

Ein Docker-Image enthält Backend und Frontend. Spring Boot liefert die gebaute Angular-App selbst aus, deshalb laufen REST, WebSocket und Sitzung unter einer Adresse, ohne CORS. Produktiv läuft es auf einem Heimserver hinter einem Reverse Proxy mit HTTPS. Der Vault kommt per Syncthing auf den Server und ist im Container nur lesend eingehängt.

```text
vault-keeper/
├── backend/
│   ├── parser/       Parser als eigenes Maven-Modul, ohne Spring
│   └── app/          Spring-Boot-Anwendung: REST, WebSocket, Security, Persistenz
├── frontend/         Angular-Anwendung
├── demo-vault/       Beispiel-Vault, zugleich Spezifikation und Testgrundlage
├── Dockerfile        Build in drei Stufen: Frontend, Backend, Laufzeit
└── compose.prod.yaml Anwendung und Datenbank für den Betrieb
```

## Entscheidungen

- **Der Parser kennt kein Spring.** Frontmatter, Wikilinks, Tags und das Auflösen von Links sind reines Java in einem eigenen Maven-Modul. Maven erzwingt die Richtung: `app` darf den Parser nutzen, nicht umgekehrt. So ist die Fachlogik in Millisekunden testbar.
- **Die Datenbank ist ein Abbild des Vaults.** Die Wahrheit liegt in den Markdown-Dateien. Postgres dient der Suche, den Backlinks und dem Graphen und wird beim Start neu befüllt. Nur der Stand eines Kampfes lebt allein in der Datenbank, als JSONB.
- **Änderungen werden geschoben, nicht abgefragt.** Ein `WatchService` bemerkt Dateiänderungen, ein Entpreller fasst die vielen Ereignisse eines Speichervorgangs zusammen, und nur die betroffenen Notizen werden neu eingelesen. Per STOMP erfährt jeder Browser davon.
- **Die Spieleransicht ist eine eigene Projektion.** Versteckte Gegner und die Trefferpunkte der Gegner werden auf dem Server entfernt, bevor etwas den Browser der Spieler erreicht. Ein Filter im Frontend würde sie nur verstecken.
- **Kampfbefehle sind ein Sealed Interface.** Jeder Befehl ist ein Record, der Kampf selbst unveränderlich. Daraus ergeben sich Rückgängig und Versionen ohne Sonderfälle.
- **Cytoscape als Insel.** Die Graph-Bibliothek zeichnet selbst ins DOM. Angular besitzt nur den Behälter und spricht über Inputs und Outputs mit ihr.

Alle Entscheidungen zur Konvention der Notizen stehen mit Problem, Entscheidung und Folgen im [README des Demo-Vaults](demo-vault/README.md).

## Tech-Stack

| Bereich | Technologie |
| --- | --- |
| Backend | Java 25, Spring Boot 4, Spring Security, Spring Data JPA, commonmark-java, Maven |
| Parser | reines Java, SnakeYAML |
| Frontend | Angular 22 mit Signals, Angular Material, RxStomp, Cytoscape.js |
| Datenbank | PostgreSQL 18, Flyway, Volltextsuche, JSONB |
| Tests | JUnit 5, AssertJ, Testcontainers, Vitest |
| Betrieb | Docker, Docker Compose, GitHub Actions, GitHub Container Registry |

## Tests und CI

Rund 250 Tests im Backend und über 50 im Frontend:

- **Parser:** Einheitstests, viele davon parametrisiert, und Integrationstests gegen den Demo-Vault. Was der Parser für jede Notiz liefern muss, steht in [`demo-vault/Erwartungen.md`](demo-vault/Erwartungen.md).
- **Persistenz:** gegen eine echte PostgreSQL mit Testcontainers, statt gegen eine Attrappe.
- **WebSocket:** ein STOMP-Client im Test meldet sich an, schickt Kampfbefehle und prüft, wer was zu sehen bekommt.
- **Frontend:** Komponenten, Routing und Stores mit Vitest. Cytoscape ist in den Tests durch eine Attrappe ersetzt.
- **Ende-zu-Ende:** Playwright startet die App mit Datenbank und Demo-Vault per Docker Compose und testet im Browser Anmeldung, Notizen, Wikilinks, Inhaltsverzeichnis, Bilder, Zugriffsschutz und Live-Sync.

GitHub Actions führt bei jedem Push alle Tests aus, die Ende-zu-Ende-Tests gegen das frisch gebaute Image. Nach einem Merge auf `main` legt es das Docker-Image unter `ghcr.io/philli999/vault-keeper` ab.

## Entwickeln

Voraussetzungen: JDK 25, Node.js (LTS), Docker.

```bash
# Datenbank
docker compose up -d

# Backend, im Ordner backend
./mvnw -pl parser install
./mvnw -pl app spring-boot:run

# Frontend, im Ordner frontend
npm install
npx ng serve
```

Das Frontend läuft unter http://localhost:4200 und leitet `/api` und `/ws` an das Backend auf Port 8080 weiter. Angemeldet wird mit `dm` / `dm`.

```bash
# alle Backend-Tests, im Ordner backend
./mvnw verify

# Frontend-Tests, im Ordner frontend
npx ng test --watch=false
```

Unter Windows heißt der Maven-Aufruf `mvnw` statt `./mvnw`.

Die Ende-zu-Ende-Tests bauen das Image aus dem aktuellen Stand und starten es auf Port 8090, getrennt von der Entwicklungsumgebung. Docker muss laufen:

```bash
# im Ordner e2e
npm ci
npx playwright install chromium
npx playwright test
```

`npx playwright test --ui` zeigt jeden Schritt im Browser, `npx playwright show-report` den letzten Bericht. Aufräumen mit `docker compose -p vault-keeper-e2e down -v`.

Unter Windows wird der Test für den Live-Sync übersprungen: Docker Desktop meldet Änderungen in Windows-Ordnern nicht an den Container. In der CI unter Linux läuft er mit.

## Ausblick

Als Nächstes geplant sind ein Kompendium mit Bestiarium und Regeln aus den eigenen Notizen und das Finden unverlinkter Erwähnungen. Alle Ideen stehen in den [Issues](../../issues).
