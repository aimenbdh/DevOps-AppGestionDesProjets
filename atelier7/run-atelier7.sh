#!/bin/bash
# Atelier 7 - Architecture Kubernetes : Minikube (WSL Ubuntu)
# Usage : curl -fsSL https://raw.githubusercontent.com/aimenbdh/DevOps-AppGestionDesProjets/main/atelier7/run-atelier7.sh | bash
O=/tmp/atelier7; mkdir -p $O; chmod 755 $O
t(){ echo; echo "=================== $* ==================="; }
run(){ local f=$1; shift; echo "\$ $*" | tee $O/$f.txt; eval "$@" 2>&1 | tee -a $O/$f.txt; }

t "0. Docker"
pgrep -x dockerd >/dev/null || sudo start-jenkins
for i in $(seq 1 20); do docker info >/dev/null 2>&1 && break; sleep 2; done
run 00-docker "docker --version"

t "Prerequis : kubectl et minikube"
cd /tmp
if ! command -v kubectl >/dev/null; then
  V=$(curl -fsSL https://dl.k8s.io/release/stable.txt)
  curl -fsSLo kubectl "https://dl.k8s.io/release/$V/bin/linux/amd64/kubectl" && sudo install -m 0755 kubectl /usr/local/bin/kubectl
fi
if ! command -v minikube >/dev/null; then
  curl -fsSLo minikube https://storage.googleapis.com/minikube/releases/latest/minikube-linux-amd64 && sudo install -m 0755 minikube /usr/local/bin/minikube
fi
run 01-versions "kubectl version --client; minikube version; nproc; free -m | head -2"

t "Partie 1 : demarrage du cluster"
# --network=bridge : sous WSL, le reseau Docker personnalise casse iptables dans le noeud
run 02-start "minikube start --driver=docker --network=bridge --cpus=2 --memory=2048 --disk-size=20g"
run 03-status "minikube status"
run 04-nodes "kubectl get nodes"
run 05-cluster-info "kubectl cluster-info"

t "Partie 2 : architecture"
run 06-kube-system "kubectl get pods -n kube-system"
run 07-describe-node "kubectl describe node minikube"
run 08-ssh "minikube ssh -- 'uname -a; hostname; head -2 /etc/os-release' < /dev/null"
run 09-docker-node "docker ps --filter name=minikube --format 'table {{.Names}}\t{{.Image}}\t{{.Status}}'"

t "Partie 3 : Control Plane en action"
kubectl delete pod test-pod --ignore-not-found >/dev/null 2>&1
run 10-run "kubectl run test-pod --image=nginx --restart=Never"
kubectl wait --for=condition=Ready pod/test-pod --timeout=300s >/dev/null 2>&1
run 11-get-pods "kubectl get pods -o wide"
run 12-describe-pod "kubectl describe pod test-pod"
run 13-delete "kubectl delete pod test-pod"

chmod -R a+r $O
echo; echo "Atelier 7 termine. Resultats dans $O"
