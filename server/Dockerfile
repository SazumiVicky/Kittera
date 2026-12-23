FROM node:26.15.1-alpine
RUN apk add --no-cache ffmpeg su-exec
WORKDIR /app
ENV NODE_ENV=production
COPY package.json ./
RUN npm install --omit=dev --no-audit --no-fund && npm cache clean --force
COPY src ./src
EXPOSE 3000
CMD ["sh", "-c", "mkdir -p /data && chown -R node:node /data && exec su-exec node node src/index.js"]
