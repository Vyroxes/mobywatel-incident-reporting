FROM node:25-alpine AS build
WORKDIR /build
COPY package.json package-lock.json ./
RUN npm ci
COPY . .
RUN npx expo export --platform web

FROM caddy:2-alpine
COPY --from=build /build/dist /usr/share/caddy
