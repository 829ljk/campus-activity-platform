# REST API 说明

除登录注册与公开活动查询外，接口使用 `Authorization: Bearer <token>`。登录或注册返回 `token` 和 `role`（`STUDENT` / `ADMIN`）。令牌由后端随机生成，在内存中保存 12 小时；退出登录或后端重启后失效。注册只能创建学生账号。后端按数据库中的角色校验权限，客户端传入 `X-User-Id` 不再生效。

| 方法 | 路径 | 功能 |
| --- | --- | --- |
| POST | `/api/auth/register` | 注册并返回用户信息 |
| POST | `/api/auth/login` | 登录 |
| POST | `/api/auth/logout` | 注销令牌 |
| GET | `/api/activities` | 搜索、筛选、排序活动 |
| GET | `/api/activities/{id}` | 活动详情并记录最近浏览 |
| POST | `/api/activities/{id}/join` | 报名活动 |
| DELETE | `/api/activities/{id}/join` | 取消报名 |
| GET | `/api/me/activities` | 我的活动 |
| GET | `/api/me/recent` | 最近浏览 |
| GET | `/api/me/recommendations` | 偏好推荐 |
| POST | `/api/ai/recommendations` | 根据学生输入的想法或兴趣，调用 ChatECNU 推荐活动 |
| GET | `/api/users/me` | 读取个人资料 |
| PUT | `/api/users/me` | 保存个人资料 |
| GET | `/api/stats` | 活动与个人统计 |
| GET | `/api/admin/activities` | 管理员查看全部活动及报名人数 |
| POST | `/api/admin/activities` | 管理员发布活动 |
| PUT | `/api/admin/activities/{id}` | 管理员修改活动 |
| DELETE | `/api/admin/activities/{id}` | 管理员删除活动及相关报名、浏览记录 |
| GET | `/api/admin/official-notices` | 获取官网最新候选通知，供管理员核对后手动发布 |

活动列表支持查询参数：`keyword`、`category`、`status`（`upcoming/ongoing/ended`）和 `sort`（`soon/popular/latest`）。

管理员演示账号：`admin / aDMIN@123456`。学生演示账号：`demo / 123456`。这些固定账号仅用于课程演示；对外部署前应修改密码，并考虑持久化会话、完整的登录保护和 HTTPS。

`GET /api/admin/official-notices` 汇总学校主站与多个官方子站的近期活动候选，不会写入数据库。服务端会合并重复标题并过滤已明确结束或发布时间过久的通知；时间、地点仍可能因海报图片或登录保护而缺失，需要管理员核对。管理员确认后，可把 `sourceUrl` 连同活动信息提交至创建接口。来源仅接受 `https://*.ecnu.edu.cn/` 官方页面，或学校官方栏目转发的 `https://mp.weixin.qq.com/s/` 微信原文。带 `sourceUrl` 的活动在学生端显示官方原文链接，“加入我的计划”仅表示本平台的个人收藏，不构成学校官方报名。

`POST /api/ai/recommendations` 仅允许登录学生调用，请求体为：

```json
{ "preference": "我喜欢摄影，也想认识喜欢户外和科技的朋友" }
```

后端只把即将开始且学生尚未加入的活动发给学校 ChatECNU，并再次校验模型返回的活动 ID，随后返回 `provider`、`summary`、`items[].activity`、`items[].reason` 和 `items[].score`。`provider` 为 `CHATECNU` 表示结果来自学校模型；为 `LOCAL` 表示令牌未配置或学校接口不可用，系统已明确降级到本地关键词匹配。每名学生每分钟最多提交 6 次。
