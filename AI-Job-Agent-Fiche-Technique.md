# AI Job Agent --- Fiche technique du projet

## 1. Présentation

**AI Job Agent** est une application web personnelle destinée à
automatiser et optimiser la recherche d'emploi et le suivi des
candidatures.

Le projet centralise les informations du candidat, collecte des offres
depuis différentes sources, analyse leur pertinence par rapport au
profil, puis aide à préparer les candidatures. Toute soumission reste
soumise à une validation explicite de l'utilisateur.

Le système est conçu pour un seul utilisateur et son propre parcours
professionnel.

## 2. Objectifs

-   Centraliser le CV, les expériences, les formations et les
    compétences.
-   Collecter automatiquement des offres depuis des sources accessibles.
-   Permettre l'import manuel d'une offre à partir de son URL.
-   Éviter les doublons et suivre les mises à jour des offres.
-   Évaluer la compatibilité entre une offre et le profil du candidat.
-   Utiliser l'IA pour résumer les offres et préparer des documents de
    candidature.
-   Suivre les candidatures et leur état d'avancement.
-   Conserver une validation humaine obligatoire avant tout envoi ou
    dépôt de candidature.

## 3. Fonctionnalités

### 3.1 Profil candidat

Le profil personnel regroupe notamment :

-   Les informations générales du candidat.
-   Le CV et les autres documents utiles.
-   Les expériences professionnelles.
-   Les formations et diplômes.
-   Les compétences techniques et fonctionnelles.
-   Les préférences de recherche.

Le système ne doit pas inventer de compétences, d'expériences ou de
qualifications absentes du profil.

### 3.2 Préférences de recherche

Configuration cible :

  -----------------------------------------------------------------------
  Critère                             Valeur
  ----------------------------------- -----------------------------------
  Métiers                             Backend Java / Spring Boot

  Localisations                       Casablanca et Rabat

  Contrats                            CDI et Freelance

  Sources                             LinkedIn, Rekrute, Indeed et autres
                                      plateformes accessibles
  -----------------------------------------------------------------------

Ces critères doivent rester configurables.

### 3.3 Collecte des offres

Le module de collecte récupère les offres depuis des sources disposant
d'un accès public ou autorisé, par exemple :

-   RemoteOK
-   Himalayas
-   Jobicy
-   Jawb.ma
-   Greenhouse
-   Lever
-   Ashby

Les API Greenhouse, Lever et Ashby sont généralement organisées par
entreprise : elles nécessitent donc de connaître l'identifiant ou le nom
du tableau d'offres de l'employeur.

L'intégration de chaque source doit respecter ses conditions
d'utilisation, ses limites de requêtes, ses règles d'attribution et les
éventuelles obligations de conservation ou de suppression des annonces
expirées.

**LinkedIn et Indeed :** l'existence d'une page d'offre accessible par
URL ne signifie pas qu'une API publique autorise la recherche
automatisée de toutes leurs offres. L'import par URL doit utiliser
uniquement les méthodes permises. Si la page est inaccessible ou
protégée par une connexion, l'application doit proposer une saisie
assistée plutôt que contourner la protection.

### 3.4 Normalisation et déduplication

Les offres collectées sont converties vers un modèle commun comprenant,
selon les données disponibles :

-   Intitulé du poste.
-   Entreprise.
-   Description.
-   Localisation.
-   Type de contrat.
-   Mode de travail.
-   Compétences requises.
-   Fourchette salariale et devise.
-   Date de publication.
-   URL de l'offre.
-   Source d'origine.

Le système doit identifier les offres déjà enregistrées et distinguer
les nouvelles offres, les mises à jour et les doublons.

Les informations existantes ne doivent pas être écrasées par des valeurs
nulles lorsqu'une source ne fournit pas certains champs.

### 3.5 Import par URL

L'utilisateur peut coller le lien d'une offre provenant de LinkedIn,
Indeed ou d'une autre plateforme.

Le processus prévu :

1.  Vérifier et analyser l'URL.
2.  Tenter de récupérer les informations accessibles légalement et
    techniquement.
3.  Extraire les champs utiles.
4.  Afficher les données extraites pour vérification.
5.  Permettre à l'utilisateur de compléter ou corriger les informations.
6.  Enregistrer l'offre après validation.

Si l'extraction automatique échoue, l'utilisateur peut saisir les
informations manuellement.

### 3.6 Matching candidat / offre

Le moteur de matching compare les exigences de chaque offre avec le
profil du candidat.

Résultats envisagés :

-   Score de compatibilité.
-   Compétences correspondantes.
-   Compétences demandées mais absentes du profil.
-   Points forts du profil pour le poste.
-   Éléments à vérifier avant de postuler.

Le score doit être explicable : il ne doit pas être présenté comme une
garantie d'embauche.

### 3.7 Assistance par IA

L'IA pourra notamment :

-   Résumer une offre.
-   Expliquer les missions et les exigences.
-   Évaluer la cohérence entre le poste et le parcours.
-   Aider à adapter le CV à une offre.
-   Préparer une lettre de motivation.
-   Proposer des réponses aux questions de candidature.

Les documents générés doivent rester fidèles au parcours réel du
candidat. Toute modification importante doit pouvoir être vérifiée avant
utilisation.

### 3.8 Suivi des candidatures

L'application doit permettre de suivre les candidatures et leurs
statuts, par exemple :

-   À examiner.
-   À préparer.
-   Prête à envoyer.
-   Envoyée.
-   Entretien.
-   Refusée.
-   Acceptée.
-   Clôturée.

Aucune candidature ne doit être envoyée automatiquement sans validation
explicite de l'utilisateur.

## 4. Architecture cible

``` text
                    Utilisateur
                         |
                         v
                 Frontend React
                         |
                         v
                 Backend Spring Boot
                  /       |        \
                 /        |         \
                v         v          v
          PostgreSQL   Collecte    Services IA
                       des offres   / Matching
                          |
                          v
                 Sources d'offres
              API / RSS / ATS / URL

                    n8n
             Orchestration de tâches
```

### Responsabilités principales

-   **React :** interface utilisateur, consultation des offres,
    validation des analyses et gestion des candidatures.
-   **Spring Boot :** API REST, logique métier, sécurité, persistance et
    coordination des modules.
-   **PostgreSQL :** stockage du profil, des documents, des offres, des
    sources et des candidatures.
-   **n8n :** orchestration de workflows planifiés ou déclenchés par
    événements.
-   **Service IA :** analyse et génération de contenu à partir des
    données du profil et des offres.
-   **Ollama (option envisagée) :** exécution locale de modèles
    compatibles, sous réserve de vérifier la licence et les capacités de
    chaque modèle.

## 5. Technologies

  Couche                 Technologie
  ---------------------- ----------------------------------------
  Backend                Java 21, Spring Boot 3.5
  API                    REST, Swagger / OpenAPI
  Persistance            Spring Data JPA, Hibernate
  Base de données        PostgreSQL
  Mapping                MapStruct
  Frontend cible         React
  Automatisation cible   n8n
  IA locale envisagée    Ollama
  Environnement          Windows, Docker Desktop, IntelliJ IDEA
  Gestion de versions    Git, GitHub

## 6. Organisation logique du backend

Les modules métier sont organisés autour des responsabilités suivantes :

-   `candidate` : profil candidat et informations personnelles.
-   `document` : gestion des documents et CV.
-   `company` : entreprises.
-   `job` : offres d'emploi.
-   `jobsource` : configuration des sources.
-   `jobcollection` : récupération et traitement des offres.
-   `jobfetchhistory` : historique des collectes.
-   `shared` / `common` : composants transverses et gestion des erreurs.

Cette organisation doit être confirmée et adaptée à la structure réelle
du dépôt au fil du développement.

## 7. État du projet et prochaines étapes

Les éléments ci-dessous constituent une feuille de route. Leur état
exact doit être vérifié dans la version courante du code avant toute
présentation comme fonctionnalité terminée.

### Socle backend déjà travaillé

-   Configuration du projet Spring Boot.
-   Connexion à PostgreSQL.
-   Documentation Swagger.
-   Gestion du profil candidat et des documents.
-   Gestion des entreprises et des offres.
-   Gestion des sources d'offres.
-   Collecte depuis des sources RSS/API, dont RemoteOK.
-   Historique des opérations de collecte.

### Étapes de développement à poursuivre

1.  Stabiliser la collecte : erreurs par offre, déduplication, mises à
    jour partielles et journalisation.
2.  Ajouter et tester les connecteurs de sources prioritaires.
3.  Développer l'import d'offre par URL avec saisie assistée en cas
    d'échec.
4.  Finaliser les tests unitaires et d'intégration.
5.  Renforcer la sécurité et la validation des entrées, notamment des
    URL externes.
6.  Développer le moteur de matching explicable.
7.  Intégrer les fonctions d'assistance IA.
8.  Développer l'interface React.
9.  Mettre en place les workflows n8n utiles.
10. Ajouter le suivi des candidatures et le contrôle humain avant
    soumission.

## 8. Principes de conception

-   Application personnelle, à utilisateur unique.
-   Pas de gestion multi-candidat ni de profils multiples.
-   Priorité aux API publiques, flux RSS et interfaces ATS autorisées.
-   Respect des conditions d'utilisation et des limites des plateformes.
-   Pas de contournement de connexion, CAPTCHA ou mécanismes de
    protection.
-   Validation humaine obligatoire avant l'envoi d'une candidature.
-   Traçabilité des collectes et des modifications.
-   Conservation des données fiables : ne pas remplacer une donnée
    connue par une valeur absente.
-   Préférence pour les solutions gratuites ou open source lorsque cela
    est réaliste.
-   Protection des secrets et des données personnelles.

## 9. Environnement de développement

Environnement connu au cours du développement :

-   Système : Windows.
-   IDE : IntelliJ IDEA 2023.1.2.
-   JDK : Amazon Corretto 21.
-   Backend : Maven et Spring Boot.
-   Base de données : PostgreSQL 17.
-   Conteneurisation : Docker Desktop.

Les ports et paramètres exacts doivent être lus dans la configuration
locale du projet plutôt que supposés.

## 10. Vision finale

AI Job Agent doit devenir un assistant personnel de recherche d'emploi
capable de centraliser les offres pertinentes, de les analyser par
rapport au parcours du candidat et de faciliter la préparation des
candidatures.

L'objectif n'est pas de postuler aveuglément à un grand nombre d'offres,
mais d'aider à identifier les opportunités pertinentes, à préparer des
candidatures de qualité et à garder le contrôle sur chaque décision.
