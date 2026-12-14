# Événements de conférence : tâches

Spec : [sdlc/001-conference-events.md](001-conference-events.md) · Design : [sdlc/001-conference-events-design.md](001-conference-events-design.md)

Écarts avec le design, à connaître avant de commencer :
- Le renommage `ConferenceId` vers `EventId` (y compris dans les tests) est déplacé en Phase 0 au lieu de la Phase 5. Sans cela, la compilation des tests échoue dès la Phase 0 et le contrat « la suite reste verte » ne tient pas.
- `HexagonalArchitectureTest` ne sert qu'au chemin `proposal`. Le dossier `src/test/java/conf/live/cfp/architecture/` (non suivi) contient des règles génériques (`Layers` avec la racine `conf.live.cfp`) qui couvrent déjà `event`. La Phase 6 vérifie ce point au lieu d'étendre l'ancien test.
- Le test E2E existant `CreateProposalEndToEndTest` envoie un `conferenceId` aléatoire. Il cassera dès que le contrôle d'existence est branché (Phase 6), et doit être corrigé dans la même phase.

Convention de nommage : `EventId` existe dans `event/domain` et dans `proposal/domain`. Ce sont deux types distincts, voulus. Dans les tâches, « `EventId` du domaine `event` » et « `EventId` du domaine `proposal` » désignent chacun le sien.

### Phase 0: contrats et renommage (séquentielle, bloquante)
_Dépend de : rien. Bloque toutes les autres phases. Aucune phase ne peut tourner en parallèle de celle-ci._

- [ ] Relever la ligne de base : lancer `./mvnw -o test` sur la branche `feature/001-conference-events` et noter le résultat (X/Y tests verts) dans la description de la PR
- [ ] Créer `src/main/java/conf/live/cfp/event/domain/InvalidEventException.java` : `RuntimeException` avec un constructeur `(String message)`, sur le modèle de `proposal/domain/InvalidProposalException.java`
- [ ] Créer `event/domain/EventId.java` : record `EventId(UUID value)` avec la même règle de nullité que `proposal/domain/ConferenceId.java`, et `static EventId generate()` renvoyant `new EventId(UUID.randomUUID())` (corps réel, pas de placeholder)
- [ ] Créer `event/domain/Event.java` : classe `final` avec les champs `EventId id`, `String name`, `LocalDate date`, `LocalDate cfpDeadline`, un constructeur privé, les accesseurs `id()`, `name()`, `date()`, `cfpDeadline()`, et `public static Event restore(EventId id, String name, LocalDate date, LocalDate cfpDeadline)` qui affecte les champs sans valider
- [ ] Ajouter à `Event.java` la signature `public static Event create(EventId id, String name, LocalDate date, LocalDate cfpDeadline)` avec pour corps `throw new UnsupportedOperationException("Phase 1")` (placeholder, remplacé en Phase 1)
- [ ] Créer `event/application/port/in/CreateEventCommand.java` : record `CreateEventCommand(String name, LocalDate date, LocalDate cfpDeadline)`
- [ ] Créer `event/application/port/in/CreateEventUseCase.java` : interface avec `Event create(CreateEventCommand command)`
- [ ] Créer `event/application/port/in/ListEventsUseCase.java` : interface avec `List<Event> list()`
- [ ] Créer `event/application/port/out/EventRepository.java` : interface avec `Event save(Event event)`, `List<Event> findAll()`, `Optional<Event> findById(EventId id)`
- [ ] Renommer `proposal/domain/ConferenceId.java` en `proposal/domain/EventId.java` (`git mv`), renommer le record en `EventId`, adapter la Javadoc (« Reference to an event, owned by the event domain »)
- [ ] Remplacer toutes les occurrences de `ConferenceId` par `EventId` dans `src/main` et `src/test` (y compris `Proposal.java`, `CreateProposalCommand.java`, `CreateProposalRequest.java`, `ProposalPersistenceAdapter.java`, les tests du domaine `proposal`, et les noms de variables `conferenceId` associés), sans changer de comportement
- [ ] Renommer le champ `conferenceId` en `eventId` dans `CreateProposalRequest`, `CreateProposalCommand`, `Proposal` et `ProposalJpaEntity` (et les accesseurs, et la colonne persistée `conference_id` en `event_id`), dans `src/main` et `src/test`
- [ ] Créer `proposal/application/port/out/EventCatalog.java` : interface avec `boolean exists(EventId id)` (`EventId` du domaine `proposal`)
- [ ] Vérifier la compilation et la suite : `./mvnw -o test` doit afficher le même nombre de tests verts que la ligne de base

### Phase 1: invariants du domaine `event` (parallèle)
_Dépend de : Phase 0. Peut tourner en parallèle avec les Phases 2, 3, 4 et 5 : seuls `Event.java`, `EventId.java` et leurs tests sont touchés, et aucune autre phase n'édite ces fichiers._

- [ ] RED : `event/domain/EventIdTest#should_reject_a_null_value`, asserter que `new EventId(null)` lève `InvalidEventException` (note : le test doit compiler, le type est déjà en place en Phase 0)
- [ ] RED : `event/domain/EventTest#should_reject_a_blank_name`, asserter que `Event.create(...)` avec un nom `"   "` lève `InvalidEventException`
- [ ] GREEN : remplacer le placeholder de `Event.create` dans `Event.java` par la validation du nom (non blanc) et son retour trimé ; ajouter la constante `NAME_MAX_LENGTH = 150` (hypothèse, à valider)
- [ ] RED : `EventTest#should_store_the_name_trimmed`, asserter que `Event.create(..., "  Devoxx  ", ...)` a pour nom `"Devoxx"`
- [ ] GREEN : vérifier que le trim est déjà fait par la GREEN précédente ; sinon l'ajouter dans `Event.java`
- [ ] RED : `EventTest#should_reject_a_name_longer_than_150_characters`, asserter que `Event.create(...)` avec 151 caractères lève `InvalidEventException`
- [ ] GREEN : ajouter la vérification de longueur dans `Event.create` (`Event.java`)
- [ ] RED : `EventTest#should_reject_a_missing_date`, asserter que `Event.create(..., null, ...)` lève `InvalidEventException`
- [ ] GREEN : ajouter la vérification de présence de `date` dans `Event.create` (`Event.java`)
- [ ] RED : `EventTest#should_reject_a_missing_cfp_deadline`, asserter que `Event.create(..., null)` lève `InvalidEventException`
- [ ] GREEN : ajouter la vérification de présence de `cfpDeadline` dans `Event.create` (`Event.java`)
- [ ] RED : `EventTest#should_reject_a_deadline_after_the_event_date`, asserter qu'une date limite postérieure à la date de l'événement lève `InvalidEventException`
- [ ] GREEN : ajouter la règle « date limite non postérieure à la date de l'événement » dans `Event.create` (`Event.java`)
- [ ] RED : `EventTest#should_accept_a_deadline_on_the_event_date`, asserter qu'une date limite égale à la date de l'événement est acceptée (cas limite, doit passer sans changement de code)
- [ ] RED : `EventTest#should_reject_a_missing_id`, asserter que `Event.create(null, ...)` lève `InvalidEventException`
- [ ] GREEN : ajouter la vérification de présence de l'identifiant dans `Event.create` (`Event.java`)
- [ ] REFACTOR : extraire une méthode privée statique `require(boolean, String)` dans `Event.java`, sur le modèle de `Proposal.java`, et remplacer les `throw` directs

### Phase 2: services applicatifs `event` (parallèle)
_Dépend de : Phase 0 (signatures des ports in et out). Peut tourner en parallèle avec les Phases 1, 3, 4 et 5 : échange uniquement par `EventRepository`. Les tests de règles métier passent par `Event.create`, donc les cas de rejet réels dépendent de la Phase 1._

- [ ] Créer `src/test/java/conf/live/cfp/event/application/InMemoryEventRepository.java` : implémentation de `EventRepository` en mémoire (`Map` par identifiant), avec `save`, `findAll`, `findById`
- [ ] RED : `event/application/CreateEventServiceTest#should_save_a_new_event_with_a_generated_id`, asserter que `new CreateEventService(repo).create(new CreateEventCommand("Devoxx", date, deadline))` renvoie un `Event` avec un identifiant non nul et que `repo.findAll()` contient cet événement
- [ ] GREEN : créer `src/main/java/conf/live/cfp/event/application/CreateEventService.java` (classe publique sans annotation Spring, constructeur `(EventRepository)`) implémentant `CreateEventUseCase` : `Event.create(EventId.generate(), command.name(), command.date(), command.cfpDeadline())` puis `repository.save(...)`
- [ ] RED : `CreateEventServiceTest#should_refuse_an_invalid_event_and_store_nothing`, asserter qu'une date limite postérieure à la date lève `InvalidEventException` et que `repo.findAll()` est vide
- [ ] GREEN : vérifier que le test passe sans changement (la règle est dans `Event.create`) ; ce test reste comme garde de régression
- [ ] RED : `event/application/ListEventsServiceTest#should_return_events_sorted_by_date_ascending`, asserter que trois événements enregistrés dans le désordre sont renvoyés du plus proche au plus lointain
- [ ] GREEN : créer `event/application/ListEventsService.java` (constructeur `(EventRepository)`) implémentant `ListEventsUseCase` : `repository.findAll()` trié par `Comparator.comparing(Event::date)`
- [ ] RED : `ListEventsServiceTest#should_return_an_empty_list_when_no_event_exists`, asserter que la liste renvoyée est vide sans erreur
- [ ] GREEN : vérifier que le test passe sans changement ; garde de régression

### Phase 3: persistance `event` (parallèle)
_Dépend de : Phase 0 (`EventRepository`, `Event.restore`). Peut tourner en parallèle avec les Phases 2, 4 et 5 : aucune dépendance aux services._

- [ ] Créer `src/main/java/conf/live/cfp/event/adapter/out/persistence/EventJpaEntity.java` : classe package-private avec `UUID id`, `String name`, `LocalDate eventDate`, `LocalDate cfpDeadline`, constructeur sans argument (requis par JPA), accesseurs, sur le modèle de `ProposalJpaEntity`
- [ ] Créer `event/adapter/out/persistence/EventJpaRepository.java` : interface package-private `extends JpaRepository<EventJpaEntity, UUID>`
- [ ] RED : `src/test/java/conf/live/cfp/event/adapter/out/persistence/EventPersistenceAdapterTest.java` (`@DataJpaTest`, importe `EventPersistenceAdapter`), test `should_persist_and_reload_an_event_field_by_field`, asserter que sauvegarde, flush, clear puis relecture donnent les quatre champs identiques
- [ ] GREEN : créer `EventPersistenceAdapter.java` (package-private `@Component` implémentant `EventRepository`), avec `save` mappant `Event` vers `EventJpaEntity` et `findById` mappant en retour via `Event.restore`
- [ ] RED : `EventPersistenceAdapterTest#should_return_all_saved_events_from_find_all`, asserter que `findAll()` renvoie les événements enregistrés, chacun en `Event`
- [ ] GREEN : implémenter `findAll()` dans `EventPersistenceAdapter.java`
- [ ] RED : `EventPersistenceAdapterTest#should_return_empty_when_id_is_unknown`, asserter que `findById` d'un identifiant inconnu renvoie `Optional.empty()`
- [ ] GREEN : vérifier que le test passe sans changement ; garde de régression

### Phase 4: adaptateur web `event` (parallèle)
_Dépend de : Phase 0 (signatures des use cases in). Peut tourner en parallèle avec les Phases 1, 2, 3 et 5 : seuls des fichiers `event/adapter/in/web` et leurs tests sont touchés._

- [ ] Créer `src/main/java/conf/live/cfp/event/adapter/in/web/CreateEventRequest.java` : record package-private `CreateEventRequest(@NotBlank String name, @NotNull LocalDate date, @NotNull LocalDate cfpDeadline)` avec `toCommand()` (présence seulement, les règles restent dans le domaine)
- [ ] Créer `event/adapter/in/web/EventResponse.java` : record package-private `EventResponse(UUID id, String name, LocalDate date, LocalDate cfpDeadline)` avec `static EventResponse from(Event event)`
- [ ] Créer `event/adapter/in/web/EventExceptionHandler.java` : `@RestControllerAdvice(basePackageClasses = EventController.class)`, mappe `MethodArgumentNotValidException` (champs sous `errors`) et `InvalidEventException` en `ProblemDetail` 400, sur le modèle de `ProposalExceptionHandler.java`
- [ ] RED : `src/test/java/conf/live/cfp/event/adapter/in/web/EventControllerTest.java` (`@WebMvcTest(EventController.class)`, `@MockitoBean CreateEventUseCase`, `@MockitoBean ListEventsUseCase`), test `should_answer_201_with_location_when_creating_an_event`
- [ ] GREEN : créer `EventController.java` (`@RestController`, `@RequestMapping("/events")`, `@PostMapping` avec `@Valid @RequestBody CreateEventRequest`, renvoie `201 Created` avec `Location` pointant vers `/events/{id}`, et `EventResponse` en corps)
- [ ] RED : `EventControllerTest#should_pass_the_name_and_dates_to_the_use_case`, capturer la commande avec `ArgumentCaptor` et asserter les trois champs
- [ ] GREEN : vérifier que le test passe sans changement (mapping dans `toCommand`) ; garde de régression
- [ ] RED : `EventControllerTest#should_answer_400_listing_missing_fields_under_errors`, envoyer un corps sans `name` ni `date`, asserter les clés `name` et `date` sous `errors`
- [ ] GREEN : vérifier que le test passe sans changement (`@Valid` et `EventExceptionHandler`) ; garde de régression
- [ ] RED : `EventControllerTest#should_answer_400_when_the_domain_rejects_the_event`, faire lever `InvalidEventException` au mock, asserter `400`
- [ ] GREEN : vérifier que le handler de `EventExceptionHandler.java` couvre ce cas (sinon l'ajouter)
- [ ] RED : `EventControllerTest#should_answer_200_with_all_events_on_get`, mock `list()` renvoyant deux événements, asserter `200` et les deux éléments dans le corps
- [ ] GREEN : ajouter `@GetMapping` dans `EventController.java` qui renvoie la liste mappée en `EventResponse`

### Phase 5: proposition rattachée à un événement (parallèle)
_Dépend de : Phase 0 (`EventId` et `EventCatalog` du domaine `proposal`). Peut tourner en parallèle avec les Phases 1 à 4 : seuls des fichiers `proposal/` sont touchés. La liaison réelle de `EventCatalog` se fait en Phase 6._

- [ ] Ajouter le paramètre `EventCatalog eventCatalog` au constructeur de `proposal/application/CreateProposalService.java` (champ stocké, pas encore utilisé), mettre à jour `ProposalConfiguration.java` avec la lambda temporaire `id -> true` (remplacée en Phase 6) et les appels de `CreateProposalServiceTest.java`
- [ ] RED : `CreateProposalServiceTest#should_refuse_a_proposal_for_an_unknown_event`, avec un `EventCatalog` renvoyant `false`, asserter `InvalidProposalException` et que le dépôt `InMemoryProposalRepository` est vide
- [ ] GREEN : dans `CreateProposalService.create`, lever `InvalidProposalException("event not found")` si `eventCatalog.exists(command.eventId())` est faux, avant la construction du `Proposal`
- [ ] RED : `CreateProposalServiceTest#should_store_a_proposal_for_a_known_event`, avec un `EventCatalog` renvoyant `true`, asserter que la proposition enregistrée porte l'identifiant d'événement de la commande
- [ ] GREEN : vérifier que le test passe sans changement ; garde de régression
- [ ] RED : `ProposalPersistenceAdapterTest#should_persist_and_reload_the_event_id`, asserter que l'identifiant d'événement est relu à l'identique après sauvegarde (la colonne renommée en Phase 0 est couverte)
- [ ] GREEN : vérifier que le test passe sans changement ; si non, corriger le mapping dans `ProposalPersistenceAdapter.java`

### Phase 6: câblage et bout en bout (séquentielle, finale)
_Dépend de : Phases 1 à 5, toutes. Aucune parallélisation possible : c'est la seule phase où toutes les pièces existent ensemble._

- [ ] Créer `src/main/java/conf/live/cfp/event/config/EventConfiguration.java` (`@Configuration` package-private) : `@Bean CreateEventUseCase createEventUseCase(EventRepository)` renvoyant `new CreateEventService(repository)`, et `@Bean ListEventsUseCase listEventsUseCase(EventRepository)` renvoyant `new ListEventsService(repository)`
- [ ] RED : `src/test/java/conf/live/cfp/event/CreateEventEndToEndTest.java` (`@SpringBootTest`, `@AutoConfigureMockMvc`), test `should_create_then_list_an_event` : `POST /events` renvoie `201`, puis `GET /events` contient le nouvel événement
- [ ] GREEN : vérifier que le test passe après `EventConfiguration.java` (sans cette configuration, le contexte ne démarre pas)
- [ ] Créer `src/main/java/conf/live/cfp/config/EventCatalogConfiguration.java` (seul endroit où `proposal` et `event` sont liés) : `@Bean EventCatalog eventCatalog(EventRepository repository)` renvoyant `id -> repository.findById(new conf.live.cfp.event.domain.EventId(id.value())).isPresent()` (nom complet du `EventId` du domaine `event` pour éviter la collision de nom)
- [ ] Modifier `proposal/config/ProposalConfiguration.java` : remplacer la lambda temporaire par le paramètre `EventCatalog` injecté dans le `@Bean` de `CreateProposalUseCase`
- [ ] Corriger `src/test/java/conf/live/cfp/proposal/CreateProposalEndToEndTest.java` : avant le `POST /proposals`, créer un événement via `POST /events` (ou via `EventRepository`) et utiliser son identifiant au lieu du `UUID.randomUUID()` existant
- [ ] RED : `CreateProposalEndToEndTest#should_refuse_a_proposal_for_an_unknown_event`, `POST /proposals` avec un identifiant d'événement inexistant, asserter `400`, et que `ProposalRepository` ne contient rien pour cet identifiant de proposition
- [ ] GREEN : vérifier que le test passe avec le câblage réel (sinon corriger le câblage)
- [ ] Vérifier que les tests d'architecture génériques (`src/test/java/conf/live/cfp/architecture/`) couvrent `conf.live.cfp.event` : lancer `./mvnw -o test -Dtest='conf.live.cfp.architecture.*'` et contrôler dans les règles que le domaine `event` est scanné ; ne pas modifier `HexagonalArchitectureTest` si c'est le cas
- [ ] Lancer la suite complète `./mvnw -o test` : tous les tests doivent être verts, consigner le nombre de tests dans la description de la PR
- [ ] Demander à l'agent `documenter` de mettre à jour `README.md` et `ARCHITECTURE.md` (nouveaux endpoints `POST /events` et `GET /events`, domaine `event`, rattachement des propositions par `eventId`) en lui donnant un résumé du changement
