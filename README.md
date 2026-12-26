# AI Job Agent – Sprint 1: Project Foundation

Socle backend Java 21 / Spring Boot 3.5, PostgreSQL, Spring Data JPA, MapStruct,
validation, Swagger et tests JUnit/Mockito.

## Prérequis

- JDK 21
- Maven 3.9+ (ou utiliser le Maven Wrapper à ajouter depuis IntelliJ)
- Docker Desktop avec Docker Compose
- IntelliJ IDEA

## Démarrage rapide sous Windows / PowerShell

Depuis le dossier racine du projet :

```powershell
Copy-Item .env.example .env
docker compose up -d postgres
```

Vérifier PostgreSQL :

```powershell
docker exec -it job-agent-postgres pg_isready -U job_agent -d job_agent_db
```

Ouvrir le dossier `backend` dans IntelliJ (ou importer `backend/pom.xml` comme projet Maven), puis exécuter :

```powershell
cd backend
mvn clean test
mvn spring-boot:run
```

L'API écoute sur `http://localhost:8080`.

- Swagger UI : http://localhost:8080/swagger-ui.html
- Health : http://localhost:8080/actuator/health

La configuration locale utilise le profil `dev` et autorise temporairement les requêtes sans authentification.
**Ne pas utiliser ce profil en production.** JWT sera ajouté dans une étape ultérieure.

## Endpoints disponibles

| Méthode | Endpoint | Description |
|---|---|---|
| POST | `/api/candidates` | Créer un profil |
| GET | `/api/candidates/{id}` | Consulter un profil |
| PUT | `/api/candidates/{id}` | Modifier un profil |
| DELETE | `/api/candidates/{id}` | Supprimer un profil |
| PUT | `/api/candidates/{candidateId}/preferences` | Créer/modifier les préférences |
| GET | `/api/candidates/{candidateId}/preferences` | Consulter les préférences |
| POST | `/api/candidates/{candidateId}/skills` | Ajouter une compétence |
| GET | `/api/candidates/{candidateId}/skills` | Lister les compétences |
| DELETE | `/api/candidates/{candidateId}/skills/{skillId}` | Supprimer une compétence |
| POST | `/api/candidates/{candidateId}/documents` | Importer un CV PDF |
| POST | `/api/jobs/import` | Importer une offre depuis son URL |
| GET | `/api/jobs/search` | Rechercher et filtrer les offres |
| GET | `/api/job-sources` | Lister les sources de collecte |
| POST | `/api/job-collections/{sourceId}/fetch` | Lancer une collecte |
| GET | `/api/job-collections/{sourceId}/history` | Consulter l'historique de collecte |
| GET | `/api/candidates/{candidateId}/matches` | Voir les offres classées avec explications |
| POST | `/api/candidates/{candidateId}/applications` | Générer un brouillon personnalisé |
| GET | `/api/candidates/{candidateId}/applications` | Lister les brouillons |
| GET | `/api/candidates/{candidateId}/applications/{draftId}` | Consulter un brouillon |
| PUT | `/api/candidates/{candidateId}/applications/{draftId}` | Modifier un brouillon |
| POST | `/api/candidates/{candidateId}/applications/{draftId}/regenerate` | Régénérer un brouillon |

L'import d'une offre accepte `url` et, facultativement, `title`, `description`,
`companyName`, `location`, `jobType` et `workMode`. L'API suit les redirections HTTP
publiques (maximum cinq) et lit les métadonnées JobPosting/JSON-LD et Open Graph
disponibles sur la page. Les champs fournis dans la requête sont prioritaires.
Une URL déjà importée renvoie l'offre existante plutôt que de créer un doublon.
Les collecteurs RSS/Atom et RemoteOK normalisent également les champs disponibles
(description, entreprise, date, compétences, contrat, salaire, lieu et expiration).
L'import lit le HTML accessible directement; les pages rendues uniquement en
JavaScript ou protégées par une authentification peuvent ne pas être analysables.
Pour ces pages (notamment certaines pages LinkedIn), renseigner `title` et
`description` permet d'importer manuellement l'offre même si le site bloque l'agent.
Sans contenu exploitable, l'API renvoie `502 Bad Gateway` avec une explication, pas
une erreur `400` de validation.

Exemple de saisie manuelle dans Swagger pour une offre LinkedIn inaccessible :

```json
{
  "url": "https://lnkd.in/p/e8XQHTNx",
  "title": "Intitulé du poste",
  "description": "Description de l'offre",
  "companyName": "Nom de l'entreprise",
  "location": "Casablanca",
  "jobType": "CDI",
  "workMode": "HYBRID"
}
```

La recherche conserve les filtres `q`, `companyId`, `location`, `jobType`, `workMode`,
`status` et `skill`. Elle accepte aussi `jobTypes` répétable pour plusieurs contrats,
`publishedAfter`/`publishedBefore` (dates inclusives au format `YYYY-MM-DD`) et une
fourchette `salaryMin`/`salaryMax`. Les montants doivent être accompagnés de
`salaryCurrency` (code de trois lettres, par exemple `MAD` ou `USD`); les offres sans
salaire renseigné ne correspondent pas à une fourchette de salaire. Si `jobType` et
`jobTypes` sont fournis ensemble, `jobTypes` prend la priorité.

Exemple : `/api/jobs/search?jobTypes=CDI&jobTypes=FREELANCE&workMode=REMOTE&salaryMin=5000&salaryMax=20000&salaryCurrency=MAD&publishedAfter=2026-01-01`

Les sources RSS/Atom/API se configurent avec `POST /api/job-sources`; une collecte
peut être lancée manuellement avec `POST /api/job-collections/{sourceId}/fetch`.
Chaque source possède son propre `fetchIntervalMinutes` (15 à 43 200 minutes),
configurable à sa création ou modification. Le planificateur vérifie les sources
actives chaque minute et ne relance que celles dont l'intervalle est échu.

Exemple de source RSS :

```json
{
  "name": "Example jobs",
  "type": "RSS",
  "sourceUrl": "https://example.com/jobs.xml",
  "location": "Casablanca",
  "defaultJobType": "CDI",
  "defaultWorkMode": "HYBRID",
  "fetchIntervalMinutes": 360,
  "active": true
}
```

Les collectes planifiées enregistrent les volumes récupérés, créés, mis à jour,
ignorés comme doublons et en échec, avec les états `SUCCESS`, `PARTIAL_SUCCESS` ou
`FAILED`; les offres dont la date d'expiration est passée sont désactivées automatiquement.
Les erreurs réseau temporaires sont retentées (3 essais par défaut); chaque collecte
traite au plus 500 annonces afin de borner la charge. Si une source en fournit plus,
le curseur de collecte reprend au lot suivant à l'exécution suivante. Ces valeurs
sont configurables dans `app.job-collection` de `application.yml`.

## Exemples PowerShell

Créer un profil :

```powershell
$body = @{
  firstName = "Candidate"
  lastName = "Demo"
  email = "candidate@example.com"
  phone = "+212600000000"
  location = "Casablanca"
  portfolioUrl = "https://portfolio.example.com"
} | ConvertTo-Json

Invoke-RestMethod -Method Post `
  -Uri "http://localhost:8080/api/candidates" `
  -ContentType "application/json" `
  -Body $body
```

Configurer les préférences (remplacer `1` par l'identifiant retourné) :

```powershell
$body = @{
  jobTitles = @("Backend Java Developer", "Spring Boot Developer")
  preferredCities = @("Casablanca", "Rabat")
  contractTypes = @("CDI", "FREELANCE")
  remotePreference = $true
  minimumMatchScore = 70
  minimumSalary = 9000
  salaryCurrency = "MAD"
} | ConvertTo-Json

Invoke-RestMethod -Method Put `
  -Uri "http://localhost:8080/api/candidates/1/preferences" `
  -ContentType "application/json" `
  -Body $body
```

Ajouter une compétence :

```powershell
$body = @{
  name = "Java"
  category = "Programming Language"
  proficiencyLevel = "ADVANCED"
  yearsOfExperience = 2
  verifiedByCandidate = $true
} | ConvertTo-Json

Invoke-RestMethod -Method Post `
  -Uri "http://localhost:8080/api/candidates/1/skills" `
  -ContentType "application/json" `
  -Body $body
```

## Phase 4 : matching explicable

Les préférences candidat acceptent `minimumSalary` et `salaryCurrency` en plus des
intitulés, villes, contrats et du télétravail. Le salaire minimum doit toujours
être accompagné d'une devise ISO à trois lettres.

`GET /api/candidates/{candidateId}/matches?page=0&size=10` renvoie les offres actives
qui atteignent le `minimumMatchScore` du candidat, classées par score décroissant.
Ajouter `includeBelowThreshold=true` pour voir aussi les offres sous le seuil.
Chaque résultat expose le score, les compétences correspondantes et manquantes,
ainsi que l'explication par critère : compétences (40 points), expérience (10),
intitulé (20), localisation (10), contrat (10), télétravail (5) et salaire (5).
Les champs manquants ou non comparables contribuent avec un score neutre et sont
signalés comme inconnus; ils ne sont pas présentés comme une correspondance vérifiée.
L'expérience est une estimation basée sur le plus grand nombre d'années saisi pour
une compétence du profil, faute de champ d'expérience professionnelle structuré.
Le modèle ne distingue pas encore les périodes de salaire (mensuel/annuel) : les
montants sont comparés par devise et supposés exprimés sur la même période.
Le classement et la pagination sont calculés en mémoire sur les offres actives;
une pagination côté base sera nécessaire pour de gros volumes.

```powershell
Invoke-RestMethod `
  -Uri "http://localhost:8080/api/candidates/1/matches?page=0&size=10"
```

## Phase 5 : préparation des candidatures

Par défaut, la génération utilise Ollama en local, sans fournisseur cloud configuré. Installer Ollama,
puis télécharger le modèle par défaut et démarrer le service :

```powershell
ollama pull qwen2.5:3b
ollama serve
```

La configuration peut être modifiée avec `OLLAMA_BASE_URL`, `OLLAMA_MODEL`,
`OLLAMA_CONNECT_TIMEOUT_MS` et `OLLAMA_READ_TIMEOUT_MS`. Le candidat doit avoir
un CV PDF lisible déjà importé (`documentType=CV`) avant de générer un brouillon.
Le CV et les données de l'offre sont envoyés au service configuré : conserver
`OLLAMA_BASE_URL` sur un service local ou de confiance.

Dans Swagger, appeler `POST /api/candidates/1/applications` avec :

```json
{
  "jobId": 1,
  "language": "fr"
}
```

Le brouillon comprend un CV adapté et une lettre de motivation. Il est lié à l'offre
et au CV source, peut être consulté avec `GET /api/candidates/{candidateId}/applications`
ou modifié avec `PUT /api/candidates/{candidateId}/applications/{draftId}`. La génération
est limitée au français et à l'anglais. Un seul brouillon est créé par candidat et offre;
`POST /api/candidates/{candidateId}/applications/{draftId}/regenerate` le régénère depuis
le CV actif le plus récent et remplace le contenu précédent.

La génération ne soumet jamais une candidature. Relire et corriger les textes reste
obligatoire : l'IA peut se tromper malgré les instructions de ne pas inventer d'informations.
La validation humaine et l'envoi seront ajoutés dans une phase ultérieure.

## Configuration

Les valeurs locales par défaut sont définies dans `backend/src/main/resources/application.yml`.
Pour les remplacer, définir les variables d'environnement `DB_URL`, `DB_USERNAME` et `DB_PASSWORD`.

Le fichier `.env` est utilisé par Docker Compose, pas automatiquement par Spring Boot lancé depuis IntelliJ.
La valeur locale par défaut de Spring Boot correspond à `.env.example`.

## Notes techniques

- Les entités JPA ne sont pas exposées directement par les controllers.
- Les DTOs sont des Java records.
- MapStruct génère les implémentations des mappers à la compilation.
- `ddl-auto: update` est uniquement une commodité temporaire de développement.
  Avant une utilisation durable, ajouter Flyway puis passer à `validate`.
- Les CV PDF sont actuellement stockés sur le disque local; une migration vers MinIO reste à faire.
- Un seul profil candidat est prévu pour le MVP ; l'authentification et le rattachement au compte utilisateur viendront ensuite.
