# 拾光校园 · 校园活动发现与个人计划平台

面向高校学生的活动浏览与个人计划平台。用户可以注册登录、搜索筛选校园活动、查看详情、报名或取消报名、管理"我的活动"、维护个人资料，并通过月历、最近浏览和 ChatECNU AI 对话式推荐规划校园生活。

这是一个**开放协作**的项目，欢迎任何人fork 后提交改进。参与方式见 [CONTRIBUTING.md](CONTRIBUTING.md)。

[![CI](https://github.com/829ljk/campus-activity-platform/actions/workflows/ci.yml/badge.svg)](https://github.com/829ljk/campus-activity-platform/actions/workflows/ci.yml)
![Vue](https://img.shields.io/badge/Vue-3.5-42b883?logo=vue.js&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.4-6DB33F?logo=springboot&logoColor=white)
![Java](https://img.shields.io/badge/Java-17-ED8B00?logo=openjdk&logoColor=white)
![MySQL](https://img.shields.io/badge/MySQL-8.4-4479A1?logo=mysql&logoColor=white)
![License](https://img.shields.io/badge/License-MIT-yellow)

---

## 功能一览

| 模块 | 功能 | 对应页面 |
| --- | --- | --- |
| 活动发现 | 关键词搜索（名称/主办方）、类别与状态筛选、时间与热度排序 | 首页 |
| 活动详情 | 简介、主办方、时间地点、报名人数、报名与取消 | 详情页 |
| 用户账户 | 学生注册、学生与管理员登录、随机会话令牌 | 登录注册页 |
| 活动管理 | 管理员发布、修改、删除活动 | 管理员页 |
| 官网候选 | 汇总主站及多个学院、学生部门官方栏目，筛选近期活动后由管理员核对发布 | 管理员页 |
| AI 智能推荐 | 输入想法、兴趣或近期目标，由学校 ChatECNU 从可加入活动中推荐并解释理由 | 首页 |
| 我的活动 | 已报名活动列表、取消报名、空状态提示 | 我的活动 |
| 个人中心 | 资料查看与修改、最近浏览、报名统计 | 个人中心 |
| 扩展视图 | 月历展示活动分布、按报名偏好的兴趣推荐 | 活动日历 |

报名由后端校验活动状态、剩余名额和是否重复报名。同一活动的提交会在本地互斥锁和数据库行锁保护下完成事务，提交成功后前端重新拉取状态，保证首页、详情和"我的活动"三处显示一致。

## 技术栈

| 层次 | 技术 |
| --- | --- |
| 前端 | Vue 3.5、Vue Router 4.5、Axios 1.8、Vite 6.3 |
| 后端 | Java 17、Spring Boot 3.4、Spring MVC、Spring Data JPA、Bean Validation、Jsoup、ChatECNU OpenAI 兼容接口 |
| 数据库 | MySQL 8.4；免 Docker 模式与自动化测试使用 H2 |
| 密码存储 | BCrypt 哈希 |
| 构建 | Maven Wrapper、npm |
| 持续集成 | GitHub Actions（后端测试 + 前端构建） |

## 快速开始

### 前置环境

JDK 17+、Node.js 20+、npm 10+。若使用 MySQL 模式还需 MySQL 8.0+ 或 Docker Desktop。

### 配置 ChatECNU（可选）

登录 [ChatECNU](https://chat.ecnu.edu.cn)，点击左下角头像中的“我的令牌”创建个人令牌，然后把令牌只配置在后端环境变量中：

```powershell
$env:CHATECNU_API_KEY="sk-你的个人令牌"
$env:CHATECNU_MODEL="ecnu-plus"
```

默认调用学校开放接口 `https://chat.ecnu.edu.cn/open/api/v1/chat/completions`。令牌不会下发给浏览器。未配置令牌或学校接口暂时不可用时，系统会明确显示并切换到本地关键词推荐，不会假装是 ChatECNU 的结果。接口格式见[学校授权文档](https://developer.ecnu.edu.cn/vitepress/llm/authorization.html)与[结构化输出文档](https://developer.ecnu.edu.cn/vitepress/llm/api/structuredoutput.html)。

Windows 本地开发也可以把变量写入项目根目录的 `.env.local`，`一键启动.cmd` 会自动读取。该文件已在 `.gitignore` 中排除，不要改成 `.env.example` 或提交到 Git。

### 方式一：Windows 一键启动（无需 Docker，推荐新手）

双击根目录的 `一键启动.cmd`。脚本会依次拉起后端与前端，并自动打开 `http://localhost:5174/`。数据存放在 `backend/data/` 的 H2 文件数据库中，重启后仍保留。

### 方式二：手工启动（跨平台，推荐开发者）

```bash
# 终端 1：后端（H2 本地库，端口 8082）
cd backend
./mvnw spring-boot:run -Dspring-boot.run.profiles=standalone -Dspring-boot.run.arguments=--server.port=8082

# 终端 2：前端（端口 5174）
cd frontend
npm install
BACKEND_PORT=8082 FRONTEND_PORT=5174 npm run dev
```

### 方式三：MySQL 模式（课程要求的正式链路）

Windows 用户可在 Docker Desktop 启动后双击 `一键启动-Docker.cmd`，前端地址为 `http://localhost:5173/`。

手工启动时请同时设置后端数据库端口和前端代理端口：

```bash
docker compose up -d mysql          # MySQL 映射到宿主机 3307
cd backend
SERVER_PORT=8081 DB_URL='jdbc:mysql://localhost:3307/campus_activity?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai&allowPublicKeyRetrieval=true&useSSL=false' ./mvnw spring-boot:run
# 在项目根目录打开另一个终端执行：
cd frontend
BACKEND_PORT=8081 npm run dev
```

也可以使用本机 MySQL：先执行 `mysql -uroot -p < database/init.sql`，再通过 `DB_URL` / `DB_USERNAME` / `DB_PASSWORD` 环境变量覆盖连接配置，配置样例见 `.env.example`。

> 三种模式的端口不同是刻意的：H2 模式 8082/5174，MySQL 模式 8081/5173，默认配置 8080。切换模式前先确认 Vite 代理的 `BACKEND_PORT` 与后端实际端口一致。

## 部署到服务器（多人共用一份数据）

上面三种都是"每个人在自己电脑上跑，各自一份数据"。如果想让所有人访问同一个网址、看到同一份活动和报名记录，需要把系统部署到一台公网服务器：

```bash
cp .env.prod.example .env.prod   # 改密码、PUBLIC_ORIGIN 和 CHATECNU_API_KEY
docker compose -f docker-compose.prod.yml up -d --build
```

架构是 nginx(80) → 后端(8080) → MySQL(3306)，只有网页端口对外。完整步骤、镜像加速、备份、排查见 **[docs/DEPLOY.md](docs/DEPLOY.md)**；已上线服务器的登录方式和协作更新流程见 **[docs/SERVER_HANDOFF.md](docs/SERVER_HANDOFF.md)**。

## 默认账号

| 用户名 | 密码 | 姓名 |
| --- | --- | --- |
| `demo` | `123456` | 演示同学 |
| `admin` | `aDMIN@123456` | 活动管理员 |

账号与十条演示活动由 `backend/.../config/DataInitializer.java` 在数据库为空时自动创建，密码经 BCrypt 哈希后入库。

> 演示数据的时间按首次初始化当天推算。首页默认显示全部状态，可用状态筛选查看即将开始的活动。管理员可以发布新的活动。

管理员登录后在“活动管理”点击“从官网获取”，可读取学校主站“通知公告”“学术文化”，以及研究生院、数据科学学院、经管学院、生态与环境科学学院、法学院和学生工作部的官方候选内容。抓取器会按栏目筛选活动关键词、合并重复标题，并排除已明确结束或发布时间过久的条目；部分页面把时间放在海报图片或登录后正文中，因此仍会保留“待核对”提示。候选不会自动发布，请先打开官方原文核对时间、地点和内容，再带入表单发布。学生端会显示原文链接；“加入我的计划”不等于学校正式报名。

## 项目结构

```text
campus-activity-platform/
├─ backend/                      Spring Boot 后端
│  ├─ src/main/java/com/campus/activity/
│  │  ├─ controller/             接口层：接收请求、参数绑定
│  │  ├─ service/                业务层：报名校验、状态计算、推荐
│  │  ├─ repository/             数据访问层：Spring Data JPA
│  │  ├─ model/                  JPA 实体
│  │  ├─ dto/                    请求与响应记录类型
│  │  ├─ config/                 CORS、密码编码器、演示数据初始化
│  │  └─ exception/              自定义异常与全局异常处理
│  └─ src/test/                  MockMvc 集成测试（H2 内存库）
├─ frontend/                     Vue 3 前端
│  └─ src/
│     ├─ views/                  学生与管理员页面级组件
│     ├─ components/             Navbar、ActivityCard、SearchFilterBar
│     ├─ api.js                  Axios 实例与请求/响应拦截器
│     ├─ store.js                轻量响应式状态与 Toast
│     └─ router.js               路由与登录守卫
├─ database/init.sql             MySQL 建库建表脚本
├─ docs/                         API 说明、测试清单、演示脚本
├─ presentation/                 课堂演示材料
├─ scripts/                      一键启动相关脚本
└─ .github/                     Issue / PR 模板与 CI 工作流
```

## 数据模型

| 表 | 作用 | 关键约束 |
| --- | --- | --- |
| `users` | 账号、角色与个人资料 | 主键 `id`，`username` 唯一 |
| `activities` | 活动信息、名额与可选官网来源链接 | 主键 `id` |
| `user_activity` | 用户报名关系 | `(user_id, activity_id)` 唯一，级联删除 |
| `recent_views` | 最近浏览记录 | `(user_id, activity_id)` 唯一，级联删除 |

## 测试

```bash
cd backend && ./mvnw test     # MockMvc 集成测试，使用 H2 内存库，不影响本地数据
cd frontend && npm run build  # Vue 单文件组件与路由的生产构建
```

手工验收清单见 [docs/TESTING.md](docs/TESTING.md)。CI 会在每个 Pull Request 上自动跑这两步。

## 参与贡献

我们欢迎任何形式的改进：修 bug、补功能、优化界面、完善文档、改进测试。

1. 先读 [CONTRIBUTING.md](CONTRIBUTING.md)，里面有分支规范、提交信息格式和自检清单。
2. 想改什么，先开一个 Issue 说清楚背景，避免多人同时改同一处。
3. Fork → 建分支 → 提交 → 发起 Pull Request，CI 通过并且至少一位维护者 Review 后合并。

首次贡献可以从带 `good first issue` 标签的 Issue 入手。

## 路线图

- [ ] 数据访问层改用 JdbcTemplate 或 MyBatis，与课程要求的"JDBC / MyBatis"对齐
- [ ] 将内存会话升级为可持久化的会话，并完善登录保护
- [ ] 活动列表分页与数据库侧筛选，消除全表加载和 N+1 查询
- [x] 报名名额的并发安全（事务锁与唯一约束）
- [ ] 活动图片本地化，去除对 Unsplash 外链的依赖
- [x] 扩大官网候选栏目覆盖范围，并改善通知时间地点提取
- [ ] 前端状态管理抽离与组件单元测试

## 已知限制

本项目最初作为课程作业原型开发，以下限制是**已知且有意保留**的，修复它们本身就是很好的贡献机会：

- 登录令牌保存在服务端内存，后端重启后需要重新登录；固定演示账号仅供课程环境使用。
- 活动列表一次性加载全部数据在内存中过滤排序，适合演示数据量，不适合真实规模。

详见 [SECURITY.md](SECURITY.md)。

## 许可证

本项目基于 [MIT License](LICENSE) 开源，允许自由使用、修改与分发，保留版权声明即可。

## 致谢

界面演示图片来自 [Unsplash](https://unsplash.com)，字体使用 Noto Sans SC。感谢所有提交 Issue 和 Pull Request 的贡献者。
