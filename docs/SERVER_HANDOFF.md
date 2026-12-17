# 服务器协作与网站更新说明

这份文档给参与项目开发的同学使用。网站已经部署在天火云的一台 Ubuntu 22.04 服务器上；大家访问同一个后端和 MySQL 数据库，活动与报名记录会共享。

## 访问地址与服务器位置

| 用途 | 地址或位置 |
| --- | --- |
| 网站 | http://103.236.80.60:57465/ |
| GitHub 仓库 | https://github.com/829ljk/campus-activity-platform |
| SSH 登录 | `ssh -p 47426 root@103.236.80.60` |
| 服务商网页控制台 | 天火云 → 实例管理 → `ser379087236715` → VNC |
| 服务器上的代码 | `/opt/campus-activity-platform` |
| 前端网页文件 | `/var/www/html` |
| 后端服务 | `campus-api`（服务器内部 `127.0.0.1:8080`） |
| 数据库 | 本机 MySQL，数据库名 `campus_activity` |

服务商使用 NAT 转发：公网 `47426` 转发到实例内部的 SSH `22` 端口；公网 `57465` 转发到实例内部的 Nginx `80` 端口。不要把 `47426` 当作网页地址，也不要直接对外开放 MySQL `3306` 或后端 `8080`。

## 如何登录服务器

1. 向项目负责人取得服务器登录权限。密码、SSH 私钥和服务商账号信息通过私下安全渠道交接，不要写进 GitHub、Issue、群聊截图或此文档。
2. 在 Windows PowerShell、macOS 终端或 Linux 终端运行：

   ```bash
   ssh -p 47426 root@103.236.80.60
   ```

3. 首次连接时核对并接受主机指纹，然后按负责人提供的方式登录。输入密码时终端不显示字符，属正常现象。
4. 如果 SSH 无法连接，可在天火云实例管理页点击 **VNC**，在系统的 `login:` 处使用 `root` 及服务器登录密码进入。VNC 是直接操作服务器控制台，不需要额外的 SSH 端口转发。

多人协作时，建议负责人给每个人配置独立的 SSH 密钥和账号，以便撤销权限和追踪操作；不要多人长期共用 root 密码。

## 改活动内容与改代码的区别

- **新增、编辑、删除活动**：在网站用管理员账号进入“活动管理”，保存后数据立即写入服务器 MySQL；其他人刷新网页即可看到。无需 SSH、GitHub 提交或重新部署。
- **修改页面、接口、程序逻辑**：先在自己的电脑修改代码，提交到 GitHub 的 `main` 分支（或通过 Pull Request 合并），再到服务器拉取、构建并部署。不要直接在服务器目录里改源码，否则下次拉取可能产生冲突或丢失修改。

## 更新网站代码

先确认 GitHub 上的修改已经进入 `main`。以下命令都在**服务器终端**执行。更新前可运行 `git status --short`；如显示未提交的修改，先查明原因，不要直接覆盖。

### 只改了前端

```bash
cd /opt/campus-activity-platform
git pull --ff-only
cd frontend
npm ci
npm run build
cd ..
bash scripts/deploy-native-ubuntu.sh
```

### 改了后端，或前后端都改了

```bash
cd /opt/campus-activity-platform
git pull --ff-only
cd backend
./mvnw test
./mvnw -DskipTests package
cd ../frontend
npm ci
npm run build
cd ..
bash scripts/deploy-native-ubuntu.sh
```

部署脚本复制前端构建文件、配置 Nginx，并重启 `campus-api`。已有活动、账号和报名数据保存在 MySQL 中，正常更新代码不会清空它们。后端重启会清除内存中的登录会话，用户可能需要重新登录。

如果 `git pull` 偶尔出现 `GnuTLS recv error (-110)`，稍后重试：

```bash
git -c http.version=HTTP/1.1 pull --ff-only
```

**拉取失败时不要继续构建并声称更新成功**；先确认 `git log -1 --oneline` 显示预期提交。不要通过关闭 TLS 证书校验来规避网络错误。

## 检查运行状态

```bash
systemctl is-active mysql nginx campus-api
curl -I http://127.0.0.1/
curl -I http://127.0.0.1/api/activities
```

三个服务应显示 `active`，两个本机 HTTP 请求应返回 `200`。从自己电脑打开网站地址，检查首页、登录和活动列表；页面未变化时按 `Ctrl+F5` 强制刷新。

后端启动失败时查看日志：

```bash
journalctl -u campus-api -n 80 --no-pager
```

网站在服务器本机正常但公网无法打开时，检查天火云的 **NAT 转发**规则：`57465 → 80/TCP` 是否仍存在，以及服务商防火墙是否允许该公网端口。

## 密码与备份

服务器数据库连接信息保存在 `/etc/campus-activity.env`，管理员密码备份保存在 `/root/campus-admin-credentials`。两者都不应上传到 GitHub，也不要把文件内容放进截图。管理员密码可由有权限的维护者在服务器上运行 `bash scripts/set-admin-password.sh` 更换。

重大修改前先在服务器备份数据库：

```bash
mysqldump campus_activity > /root/campus-activity-backup-$(date +%F).sql
```

备份文件也应只通过安全渠道交接。当前网站使用 HTTP；在配置域名和 HTTPS 之前，不要使用与个人其他账号相同的密码。
