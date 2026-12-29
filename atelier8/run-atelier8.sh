#!/bin/bash
# Atelier 8 - Deploiement Kubernetes (frontend + MySQL + Spring Boot) sur Minikube, WSL Ubuntu
# Usage : curl -fsSL https://raw.githubusercontent.com/aimenbdh/DevOps-AppGestionDesProjets/main/atelier8/run-atelier8.sh -o /tmp/a8.sh && bash /tmp/a8.sh
DH=aimenboudhrioua
O=/tmp/atelier8; mkdir -p $O; chmod 755 $O
t(){ echo; echo "=================== $* ==================="; }
run(){ local f=$1; shift; echo "\$ $*" | tee $O/$f.txt; eval "$@" 2>&1 | tee -a $O/$f.txt; }

t "0. Docker + Minikube"
docker info >/dev/null 2>&1 || { sudo rm -f /var/run/docker.pid; sudo start-jenkins; sleep 5; }
minikube status >/dev/null 2>&1 || minikube start --driver=docker --network=bridge --cpus=2 --memory=2048 --disk-size=20g
kubectl get nodes

t "Code du projet"
cd ~ && rm -rf DevOps-AppGestionDesProjets
git clone -q https://github.com/aimenbdh/DevOps-AppGestionDesProjets.git && cd DevOps-AppGestionDesProjets

t "Etape 1 : namespace devops"
kubectl create namespace devops --dry-run=client -o yaml | kubectl apply -f - >/dev/null
run 01-namespaces "kubectl get namespaces"

t "Etape 2 : Docker Hub"
run 02-login "docker login"

t "Etapes 5-6 : images Docker (frontend multi-stage + backend) et push"
run 03-build-front "docker build -t $DH/frontend:1.0 -f frontend/Dockerfile.k8s frontend 2>&1 | tail -5"
# Image backend : construite par le pipeline Jenkins depuis backend/Dockerfile
docker image inspect gestion-projets-backend:latest >/dev/null 2>&1 || docker pull $DH/gestion-projets-backend:latest
docker image inspect gestion-projets-backend:latest >/dev/null 2>&1 && docker tag gestion-projets-backend:latest $DH/backend:1.0 || docker tag $DH/gestion-projets-backend:latest $DH/backend:1.0
run 04-images "docker images | grep -E 'REPOSITORY|$DH/(frontend|backend) '"
run 05-push "docker push $DH/frontend:1.0 2>&1 | tail -2; docker push $DH/backend:1.0 2>&1 | tail -2"

t "Partie 2A : MySQL (PV, PVC, Deployment, Service)"
run 06-apply-mysql "kubectl apply -f k8s/mysql-deployment.yaml"
kubectl -n devops rollout status deploy/mysql --timeout=300s

t "Partie 2B : Spring Boot (ConfigMap, Secret, Deployment, Service)"
run 07-apply-spring "kubectl apply -f k8s/spring-deployment.yaml"

t "Partie 1 : Frontend (Deployment + Service NodePort)"
run 08-apply-front "kubectl apply -f k8s/frontend-deployment.yaml"
kubectl -n devops rollout status deploy/frontend --timeout=300s
kubectl -n devops rollout status deploy/spring --timeout=420s

t "Verification"
run 09-get-pods "kubectl get pods -n devops -o wide"
run 10-get-svc "kubectl get svc -n devops"
run 11-pv-pvc "kubectl get pv,pvc -n devops; kubectl get configmap,secret -n devops"
run 12-url "timeout 8 minikube service frontend-service -n devops --url; timeout 8 minikube service spring-service -n devops --url"

t "Acces depuis Windows (port-forward 30080 / 30081)"
pkill -f "port-forward.*devops" 2>/dev/null; sleep 1
nohup kubectl port-forward --address 0.0.0.0 -n devops svc/frontend-service 30080:80 > $O/pf-front.log 2>&1 &
nohup kubectl port-forward --address 0.0.0.0 -n devops svc/spring-service 30081:8080 > $O/pf-back.log 2>&1 &
sleep 4
run 13-curl "curl -s -o /dev/null -w 'Frontend http://localhost:30080 -> HTTP %{http_code}\n' http://localhost:30080/; curl -s -w '\n' http://localhost:30081/hello; curl -s -w '\n' http://localhost:30081/projet/all; curl -s -w '\n' http://localhost:30080/api/projet/all"
SP=$(kubectl get pods -n devops -l app=spring -o jsonpath='{.items[0].metadata.name}')
run 14-logs "kubectl logs $SP -n devops | grep -E 'Started|Tomcat started|HikariPool|ERROR' | tail -8"

chmod -R a+r $O
echo; echo "Atelier 8 termine. Frontend : http://localhost:30080  |  Backend : http://localhost:30081/projet/all"
