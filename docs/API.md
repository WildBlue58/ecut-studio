# 接口与表结构索引

所有请求以 `/api` 开头。下表用 `F` 代表 `/films/{filmId}`，`C` 代表 `F/cuts/{cutId}`。路径中的编号是数据库主键。浏览器同源传递 `STUDIOSESSION`。POST 额外携带 `X-Studio`，值为当页登录用户编号，未登录填 `0`。该值仅用于发现身份变化，授权以服务端会话和影片关系为准。

除上传以外，提交对象使用 JSON。成功返回 JSON 或空响应，常见业务错误包含 `message`。400 表示参数或业务状态不符，401 表示未登录或会话身份变化，403 表示无权限，404 表示作品或媒体不可用，409 表示记录重复。媒体支持 HTTP Range。

## 账号与建片

| 方法与路径 | 请求数据 | 成功返回 |
| --- | --- | --- |
| GET /me | 无 | 当前用户 id、username、name、bio，未登录为空 |
| POST /register、/login | username、password，注册另传 name | 当前用户及会话 |
| POST /logout | 空对象 | 空 |
| POST /profile | name、bio | 更新后的用户 |
| GET /films | 无 | films、invitations |
| GET F | 组员 | 影片和片主信息 |
| POST /films | title、synopsis、cover | 含 id 的影片 |
| POST F/invite | 片主传 username | 空 |
| POST /invitations/{filmId} | 受邀者传 accept 布尔值 | 空 |

## 剧本与分镜

仅限剧组。修改已有记录时传原 id 和 revision。封面及参考图键包括 rain、night、sea、campus，参考图可留空。

| 方法与路径 | 请求数据 | 成功返回 |
| --- | --- | --- |
| GET F/story | 无 | scenes、shots、aiDestination |
| POST F/story/scene | title、script，编辑时加 id、revision | 本片场次数组 |
| POST F/story/shot | sceneId、frame，编辑时加 id、revision，采纳建议附 sourceRevision | 本片镜头数组 |
| POST F/story/swap | 相邻的 first、second 编号，镜头调序另加 sceneId | 调序后的场次或镜头数组 |
| POST F/story/suggest | sceneId、revision、excerpt、destination、confirmed | 候选镜头数组，不自动保存 |

frame 包含 description、framing、sound、seconds 和可选 still。seconds 为预计秒数。suggest 仅发送创作者确认的剧本选段，保存时复核原场次版本。

## 招募和拍摄

| 方法与路径 | 请求数据 | 成功返回 |
| --- | --- | --- |
| GET /jobs | 公开 | 在招岗位，manageFilmId 只对对应片主有值 |
| GET /jobs/mine | 登录用户 | 本人申请及状态，已录用项给出 filmId |
| GET F/crew | 组员 | members、jobs、pending，待处理申请仅片主可见 |
| POST F/jobs | 片主传 filmTitle、roleName、capacity、campus、weekday、startTime、endTime、equipment、description、cover | true |
| POST /jobs/{jobId}/apply | availability、可选 note | true |
| POST /jobs/{jobId}/applications/{applicationId} | 片主传 status，取 accepted 或 rejected | true |
| GET /next-call | 登录用户 | 本人最近待到场通告，含 callId、filmId，无通告时为空对象 |
| GET F/shoot | 组员 | calls、attendees、members、shots、takes |
| POST F/shoot/calls | 片主传 title、startAt、location、sceneInfo、note、userIds，修改加 id、revision | id |
| POST F/shoot/calls/{callId}/confirm | 到场人传最新安排的 version | ok |
| POST F/shoot/shots/{shotId}/takes | note、chosen | takeNo |
| POST F/shoot/shots/{shotId}/choice | takeNo，传 0 取消选用并标记补拍 | ok |

岗位时段用同日的 `HH:mm`。通告时间示例为 `2026-12-31T16:00`。修改时间或地点会更新安排版本，旧确认不再有效。

## 审片、署名与展映

| 方法与路径 | 请求数据 | 成功返回 |
| --- | --- | --- |
| GET F/cuts | 组员 | cuts、notes |
| POST F/cuts | multipart 表单，video 为 MP4，最大 100 MB，caption 为可选 UTF-8 WebVTT，最大 1 MB | 更新后的 cuts、notes |
| POST C/notes | timeMs、content | cuts、notes |
| POST C/notes/{noteId} | resolved 布尔值 | cuts、notes |
| POST C/approve | 片主传空对象 | cuts、notes |
| GET C/video、C/caption | 组员 | MP4 或 VTT |
| GET F/screen | 组员 | team、approved、live |
| POST F/credit | 本人传 name、duties、confirmed | 空 |
| POST F/publish | 片主传 cutId、introduction、aiNote、frameText、atSecond、signatures | 展映编号 |
| POST F/withdraw | 片主传空对象 | 空 |
| GET /shows | 公开 | 片单，片长 durationMs 以毫秒计 |
| GET /shows/{id} | 展映编号 | 当前作品详情与 credits |
| GET /shows/{id}/video、/shows/{id}/caption | 展映编号 | 仅当前展映选用的视频或字幕 |
| GET /authors/{id} | 创作者编号 | films、jobs |

signatures 为选入的 userId、revision 对象数组。公开分镜定位 atSecond 用整秒，审片意见 timeMs 用毫秒，两者均须小于对应版本的片长。

## 数据库定义

按脚本原文查看全部字段、类型、索引与外键。空库执行顺序如下。

| 脚本 | 表及用途 |
| --- | --- |
| [01](../db/01-studio.sql) | users 账号、films 影片、members 成员、invitations 邀请 |
| [02](../db/02-story.sql) | scenes 场次、shots 镜头 |
| [03](../db/03-crew.sql) | crew_jobs 岗位、crew_applications 申请 |
| [04](../db/04-shoot.sql) | shoot_calls 通告、shoot_attendees 出席、shoot_takes 条次 |
| [05](../db/05-review.sql) | cuts 剪辑版本、review_notes 时间点意见 |
| [06](../db/06-screen.sql) | credits 个人署名、screenings 展映、billing 选入署名及修订号 |
| [07](../db/07-demo.sql) | 演示用户、影片、剧组和工作台数据 |
