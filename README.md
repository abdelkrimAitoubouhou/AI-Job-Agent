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
| POST | `/api/jobs/import` | Importer une offre depuis son URL |

L'import d'une offre accepte `url` et, facultativement, `companyName`, `location`,
`jobType` et `workMode`. L'API lit les métadonnées JobPosting/JSON-LD et Open Graph
disponibles sur la page. Les champs non détectés restent inconnus et peuvent être
fournis dans la requête. Une URL déjà importée renvoie l'offre existante plutôt que
de créer un doublon.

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
- Le module documents contient l'entité et le repository. L'upload réel sera ajouté avec MinIO.
- Un seul profil candidat est prévu pour le MVP ; l'authentification et le rattachement au compte utilisateur viendront ensuite.
