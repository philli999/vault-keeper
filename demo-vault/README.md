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
| `monster` | `creature_type` | `beast`, `humanoid`, `fiend` usw. | Kreaturenart |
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

- **Problem:** Das Kompendium aus dem 5etools-Converter nutzt `type` für die Kreaturenart, etwa `beast` oder `fiend (demon)`. Übernehmen Obsidian-Templates Felder von dort, hätte `type` je nach Notiz zwei Bedeutungen.
- **Entscheidung:** Die Art der Notiz steht in `category`, die Kreaturenart eines Monsters in `creature_type`. `type` wird in eigenen Notizen nicht verwendet.
- **Folgen:** Jedes Feld hat genau eine Bedeutung. Vor neuen eigenen Feldnamen wird geprüft, ob sie in einem Importformat schon vorkommen.

## E6: Kompendium nur als Referenz

- **Problem:** Importierte Notizen aus 5etools liegen im Ordner `z_compendium`. Sie haben ein fremdes Format und keine `category`. Eigene Notizen werden über Obsidian-Templates daraus erstellt, ergänzt und übersetzt.
- **Entscheidung:** Vault Keeper liest nur eigene Notizen. `z_compendium` wird beim Einlesen übersprungen, genau wie `.obsidian`. Die Liste der ignorierten Ordner ist konfigurierbar.
- **Folgen:** Die Konvention gilt nur für eigene Notizen, das Format bestimmen die Templates. Links von eigenen Notizen ins Kompendium sind unaufgelöst.

## E7: Tags in Kleinbuchstaben

- **Problem:** Obsidian behandelt `#Boss` und `#boss` als denselben Tag. Ohne Regel stünden beide getrennt in der Liste.
- **Entscheidung:** Tags werden in Kleinbuchstaben gespeichert. Eine führende Raute wird entfernt. Tags aus Frontmatter und Text gelten nach denselben Regeln: nur Buchstaben, Ziffern, `_`, `/` und `-`, und nicht nur Ziffern.
- **Folgen:** Jeder Tag erscheint nur einmal. Ungültige Tags in der Frontmatter erzeugen eine Warnung, im Text werden sie einfach nicht erkannt.

## E8: Links auflösen bei mehrfachen Namen

- **Problem:** Zwei Notizen können denselben Titel haben, wenn sie in verschiedenen Ordnern liegen, etwa `Orte/Kessel.md` und `Gegenstände/Kessel.md`. Ebenso kann ein Alias mehrfach vergeben sein oder einem Titel entsprechen. Ein Link `[[Kessel]]` wäre dann mehrdeutig.
- **Entscheidung:** Ein Link wird zuerst über den Titel aufgelöst, dann über die Aliase, jeweils ohne auf Groß- und Kleinschreibung zu achten. Ein Titel gewinnt immer gegen einen gleichlautenden Alias. Ist ein Titel oder Alias mehrfach vergeben, gewinnt die Notiz, deren Pfad alphabetisch zuerst kommt, und es gibt eine Warnung mit beiden Pfaden.
- **Folgen:** Das Ergebnis hängt nicht von der Reihenfolge beim Einlesen ab. Die Regel weicht bewusst von Obsidian ab, das den kürzesten Pfad bevorzugt, weil sie leichter nachzuvollziehen ist. Mehrdeutige Namen sollten im Vault behoben werden, die Warnung zeigt, wo.

## E9: Backlinks ohne Selbstverweise

- **Problem:** Eine Notiz kann auf sich selbst verweisen, etwa mit `[[Dornbach#Geschichte]]` innerhalb von Dornbach, um auf einen eigenen Abschnitt zu springen. Ein solcher Link sagt nichts darüber, welche anderen Notizen auf sie Bezug nehmen.
- **Entscheidung:** Backlinks enthalten nur Links aus anderen Notizen. Unaufgelöste Links erzeugen keine Backlinks. Die Quellen werden nach Pfad sortiert und jede Notiz nur einmal genannt, auch wenn sie mehrfach verweist.
- **Folgen:** Die Liste beantwortet genau die Frage „Wer verweist auf mich?“. Selbstverweise bleiben als Links der Notiz erhalten und können später etwa für ein Inhaltsverzeichnis genutzt werden.

# Offene Fragen

- **Links ins Kompendium:** Statt sie nur als unaufgelöst zu markieren, könnte der Parser die Dateinamen in `z_compendium` erfassen, ohne die Notizen zu parsen. Die Oberfläche könnte dann „Verweis auf das Kompendium“ anzeigen.
- **Werte aus dem Kompendium übernehmen:** Mit der header-Vorlage des Converters stehen die Kampfwerte in der Frontmatter. Ein Templater-Template könnte sie dann beim Anlegen einer eigenen Notiz automatisch übernehmen.
- **Seltenheit von Gegenständen:** Ausrüstung und magische Gegenstände sollen später über ein Feld `rarity` unterschieden werden, wie in D&D. Wird ergänzt, sobald es gebraucht wird.
- **Feldnamen beim Import:** Vor dem ersten Import aus 5etools prüfen, ob die Kampfwerte dort genau `ac`, `hp` und `cr` heißen, und die Konvention gegebenenfalls anpassen.
- **„Fehlende Links vorschlagen“-Funktion**
