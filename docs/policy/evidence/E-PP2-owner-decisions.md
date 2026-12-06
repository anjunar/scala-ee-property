# E-PP2: the owner's decisions on the Property Policy

Recorded on 2026-12-06. Each entry gives what was put to the owner, his answer in his own words, and what the
architecture document made of it.

## 2026-12-06: a mode in which everything is allowed, for the client

**What he wrote** (12:21 UTC, in reply to the project chat's summary of draft 0.1, before he decided its questions):

> Wir brauchen noch einen Modus in dem alles erlaubt ist damit wir im client auch den mapper nutzen können, dort
> brauchen wir aber keine policy

**Recorded as.** Requirement RQ12 (3.1), in draft 0.2. It is met by the mapper as built: `AccessControl.permitAll` and
`JsonMapper.permitAll` (`scala-ee-json-mapper`, `mapper/…/spi/AccessControl.scala`, `mapper/…/JsonMapper.scala`, read
on 2026-12-06). The policy gets no such mode (2.6, 11.2 point 4, ADR-PP04). The sentence also confirms RQ10 and answers
the mapper's Q-J4 ("Is a policy evaluated in the browser?") as that document recommends; recording it there is the
mapper's.

## 2026-12-06: Q-PP1 to Q-PP4 and Q-PP11

**What was put to him.** Draft 0.1 of `docs/policy/ARCHITECTURE.md` (17.3), in the project chat summarised as follows,
together with two questions of `scala-ee-servlet` (the coordinator's words, in German; points 6 and 7 are the servlet
project's and not recorded here):

> Beide Architekturen sind fertig, nichts ist committet. Für das Weitermachen brauche ich deine Entscheidungen:
>
> **Property Policy** (Entwurf 0.1, mit Fable auf xhigh)
> 1. Die Policy wird ein eigenes Modul in scala-ee-property.
> 2. Ohne Regel ist nichts erlaubt. Fehlt die Regel für ein Property, scheitert schon der Start.
> 3. ManagedProperty bleibt wie heute, gespeichert wird hinter einer Schnittstelle.
> 4. Suchen filtern immer mit der Sichtbarkeitsbedingung und sortieren nur nach Properties, die der Aufrufer überall
>    sehen darf.
> 5. Vor dem Bauen gibt es eine unabhängige Gegenprüfung, weil der Entwurf auf Lesen beruht und nicht auf Experimenten.
>
> […]
>
> Alles oben ist jeweils die Empfehlung. Soll ich alles so übernehmen?

After his requirement above, the coordinator answered that the mode would be added and that points 1 to 7 still
waited for his word.

**His answer** (12:23 UTC, in reply to that):

> Alle Punkte freigegeben

**Recorded as.**

| Question | Decision | Sections |
|---|---|---|
| Q-PP1 | Option (a), as recommended: a module of `scala-ee-property`, directory `policy/`, artifact `scala-ee-property-policy`, package `com.anjunar.scalaee.property.policy`; the test kit beside it | 4, 17.3.1; ADR-PP10 accepted |
| Q-PP2 | Option (a), as recommended: closed; complete by construction, so that an undecided property fails the start; a type may state a default for the properties it declares itself | 5.3, 5.4, 5.7, 17.3.2; ADR-PP04 accepted |
| Q-PP3 | Model (a) with store (i), as recommended: a sharing is "everyone" or chosen principals, a setting has one flag `public`; the policy defines the store's SPI, adapters persist | 8, 17.3.3; ADR-PP07 accepted |
| Q-PP4 | Option (a), as recommended: a predicate on a property goes with its condition, a ranking value is masked, a sort key from a request is admitted where the caller's condition is `Always` | 9.3, 17.3.4 |
| Q-PP11 | Yes, as recommended: an independent review of the document before PP1 | 18.1 |

**What was not decided with it.**

* The summary did not name three parts of the recommendations it stood for. They are recorded as part of the
  decisions, since "Alle Punkte freigegeben" answered "Alles oben ist jeweils die Empfehlung", and each is named here so
  that the owner can take it back:
  * Q-PP2: the narrow `default` of a type (the summary says only that nothing is allowed without a rule and that a
    missing rule fails the start).
  * Q-PP3: the two behaviours that differ from today: a setting is not created when it is first read, and its stored
    name is declared, not taken from the member. Administrators get no exception, as today.
  * Q-PP4: the condition is added by an operator the query's author writes; whether a query layer adds it
    automatically is put to the ORM (XR-PP2).
* Q-PP5 to Q-PP10 and Q-PP12 were not put to him and stay open.
* Which model and effort the review runs on: the owner asked on 2026-12-06 whether Fable is started with `xhigh`
  ("Achtest du darauf das du Fable mit xhigh startest?"); the review is requested on Fable with `xhigh`.
* ADR-PP01 to ADR-PP03, ADR-PP05, ADR-PP06, ADR-PP08 and ADR-PP09 are not tied to a question he answered and stay
  *Proposed*. The review comes first (18.1).

## 2026-12-06, after the review: how Q-PP2 was put, and how it works out

Recorded for draft 0.4, from the independent review (`docs/policy/review.md`, E-PP3). Nothing was put to the owner
again, because nothing below changes what he decided.

* **F20, how the question was put.** Draft 0.3 described today's system as open ("visible and not writable" by
  default; option (d) "Open, as today"). It is a whitelist: a member that a schema does not register is neither written
  nor read (`BeanSerializer`, `BeanDeserializer` of `json-mapper` 1.2.0); "visible and not writable" is `DefaultRule`,
  the rule of a *registered* member without a rule class. The point of the summary he answered, "Ohne Regel ist nichts
  erlaubt. Fehlt die Regel für ein Property, scheitert schon der Start", is not affected: option (a) is the option
  closest to today. Section 1, 2.2, option (d) of 17.3.2 and ADR-PP04 are corrected.
* **F5 and F6, how the decision works out.** Under draft 0.3 a `default` that stated only a write rule decided every
  member of its type, so that a member added later would build, unreadable but writable by its owner and by whoever
  creates the object; and a section for `AbstractEntity` put every entity under the check at once. Both contradict his
  words, under which a missing rule fails the start. Draft 0.4 settles both in that sense: a `default` decides a
  property by itself only where it states both accesses (5.7), and a feature migrates with a generic helper instead of a
  section for the base class (5.7, 11.6). The narrow `default` recorded above as part of the recommendation he approved
  stays; it is narrower now.

## 2026-12-06: the mapper's Q-J17 and Q-J18, and draft 0.4 put to him

**What was put to him** (the coordinator, in the project chat, 15:10 UTC):

> Der json-mapper braucht zwei Antworten von dir, bevor J5b (die Brücke zur Policy) starten kann. Abschnitt 11 ist
> schon gegen die Policy überarbeitet und lokal committet.
>
> 1. **Verschachtelte Objekte:** Darf man ein verschachteltes Objekt nur ändern, wenn man auch das Property schreiben
>    darf, das es hält? Empfehlung ja, so ist es gebaut und so hat es auch der alte Mapper gemacht. Folge: Wer die
>    Kommentare eines Posts bearbeiten darf, darf auch welche hinzufügen und löschen.
> 2. **Nur schreibbare Properties wie das Passwort:** Soll der Mapper sie schreiben, ohne Vergleich mit dem
>    gespeicherten Wert? Empfehlung ja. Heute ignoriert er solche Werte.
>
> Die Policy (Entwurf 0.4) wartet außerdem auf deine Durchsicht, und der Bau von scala-ee-servlet (S1) auf dein
> Startsignal.

**His answer** (15:24 UTC, in reply to that):

> Alles ja so...

**Recorded as.** Points 1 and 2 are the mapper's Q-J17 and Q-J18, recorded in its draft 0.11; for the policy they
settle XR-PP1 points 4 (F19: a grant on a nested object's property needs a write grant on its holder) and 1 (F1:
write-only properties are written without a comparison, so the policy's fallback is not needed; R-PP14 closed).

**Correction, the same day.** The coordinator first passed the answer on as the approval of draft 0.4 as well, and
building phase PP1 began with reading; no file of the module was written. Nine minutes later he wrote, in reply to the
coordinator's summary "Der Mapper übernimmt beide Empfehlungen, die Policy wird gebaut, …" (15:32 UTC):

> dann mal die durchsicht vom der policy

The coordinator withdrew the approval: draft 0.4 is put to him for his review, and PP1 waits for it. Q-PP5 to Q-PP10
and Q-PP12 were not put to him and stay open.

## 2026-12-06: draft 0.4 approved after his review

**What was put to him.** Draft 0.4 in German, in the policy's thread, at 15:33 UTC: the rules, managed visibility, loading
per request, the condition for searches and the bridge, each with a short example; what the review changed; and six
points to look at more closely: the completeness check (5.7), the two meanings of `public` (8.2), that a sharing is no
longer created when it is read (8.3), no exception for administrators, the sort key lost on `MailTemplate` (11.6), and
the open questions Q-PP5 to Q-PP10 and Q-PP12 with their recommendations, which he could take as a whole. The
coordinator summarised it in the project chat (15:34 UTC):

> Die Durchsicht der Property Policy liegt bereit: Regeln, ManagedProperty, das Laden pro Request, die Suchbedingung
> und die Änderungen aus dem Review, jeweils mit Beispielen. Das ganze Dokument ist angehängt. Gebaut wird erst nach
> deinem OK.

**His answer** (15:37 UTC, in reply to that):

> Ist okay so...

**Recorded as.** Draft 0.4 approved; phase PP1 starts, which is step (c) of his order of work ("Ja, genauso machen,
ohne alternative"). The six points are accepted as the draft states them. Q-PP5 to Q-PP10 and Q-PP12 are not recorded
as decided, since his answer was to the coordinator's summary, which does not name them; their recommendations are the
working assumptions of PP1, and nothing PP1 builds depends on them except the names of Q-PP12, which stay changeable
until the freeze (PP5).
