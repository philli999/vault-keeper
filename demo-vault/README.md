# Demo-Vault: Dornbach

Beispieldaten für Vault Keeper. Diese Datei beschreibt die Konvention, nach der die Notizen aufgebaut sind. Was der Parser aus jeder Notiz herauslesen soll, steht in [[Erwartungen]].

# Sprachregel

- **Feldnamen und Auswahlwerte auf Englisch:** `category`, `status: alive`, `kind: village`. Das sind feste Codes, die das Programm auswertet. Sie passen zu englischen Importformaten wie 5etools. Das Frontend übersetzt sie für die Anzeige.
- **Freitext auf Deutsch:** `species`, `role`, Tags und alle Beschreibungen. Das sind Inhalte für Menschen.

# Gemeinsame Felder

| Feld | Pflicht | Typ | Beispiel |
| --- | --- | --- | --- |
| `category` | ja | Text aus fester Liste | siehe Kategorien unten |
| `tags` | nein | Liste von Texten | `[boss, akt-1]` |
| `aliases` | nein | Liste von Texten | `[Der Graue]` |
| `source` | nein | Text | `"Player's Handbook (2024)"` oder `homebrew` |

# Kategorien

Die Kategorie entscheidet, in welchem Bereich der Oberfläche eine Notiz erscheint (E19). Der Ordner spielt dafür keine Rolle.

| Bereich | Kategorien |
| --- | --- |
| Kampagnen | `campaign`, `session`, `pc` |
| Abenteuer | `adventure`, `chapter`, `section` |
| Welt | `npc`, `location`, `faction`, `deity` |
| Kompendium | `monster`, `spell`, `item`, `reward`, `rule`, `hazard` |

Klassen, Spezies, Hintergründe und Talente bekommen eigene Kategorien, sobald es Notizen dafür gibt. Für jede Kategorie gibt es eine Templater-Vorlage in `z_Templates/Vault Keeper`.

# Kampfwerte

Gelten für die Kategorien `monster`, `npc` und `pc`. Die Felder sind flach, also direkt in der Frontmatter und nicht verschachtelt.

| Feld | Wert | Bedeutung |
| --- | --- | --- |
| `ac` | Zahl | Rüstungsklasse |
| `hp` | Zahl | Trefferpunkte |
| `cr` | Text in Anführungszeichen | Herausforderungsgrad, z. B. `"1/4"` oder `"4"`, nicht bei `pc` |

# Felder je Kategorie

## Kampagnen

| Kategorie | Feld | Wert | Bedeutung |
| --- | --- | --- | --- |
| `campaign` | `status` | `active`, `paused`, `finished` | Stand der Kampagne |
| `campaign` | `module` | Link auf ein `adventure` | gespieltes Abenteuer |
| `campaign` | `cards` | Liste mit `image`, `title`, `link` | Bildkarten der Übersicht (E12) |
| `session` | `campaign` | Link | gehört zu |
| `session` | `number` | Zahl | laufende Nummer |
| `session` | `played_on` | Datum `JJJJ-MM-TT` | Spieltermin |
| `session` | `status` | `planned`, `played`, `postponed`, `cancelled` | geplant, gespielt, verschoben oder abgesagt |
| `session` | `summary` | Text | eine Zeile zum Inhalt |
| `session` | `chapter` | Link auf ein `chapter` | gespieltes Kapitel |
| `session` | `npcs`, `locations` | Liste von Links | kam vor in dieser Session |
| `pc` | `campaign` | Link | spielt in |
| `pc` | `player` | Text | Name der Person |
| `pc` | `class`, `subclass`, `species` | Text oder Link | Klasse, Unterklasse und Spezies |
| `pc` | `level` | Zahl | Stufe |
| `pc` | `passive_perception` | Zahl | passive Wahrnehmung |
| `pc` | `status` | `active`, `retired`, `dead` | spielt noch mit? |
| `pc` | `languages` | Liste von Texten | Sprachen |
| `pc` | `items` | Liste von Links auf `item` | Gegenstände im Besitz, bei entwickelnden Gegenständen der Name der Stufe (E21, E22) |
| `pc` | `rewards` | Liste von Links auf `reward` | besondere Belohnungen (E15, E22) |
| `pc` | `ddb` | URL | Charakterbogen bei D&D Beyond, optional |

## Abenteuer

| Kategorie | Feld | Wert | Bedeutung |
| --- | --- | --- | --- |
| `adventure` | `level_range` | Text | z. B. `"1-13"` |
| `adventure` | `party_size`, `duration_hours` | Text | Gruppengröße und Spieldauer, vor allem bei One-Shots |
| `chapter` | `adventure` | Link | gehört zu |
| `chapter` | `order` | Zahl | Reihenfolge im Abenteuer |
| `section` | `adventure`, `chapter` | Link | gehört zu |
| `section` | `order` | Zahl | Reihenfolge im Kapitel |
| `section` | `homebrew` | `true`, `false` | eigene Ergänzung zum Modul |
| `chapter`, `section` | `based_on` | Link | Original, von dem diese Kopie abweicht (E13) |
| `chapter`, `section` | `campaign` | Link | Kampagne, für die die Kopie gilt |
| `chapter`, `section` | `location` | Link oder Liste von Links | spielt in (E27) |
| `chapter`, `section` | `level` | Text | empfohlene Stufe, z. B. `7` oder `"7-10"` |
| `section` | `kind`, `parent` | wie bei `location` | Abschnitt beschreibt selbst einen Ort (E27) |
| `section` | `up`, `prev`, `next` | Link | übergeordneter, vorheriger und nächster Abschnitt (E28) |
| `section` | `route`, `step` | Code, Zahl | Pfad und Schritt, z. B. `devils` und `2` in Avernus (E28) |

## Welt

| Kategorie | Feld | Wert | Bedeutung |
| --- | --- | --- | --- |
| `npc` | `species`, `role` | Text | Volk und Funktion, ohne Geschlecht |
| `npc` | `gender` | `female`, `male`, `other` | Geschlecht |
| `npc` | `status` | `alive`, `dead`, `unknown` | Lebt die Figur noch? |
| `npc` | `attitude` | `friendly`, `neutral`, `hostile` | Haltung zur Gruppe |
| `npc` | `location` | Link | hält sich auf in |
| `npc` | `faction` | Link | gehört zu |
| `npc` | `alignment` | englisch, klein, z. B. `lawful evil` | Gesinnung |
| `npc` | `extends` | Name eines `monster` als Text | übernimmt dessen Kampfwerte (E25) |
| `npc` | `items` | Liste von Links auf `item` | Gegenstände im Besitz (E22) |
| `npc` | `ac`, `hp`, `cr` | siehe Kampfwerte | eigene Werte oder Abweichung von `extends` |
| `location` | `kind` | Code | `world`, `plane`, `region`, `city`, `town`, `village`, `district`, `tavern`, `inn`, `shop`, `market`, `temple`, `estate`, `building`, `fortress`, `landmark`, `dungeon`, `camp`, `farm`, `mine`, `forest` |
| `location` | `parent` | Link | liegt in |
| `location` | `owner` | Link auf einen `npc` | Besitzer, etwa einer Taverne |
| `location` | `traveling` | `true` | zieht umher, hat kein `parent`, z. B. ein fahrender Händler |
| `faction` | `leader` | Link | wird angeführt von |
| `faction` | `headquarters` | Link | hat Sitz in |
| `deity` | `pantheon` | Text | z. B. `faerun` |
| `deity` | `domains` | Liste von Texten | Domänen, z. B. `[life]` |
| `deity` | `alignment` | Text | Gesinnung |

## Kompendium

| Kategorie | Feld | Wert | Bedeutung |
| --- | --- | --- | --- |
| `monster` | `statblock` | `true` | Fantasy Statblocks liest die Werte aus der Frontmatter (E16) |
| `monster` | `type`, `subtype` | `beast`, `humanoid`, `fiend` usw. | Kreaturenart |
| `monster` | `size` | `tiny`, `small`, `medium`, `large`, `huge`, `gargantuan` | Größenkategorie |
| `monster` | `alignment` | Text | Gesinnung |
| `monster` | `habitat` | Liste von Texten | Lebensräume, z. B. `[forest, urban]` |
| `monster` | `gear` | Text | Ausrüstung aus dem Monster Manual 2025, z. B. `Spear, Studded Leather Armor` |
| `monster` | `treasure` | `individual`, `arcana`, `armaments`, `implements`, `relics`, `any` | Schatz-Art aus dem Monster Manual 2025 |
| `monster` | `ac`, `hp`, `cr` | siehe Kampfwerte | Werte der Vorlage |
| `monster` | `hit_dice`, `speed`, `stats`, `actions` usw. | wie in Fantasy Statblocks | übrige Werte des Statblocks |
| `spell` | `level` | Zahl, `0` für Zaubertricks | Grad |
| `spell` | `school` | `abjuration`, `evocation` usw. | Schule |
| `spell` | `classes` | Liste von Codes | Grundklassen, die ihn lernen, z. B. `[sorcerer, wizard]` |
| `spell` | `subclasses` | Liste von Codes | Unterklassen, die ihn zusätzlich bekommen, z. B. `[light-domain, fiend-patron]` |
| `spell` | `casting_time`, `range`, `duration` | Text | Zeitaufwand, Reichweite, Wirkungsdauer. Entfernungen in Fuß, passend zum 5-Fuß-Raster, z. B. `150 Fuß` |
| `spell` | `components` | Liste aus `V`, `S`, `M` | Komponenten |
| `spell` | `concentration`, `ritual` | `true`, `false` | Konzentration, Ritual |
| `spell` | `save`, `damage_type` | Text | Rettungswurf und Schadensart, wenn vorhanden |
| `item` | `kind` | `weapon`, `armor`, `shield`, `ammunition`, `potion`, `ring`, `rod`, `staff`, `wand`, `scroll`, `wondrous`, `tool`, `gear` | Art des Gegenstands |
| `item` | `rarity` | `common`, `uncommon`, `rare`, `very rare`, `legendary`, `artifact` | Seltenheit, nur bei magischen Gegenständen. Fehlt sie, ist der Gegenstand nicht magisch |
| `item` | `base_item` | Link auf ein `item` oder Text | Grundlage einer magischen Waffe oder Rüstung, z. B. `"[[Langschwert]]"` oder `any sword` |
| `item` | `attunement` | `true`, `false` | Einstimmung nötig |
| `item` | `attunement_by` | Text | Bedingung für die Einstimmung, z. B. `Zauberwirker` oder `Kleriker oder Paladin`. Fehlt sie, kann sich jede Figur einstimmen |
| `item` | `cost`, `weight` | Zahl | Preis in Goldmünzen, Gewicht in Pfund |
| `item` | `evolving` | `true`, `false` | entwickelt sich in Stufen (E21) |
| `item` | `stages` | Liste mit `name`, `rarity`, `trigger` | Stufen eines entwickelnden Gegenstands, `rarity` oben ist die Startstufe. `name` und `trigger` in der Sprache der Notiz |
| `reward` | `kind` | `boon`, `charm`, `blessing`, `pact`, `other` | Art der Belohnung (E15) |
| `reward` | `rarity` | wie bei `item` | Seltenheit |
| `reward` | `uses` | Text | Nutzungen, z. B. `"3"` oder `"1/Tag"` |
| `reward` | `prerequisite` | Text | Voraussetzung |
| `rule`, `hazard` | `kind` | Text | Unterart, z. B. `condition` oder `trap` |
| alle im Kompendium | `legacy` | `true` | ältere Fassung, z. B. von 2014 (E20) |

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
- **Geändert durch E25:** Statt `statblock` heißt das Feld `extends`.

## E4: Geschlecht als eigenes Feld

- **Problem:** `species: Zwergin` vermischte Volk und Geschlecht. Eine Suche nach allen Zwergen hätte sie nicht gefunden.
- **Entscheidung:** `species` enthält nur das Volk, das Geschlecht steht in `gender`. Aliase wurden verworfen, weil sie nur das Verlinken lösen und die Information verstecken.
- **Folgen:** `species` kann später ein Link auf eine eigene Notiz werden, etwa `species: "[[Zwerg]]"`.

## E5: `category` statt `type`

- **Problem:** Das Kompendium aus dem 5etools-Converter nutzt `type` für die Kreaturenart, etwa `beast` oder `fiend (demon)`. Übernehmen Obsidian-Templates Felder von dort, hätte `type` je nach Notiz zwei Bedeutungen.
- **Entscheidung:** Die Art der Notiz steht in `category`, die Kreaturenart eines Monsters in `creature_type`. `type` wird in eigenen Notizen nicht verwendet.
- **Folgen:** Jedes Feld hat genau eine Bedeutung. Vor neuen eigenen Feldnamen wird geprüft, ob sie in einem Importformat schon vorkommen.
- **Geändert durch E16:** Bei Monstern heißt die Kreaturenart jetzt `type`, wie in Fantasy Statblocks. Die Art der Notiz steht weiterhin nur in `category`.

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

## E10: `category` in allen Notizen

- **Problem:** Im produktiven Vault steht die Art der Notiz mal in `type` (`PC`, `NPC`, `Session Journal`, `adventure-section`), mal in `category` (`Boon`). Bei einigen Monstern steht in `type` die Kreaturenart. Feldnamen mischen Deutsch und Englisch und Groß- und Kleinschreibung (`grad`, `Player`, `sessionDate`).
- **Entscheidung:** Jede eigene Notiz hat `category` mit einem Wert aus der Liste der Kategorien. Feldnamen sind englisch und klein geschrieben, mehrere Wörter mit Unterstrich, wie in der Sprachregel. Der Vault wird von Hand umgestellt, mit den Vorlagen aus `z_Templates/Vault Keeper`.
- **Folgen:** Notizen ohne gültige `category` erzeugen wie bisher eine Warnung. Die Warnungen zeigen beim Umstellen, was noch fehlt. Alte Felder stören nicht, sie erscheinen nur als unbekannte Felder in der Infobox.

## E11: Kampagnen als eigene Notiz

- **Problem:** Sessions und Charaktere gehören bisher nur über ihren Ordner zu einer Kampagne, etwa `Kampagnen/Lückenfüller/Sessions`. Wer eine Datei verschiebt, ändert damit unbemerkt die Zugehörigkeit.
- **Entscheidung:** Jede Kampagne hat eine Notiz mit `category: campaign`. Sessions und Charaktere nennen ihre Kampagne ausdrücklich in `campaign`. Der Ordner ist nur Ordnung für Menschen.
- **Folgen:** Die Kampagnen-Übersicht sammelt Sessions und Charaktere über die Backlinks der Kampagne. Eine Notiz ohne `campaign` taucht in keiner Kampagne auf.

## E12: Bildkarten in der Frontmatter

- **Problem:** Die Kampagnenseite baut ihre Bildkarten in Obsidian mit einem Callout `[!cards]`, dessen Aussehen vom Theme abhängt. Für Vault Keeper ist das schwer auszuwerten.
- **Entscheidung:** Die Karten stehen in `cards` als Liste. Jede Karte hat `image` (Link auf ein Bild), `title` (Text) und `link` (Link auf eine Notiz). Jede Kampagne legt ihre Karten selbst fest, etwa aktueller Ort, Kapitel, Reisekarte oder Bastion.
- **Folgen:** Vault Keeper zeigt die Karten ohne festen Aufbau an. Verschachtelte Felder gibt es nur als Listen mit einfachen Werten, hier und bei `stages` (E21), sowie im Statblock der Monster (E16). Ein Callout in der Notiz darf für Obsidian bleiben, maßgeblich für die App ist die Frontmatter.

## E13: Abenteuer, Kapitel und Abschnitte

- **Problem:** Module sind in Pfad, Kapitel und Abschnitte gegliedert, dazu kommen eigene Ergänzungen. Eine Kampagne weicht manchmal vom Original ab, das Original soll aber unverändert bleiben.
- **Entscheidung:** `adventure` für das Modul, `chapter` und `section` mit `adventure` und `order`. Eigene Ergänzungen sind `section` mit `homebrew: true`. Eine angepasste Kopie bekommt einen eigenen Namen mit Zusatz der Kampagne sowie `based_on` und `campaign`.
- **Folgen:** Die Abenteuer-Ansicht einer Kampagne zeigt je Kapitel die Kopie mit dem Hinweis „angepasst“, sonst das Original. Eindeutige Namen verhindern, dass Links nach E8 in die falsche Kampagne führen.

## E14: Sessions mit Status und Zusammenfassung

- **Problem:** Sessions nutzen `sessionDate`, `sessionstatus: Occured` und `OneLiner` aus einem Obsidian-Plugin.
- **Entscheidung:** `played_on` für das Datum, `status` mit `planned` oder `played`, `summary` für die Zusammenfassung in einer Zeile.
- **Folgen:** Die aktuelle Session einer Kampagne ist die mit dem neuesten `played_on`. Die Kampagnen-Übersicht zeigt den Status als Symbol.

## E15: Spielercharaktere und besondere Belohnungen

- **Problem:** Charaktere liegen bei D&D Beyond und werden von Hand übertragen. Belohnungen wie Boons, Charms und Pakte gehören zu einem Charakter, stehen aber als eigene Notizen im Vault.
- **Entscheidung:** `category: pc` mit den Feldern aus der Tabelle, `species` statt `race` wie bei E4. Belohnungen sind `category: reward` mit `kind`. Der Charakter verlinkt seine Belohnungen in `rewards`.
- **Folgen:** Die Kampagnen-Übersicht zeigt Charaktere mit ihren Belohnungen, die Spielerseite zeigt sie im Tagebuch. Eine Belohnung ohne Besitzer steht nur im Kompendium.

## E16: Monster im Format von Fantasy Statblocks

- **Problem:** Die Werte der Monster stehen bisher in einem `statblock`-Codeblock. Vault Keeper kann sie dort nicht als Felder lesen. Wandern sie in die Frontmatter, muss Obsidian sie weiter als Statblock anzeigen.
- **Entscheidung:** Monster haben `statblock: true` und alle Werte flach in der Frontmatter, mit den Feldnamen von Fantasy Statblocks. Die Kreaturenart heißt deshalb `type`, das ändert E5. Dazu kommen `habitat` als Liste und `source`.
- **Folgen:** Obsidian rendert den Statblock aus der Frontmatter, Vault Keeper liest dieselben Werte. Die Monster im Demo-Vault und `creature_type` im Code werden auf `type` umgestellt.

## E17: Kompendium mit festen Feldnamen

- **Problem:** Zauber haben deutsche Feldnamen (`grad`, `schule`, `klassen`), Gegenstände Felder aus verschiedenen Plugins (`SourceType`, `BookSource`).
- **Entscheidung:** `spell`, `item`, `reward`, `rule` und `hazard` mit den englischen Feldnamen aus der Tabelle. Bei Gegenständen nennt `kind` die Art nach den Kategorien der Regelwerke, etwa `weapon` oder `wondrous`. Magisch ist ein Gegenstand, wenn er eine `rarity` hat. Magische Waffen und Rüstungen nennen ihre Grundlage in `base_item`.
- **Folgen:** Jeder Bereich des Kompendiums hat feste Spalten und Filter. Werte wie die Schule eines Zaubers sind englische Codes, das Frontend übersetzt sie. Ein magisches Langschwert erscheint im Filter „Waffen“ wie ein gewöhnliches, und unter dem Langschwert stehen über die Backlinks seine magischen Varianten. Ein magischer Gegenstand ohne eingetragene Seltenheit gilt als gewöhnlich, bis sie nachgetragen ist.

## E18: Herkunft in `source`

- **Problem:** Im Kompendium stehen offizielle Inhalte neben eigenen. Die Herkunft steht mal in `quelle`, mal in `BookSource`, mal nur in einem Tag.
- **Entscheidung:** Jede Kompendium-Notiz hat `source` mit dem Namen des Buchs. Eigene Inhalte haben `source: homebrew`.
- **Folgen:** Das Kompendium kann nach Herkunft filtern, die Bibliothek ordnet Inhalte ihren Büchern zu.

## E19: Die Kategorie bestimmt den Bereich

- **Problem:** Ordner und Bereich passen nicht immer zusammen. NPCs aus Baldur's Gate liegen etwa in `2-Kompendium/NPCs`, gehören in der Oberfläche aber zur Welt.
- **Entscheidung:** In welchem Bereich eine Notiz erscheint, bestimmt allein ihre `category`, nach der Tabelle der Kategorien. E6 bleibt bestehen: `z_compendium` ist nur eine Referenz und wird nicht eingelesen.
- **Folgen:** Der Vault darf beliebig in Ordner gegliedert sein. Das Umsortieren von Ordnern ändert nichts an der Oberfläche.

## E20: Legacy-Inhalte als eigene Notiz

- **Problem:** Viele Monster, Zauber und Gegenstände gibt es in einer Fassung von 2014 und einer von 2024 oder 2025, mit anderen Werten. Beide Fassungen unter einem Namen wären nach E8 mehrdeutig, und Fantasy Statblocks braucht eindeutige Namen.
- **Entscheidung:** Jede Fassung ist eine eigene Notiz. Die Fassung, die am Tisch meistens gebraucht wird, trägt den einfachen Namen und den einfachen Alias. Die andere bekommt das Jahr im Namen und im Alias, etwa `Bürgerlicher (2014)` und `Commoner (2014)`, dazu `legacy: true` und ihre eigene `source`.
- **Folgen:** Links ohne Zusatz führen immer zur Hauptfassung. Das Kompendium zeigt bei `legacy: true` einen Hinweis und kann ältere Fassungen ausblenden. Beim Anlegen einer zweiten Fassung wird die erste zuerst umbenannt, damit es nie zwei Monster gleichen Namens gibt.

## E21: Entwickelnde Gegenstände

- **Problem:** Manche magischen Gegenstände steigen in Stufen auf. Jede Stufe hat einen eigenen Namen, eine Bedingung und eine höhere Seltenheit. Ein Wert wie `rarity: varies` lässt sich weder filtern noch anzeigen.
- **Entscheidung:** `rarity` ist die Seltenheit der ersten Stufe. Dazu kommen `evolving: true` und `stages`, eine Liste mit `name`, `rarity` und `trigger` je Stufe. Die Namen der Stufen stehen zusätzlich in `aliases`. Im Text hat jede Stufe eine eigene Überschrift zweiter Ebene.
- **Folgen:** Der Filter nach Seltenheit funktioniert wie bei allen Gegenständen. Ein Link auf den Namen einer Stufe führt zum Gegenstand, und die App erkennt daran die Stufe. Das Inhaltsverzeichnis zeigt die Stufen an.

## E22: Besitz steht beim Besitzer

- **Problem:** Gegenstände und Belohnungen sind Nachschlagewerke für alle Kampagnen. Ein Feld `owner` darin vermischt das Kompendium mit dem Stand einer Kampagne und passt nicht, wenn mehrere Figuren denselben Gegenstand besitzen.
- **Entscheidung:** Wer etwas besitzt, verlinkt es in der eigenen Notiz: Charaktere und NPCs in `items`, Charaktere zusätzlich in `rewards`. Bei entwickelnden Gegenständen zeigt der Link auf den Namen der aktuellen Stufe. `owner` entfällt bei `item`.
- **Folgen:** Steigt ein Gegenstand auf, ändert sich nur der Link beim Besitzer. Die Vorschau eines Gegenstands zeigt die Besitzer über die Backlinks. Bestehende Notizen mit `owner` werden auf `items` beim Besitzer umgestellt.

## E23: Originaltext im Callout `[!original]`

- **Problem:** Übersetzte Notizen behalten oft den englischen Originaltext, bisher unter einer zweiten `#`-Überschrift oder unter `## eng`. Damit hat die Notiz zwei Titel, das Inhaltsverzeichnis zeigt alles doppelt, und am Tisch steht der deutsche Text zwischen viel Englisch.
- **Entscheidung:** Der Originaltext steht am Ende der Notiz in einem eingeklappten Callout `> [!original]- Original (englisch)`. Die erste Zeile darin ist der englische Name in Fettschrift, Überschriften des Originals werden ebenfalls fett statt `#`. Das Snippet `vk-statblock.css` gibt dem Callout in Obsidian ein eigenes Icon und eine eigene Farbe.
- **Folgen:** Jede Notiz hat genau eine H1, und das Inhaltsverzeichnis zeigt nur den deutschen Text. Vault Keeper erkennt den Typ `original` und zeigt ihn ebenfalls eingeklappt an. Später kann eine Einstellung Originaltexte ganz ausblenden. Links auf englische Überschriften funktionieren im Callout nicht mehr und müssen vorher auf die deutsche Überschrift zeigen.

## E24: Callouts nur für Obsidian

- **Problem:** Manche Callouts sind reine Ansicht für Obsidian: die `[!infobox]` mit Dataview-Werten oder Meta-Bind-Eingaben und die Bildkarten `[!cards]`. Ihre Inhalte stehen schon in der Frontmatter. Zeigt Vault Keeper sie ebenfalls, steht alles doppelt, und Ausdrücke wie `= this.range` erscheinen als roher Text.
- **Entscheidung:** Vault Keeper blendet die Callout-Typen `infobox` und `cards` aus. Alle anderen Callouts zeigt die App an, `original` eingeklappt (E23). Inline-Code der Form `= this.feld` ersetzt die App durch den Wert des Felds aus der Frontmatter.
- **Folgen:** In Obsidian bleibt das gewohnte Aussehen mit Infobox, Karten und Dataview. Die Werte werden nur in der Frontmatter gepflegt, die App liest sie von dort. Wer Inhalt zeigen will, der nicht in der Frontmatter steht, nimmt einen anderen Callout-Typ.

## E25: NPCs erben mit `extends`

- **Problem:** Ein NPC übernahm seine Kampfwerte bisher über einen Link `statblock` auf ein Monster (E3). Fantasy Statblocks kennt dafür das Feld `extends` mit dem Namen des Monsters. Zwei Felder für dieselbe Sache müssten von Hand gleich gehalten werden.
- **Entscheidung:** Der NPC nennt seine Vorlage in `extends`, als Text mit dem Namen des Monsters, z. B. `extends: Spion`. Eigene Werte wie `ac`, `hp` oder `actions` überschreiben die der Vorlage. Die Gesinnung steht in `alignment`, unabhängig von `attitude`.
- **Folgen:** Obsidian zeigt den Statblock des NPCs mit den geerbten Werten an. Vault Keeper löst `extends` über den Namen oder Alias eines `monster` auf und führt die Werte zusammen. Der Name muss eindeutig sein, darum dürfen eigene Monster nicht wie SRD-Monster heißen.

## E26: Ordnernotizen ohne Kategorie

- **Problem:** Ordnernotizen wie `Items/Items.md` oder `Boon/Boon.md` sind Inhaltsverzeichnisse eines Ordners. Sie passen in keine Kategorie und würden ohne `category` eine Warnung erzeugen (E10).
- **Entscheidung:** Eine Notiz, die so heißt wie ihr Ordner und kein `category` hat, gilt als Ordnernotiz. Sie braucht keine Kategorie. Hat eine solche Notiz ein `category`, ist sie eine normale Notiz, etwa die Kampagnen-Notiz `Lückenfüller/Lückenfüller.md`.
- **Folgen:** Ordnernotizen erzeugen keine Warnung und erscheinen nicht im Kompendium. Die App kann sie später als Übersicht eines Ordners anzeigen.

## E27: Orte im Modul

- **Problem:** Viele Abschnitte eines Moduls beschreiben einen Ort, etwa Fort Knucklebone, Knochenbrombeeren oder Gnomengarde. Als Abschnitt gehören sie ins Abenteuer, als Ort ins Kompendium. Eine zweite Notiz in `Welt` würde den Inhalt doppeln.
- **Entscheidung:** Solche Notizen bleiben `category: section` und bekommen zusätzlich `kind` und `parent` wie ein Ort. Abschnitte, die an einem anderen Ort spielen, nennen ihn in `location`. Erweiterungen nennen in `location` den Abschnitt, den sie erweitern.
- **Folgen:** Vault Keeper zeigt einen Abschnitt mit `kind` im Abenteuer und zusätzlich unter Orte, mit `parent` als Lage. Die Ortsliste eines Orts sammelt Orte und solche Abschnitte. Ein Ort aus einem Modul hat genau eine Notiz.

## E28: Navigation im Modul

- **Problem:** Module werden in einer festen Folge gespielt, Kapitel 3 von Descent into Avernus verzweigt sich aber in zwei Pfade. `order` allein bildet das nicht ab.
- **Entscheidung:** Abschnitte können `up`, `prev` und `next` als Links tragen, Abschnitte auf einem Pfad dazu `route` und `step`. Eigene Ergänzungen sind `homebrew: true` und nennen ihre Quelle in `source`.
- **Folgen:** Vault Keeper zeigt Vor und Zurück und die Pfade als eigene Reihen. Fehlen die Felder, ordnet `order` die Abschnitte im Kapitel.

# Offene Fragen

- **Links ins Kompendium:** Statt sie nur als unaufgelöst zu markieren, könnte der Parser die Dateinamen in `z_compendium` erfassen, ohne die Notizen zu parsen. Die Oberfläche könnte dann „Verweis auf das Kompendium“ anzeigen.
- **Werte aus dem Kompendium übernehmen:** Ein Templater-Template könnte beim Anlegen eines Monsters die Werte aus einer Notiz in `z_compendium` übernehmen.
- **Klassen, Spezies, Hintergründe und Talente:** Felder werden festgelegt, sobald es Notizen dafür gibt. Für Klassen ist eine eigene Darstellung geplant.
- **NPCs aus anderen Plugins:** Ältere NPCs nutzen Felder wie `Vitality` oder `Character-Role`. Sie werden beim Umstellen auf `status` und `role` übertragen.
- **„Fehlende Links vorschlagen“-Funktion**
