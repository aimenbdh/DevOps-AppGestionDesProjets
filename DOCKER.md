# Docker et CI/CD – Gestion des projets

## Architecture

```
Code (backend Spring Boot) → GitHub (push) → webhook → Jenkins (Jenkinsfile)
   → Build (Maven) → Test (JUnit + MySQL dans Docker) → Docker Build (image) → Docker Run (docker compose) → Verification (HTTP 200)
```

## Fichiers

| Fichier | Rôle |
|---|---|
| `backend/Dockerfile` | Recette de l'image : JRE Java 17 + le `.jar` Spring Boot (application + dépendances) |
| `backend/.dockerignore` | N'envoie à Docker que `target/*.jar` |
| `docker-compose.yml` | Deux services : `app` (Spring Boot) et `mysql` (MySQL 8) |
| `Jenkinsfile` | Pipeline : Checkout, Build, Test, Docker Build, Docker Run, Verification |

## Ports et variables d'environnement

| Variable | Valeur par défaut | Rôle |
|---|---|---|
| `SERVER_PORT` | `8080` | Port de l'application dans le conteneur |
| `APP_PORT` | `8089` | Port sur la machine hôte (Jenkins utilise déjà 8080) |
| `SPRING_DATASOURCE_URL` | `jdbc:mysql://mysql:3306/test_db…` | Adresse de MySQL (`mysql` = nom du service sur le réseau Docker) |
| `SPRING_DATASOURCE_USERNAME` / `SPRING_DATASOURCE_PASSWORD` | `root` / `root` | Identifiants MySQL |
| `DB_NAME` / `DB_PASSWORD` | `test_db` / `root` | Valeurs utilisées par docker-compose (modifiables dans un fichier `.env`) |

Spring Boot lit automatiquement ces variables : elles remplacent les valeurs de `application.properties` sans modifier le code.

Accès : **http://localhost:8089/projet/all** (MySQL est aussi exposé sur le port hôte 3307).

## Commandes manuelles

```bash
cd backend && mvn clean package -DskipTests && cd ..   # 1. produire le .jar
docker build -t gestion-projets-backend:latest backend  # 2. construire l'image
docker images gestion-projets-backend                   # 3. lister les images
docker compose up -d                                    # 4. lancer MySQL + l'application
docker ps                                               # 5. lister les conteneurs
curl http://localhost:8089/projet/all                   # 6. vérifier (réponse : [])
docker logs gestion-projets-app                         # logs de l'application
docker compose down                                     # arrêter
```

## Docker Image ou Docker Container ?

- **Image** : un modèle **figé, en lecture seule**, construit à partir du `Dockerfile`. Elle contient le système de base, Java 17 et le `.jar` de l'application. Elle est stockée sur le disque et se liste avec `docker images`. Une image ne s'exécute pas : c'est comme une **classe** en programmation ou un fichier d'installation.
- **Conteneur** : une **instance en cours d'exécution** d'une image, avec son propre processus, son réseau, ses ports et ses variables d'environnement. Il se crée avec `docker run` ou `docker compose up` et se liste avec `docker ps`. C'est comme un **objet** créé à partir de la classe.
- On peut lancer **plusieurs conteneurs à partir d'une seule image**. Supprimer un conteneur ne supprime pas l'image.
