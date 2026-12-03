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
        APP_PORT   = '8089'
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

        stage('Docker Build') {
            steps {
                sh 'docker build -t $IMAGE_NAME:$BUILD_NUMBER -t $IMAGE_NAME:latest backend'
                sh 'docker images $IMAGE_NAME'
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
                        exit 0
                      fi
                      sleep 5
                    done
                    echo "L'application ne repond pas :"
                    docker logs --tail 50 gestion-projets-app
                    exit 1
                '''
            }
        }
    }

    post {
        success {
            echo "SUCCESS : application disponible sur http://localhost:${APP_PORT}/projet/all"
        }
        failure {
            echo 'ECHEC : voir les logs des etapes ci-dessus'
        }
    }
}
