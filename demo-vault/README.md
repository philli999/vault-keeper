# Demo-Vault: Dornbach

Beispieldaten für Vault Keeper. Diese Datei beschreibt die Konvention, nach der die Notizen aufgebaut sind. Was der Parser aus jeder Notiz herauslesen soll, steht in [[Erwartungen]].

# Sprachregel

- **Feldnamen und Auswahlwerte auf Englisch:** `category`, `status: alive`, `kind: village`. Das sind feste Codes, die das Programm auswertet. Sie passen zu englischen Importformaten wie 5etools. Das Frontend übersetzt sie für die Anzeige.
- **Freitext auf Deutsch:** `species`, `role`, Tags und alle Beschreibungen. Das sind Inhalte für Menschen.

# Gemeinsame Felder

| Feld | Pflicht | Typ | Beispiel |
| --- | --- | --- | --- |
| `category` | ja | Text aus fester Liste | `npc`, `monster`, `location`, `faction`, `session`, `item` |
| `tags` | nein | Liste von Texten | `[boss, akt-1]` |
| `aliases` | nein | Liste von Texten | `[Der Graue]` |

# Kampfwerte

Gelten für die Kategorien `monster` und `npc`. Die Felder sind flach, also direkt in der Frontmatter und nicht verschachtelt.

| Feld | Wert | Bedeutung |
| --- | --- | --- |
| `ac` | Zahl | Rüstungsklasse |
| `hp` | Zahl | Trefferpunkte |
| `cr` | Text in Anführungszeichen | Herausforderungsgrad, z. B. `"1/4"` oder `"4"` |

# Felder je Kategorie

| Kategorie | Feld | Wert | Bedeutung |
| --- | --- | --- | --- |
| `npc` | `species`, `role` | Text | Volk und Funktion, ohne Geschlecht |
| `npc` | `gender` | `female`, `male`, `other` | Geschlecht |
| `npc` | `status` | `alive`, `dead`, `unknown` | Lebt die Figur noch? |
| `npc` | `attitude` | `friendly`, `neutral`, `hostile` | Haltung zur Gruppe |
| `npc` | `location` | Link | hält sich auf in |
| `npc` | `faction` | Link | gehört zu |
| `npc` | `statblock` | Link auf ein `monster` | übernimmt dessen Kampfwerte |
| `npc` | `ac`, `hp`, `cr` | siehe Kampfwerte | eigene Werte oder Abweichung von `statblock` |
| `monster` | `type` | Text, evtl. mit Untertyp | Kreaturenart aus dem Import, z. B. `humanoid`, `beast`, `fiend (demon)` |
| `monster` | `size` | `tiny`, `small`, `medium`, `large`, `huge`, `gargantuan` | Größenkategorie |
| `monster` | `ac`, `hp`, `cr` | siehe Kampfwerte | Werte der Vorlage |
| `location` | `kind` | Text | `village`, `tavern`, `forest`, `dungeon` usw. |
| `location` | `parent` | Link | liegt in |
| `faction` | `leader` | Link | wird angeführt von |
| `faction` | `headquarters` | Link | hat Sitz in |
| `session` | `number` | Zahl | laufende Nummer |
| `session` | `played_on` | Datum `JJJJ-MM-TT` | Spieltermin |
| `session` | `npcs`, `locations` | Liste von Links | kam vor in dieser Session |
| `item` | `owner` | Link | gehört |

# YAML-Fallstricke

- **Links in Anführungszeichen.** Ohne sie liest YAML `[[Dornbach]]` als Liste in einer Liste. Richtig ist `location: "[[Dornbach]]"`.
- **Datum ohne Anführungszeichen** wird von YAML als Datum erkannt, mit Anführungszeichen als Text. Halte dich an eine Schreibweise, am besten ohne.
- **`no`, `yes`, `on`, `off`** werden von manchen YAML-Parsern als Wahrheitswerte gelesen. Vermeide sie als Werte.
- **Brüche wie `1/2`** liest YAML als Text, ganze Zahlen als Zahl. Deshalb steht `cr` immer in Anführungszeichen, damit der Typ einheitlich ist.

# Entscheidungen

Jede Entscheidung mit Problem, Entscheidung und Folgen.

## E1: Kampfwerte flach statt verschachtelt

- **Problem:** Kampfwerte standen als Objekt unter `combat`. Obsidians Properties-Ansicht kann keine verschachtelten Felder darstellen. Sie zeigt JSON an und kann den Wert beim Bearbeiten in Text umwandeln. Außerdem passt das nicht zu den Statblocks aus dem 5etools-Import.
- **Entscheidung:** `ac`, `hp` und `cr` stehen direkt in der Frontmatter. `cr` steht immer in Anführungszeichen.
- **Folgen:** Obsidian zeigt die Werte als Zahlen an, Plugins wie Dataview können danach filtern. Der Parser muss keine verschachtelten Felder für Kampfwerte auswerten, darf aber bei verschachteltem YAML trotzdem nicht abstürzen. `cr` muss beim Einlesen in eine Zahl umgerechnet werden, z. B. `"1/4"` in 0,25.

## E2: Feste Sprachregel

- **Problem:** Werte wechselten zwischen Deutsch und Englisch, etwa `kind: village`, aber `species: Zwergin`.
- **Entscheidung:** Siehe Sprachregel oben.
- **Folgen:** Das Programm prüft Auswahlwerte gegen feste englische Listen. Das Frontend braucht eine Übersetzung der Codes für die Anzeige.

## E3: Monster als eigene Kategorie

- **Problem:** Kampfwerte standen nur bei NPCs. Mehrere Gegner derselben Art hätten dieselben Werte mehrfach gebraucht.
- **Entscheidung:** Neue Kategorie `monster` als Vorlage mit Kampfwerten. Ein NPC verweist mit `statblock` darauf und überschreibt nur, was abweicht. Ein NPC ohne `statblock` hat eigene Werte.
- **Folgen:** Kampfwerte eines NPCs ergeben sich aus der Vorlage plus seinen eigenen Werten. Der Initiative-Tracker kann mehrere Gegner aus einer Vorlage erzeugen. Der Parser liest `statblock` als normalen Frontmatter-Link, das Zusammenführen der Werte passiert erst nach dem Auflösen der Links.

## E4: Geschlecht als eigenes Feld

- **Problem:** `species: Zwergin` vermischte Volk und Geschlecht. Eine Suche nach allen Zwergen hätte sie nicht gefunden.
- **Entscheidung:** `species` enthält nur das Volk, das Geschlecht steht in `gender`. Aliase wurden verworfen, weil sie nur das Verlinken lösen und die Information verstecken.
- **Folgen:** `species` kann später ein Link auf eine eigene Notiz werden, etwa `species: "[[Zwerg]]"`.

## E5: `category` statt `type`

- **Problem:** Der Monster-Import aus 5etools nutzt bereits ein Feld `type` für die Kreaturenart, etwa `humanoid` oder `fiend (demon)`. Unser Feld `type` für die Art der Notiz hätte damit zwei Bedeutungen gehabt. Bei Gegenständen ist dieselbe Kollision zu erwarten.
- **Entscheidung:** Die Art der Notiz steht in `category`. `type` bleibt dem Import vorbehalten und bedeutet bei Monstern die Kreaturenart.
- **Folgen:** Importierte Notizen können unverändert übernommen werden, es muss nur `category` ergänzt werden. Der Parser liest die Art der Notiz aus `category` und darf bei `type` nicht abstürzen, egal ob dort Text oder ein verschachteltes Objekt steht. Vor neuen eigenen Feldnamen wird geprüft, ob sie in einem Importformat schon vorkommen.

# Offene Fragen

- **Seltenheit von Gegenständen:** Ausrüstung und magische Gegenstände sollen später über ein Feld `rarity` unterschieden werden, wie in D&D. Wird ergänzt, sobald es gebraucht wird.
- **Feldnamen beim Import:** Vor dem ersten Import aus 5etools prüfen, ob die Kampfwerte dort genau `ac`, `hp` und `cr` heißen, und die Konvention gegebenenfalls anpassen.
