FROM node:22-alpine AS build
WORKDIR /app

COPY package*.json ./
RUN npm ci --legacy-peer-deps

COPY . .

# El prerender necesita hablar con el backend durante el build.
# Pasar una URL accesible desde el build, por ejemplo:
#   docker build --build-arg API_INTERNAL_URL=https://api.tu-dominio.com -t ss-app .
ARG API_INTERNAL_URL=http://backend:8080
ENV API_INTERNAL_URL=$API_INTERNAL_URL

RUN npm run build

FROM node:22-alpine AS runtime
WORKDIR /app

ENV NODE_ENV=production
ENV PORT=4000

COPY package*.json ./
RUN npm ci --omit=dev --legacy-peer-deps

COPY --from=build /app/dist ./dist

EXPOSE 4000

CMD ["node", "dist/ss-app/server/server.mjs"]
