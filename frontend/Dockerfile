# Multi-stage Dockerfile for Angular 22 frontend (Express SSR server on :4000 with /api proxy).
# Build from frontend/: docker build -t product-platform-frontend .
FROM node:24-alpine AS build
WORKDIR /app
COPY package.json package-lock.json ./
RUN npm ci
COPY . .
RUN npm run build

FROM node:24-alpine
WORKDIR /app
ENV NODE_ENV=production
ENV PORT=4000
COPY --from=build /app/dist/frontend ./dist/frontend
COPY --from=build /app/package.json ./package.json
USER node
EXPOSE 4000
CMD ["node", "dist/frontend/server/server.mjs"]
