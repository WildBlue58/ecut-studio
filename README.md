# 东理片场 · ECUT Studio

**从一页剧本到片尾署名，和同学一起拍完一部短片。**

周六下午两点，导演发现合伞的那条录音有风噪。打开《雨停之前》，第二镜上有“需补拍”的标记，左边是集合通告。剪辑交片后，点第 17 秒的审片意见，就能回到伞扣响起的位置。

这是东华理工大学企业级应用开发 SSM 课程的校园短片协作项目。影片、人物和招募均为演示数据。三段 22 秒的静帧样片带中文字幕、无声，用于演示播放、定位和版本管理。

[公开版课程报告与实机截图](docs/东理片场课程报告-公开版.docx) · [界面设计](docs/UX.md) · [系统架构](docs/ARCHITECTURE.md) · [接口与表结构](docs/API.md) · [问题记录](docs/ISSUES.md)

## 本机启动

本次使用 JDK 17、Maven 3.9、Node.js 24、npm 与 Docker Desktop 的 Linux 容器。开启 Docker Desktop，在解压后的项目根目录用 PowerShell 逐行执行。

```powershell
docker compose up -d --wait db
npm --prefix web ci
npm --prefix web run build
mvn "-Dmaven.test.skip=true" package
java "-Dfile.encoding=UTF-8" -cp "target/classes;target/dependency/*" studio.Studio
```

打开 [校园展映](http://127.0.0.1:8080/) 或 [现场收音招募](http://127.0.0.1:8080/#/jobs/1)。Java 进程同时提供页面和 API。前端构建已包含 `vue-tsc --noEmit`，开发时可另开终端执行 `npm --prefix web run dev`。

- MySQL 8.4 只监听本机映射端口 `33306`。库和用户均为 `studio`。首次创建数据卷时按编号执行 [db](db/) 中的 SQL。已有卷会保留数据，不会自动重放脚本。自定义 `DB_PASSWORD` 时需在首次创建和 Java 启动时保持一致。
- 再次运行时，如未改动源码或依赖，只需启动数据库并执行最后一条 Java 命令。按 Ctrl+C 停止应用，`docker compose stop db` 停止数据库。
- 课程演示仅限本机。上传的 MP4 和字幕保存在 `media/`，演示样片位于 [samples](samples/)。迁移已有作品时，数据库与上传目录需一起备份。

## 五分钟演示

演示账号共用本地密码 `studio2026`。同一浏览器的标签页共用登录身份，同时演示两人时用普通窗口和无痕窗口分别登录。

| 身份 | 入口 | 可以现场演示的操作 |
| --- | --- | --- |
| 观众 | 无需登录 | 悬停或聚焦片名，进入《雨停之前》，点分镜对照跳到第 7 秒，点林远查看两部作品与不同职责 |
| 陈夏 · `sound` | 招募 | 选周六下午，申请现场收音，在“我的申请”看录用结果 |
| 林远 · `director` | 我的片场 → 雨停之前 | 左边读剧本，右边修改参考图。到剧组招募录用申请人，修改拍摄通告时勾选新成员 |
| 周舟 · `editor` | 拍摄 → 审片 | 查看第二镜的风噪备注，记录新条次并选用。点击审片意见回到 00:17，用样片和同名 VTT 上传新版 |
| 林远与组员 | 展映与署名 | 组员确认自己的署名。片主先审片，再选版本、核对公开内容并发布。重新发布或撤下会使旧展映链接失效 |

直接邀请已有账号也能组队。组内身份和公开署名分别记录。岗位公开内容不含完整剧本、集合点和审片记录。请在离开剧本工作台前保存场次。

## 可选的分镜建议

手工建镜、拍摄、审片和展映无需模型。要启用选段建议，在 Java 进程环境中设置 `AI_URL`（完整的兼容 Chat Completions 请求地址）、`AI_MODEL` 和 `AI_KEY` 后重启。先保存场次，再选择最多 2000 字，核对接收服务和选段后发送。每条建议可编辑、单独采纳。未配置服务时保留手工入口。

## 项目结构

| 目录 | 内容 |
| --- | --- |
| [web/src](web/src/) | Vue 3 单文件组件、严格 TypeScript、Element Plus 与 Lucide 图标 |
| [src/main/java/studio](src/main/java/studio/) | 嵌入式 Tomcat、Spring 6、Spring MVC、业务服务与 MyBatis 接口 |
| [src/main/resources/mappers](src/main/resources/mappers/) | MyBatis XML 与业务查询 |
| [db](db/) | 16 张表、索引、约束与演示数据 |
| [素材说明](web/public/stills/CREDITS.md) | 演示剧照、东华理工大学主楼连廊照片的作者、出处和许可 |

更多背景见[产品故事](PRODUCT.md)、[术语表](GLOSSARY.md)、[设计决策](docs/adr/0001-film-as-project.md)与[阶段记录](docs/ROADMAP.md)。
