FROM node:18-alpine AS base

RUN apk add --no-cache libc6-compat

WORKDIR /app

COPY package*.json ./
RUN npm ci

COPY . .

RUN rm -rf .next || true

ENV NEXT_PUBLIC_API_URL=http://localhost:8080
ENV NODE_ENV=production
ENV LOG_LEVEL=debug
ENV NEXT_TELEMETRY_DISABLED=1

RUN NODE_OPTIONS="--max-old-space-size=4096" npm run build

ENV PORT=3001
EXPOSE 3001

HEALTHCHECK --interval=30s --timeout=3s --retries=3 \
  CMD wget -q --spider http://localhost:3001/ || exit 1

CMD ["npm", "start"]