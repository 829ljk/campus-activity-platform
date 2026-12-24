# 部署到服务器（多人共用一份数据）

本文档说明如何把这套系统部署到一台公网服务器，让所有人访问同一个网址、读写同一个数据库。完成后不再需要每个人在自己电脑上跑项目。

## 一、部署后的结构

```text
浏览器 ──> 服务器 80 端口（nginx 容器）
              ├── /        前端静态文件
              └── /api/    转发到 backend 容器 8080
                              └── mysql 容器 3306（仅内网，不对外）
```

三者通过 Docker 内部网络互通。只有 80 端口对外开放，数据库没有任何公网暴露面。

浏览器只访问同一个域名，所以不存在跨域问题，`CORS_ORIGIN` 只是兜底配置。

## 二、服务器要求

| 项目 | 最低配置 | 说明 |
| --- | --- | --- |
| 配置 | 2 核 2G | 同时跑 MySQL + Spring Boot + nginx，1G 内存容易 OOM |
| 系统 | Ubuntu 22.04 / 24.04 | 其他发行版步骤类似 |
| 磁盘 | 20G | 镜像和数据库占用约 5G |
| 带宽 | 1M 够用 | 教学项目访问量很小 |
| 网络 | 有公网 IP | 云厂商的"弹性公网 IP"即可 |

学生可以关注阿里云、腾讯云的学生机，通常有较大折扣。**如果没有余量，1核2G 也能跑，但建议先只启动后端和数据库，或者把 MySQL 的内存参数调小。**

## 三、步骤

### 已安装本机 MySQL、Java、Node.js 和 nginx 的 Ubuntu 服务器

如果已经按本机方式完成构建，并在 `/etc/campus-activity.env` 保存了数据库配置，可运行 `scripts/deploy-native-ubuntu.sh`。启用 AI 推荐时，在该文件追加 `CHATECNU_API_KEY=sk-...`、`CHATECNU_MODEL=ecnu-plus`。脚本会设置 systemd 后端服务、nginx 的静态页面和 `/api/` 转发，并将公开的默认管理员密码更换为随机密码。新密码仅保存在服务器的 `/root/campus-admin-credentials`，不要截图或上传该文件。此前生成的前端文件位于 `frontend/dist/`，后端 jar 位于 `backend/target/`。

```bash
cd /opt/campus-activity-platform
git pull --ff-only
bash scripts/deploy-native-ubuntu.sh
systemctl is-active campus-api nginx
curl -I http://127.0.0.1/api/activities
```

脚本适用于新安装的单站点服务器，会替换 nginx 默认站点。公网访问还需要服务商将 80 端口转发到该实例，并允许入站流量。

如需把自动生成的管理员密码改成自己记得住的密码，在服务器控制台运行 `bash scripts/set-admin-password.sh`。命令会交互输入两次密码，不会在屏幕显示密码；至少使用 12 位，避免复用其他网站密码。无需重新构建或重启后端。

### 1. 安装 Docker

用 root 或 sudo 执行：

```bash
curl -fsSL https://get.docker.com | bash
systemctl enable --now docker
docker --version
docker compose version
```

### 2. 配置镜像加速（国内服务器必做）

国内服务器直连 Docker Hub 经常超时。编辑 `/etc/docker/daemon.json`：

```json
{
  "registry-mirrors": [
    "https://docker.1ms.run",
    "https://docker.xuanyuan.me"
  ]
}
```

然后重启：

```bash
systemctl restart docker
```

> 镜像加速地址会随时间失效，如果拉取仍然失败，搜索"docker 镜像加速 可用地址"换一个。

### 3. 获取代码

服务器能访问 GitHub 时，直接克隆：

```bash
cd /opt
git clone https://github.com/829ljk/campus-activity-platform.git
cd campus-activity-platform
```

服务器连不上 GitHub 时，在自己电脑上传：

```powershell
# 在 Windows 本地执行，先打包（排除 node_modules 等大目录）
cd C:\Users\LJK\Desktop
git clone campus-activity-platform campus-deploy
cd campus-deploy
git archive -o ..\campus-deploy.zip HEAD
```

然后把 `campus-deploy.zip` 用 scp 或宝塔面板上传到服务器 `/opt`，执行 `unzip campus-deploy.zip -d campus-activity-platform`。

### 4. 配置环境变量

```bash
cd /opt/campus-activity-platform
cp .env.prod.example .env.prod
nano .env.prod
```

必须改的三项：

```ini
MYSQL_ROOT_PASSWORD=一串随机强密码
DB_PASSWORD=另一串随机强密码
PUBLIC_ORIGIN=http://你的服务器公网IP
```

启用 ChatECNU AI 推荐时，登录 `https://chat.ecnu.edu.cn`，从左下角头像的“我的令牌”获取令牌，并写入同一个 `.env.prod`：

```ini
CHATECNU_API_KEY=sk-你的个人令牌
CHATECNU_MODEL=ecnu-plus
```

令牌只在后端使用，不会发送到浏览器。未填写令牌时 AI 区域仍会提供本地关键词匹配，并明确标记为本地降级。

生成随机密码：

```bash
openssl rand -base64 24
```

> `.env.prod` 已在 `.gitignore` 中排除，不会被提交。

### 5. 放行端口

云厂商控制台的**安全组**里添加入站规则：

| 端口 | 协议 | 来源 |
| --- | --- | --- |
| 80 | TCP | 0.0.0.0/0 |
| 22 | TCP | 你的 IP（SSH 用） |

如果服务器开了 ufw：

```bash
ufw allow 80/tcp
ufw allow 22/tcp
```

### 6. 构建并启动

```bash
docker compose -f docker-compose.prod.yml up -d --build
```

首次构建要下载 Maven、npm 依赖，大约 5 到 10 分钟。查看进度：

```bash
docker compose -f docker-compose.prod.yml logs -f backend
```

看到 `Started CampusActivityApplication` 表示启动成功。按 `Ctrl+C` 退出日志查看，不影响容器运行。

### 7. 验证

```bash
# 三个容器都应处于 healthy / running
docker compose -f docker-compose.prod.yml ps

# 后端接口应该有返回
curl http://localhost/api/activities

# 页面应该能打开
curl -I http://localhost
```

浏览器访问 `http://你的公网IP`，用 `demo / 123456` 登录。管理员账号是 `admin / aDMIN@123456`，登录后能进管理端。

## 四、常用运维命令

```bash
cd /opt/campus-activity-platform

# 查看状态
docker compose -f docker-compose.prod.yml ps

# 看后端日志
docker compose -f docker-compose.prod.yml logs -f backend

# 重启后端（改代码后）
docker compose -f docker-compose.prod.yml up -d --build backend

# 停止全部（数据保留）
docker compose -f docker-compose.prod.yml down

# 停止并删除数据（谨慎，数据库会清空）
docker compose -f docker-compose.prod.yml down -v
```

### 更新代码后重新部署

```bash
cd /opt/campus-activity-platform
git pull
docker compose -f docker-compose.prod.yml up -d --build
```

只有改动涉及的服务会重建。数据在 `mysql-data` 卷里，重建不影响。

### 备份数据库

```bash
docker exec campus-activity-mysql-1 \
  mysqldump -uroot -p"$MYSQL_ROOT_PASSWORD" campus_activity > backup-$(date +%F).sql
```

恢复：

```bash
docker exec -i campus-activity-mysql-1 \
  mysql -uroot -p"$MYSQL_ROOT_PASSWORD" campus_activity < backup-2026-01-01.sql
```

## 五、必须知道的限制

**1. 后端重启会让所有人登出。**
`SessionService` 把登录 token 存在内存的 `ConcurrentHashMap` 里，进程一重启就清空。小时级重启没影响，但如果你频繁重启后端，用户会反复掉线。

**2. 只能跑一个后端实例。**
同样是内存存储的原因，开两个实例会导致用户随机掉线。要扩容必须先把 session 改存到 Redis 或数据库。

**3. 活动图片是外链。**
数据里的图片指向 Unsplash 的在线地址。国内网络加载可能很慢甚至失败，卡片会显示空白。彻底解决要把图片下载到本地、改成本地路径，见 README 路线图。

**4. 用域名必须备案。**
国内服务器用 IP 直接访问不需要备案；用域名对外提供 Web 服务需要 ICP 备案，否则会被拦截。

**5. 默认密码要改。**
`demo / 123456` 和 `admin / aDMIN@123456` 是公开在 README 里的，部署到公网后任何人都能登进管理端。至少要在部署后立刻改掉 admin 的密码，或者删掉这个演示账号。

## 六、加 HTTPS（可选）

有域名并且备案后，用 certbot 自动签发：

```bash
apt install -y certbot
docker stop campus-activity-frontend-1
certbot certonly --standalone -d your-domain.com
```

然后把证书挂载进 nginx 容器并改 `nginx.conf` 监听 443。这一步对初次部署不是必需的，先用 HTTP 把功能跑通更稳。

## 七、排查

| 现象 | 原因 | 处理 |
| --- | --- | --- |
| 页面打不开，`curl localhost` 有响应 | 安全组没放行 80 | 云控制台添加入站规则 |
| 后端容器反复重启 | MySQL 没就绪或密码不匹配 | 查 `logs mysql`，确认 `.env.prod` 密码一致 |
| 页面打开但没数据、接口 502 | 后端启动失败 | 查 `logs backend`，常见是数据库连接不上 |
| 构建卡住或拉取镜像失败 | Docker Hub 不可达 | 配置镜像加速后重试 |
| 报名/登录后刷新就掉线 | 后端重启过 | 重新登录，属于已知限制 |
