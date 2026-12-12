# Stage 1: install dependencies
FROM node:20-alpine AS deps
WORKDIR /app
COPY package.json ./
RUN npm install

# Stage 2: unit tests (used by the frontend-tests compose service)
FROM deps AS test
COPY index.html vite.config.js ./
COPY src ./src
COPY public ./public
CMD ["npm", "test"]

# Stage 3: production build
FROM test AS build
RUN npm run build

# Stage 4: serve with nginx (also proxies /api to the backend)
FROM nginx:1.27-alpine
COPY nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=build /app/dist /usr/share/nginx/html
EXPOSE 80
