# Build stage
FROM node:20-alpine AS builder

WORKDIR /app

COPY package.json package-lock.json* ./
RUN npm ci

COPY . .
# Railway/build hosts: pass the same value as service Variables so `next build` can inline NEXT_PUBLIC_*.
ARG NEXT_PUBLIC_API_URL=
ENV NEXT_PUBLIC_API_URL=${NEXT_PUBLIC_API_URL}
# Optional: limit admin story languages (e.g. "ta,en" to cut AI cost while testing). Empty = all languages.
# Keep in sync with the backend's TRANSLATION_SOURCE_LANGUAGE + TRANSLATION_TARGET_LANGUAGES.
ARG NEXT_PUBLIC_ADMIN_STORY_LANGUAGES=
ENV NEXT_PUBLIC_ADMIN_STORY_LANGUAGES=${NEXT_PUBLIC_ADMIN_STORY_LANGUAGES}
RUN npm run build

# Production stage
FROM node:20-alpine AS runner

WORKDIR /app

ENV NODE_ENV=production
ENV NEXT_TELEMETRY_DISABLED=1

RUN addgroup --system --gid 1001 nodejs
RUN adduser --system --uid 1001 nextjs

COPY --from=builder /app/public ./public
COPY --from=builder --chown=nextjs:nodejs /app/.next/standalone ./
COPY --from=builder --chown=nextjs:nodejs /app/.next/static ./.next/static

USER nextjs

EXPOSE 3000

ENV PORT=3000
ENV HOSTNAME="0.0.0.0"

CMD ["node", "server.js"]
