pipeline {
    agent any

    // Declenchement automatique a chaque push GitHub (webhook)
    triggers {
        githubPush()
    }

    // Outils configures dans Administrer Jenkins > Tools
    tools {
        jdk 'JAVA_HOME'
        maven 'M2_HOME'
    }

    environment {
        IMAGE_NAME = 'gestion-projets-backend'
        FRONT_IMAGE = 'gestion-projets-frontend'
        APP_PORT   = '8089'
        FRONT_PORT = '4200'
    }

    options {
        timestamps()
        disableConcurrentBuilds()
    }

    stages {
        stage('Checkout') {
            steps {
                checkout scm
                sh 'git log -1 --oneline'
            }
        }

        stage('Build') {
            steps {
                dir('backend') {
                    sh 'mvn -B clean package -DskipTests'
                }
            }
        }

        stage('Test') {
            steps {
                // Les tests Spring Boot ont besoin de MySQL : on demarre le conteneur MySQL d'abord
                sh 'docker compose up -d --wait mysql'
                dir('backend') {
                    withEnv(['SPRING_DATASOURCE_URL=jdbc:mysql://localhost:3307/test_db?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true',
                             'SPRING_DATASOURCE_USERNAME=root',
                             'SPRING_DATASOURCE_PASSWORD=root']) {
                        sh 'mvn -B test'
                    }
                }
            }
            post {
                always {
                    junit allowEmptyResults: true, testResults: 'backend/target/surefire-reports/*.xml'
                }
            }
        }

        stage('SonarQube') {
            steps {
                dir('backend') {
                    // Analyse de la qualite du code : serveur "SonarQube" + token (credential sonar-token) injectes par Jenkins
                    withSonarQubeEnv('SonarQube') {
                        sh 'mvn -B sonar:sonar -Dsonar.projectKey=AppGestionDesProjets -Dsonar.projectName=AppGestionDesProjets -Dsonar.scanner.skipJreProvisioning=true'
                    }
                }
            }
        }

        stage('Quality Gate') {
            steps {
                // Attend le resultat du Quality Gate (webhook SonarQube -> Jenkins) ; arrete le pipeline s'il echoue
                timeout(time: 5, unit: 'MINUTES') {
                    waitForQualityGate abortPipeline: true
                }
            }
        }

        stage('Docker Build') {
            steps {
                // Image Backend (Spring Boot) + image Frontend (Angular servi par Nginx)
                sh 'docker build -t $IMAGE_NAME:$BUILD_NUMBER -t $IMAGE_NAME:latest backend'
                sh 'docker build -t $FRONT_IMAGE:$BUILD_NUMBER -t $FRONT_IMAGE:latest frontend'
                sh 'docker images | grep gestion-projets'
            }
        }

        stage('Docker Push') {
            steps {
                // Identifiants Docker Hub stockes dans Jenkins Credentials (jamais en clair)
                // Non bloquant : si Docker Hub refuse, l'etape est marquee en echec mais la pipeline continue
                catchError(buildResult: 'SUCCESS', stageResult: 'FAILURE') {
                    withCredentials([usernamePassword(credentialsId: 'dockerhub-credentials',
                                                      usernameVariable: 'DH_USER', passwordVariable: 'DH_TOKEN')]) {
                        sh 'echo "$DH_TOKEN" | docker login -u "$DH_USER" --password-stdin'
                        sh 'docker tag $IMAGE_NAME:latest $DH_USER/$IMAGE_NAME:$BUILD_NUMBER'
                        sh 'docker tag $IMAGE_NAME:latest $DH_USER/$IMAGE_NAME:latest'
                        sh 'docker push $DH_USER/$IMAGE_NAME:$BUILD_NUMBER'
                        sh 'docker push $DH_USER/$IMAGE_NAME:latest'
                        sh 'docker tag $FRONT_IMAGE:latest $DH_USER/$FRONT_IMAGE:$BUILD_NUMBER'
                        sh 'docker tag $FRONT_IMAGE:latest $DH_USER/$FRONT_IMAGE:latest'
                        sh 'docker push $DH_USER/$FRONT_IMAGE:$BUILD_NUMBER'
                        sh 'docker push $DH_USER/$FRONT_IMAGE:latest'
                    }
                }
            }
            post {
                always {
                    sh 'docker logout || true'
                }
            }
        }

        stage('Docker Run') {
            steps {
                sh 'docker compose up -d --no-build --force-recreate'
                sh 'docker ps --filter name=gestion-'
                sh 'docker network ls --filter name=gestion-net'
                sh 'docker volume ls --filter name=mysql_data'
            }
        }

        stage('Verification') {
            steps {
                sh '''
                    for i in $(seq 1 30); do
                      code=$(curl -s -o /dev/null -w "%{http_code}" http://localhost:$APP_PORT/projet/all || true)
                      echo "Tentative $i : HTTP $code"
                      if [ "$code" = "200" ]; then
                        echo "Application OK : http://localhost:$APP_PORT/projet/all"
                        curl -s http://localhost:$APP_PORT/projet/all; echo
                        break
                      fi
                      if [ "$i" = "30" ]; then
                        echo "Le backend ne repond pas :"; docker logs --tail 50 gestion-projets-app; exit 1
                      fi
                      sleep 5
                    done
                    # Frontend (Nginx) + appel API a travers le reseau Docker dedie
                    for i in $(seq 1 12); do
                      f=$(curl -s -o /dev/null -w "%{http_code}" http://localhost:$FRONT_PORT/ || true)
                      a=$(curl -s -o /dev/null -w "%{http_code}" http://localhost:$FRONT_PORT/api/projet/all || true)
                      echo "Frontend : HTTP $f | Frontend -> Backend (/api) : HTTP $a"
                      if [ "$f" = "200" ] && [ "$a" = "200" ]; then
                        echo "Frontend OK : http://localhost:$FRONT_PORT"
                        exit 0
                      fi
                      sleep 5
                    done
                    docker logs --tail 50 gestion-projets-front
                    exit 1
                '''
            }
        }
    }

    post {
        success {
            echo "SUCCESS : Frontend http://localhost:${FRONT_PORT} | Backend http://localhost:${APP_PORT}/projet/all"
        }
        failure {
            echo 'ECHEC : voir les logs des etapes ci-dessus'
        }
    }
}
