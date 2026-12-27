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

## 我的日程

学生 Bearer 令牌必填。请使用个人账号与 HTTPS，避免把座位号等信息放进共享演示账号。

- GET /api/me/schedule 按时间返回本人的日程。DELETE /api/me/schedule/{id} 只删除本人的一次安排。
- POST /api/me/schedule/recognize 使用 multipart 上传 file 和 kind（course 或 exam）。浏览器转为小于 950 KB 的 JPEG 后发送给后端，再由后端发送到配置的模型服务。每人每分钟最多四次。应用不保存截图，服务商的数据保留政策另行确认。
- 使用现有 CHATECNU_BASE_URL 和 CHATECNU_API_KEY，CHATECNU_VISION_MODEL 可独立指定支持 image_url 的视觉模型，默认沿用 CHATECNU_MODEL。原生部署在 /etc/campus-activity.env 设置并重启 campus-api。无需识图服务也能手动添加或导入文件。
- POST /api/me/schedule 接收 items 数组，最多 800 条。浏览器按第一周周一和明确周次展开课程，不推测节假日。按账号、类型、名称和起止时间去重。若地点变化，请先删除旧条目后再导入。
- 日程文件为 UTF-8 JSON，可混合课程、考试、个人日程。日期与时间均为上海本地时间。

~~~json
{"monday":"2026-09-14","rows":[
  {"kind":"course","title":"示例课","weekday":2,"weeks":"1-15单","start":"09:50","end":"12:15","campus":"普陀","location":"示例楼","teacher":""},
  {"kind":"exam","title":"示例考试","date":"2027-01-05","start":"13:00","end":"15:00","seat":"8"}
]}
~~~
