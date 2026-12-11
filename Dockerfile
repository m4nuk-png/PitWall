FROM node:22-alpine
WORKDIR /app
ENV NODE_ENV=production
COPY package*.json ./
RUN npm ci --omit=dev
COPY src ./src
COPY scripts ./scripts
COPY database ./database
USER node
EXPOSE 3000
CMD ["sh", "-c", "node scripts/db-setup.js && node src/server.js"]
