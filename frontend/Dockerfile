# Build do SPA e entrega por Nginx, que também encaminha /api para a API.
FROM node:24-alpine AS build
WORKDIR /app
COPY frontend/package.json frontend/package-lock.json ./
RUN npm ci --ignore-scripts
COPY frontend/ ./
COPY docs/api/openapi.json /docs/api/openapi.json
RUN sed -i 's#\.\./docs/api/openapi.json#/docs/api/openapi.json#' openapi-ts.config.ts && npm run build

FROM nginx:1.29-alpine
# Pacotes do Alpine com correção de segurança publicada depois da imagem base (Trivy no CI).
RUN apk upgrade --no-cache
COPY frontend/nginx.conf /etc/nginx/conf.d/default.conf
COPY frontend/seguranca.inc /etc/nginx/conf.d/seguranca.inc
COPY --from=build /app/dist /usr/share/nginx/html
EXPOSE 80
