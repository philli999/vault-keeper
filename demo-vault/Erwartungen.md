# Erwartungen an den Parser

Für jede Notiz steht hier, was der Parser herauslesen soll. In Modul 2 wird jede Zeile zu einem Test.

## Regeln für diese Tabelle

- **Ausgehende Links** nennen das Linkziel genau so, wie es in der Datei steht, ohne Anzeigetext. `[[Die Aschegilde|Aschegilde]]` ergibt `Die Aschegilde`.
- Ein Link auf eine Überschrift wird als `Ziel#Überschrift` notiert. Das Linkziel ist der Teil vor `#`.
- Links aus der Frontmatter tragen ihr Feld in Klammern, z. B. `Die Aschegilde (faction)`. Links aus dem Text stehen ohne Klammern.
- `→` zeigt, worauf ein Link nach dem Einlesen aller Notizen aufgelöst wird (Alias, andere Schreibweise). `→ unaufgelöst` heißt: Es gibt keine passende Notiz. **Der Parser liefert immer das Ziel links vom Pfeil**, also `Der Graue`. Was rechts steht, ermittelt erst der `LinkResolver` in Lektion 2.8.
- Kommt dasselbe Ziel an verschiedenen Stellen vor (Frontmatter und Text), wird es für jede Stelle einmal aufgeführt. Mehrfache Links im Text auf dasselbe Ziel zählen einmal.
- Einbettungen wie `![[Karte von Dornbach.png]]` und Links in Codeblöcken sind keine Links. Das gilt auch für Links in Plugin-Blöcken wie `leaflet`.
- **Tags** fassen Frontmatter und Text zusammen, ohne `#`.
- **Kategorie** übernimmt den Wert aus `category`, auch einen unbekannten. Sie ist leer, wenn `category` fehlt oder die Frontmatter ungültig ist.
- Der Ordner `z_compendium` wird nicht eingelesen und taucht in der Tabelle nicht auf. Links auf Notizen darin sind unaufgelöst.
- **Fehler / Warnungen:** Fehler bei ungültigem YAML. Warnungen bei fehlender `category` trotz Frontmatter, unbekannter Kategorie, einem Link-Feld, das keinen Link enthält, einem fehlenden Pflichtfeld der Kategorie und einem `name`, der bei `statblock: true` nicht zur Notiz passt. Kampfwerte (`ac`, `hp`, `cr`) stehen nicht in dieser Tabelle, sie werden in Modul 2 eigens getestet.
- `cards` ist kein Link-Feld. Die Links in den Karten einer Kampagne stehen nicht in der Tabelle, sie liest erst die Kampagnen-API. Jede Karte muss aber auf eine vorhandene Notiz zeigen.
- `–` heißt: nichts.

## Tabelle

| Datei | Kategorie | Ausgehende Links | Tags | Fehler / Warnungen |
| --- | --- | --- | --- | --- |
| `Kampagnen/Die Asche von Dornbach/Die Asche von Dornbach.md` | campaign | Die Alte Mine (module) | – | – |
| `Kampagnen/Die Asche von Dornbach/Charaktere/Brom.md` | pc | Die Asche von Dornbach (campaign) | – | – |
| `Kampagnen/Die Asche von Dornbach/Charaktere/Lysa.md` | pc | Die Asche von Dornbach (campaign) | – | – |
| `Kampagnen/Die Asche von Dornbach/Kapitel 2 - In der Mine (Asche).md` | chapter | Die Alte Mine (adventure), Kapitel 2 - In der Mine (based_on), Die Asche von Dornbach (campaign) | – | – |
| `Abenteuer/Die Alte Mine/Die Alte Mine.md` | adventure | – | – | – |
| `Abenteuer/Die Alte Mine/Kapitel 1 - Ankunft.md` | chapter | Die Alte Mine (adventure) | – | – |
| `Abenteuer/Die Alte Mine/Kapitel 2 - In der Mine.md` | chapter | Die Alte Mine (adventure) | – | – |
| `NPCs/Dimly Eisenhand.md` | npc | Kalibrum, Aschewald | händler | Warnung: `location` ist kein Link |
| `NPCs/Elsa Brandt.md` | npc | Die Stadtwache (faction), Dornbach (location), Harbin Oster | – | – |
| `NPCs/Harbin Oster.md` | npc | Schlüssel zur Mine (items), Haus des Dorfvorstehers | mysterium | – |
| `NPCs/Mira Eisenhand.md` | npc | Zum Rostigen Kessel (location), Zum Rostigen Kessel, Die Aschegilde | informantin | – |
| `NPCs/Mira Kuhnis.md` | npc | Der Verlorene Turm (location) → unaufgelöst, Varek der Graue, Taran Lamoth, Die Aschegilde | – | – |
| `NPCs/Taran Lamoth.md` | npc | Die Aschegilde (faction), Zum Rostigen Kessel (location), Varek der Graue, Der Verlorene Turm → unaufgelöst | – | – |
| `NPCs/Varek der Graue.md` | npc | Die Aschegilde (faction), Der Verlorene Turm (location) → unaufgelöst, Dornbach | boss, akt-1 | – |
| `Monster/Aschewolf.md` | monster | Aschewald, Wolf (XMM) → unaufgelöst | eigenbau | – |
| `Monster/Goblin.md` | monster | – | – | – |
| `Orte/Alte Mine.md` | location | Aschewald (parent), Schlüssel zur Mine, Die Aschegilde | akt-1 | – |
| `Orte/Aschewald.md` | location | dornbach → Dornbach, Kalibrum, Alte Mine | gefährlich | – |
| `Orte/Dornbach.md` | location | – | – | – |
| `Orte/Haus des Dorfvorstehers.md` | location | Dornbach (parent), Harbin Oster, Schlüssel zur Mine | – | – |
| `Orte/Zum Rostigen Kessel.md` | location | Dornbach (parent), Dornbach, Mira Eisenhand, Taran Lamoth | sicherer-ort | – |
| `Fraktionen/Die Aschegilde.md` | faction | Varek der Graue (leader), Der Verlorene Turm (headquarters) → unaufgelöst, Dornbach, Alte Mine, Varek der Graue, Taran Lamoth | akt-1 | – |
| `Fraktionen/Die Stadtwache.md` | faction | Elsa Brandt (leader), Dornbach (headquarters), Harbin Oster | – | – |
| `Gegenstände/Kalibrum.md` | item | Aschewald, Dimly Eisenhand | artefakt, legende | Warnung: Pflichtfeld `kind` fehlt |
| `Gegenstände/Schlüssel zur Mine.md` | item | Alte Mine, Haus des Dorfvorstehers#Arbeitszimmer | hinweis | – |
| `Sessions/Session 01.md` | session | Die Asche von Dornbach (campaign), Mira Eisenhand (npcs), Der Graue (npcs) → Varek der Graue, Zum Rostigen Kessel (locations), Dornbach#Geschichte | hinweis | – |
| `Sessions/Session 02.md` | session | Die Asche von Dornbach (campaign), Elsa Brandt (npcs), Harbin Oster (npcs), Dimly Eisenhand (npcs), Haus des Dorfvorstehers (locations), Dornbach (locations), Hauptfrau Brandt → Elsa Brandt, Harbin Oster, Schlüssel zur Mine, Kalibrum | hinweis | – |
| `Sessions/Session 03.md` | session | Die Asche von Dornbach (campaign), Taran Lamoth (npcs), Mira Kuhnis (npcs), Aschewald (locations), Alte Mine (locations), Taran Lamoth, Aschewald, Alte Mine, Die Aschegilde#Ziele, Mira Kuhnis | hinweis, akt-1 | – |
| `Sonstiges/Gerüchte.md` | – | Aschewald, Zum Rostigen Kessel, Varek der Graue | – | – |
| `Sonstiges/Göttin der Asche.md` | deity | Die Aschegilde | – | – |
| `Sonstiges/Kaputt.md` | – | – | – | Fehler: YAML ungültig |
| `Sonstiges/Leer.md` | – | – | – | – |

## Codeblöcke

Codeblöcke werden mit ihrer Sprachangabe und ihrem Inhalt aufgehoben, aber im Parser nicht ausgewertet. Ein Block ohne Sprachangabe hat die Sprache `–`.

| Datei | Sprachen der Codeblöcke |
| --- | --- |
| `Orte/Alte Mine.md` | encounter |
| `Orte/Aschewald.md` | leaflet |
| `Sonstiges/Gerüchte.md` | markdown |
