# REST API 说明

除登录注册与公开活动查询外，用户接口通过请求头 `X-User-Id` 传递当前用户编号。该方案面向课程演示，生产环境应替换为 Spring Security 与 JWT。

| 方法 | 路径 | 功能 |
| --- | --- | --- |
| POST | `/api/auth/register` | 注册并返回用户信息 |
| POST | `/api/auth/login` | 登录 |
| GET | `/api/activities` | 搜索、筛选、排序活动 |
| GET | `/api/activities/{id}` | 活动详情并记录最近浏览 |
| POST | `/api/activities/{id}/join` | 报名活动 |
| DELETE | `/api/activities/{id}/join` | 取消报名 |
| GET | `/api/me/activities` | 我的活动 |
| GET | `/api/me/recent` | 最近浏览 |
| GET | `/api/me/recommendations` | 偏好推荐 |
| GET | `/api/users/me` | 读取个人资料 |
| PUT | `/api/users/me` | 保存个人资料 |
| GET | `/api/stats` | 活动与个人统计 |

活动列表支持查询参数：`keyword`、`category`、`status`（`upcoming/ongoing/ended`）和 `sort`（`soon/popular/latest`）。

