## 这个 PR 做了什么

<!-- 一句话说清改动内容，例如：活动列表支持分页，去掉全表加载 -->

## 为什么要改

<!-- 关联的 Issue，例如 Closes #12；或者说明问题背景 -->

## 怎么验证的

<!-- 写清楚跑了什么、点了哪些页面，方便 Reviewer 复核 -->
- [ ] `cd backend && ./mvnw test` 全绿
- [ ] `cd frontend && npm run build` 无报错
- [ ] 手工验证：<!-- 例如 demo 账号登录 → 首页筛选"科技" → 报名 → 我的活动可见 -->

## 改动类型

- [ ] 新功能（feat）
- [ ] 修复 bug（fix）
- [ ] 重构（refactor）
- [ ] 文档（docs）
- [ ] 测试（test）
- [ ] 构建与依赖（chore）

## 需要 Reviewer 特别关注的地方

<!-- 有争议的设计取舍、性能影响、数据库结构变更，写在这里 -->

## 自查

- [ ] 未提交 `.env`、密码、Token 等敏感信息
- [ ] 未提交 `node_modules/`、`target/`、`backend/data/`
- [ ] 数据库结构有变更时同步更新了 `database/init.sql`
- [ ] 接口有变更时同步更新了 `docs/API.md`