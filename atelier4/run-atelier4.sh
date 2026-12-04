#!/bin/bash
# Atelier 4 - Docker & Livraison Continue : verification complete (WSL Ubuntu)
# Usage : curl -fsSL https://raw.githubusercontent.com/aimenbdh/DevOps-AppGestionDesProjets/main/atelier4/run-atelier4.sh | bash
RAW=https://raw.githubusercontent.com/aimenbdh/DevOps-AppGestionDesProjets/main/atelier4
W=~/atelier4; mkdir -p $W/mon-image $W/ma-stack
t(){ echo; echo "=================== $* ==================="; }
ok(){ echo "  [OK] $*"; }

t "0. Demarrage Docker / Jenkins"
pgrep -x dockerd >/dev/null || sudo start-jenkins
for i in $(seq 1 20); do docker info >/dev/null 2>&1 && break; sleep 2; done
docker info >/dev/null 2>&1 && ok "dockerd repond" || { echo "dockerd ne repond pas : lancer 'sudo start-jenkins'"; exit 1; }

t "1. Environnement Docker"
docker --version; docker compose version
pgrep -a dockerd | head -1 && ok "service docker actif"
id -nG | grep -qw docker && ok "$USER est dans le groupe docker" || { sudo usermod -aG docker $USER; echo "  ajoute au groupe docker (ouvrir un nouveau terminal)"; }
docker images

t "2. Commandes essentielles"
docker run --rm hello-world | head -4
docker run --rm ubuntu cat /etc/os-release | head -2
docker rm -f mon-nginx >/dev/null 2>&1
docker run -d --name mon-nginx -p 8081:80 nginx
sleep 3; curl -s http://localhost:8081 | grep -o "<title>.*</title>" && ok "nginx sur http://localhost:8081"
docker ps; docker stop mon-nginx; docker ps -a | head -5
docker rm mon-nginx; docker images | head -8; docker rmi nginx && ok "image nginx supprimee"

t "3. Dockerfile : mon-image:1.0 (alpine)"
curl -fsSL $RAW/mon-image/script.sh -o $W/mon-image/script.sh
curl -fsSL $RAW/mon-image/Dockerfile -o $W/mon-image/Dockerfile
cat $W/mon-image/Dockerfile
docker build -t mon-image:1.0 $W/mon-image && docker run --rm mon-image:1.0 && ok "mon-image:1.0"

t "4. Docker Compose : MySQL + Adminer"
curl -fsSL $RAW/ma-stack/docker-compose.yml -o $W/ma-stack/docker-compose.yml
cd $W/ma-stack && docker compose up -d
for i in $(seq 1 30); do docker exec mysql-db mysql -udevops -pdevops123 -e "SHOW DATABASES;" 2>/dev/null | grep -q devops_db && break; sleep 3; done
docker exec mysql-db mysql -udevops -pdevops123 -e "SHOW DATABASES;" 2>/dev/null | grep devops_db && ok "MySQL : base devops_db / user devops"
code=$(curl -s -o /dev/null -w "%{http_code}" http://localhost:8082); echo "  Adminer http://localhost:8082 -> HTTP $code"
docker compose ps
echo ">> Ouvrir http://localhost:8082 (Serveur mysql-db / devops / devops123 / devops_db) puis appuyer sur Entree pour arreter la stack"
read -r _ < /dev/tty || true
docker compose down && ok "stack arretee (docker compose down)"

t "5. Travail a faire : Frontend + Backend + MySQL (deploye par Jenkins)"
docker ps --format "table {{.Names}}\t{{.Image}}\t{{.Status}}\t{{.Ports}}" --filter name=gestion-
docker network inspect gestionprojets_gestion-net --format '{{range .Containers}}{{.Name}} {{end}}' 2>/dev/null && ok "reseau dedie gestionprojets_gestion-net"
docker volume ls | grep mysql_data && ok "volume persistant mysql_data"
echo "  Backend  : $(curl -s -o /dev/null -w '%{http_code}' http://localhost:8089/projet/all)  http://localhost:8089/projet/all"
echo "  Frontend : $(curl -s -o /dev/null -w '%{http_code}' http://localhost:4200/)  http://localhost:4200"
echo "  Front->API : $(curl -s -o /dev/null -w '%{http_code}' http://localhost:4200/api/projet/all)  http://localhost:4200/api/projet/all"
docker images | grep -E "gestion-projets|mon-image"
echo; echo "Atelier 4 termine."
