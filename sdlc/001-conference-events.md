# Événements de conférence

## Contexte

Aujourd'hui, une proposition soumise par un speaker n'est rattachée à aucun événement précis. Or une équipe d'organisation reçoit des propositions pour une édition donnée de sa conférence : elle doit savoir à quel événement répond chaque proposition, et pouvoir travailler événement par événement.

Cette première itération introduit la notion d'**événement** (une édition de conférence pour laquelle un appel à propositions est ouvert) et relie chaque proposition à un événement. Elle pose la base sur laquelle s'appuieront la sélection et la gestion des propositions.

## Objectifs

- Permettre à l'organisation de déclarer les événements pour lesquels elle reçoit des propositions.
- Permettre de consulter la liste des événements déclarés.
- Garantir que toute proposition enregistrée est rattachée à un événement existant.

## Non-objectifs (hors périmètre de cette itération)

- Modifier ou supprimer un événement déjà créé (hypothèse, à valider : voir questions ouvertes).
- Bloquer une soumission une fois la date limite de l'appel à propositions dépassée (la date est enregistrée mais n'a pas encore d'effet sur les soumissions, à valider).
- Renseigner un lieu, une description ou d'autres informations sur l'événement.
- Rattacher une même proposition à plusieurs événements.
- Recherche, filtrage ou tri avancé des événements.
- Consultation des événements par les speakers ou interface de soumission dédiée.
- Gestion des droits d'accès : qui peut créer ou consulter quoi relève d'un chantier ultérieur.

## Utilisateurs et parties prenantes

- **Organisateurs de la conférence** : déclarent les événements, consultent la liste, et voient pour quel événement une proposition a été soumise.
- **Speakers** : soumettent une proposition en indiquant l'événement visé.
- **Équipe produit et client** : valident le périmètre et les règles métier ci-dessous.

## Scénarios

### Création d'un événement

- **Scénario 1 : création réussie.** Étant donné qu'un organisateur dispose du nom, de la date et de la date limite de soumission d'un événement, quand il enregistre ces informations, alors l'événement est créé et apparaît dans la liste des événements.
- **Scénario 2 : information manquante.** Étant donné qu'un organisateur ne renseigne pas le nom, la date ou la date limite de soumission, quand il tente d'enregistrer l'événement, alors l'événement n'est pas créé et il reçoit un message indiquant ce qui manque.
- **Scénario 3 : date limite incohérente.** Étant donné qu'un organisateur indique une date limite de soumission postérieure à la date de l'événement, quand il tente d'enregistrer l'événement, alors l'événement n'est pas créé et il reçoit un message l'indiquant.

### Consultation des événements

- **Scénario 4 : liste avec événements.** Étant donné que plusieurs événements ont été créés, quand un organisateur consulte la liste, alors il voit chaque événement avec son nom, sa date et sa date limite de soumission, classés par date de l'événement (du plus proche au plus lointain).
- **Scénario 5 : aucun événement.** Étant donné qu'aucun événement n'a encore été créé, quand un organisateur consulte la liste, alors il voit une liste vide clairement signalée comme telle.

### Rattachement des propositions

- **Scénario 6 : proposition rattachée.** Étant donné qu'un événement existe, quand un speaker soumet une proposition en choisissant cet événement, alors la proposition est enregistrée et rattachée à cet événement.
- **Scénario 7 : proposition sans événement.** Étant donné qu'un speaker ne précise aucun événement, quand il soumet sa proposition, alors elle est refusée avec un message indiquant qu'il doit choisir un événement.
- **Scénario 8 : événement inconnu.** Étant donné qu'un speaker indique un événement qui n'existe pas, quand il soumet sa proposition, alors elle est refusée avec un message l'indiquant.

## Règles métier et contraintes

- Un événement a obligatoirement un nom, une date et une date limite de soumission.
- La date limite de soumission ne peut pas être postérieure à la date de l'événement (règle proposée, à valider).
- Une proposition appartient à **un seul** événement, et ce rattachement est obligatoire : aucune proposition ne peut être enregistrée sans événement.
- Un événement déjà créé peut être consulté dans la liste dès sa création.

## Critères de succès

- Un organisateur peut créer un événement en une seule saisie et le retrouver dans la liste immédiatement après.
- À partir de la mise en service de cette itération, aucune proposition n'est enregistrée sans événement rattaché.
- Pour chaque proposition soumise, l'événement auquel elle répond est connu et peut être communiqué à l'organisateur.
- Un organisateur peut voir l'ensemble des événements déclarés sans passer par une autre fonctionnalité.

## Questions ouvertes

1. **Propositions existantes.** Les propositions déjà enregistrées avant cette itération (sans événement) doivent-elles être rattachées à un événement, conservées telles quelles, ou supprimées ? Nous ne savons pas encore si des données réelles existent.
2. **Effet de la date limite.** Une soumission faite après la date limite doit-elle être refusée ? Hypothèse retenue : non, pas dans cette itération.
3. **Modification et suppression.** Faut-il pouvoir corriger ou supprimer un événement dès cette itération ? Hypothèse retenue : non.
4. **Unicité du nom.** Deux événements peuvent-ils porter le même nom (par exemple deux éditions d'une même conférence) ?
5. **Règle de cohérence des dates.** Confirmer que la date limite de soumission ne peut pas être postérieure à la date de l'événement.
6. **Droits.** Qui est autorisé à créer un événement ? Aucun contrôle d'accès n'existe aujourd'hui, à arbitrer avec le chantier d'authentification.
