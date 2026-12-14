# 贡献指南

感谢你愿意改进拾光校园。本文档说明怎么参与、代码怎么组织、提交前需要做什么。第一次参与开源协作也可以照着做。

## 一、三种参与方式

**报 Issue**：发现 bug、想到新功能、文档有错，都先开 Issue。Issue 是协作的入口，不是负担。

**提 Pull Request**：Fork 仓库 → 改代码 → 发起 PR。适合所有人，不需要仓库写权限。

**成为协作者**：长期参与的话，可以请维护者把你加成 Collaborator，之后能直接推分支。即使有直推权限，`main` 分支也建议提交 PR、走一次 Review。

## 二、分支与提交

> **当前仓库权限设置**：`main` 允许协作者直接推送，不再强制走 Pull Request，CI 也不再作为合并门槛；但仍禁止强制推送与删除分支。为了不让改动互相覆盖，**强烈建议**仍然按下面的流程走：先同步最新 `main`，在自己分支上改，再开 PR。直接推 `main` 之前务必先 `git pull --rebase`。

### 分支命名

从最新的 `main` 切出，用前缀区分类型：

```text
feature/activity-pagination    新功能
fix/join-race-condition        修 bug
docs/contributing-guide        文档
refactor/repository-jdbc       重构
chore/upgrade-vite             依赖与配置
```

### 提交信息

采用 Conventional Commits，一行标题 + 可选正文。标题用中文写清楚做了什么：

```text
feat: 活动列表支持分页与数据库侧筛选
fix: 报名名额校验加入事务锁，避免超卖
docs: 补充 MySQL 模式的环境变量说明
refactor: 将 ActivityRepository 改为 JdbcTemplate 实现
```

类型前缀：`feat` 新功能、`fix` 修 bug、`docs` 文档、`style` 格式、`refactor` 重构、`test` 测试、`chore` 构建与依赖。

一次提交只做一件事。不要在同一个提交里既改功能又跑格式化。

## 三、本地开发

环境要求、三种启动方式（一键启动 / 手工 / MySQL）见 [README.md](README.md)。

关键约定：

- 免 Docker 模式的 H2 数据在 `backend/data/`，已被 `.gitignore` 排除，**不要提交**。
- `frontend/node_modules/`、`backend/target/` 同样不入库。
- 需要新环境变量时，只改 `.env.example`，不要提交 `.env`。
- 修改数据库结构时，必须同步更新 `database/init.sql`，并在 PR 描述里说明变更。

## 四、代码规范

### 后端

- 保持 `controller → service → repository` 分层。Controller 只做参数接收与转调，业务规则写在 Service。
- 实体（`model`）不进接口返回值，统一用 `dto` 里的 record 转换。
- 业务异常抛 `ApiException` 并指定 HTTP 状态码，由 `GlobalExceptionHandler` 统一转成 `{ "message": "..." }`。
- 方法体正常换行，不要把一条链式调用压成一行——多个人要读的代码，可读性优先于行数。

### 前端

- 页面级组件放 `views/`，可复用组件放 `components/`，命名用 PascalCase。
- 接口调用统一走 `src/api.js` 的 Axios 实例，不要在组件里直接写 `fetch` 或新的 `axios.create`。
- 用户可见的提示统一用 `store.js` 的 `notify()`，不要用 `alert`。
- 新的全局样式追加到 `src/styles.css` 并复用已有的 CSS 变量（`--green`、`--orange`、`--line` 等）。

## 五、提交前自检

PR 之前请本地跑一遍，CI 也会跑同样的两步：

```bash
cd backend && ./mvnw test      # 必须全绿
cd frontend && npm run build   # 必须无报错
```

另外自查：

- [ ] 没有把 `.env`、数据库密码、个人 Token 提交上去
- [ ] 没有残留的 `console.log`、`System.out.println`、调试用 `TODO`
- [ ] 新增/修改的接口同步更新了 `docs/API.md`
- [ ] 界面改动在不同宽度下（手机 375px / 平板 768px / 桌面 1440px）都看过
- [ ] 提交历史是干净的，没有把无关文件混进来

## 六、PR 流程

1. 标题写清楚改了什么，例如 `feat: 活动列表分页`。
2. 描述里回答三件事：**为什么要改**、**怎么改的**、**怎么验证的**（跑了什么命令、点了哪些页面）。
3. 如果解决了某个 Issue，写 `Closes #12`。
4. 等 CI 通过。失败点开日志看，通常是测试或构建报错。
5. 至少一位维护者 Review 后合并，优先 Squash merge 保持 `main` 历史线性。

Review 里提出的修改意见，直接在原分支追加提交即可，不需要关闭重开 PR。

## 七、Issue 规范

- 一个 Issue 只谈一个问题。
- Bug 报告请给出复现步骤、预期结果、实际结果、运行模式（H2 还是 MySQL）以及相关日志。
- 想新增功能，先说清楚使用场景，不用一上来就给完整方案。

## 八、行为准则

参与本项目即表示同意遵守 [CODE_OF_CONDUCT.md](CODE_OF_CONDUCT.md)。技术讨论可以尖锐，对人不可以。