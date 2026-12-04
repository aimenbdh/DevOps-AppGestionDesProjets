# ---------- Etape 1 : build Angular ----------
FROM node:22-alpine AS build
WORKDIR /app
COPY package.json package-lock.json ./
RUN npm ci --no-audit --no-fund || npm install --no-audit --no-fund
COPY . .
# Dans Docker, le frontend appelle le backend via le proxy Nginx (/api -> backend:8080)
RUN sed -i 's#http://localhost:8080#/api#g' src/app/services/*.ts \
 && npx ng build --configuration production

# ---------- Etape 2 : serveur Nginx ----------
FROM nginx:1.27-alpine
COPY nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=build /app/dist/frontend/browser /usr/share/nginx/html
EXPOSE 80
