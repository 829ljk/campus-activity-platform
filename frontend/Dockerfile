# 前端镜像：Node 构建静态文件，再交给 nginx 托管
FROM node:20-alpine AS build
WORKDIR /build

COPY package*.json ./
# 国内服务器用镜像源，显著加快依赖下载
RUN npm config set registry https://registry.npmmirror.com && npm ci

COPY . .
RUN npm run build

FROM nginx:1.27-alpine
COPY nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=build /build/dist /usr/share/nginx/html

EXPOSE 80