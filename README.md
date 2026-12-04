# Vault Keeper

[![CI](https://gh.ali360.cloudns.ch/philli999/vault-keeper/actions/workflows/ci.yml/badge.svg)](https://gh.ali360.cloudns.ch/philli999/vault-keeper/actions/workflows/ci.yml)

Ein Spielleiter-Werkzeug für Dungeons & Dragons, das einen [Obsidian](https://obsidian.md)-Vault einliest und NPCs, Orte, Fraktionen und Sessions als vernetzte Webanwendung darstellt. Die Notizen bleiben in Obsidian, Vault Keeper liest sie nur.

> **Stand:** Der Parser ist fertig und gegen einen Demo-Vault getestet. REST-API, Datenbank und Oberfläche sind im Aufbau.

## Was der Parser kann

- Frontmatter (YAML) lesen, inklusive Fehlerbehandlung bei ungültigem YAML mit Zeilenangabe
- Wikilinks im Text und in der Frontmatter erkennen, mit Überschrift, Anzeigetext und Einbettungen
- Links in Code und Inline-Code ignorieren, Codeblöcke von Obsidian-Plugins wie `encounter` oder `leaflet` aufheben
- Tags aus Frontmatter und Text zusammenführen, mit Umlauten
- Links über Titel und Aliase auflösen, mehrfach vergebene Namen erkennen und melden
- den ganzen Vault einlesen, Ordner wie `.obsidian` oder ein Kompendium überspringen

Jede Notiz liefert neben den Daten eine Liste von Warnungen und Fehlern. Eine kaputte Datei verhindert nie das Einlesen der anderen.

## Tech-Stack

| Bereich | Technologie |
| --- | --- |
| Backend | Java 25, Spring Boot 4, Maven |
| Parser | reines Java ohne Spring, SnakeYAML |
| Frontend | Angular 22, Vitest |
| Datenbank | PostgreSQL 18 |
| Tests | JUnit 5, AssertJ, parametrisierte Tests |
| Infrastruktur | Docker Compose, GitHub Actions |

## Aufbau

```text
vault-keeper/
├── backend/
│   ├── parser/       Parser als eigenes Maven-Modul, ohne Abhängigkeit zu Spring
│   └── app/          Spring-Boot-Anwendung
├── frontend/         Angular-Anwendung
├── demo-vault/       Beispiel-Vault mit Konvention, Entscheidungen und Testerwartungen
└── docker-compose.yml
```

Der Parser ist bewusst ein eigenes Modul ohne Spring. So ist die Fachlogik schnell testbar und unabhängig vom Framework. Die Abhängigkeitsrichtung ist durch Maven erzwungen: `app` darf den Parser nutzen, nicht umgekehrt.

## Der Demo-Vault

`demo-vault/` enthält eine kleine, erfundene Kampagne rund um das Dorf Dornbach. Er dient gleichzeitig als Testgrundlage und als Spezifikation:

- [`demo-vault/README.md`](demo-vault/README.md) beschreibt die Konvention für die Notizen und hält alle Designentscheidungen fest, jeweils mit Problem, Entscheidung und Folgen.
- [`demo-vault/Erwartungen.md`](demo-vault/Erwartungen.md) legt für jede Notiz fest, was der Parser liefern muss. Daraus sind die Integrationstests entstanden.

Den Ordner kann man direkt in Obsidian als Vault öffnen.

## Starten

Voraussetzungen: JDK 25, Node.js (LTS), Docker.

```bash
# Datenbank
docker compose up -d

# Backend, im Ordner backend
./mvnw -pl app spring-boot:run

# Frontend, im Ordner frontend
npm install
npx ng serve
```

Das Frontend läuft dann unter http://localhost:4200, das Backend unter http://localhost:8080.

## Tests

```bash
# alle Backend-Tests, im Ordner backend
./mvnw verify

# nur der Parser
./mvnw -pl parser test

# Frontend-Tests, im Ordner frontend
npx ng test --watch=false
```

Unter Windows heißt der Maven-Aufruf `mvnw` statt `./mvnw`.

## Nächste Schritte

## Roadmap

**Fertig:** Parser, Spring Boot, Persistenz mit Postgres
**In Arbeit:** REST-API
**Geplant:** Angular-Frontend, Live-Sync, Initiative-Tracker, Graph-Ansicht, Deployment

**Ideen danach:** unverlinkte Erwähnungen finden, Encounter-Builder,
Spieleransicht fürs Handy. Details und weitere Ideen in den
[Issues mit dem Label „enhancement“](../../issues?q=label%3Aenhancement).
