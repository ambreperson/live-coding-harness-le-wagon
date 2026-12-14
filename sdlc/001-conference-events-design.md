# Événements de conférence : design

Spec : [sdlc/001-conference-events.md](001-conference-events.md)

## Approche technique

Cette itération crée un nouveau domaine `event` (sibling de `proposal`, même arborescence hexagonale) qui porte les événements : création, consultation, validation des dates. Le domaine `proposal` ne partage aucune entité avec `event` : il ne référence un événement que par un identifiant, comme il le fait déjà pour la conférence.

Point de départ important : `Proposal` porte déjà un `ConferenceId` obligatoire (la règle « un rattachement obligatoire » est donc déjà en place côté présence, `@NotNull` sur `conferenceId`). Ce qui manque, c'est (1) un identifiant nommé et compris comme « événement », (2) la vérification que l'événement existe réellement, (3) le domaine `event` lui-même.

Pour la vérification d'existence, `proposal` déclare un port sortant `EventCatalog` (`boolean exists(EventId)`) qu'il n'implémente pas. L'implémentation est liée dans le `config` transverse (`conf.live.cfp.config`) qui délègue au dépôt du domaine `event`. Ainsi, aucun des deux domaines n'importe l'autre, et la règle « les domaines se référencent par identifiant » est respectée.

## Correspondance besoins métier et capacités

| Besoin (spec) | Capacité technique | Domaine |
|---|---|---|
| Créer un événement (scénarios 1, 2, 3) | `CreateEventUseCase` (port in) implémenté par `CreateEventService` ; invariants dans `Event` | `event` |
| Lister les événements triés par date (scénarios 4, 5) | `ListEventsUseCase` (port in) implémenté par `ListEventsService` ; `EventRepository.findAll()` | `event` |
| Persister les événements | `EventRepository` (port out) ; `EventPersistenceAdapter` | `event` |
| Exposer création et liste en HTTP | `EventController` (`POST /events`, `GET /events`) ; DTO ; `EventExceptionHandler` | `event` (adapter in web) |
| Rattacher une proposition à un événement (scénario 6) | `CreateProposalCommand` porte un `EventId` ; `Proposal` le stocke | `proposal` |
| Refuser une proposition sans événement (scénario 7) | Déjà garanti par `@NotNull` côté DTO (à renommer) | `proposal` |
| Refuser un événement inconnu (scénario 8) | Port sortant `EventCatalog` appelé par `CreateProposalService` ; échec via `InvalidProposalException` (400 existant) | `proposal` (port), `config` (liaison) |
| Cohérence des dates (règle proposée) | Invariant dans `Event.create` : date limite non postérieure à la date de l'événement | `event` |

Choix de types : la date d'événement et la date limite sont des `LocalDate` (jour calendaire, sans fuseau). Aucun `Clock` n'est nécessaire dans `event`, la spec ne demande pas de date de création.

## Contrats à figer (Phase 0)

- `event/domain` : `Event` (champs : `EventId id`, `String name`, `LocalDate date`, `LocalDate cfpDeadline`), factories `Event.create(...)` et `Event.restore(...)`, `EventId` (record `UUID` avec `generate()`), `InvalidEventException`.
- `event/application/port/in` : `CreateEventUseCase` + `CreateEventCommand(String name, LocalDate date, LocalDate cfpDeadline)` ; `ListEventsUseCase`.
- `event/application/port/out` : `EventRepository` (`Event save(Event)`, `List<Event> findAll()`, `Optional<Event> findById(EventId)`).
- `proposal/domain` : `ConferenceId` renommé en `EventId` (record `UUID`, même règle de nullité).
- `proposal/application/port/out` : `EventCatalog` (`boolean exists(EventId id)`).
- `proposal/application/port/in` : `CreateProposalCommand` avec `EventId eventId` à la place de `conferenceId`.

Ces signatures sont compilables avec des corps vides ou `UnsupportedOperationException`. Une fois écrites, les phases suivantes peuvent avancer en parallèle.

## Phases d'implémentation

### Phase 0 : contrats (séquentielle, bloquante)

- **Objectif** : figer les types et signatures listés ci-dessus, sans logique. Renommer `ConferenceId` en `EventId` dans `proposal` (les appels existants suivent, la compilation doit passer).
- **Dépend de** : rien.
- **Parallèle avec** : aucune autre phase, car toutes sont écrites contre ces contrats.
- **Vérification** : `./mvnw -o -q test-compile` passe. La suite existante n'est pas encore verte sur les tests qui utilisent `conferenceId` : ils sont corrigés en Phase 5. Avant la Phase 0, la suite doit être verte (ligne de base à relever).

### Phase 1 : invariants du domaine `event` (parallèle A)

- **Objectif** : `Event.create` rejette nom vide, date absente, date limite absente, date limite postérieure à la date de l'événement ; `Event.create` trim le nom et borne sa longueur (limite à fixer, voir risques).
- **Dépend de** : Phase 0 (la classe et sa signature).
- **Parallèle avec** : Phases 2, 3, 4, 5. Le seul fichier touché est `Event.java` (corps de `create`) et `EventTest.java`, aucun autre phase n'y touche.
- **Vérification** : test unitaire `EventTest` (rouge puis vert), sans Spring.

### Phase 2 : services applicatifs `event` (parallèle B)

- **Objectif** : `CreateEventService` (appelle `Event.create`, puis `save`) et `ListEventsService` (lit `findAll`, trie par date croissante). Classes sans annotation Spring ; liaison `@Bean` plus tard (Phase 6).
- **Dépend de** : Phase 0. Les tests utilisent un `InMemoryEventRepository` écrit dans `src/test`. Les cas d'invariants se réutilisent via `Event.create` ; si la Phase 1 n'est pas finie, ces tests restent rouges sur les seuls cas de rejet.
- **Parallèle avec** : Phases 3, 4, 5 (échange uniquement par `EventRepository`).
- **Vérification** : `CreateEventServiceTest`, `ListEventsServiceTest` (ordre par date, liste vide).

### Phase 3 : persistance `event` (parallèle C)

- **Objectif** : `EventJpaEntity` (colonnes date en `LocalDate`), `EventJpaRepository` (Spring Data), `EventPersistenceAdapter implements EventRepository`, mapping à la main.
- **Dépend de** : Phase 0 (`EventRepository`, `Event.restore`). Pas de dépendance aux services.
- **Parallèle avec** : Phases 2, 4, 5.
- **Vérification** : `EventPersistenceAdapterTest` en `@DataJpaTest` : sauvegarde, flush, clear, relecture, comparaison champ par champ (comme `ProposalPersistenceAdapterTest`).

### Phase 4 : adaptateur web `event` (parallèle D)

- **Objectif** : `EventController` (`POST /events` répond 201 avec `Location` ; `GET /events` répond 200 avec la liste), `CreateEventRequest` (présence seulement : nom, date, date limite), `EventResponse`, `EventExceptionHandler` (`basePackageClasses = EventController.class`, mappe `MethodArgumentNotValidException` et `InvalidEventException` en `ProblemDetail` 400).
- **Dépend de** : Phase 0 (signatures des use cases).
- **Parallèle avec** : Phases 1, 2, 3, 5.
- **Vérification** : `EventControllerTest` en `@WebMvcTest` avec les use cases en `@MockitoBean` ; codes, corps, champs manquants (clés de champs, pas les messages).

### Phase 5 : proposition rattachée à un événement (parallèle E)

- **Objectif** :
  - Renommer `conferenceId` en `eventId` dans `CreateProposalRequest`, `CreateProposalCommand`, `Proposal`, `ProposalJpaEntity` et son mapping, et les tests (`ProposalTest`, `ProposalControllerTest`, `ProposalPersistenceAdapterTest`, `CreateProposalServiceTest`, `CreateProposalEndToEndTest`).
  - `CreateProposalService` reçoit un `EventCatalog` (constructeur) ; si `exists` est faux, il lève `InvalidProposalException("event not found")`.
- **Dépend de** : Phase 0 (`EventId` et `EventCatalog`).
- **Parallèle avec** : Phases 1 à 4 : les fichiers touchés sont dans `proposal/` uniquement. Attention : `ProposalConfiguration` change de signature et doit être recâblé en Phase 6 (ou dans cette phase avec un `EventCatalog` factice en attendant).
- **Vérification** : tests unitaires `CreateProposalServiceTest` avec un faux `EventCatalog` (événement connu : enregistré ; inconnu : refusé, rien sauvegardé). La colonne persistée renommée est couverte par `ProposalPersistenceAdapterTest`.

### Phase 6 : câblage et bout en bout (séquentielle, finale)

- **Objectif** :
  - `event/config/EventConfiguration` : `@Bean` pour `CreateEventUseCase` et `ListEventsUseCase`.
  - `conf.live.cfp.config` : bean `EventCatalog` qui délègue à `EventRepository.findById` (seul endroit où `proposal` et `event` sont liés).
  - `ProposalConfiguration` : passer le `EventCatalog` à `CreateProposalService`.
  - Étendre `HexagonalArchitectureTest` (racine codée en dur sur `proposal`) au domaine `event`. Vérifier d'abord si les tests d'architecture non suivis dans `src/test/java/conf/live/cfp/architecture/` couvrent déjà ce cas.
  - `CreateEventEndToEndTest` (ou extension de `CreateProposalEndToEndTest`) : créer un événement, le lister, soumettre une proposition qui le cible (201), en soumettre une vers un identifiant inconnu (400).
- **Dépend de** : Phases 1 à 5, toutes.
- **Parallèle avec** : rien : c'est le seul endroit où toutes les pièces existent en même temps.
- **Vérification** : `./mvnw -o test` complet, vert. Les messages d'erreur ne sont pas comparés (locale), seules les clés et les codes HTTP.

## Graphe de dépendances

```
Phase 0 (contrats)
   |-- Phase 1 (invariants event) ----\
   |-- Phase 2 (services event) ------ \
   |-- Phase 3 (persistance event) ----- > Phase 6 (câblage, E2E)
   |-- Phase 4 (web event) ------------ /
   |-- Phase 5 (proposal rattaché) ---/
```

Gain : après la Phase 0, cinq phases peuvent avancer en parallèle. Seule la Phase 6 est séquentielle, car elle exige toutes les autres.

Dépendance réelle à ne pas contourner : Phase 2 et Phase 5 dépendent de la même interface (`EventRepository` côté liaison, `EventCatalog` côté proposition), tous deux figés en Phase 0. Ce ne sont pas des dépendances d'implémentation.

## Risques et questions techniques ouvertes

1. **Changement de contrat HTTP (décision à prendre).** Renommer `conferenceId` en `eventId` casse le corps de `POST /proposals`. Aucun client externe n'est connu, donc c'est probablement acceptable, mais c'est une décision. Alternative : garder `conferenceId` et ne rien renommer, au prix d'un vocabulaire incohérent avec la spec.
2. **Lecture d'une proposition absente (écart de spec).** Le critère « pour chaque proposition, l'événement est connu et communicable à l'organisateur » ne peut aujourd'hui être vérifié qu'à partir de la réponse du `POST`. `GET /proposals/{id}` répond 404 alors que le `Location` le désigne. Recommandation : ajouter ce `GET` dans l'itération (le port `findById` existe déjà), ou retirer le critère. Je ne l'ai pas ajouté au périmètre : c'est une décision métier à valider.
3. **Conférence ou événement.** `ARCHITECTURE.md` prévoit un futur domaine « conférences » (`ConferenceId` en est la référence). La spec parle d'événements. Il faut trancher si un événement est une édition d'une conférence (et donc que `conference` viendra plus tard le posséder) ou si le terme `conference` disparaît. Cela ne bloque pas cette itération, mais conditionne le nom du domaine.
4. **Sémantique de la date limite.** Une date limite est un jour. « Jusqu'au 15 à 23 h 59, heure de Paris » n'est pas représentable en `LocalDate`. Il faut confirmer que la limite est incluse en fin de journée, sans fuseau.
5. **Question ouverte 1 de la spec probablement sans objet.** H2 est en mémoire et sans migration : les propositions existantes disparaissent au redémarrage. Il n'y a donc pas de migration à concevoir. À confirmer.
6. **Invariant de date proposé.** La règle « date limite non postérieure à la date de l'événement » est dans la spec comme hypothèse. Elle se code en une ligne, mais elle doit être validée avant la Phase 1.
7. **Nom `EventId` en double.** Il existe un `EventId` dans `event/domain` et un dans `proposal/domain`. C'est voulu (pas de partage de type entre domaines), mais il faut veiller aux imports lors du câblage de la Phase 6.
8. **Couverture des règles d'architecture.** `HexagonalArchitectureTest` est limité au chemin `proposal` et ne voit pas le domaine `event` tant qu'il n'est pas étendu (Phase 6). Le dossier de tests d'architecture non suivi pourrait déjà couvrir ce cas : à vérifier avant d'éditer.
9. **Ligne de base.** Relever une suite verte avant la Phase 0 : les fichiers du dépôt sont encore non commités, il faut savoir d'où l'on part.
