# ============================================================================
# Botica Biofarma - Frontend (React 19 + Vite 8)
# Multi-stage: compila el bundle con Node y lo sirve con Nginx.
# ============================================================================

# ---------- Etapa 1: builder ----------
FROM node:20-alpine AS builder

WORKDIR /app

# Manifiestos primero para cachear la instalacion de dependencias
COPY package*.json ./
RUN if [ -f package-lock.json ]; then npm ci; else npm install; fi

# OJO: httpClient.js usa `import.meta.env.VITE_API_URL || 'http://localhost:8080'`.
# Un valor vacio "" es falsy y activaria ese fallback absoluto (rompe el proxy y CORS).
# Por eso el default es "/": same-origin, axios combina "/" + "/api/v1/..." -> "/api/v1/...".
# En Render Static Site se sobreescribe con la URL absoluta de la API:
#   --build-arg VITE_API_URL=https://api.ejemplo.com
ARG VITE_API_URL="/"
ENV VITE_API_URL=$VITE_API_URL

COPY . .
RUN npm run build

# ---------- Etapa 2: runtime ----------
FROM nginx:alpine

# Configuracion con proxy /api y fallback de React Router
COPY nginx.conf /etc/nginx/conf.d/default.conf

# Bundle estatico generado por Vite
COPY --from=builder /app/dist /usr/share/nginx/html

EXPOSE 80

CMD ["nginx", "-g", "daemon off;"]
