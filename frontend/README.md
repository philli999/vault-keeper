# Frontend

Angular-Anwendung von Vault Keeper. Überblick, Architektur und Schnellstart stehen im [README im Wurzelordner](../README.md).

## Entwickeln

Das Backend muss auf Port 8080 laufen. Dann:

```bash
npm install
npx ng serve
```

Die App läuft unter http://localhost:4200. `proxy.conf.json` leitet `/api`, `/actuator` und `/ws` an das Backend weiter, so laufen Cookies, CSRF-Token und WebSocket wie in Produktion unter einer Adresse.

## Tests und Build

```bash
npx ng test --watch=false   # Tests mit Vitest
npm run build               # Ausgabe in dist/frontend/browser
```

Im Docker-Build kopiert das `Dockerfile` die Ausgabe nach `backend/app/src/main/resources/static/`. Spring Boot liefert sie dort selbst aus.

## Aufbau von `src/app`

| Ordner | Inhalt |
| --- | --- |
| `notes/` | Notizliste, Detailansicht, Kategorien, Pfad-Matcher für Notiz-URLs |
| `search/` | Volltextsuche |
| `combat/` | Initiative-Tracker für den Spielleiter und Spieleransicht unter `/play` |
| `graph/` | Graph-Ansicht mit Cytoscape |
| `auth/` | Anmeldung |
| `layout/` | Shell mit Seitenleiste |
| `shared/` | Auth, CSRF, STOMP-Verbindung, Live-Ereignisse aus dem Vault |
| `info/` | Anzeige von Name und Version |
