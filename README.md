<h1 align="center"><img src="web/public/mark.svg" width="34" alt=""> 东理片场 ECUT&nbsp;Studio</h1>

<p align="center"><strong>从一页剧本到片尾署名，一起拍部短片。</strong></p>

<p align="center">
  <a href="pom.xml"><img alt="Java 17" src="https://img.shields.io/badge/Java-17-D54C2A?style=flat-square&amp;logo=openjdk&amp;logoColor=white"></a>
  <a href="pom.xml"><img alt="Spring MVC 6.2" src="https://img.shields.io/badge/Spring_MVC-6.2-498325?style=flat-square&amp;logo=spring&amp;logoColor=white"></a>
  <a href="src/main/resources/mappers"><img alt="MyBatis 3.5" src="https://img.shields.io/badge/MyBatis-3.5-B33938?style=flat-square"></a>
  <a href="db"><img alt="MySQL 8.4" src="https://img.shields.io/badge/MySQL-8.4-176C89?style=flat-square&amp;logo=mysql&amp;logoColor=white"></a>
  <a href="web/package.json"><img alt="Vue 3.5" src="https://img.shields.io/badge/Vue-3.5-168462?style=flat-square&amp;logo=vuedotjs&amp;logoColor=white"></a>
  <a href="web/tsconfig.json"><img alt="TypeScript 5.9" src="https://img.shields.io/badge/TypeScript-5.9-3178C6?style=flat-square&amp;logo=typescript&amp;logoColor=white"></a>
</p>

<p align="center">
  <strong><a href="https://wildblue58.github.io/ecut-studio/">在线体验 ↗</a></strong> ·
  <a href="#片场导览">片场导览</a> ·
  <a href="#技术栈">技术栈</a> ·
  <a href="#快速启动">快速启动</a> ·
  <a href="#五分钟演示">演示</a> ·
  <a href="#项目文档">文档</a>
</p>

![校园展映片单，选中《雨停之前》时显示对应剧照、简介和播放入口](docs/screenshots/screening.jpg)

**东理片场**是一个校园短片协作平台。编剧把一场戏拆成镜头，导演发布招募，同学按空闲时段报名。剪辑师点开一条意见，就能回到对应版本的那一秒。展映后，观众还能沿着片尾署名找到同学的其他作品。

[观看《雨停之前》](https://wildblue58.github.io/ecut-studio/#/watch/3)，点分镜对照跳到第 7 秒，再从导演的作品集进入[剧组招募](https://wildblue58.github.io/ecut-studio/#/jobs/1)。在线版使用虚构数据，样片带中文字幕、无声。登录、报名和剧组协作请[在本地运行完整版](#快速启动)。

## 片场导览

> **《雨停之前》**　教学楼门口，雨停了。小林把伞合上，听见身后有人叫他的名字。他没有回头。

这场戏拆成了三个镜头。第二镜收进了风噪，剧组要找人补录伞扣声。点击下方截图可看大图。

<table>
  <tr>
    <td width="50%" valign="top">
      <a href="docs/screenshots/storyboard.jpg"><img src="docs/screenshots/storyboard.jpg" alt="剧本与三张分镜参考图左右对照，预计总时长 22 秒" width="100%"></a>
      <br><strong>01　剧本与分镜</strong><br>
      左边写戏，右边排镜头。给每一镜记下景别、动作、声音和预计时长。
    </td>
    <td width="50%" valign="top">
      <a href="docs/screenshots/casting.jpg"><img src="docs/screenshots/casting.jpg" alt="广兰校区周六下午的现场收音岗位，剩余一个名额" width="100%"></a>
      <br><strong>02　剧组招募</strong><br>
      按星期和时段筛选岗位。报名前能看校区、器材和名额，入组后才能看集合点。
    </td>
  </tr>
  <tr>
    <td width="50%" valign="top">
      <a href="docs/screenshots/shoot.jpg"><img src="docs/screenshots/shoot.jpg" alt="连廊雨戏补拍通告，第一镜已选用、第二镜需补拍、第三镜未拍" width="100%"></a>
      <br><strong>03　通告与拍摄</strong><br>
      对照通告确认到场，按镜头记条次。第一镜已选用，第二镜需补拍，第三镜还没开拍。
    </td>
    <td width="50%" valign="top">
      <a href="docs/screenshots/review.jpg"><img src="docs/screenshots/review.jpg" alt="视频暂停在第 17 秒，右侧是调整伞扣声的审片意见" width="100%"></a>
      <br><strong>04　按时间码审片</strong><br>
      点 <code>00:17</code>，回到伞扣声需要提前的位置。换一版剪辑，旧意见仍留在原版。
    </td>
  </tr>
  <tr>
    <td width="50%" valign="top">
      <a href="docs/screenshots/studio.jpg"><img src="docs/screenshots/studio.jpg" alt="我的片场展示东华理工大学主楼连廊、下次通告和参与的影片" width="100%"></a>
      <br><strong>05　我的片场</strong><br>
      在自己发起和参与的影片之间切换。点下一次通告，直接进入对应剧组的拍摄清单。
    </td>
    <td width="50%" valign="top">
      <a href="docs/screenshots/portfolio.jpg"><img src="docs/screenshots/portfolio.jpg" alt="林远的两部公开作品和剧组正在招募的岗位" width="100%"></a>
      <br><strong>06　展映与署名</strong><br>
      片主选定审片通过的版本和已确认的署名。观众点开名字，就能看到主创的作品和在招岗位。
    </td>
  </tr>
</table>

### 手机上的片场

<p align="center">
  <a href="docs/screenshots/mobile-screening.png"><img src="docs/screenshots/mobile-screening.png" width="30%" alt="手机端的单列展映片单"></a>
  <a href="docs/screenshots/mobile-watch.png"><img src="docs/screenshots/mobile-watch.png" width="30%" alt="手机端播放《海风来信》并跳转到分镜对应的第 15 秒"></a>
  <a href="docs/screenshots/mobile-casting.png"><img src="docs/screenshots/mobile-casting.png" width="30%" alt="手机端查看场记岗位、工作时间和申请入口"></a>
</p>

<p align="center"><sub>片单 · 分镜对照 · 报名　｜　390 × 844 模拟视口</sub></p>

## 技术栈

浏览器只需访问一个地址。嵌入式 Tomcat 同时提供 Vue 静态页面和 Spring MVC 接口，Docker Compose 负责启动 MySQL。

| 技术与版本 | 主要职责 |
| --- | --- |
| **[前端](web/src)** · Vue 3.5、TypeScript 5.9、Vite 7、Element Plus、Lucide | 分镜编辑、岗位筛选、拍摄进度与播放器联动 |
| **[后端](src/main/java/studio)** · Java 17、Spring 6.2、Spring MVC、Tomcat 10.1 | 会话、影片权限、录用事务与展映发布 |
| **[数据](src/main/resources/mappers)** · MyBatis 3.5、XML 映射、MySQL 8.4 | 用 [16 张表](db) 关联影片、镜头、条次、版本和署名 |
| **[媒体](src/main/java/studio/ReviewMedia.java)** · MP4、WebVTT、HTTP Range | 视频分段读取、字幕加载与时间点跳转 |

<details>
<summary><strong>实现细节</strong>　最后一个名额、重排镜头与撤片后的链接</summary>

- **两人同时申请最后一个名额。** 申请可以并存。片主录用时，[服务层](src/main/java/studio/CrewService.java)在事务中锁定岗位，复核剩余名额和申请状态，再加入剧组并更新人数。
- **第二镜改成第一镜。** [拍摄记录](src/main/resources/mappers/ShootMapper.xml)关联稳定的镜头 ID，排序改变后，之前的补拍备注仍跟着原镜头。
- **展映撤下后。** [公开播放入口](src/main/java/studio/ScreenService.java)随展映一起关闭。剧组保留内部剪辑，观众用原链接访问会收到 `404`。

</details>

### GitHub Pages 演示

安装前端依赖后，在仓库根目录执行 `npm --prefix web run build:pages`。将 `web/dist-pages/` **里面的文件**和空文件 `.nojekyll` 发布到 `gh-pages` 分支根目录。站点使用 `/ecut-studio/` 路径，更新 `main` 后需重新构建并发布。

演示版只读取[公开样例](web/src/preview.ts)、[样片与字幕](samples)和[工作台截图](docs/screenshots)。常规构建仍输出到 `web/dist/`，由本地 Tomcat 提供服务。

## 快速启动

准备 JDK 17、Maven 3.9、Node.js 24、npm 和 Docker Desktop（Linux 容器）。启动 Docker，在 Windows PowerShell 中进入仓库根目录，按顺序运行以下命令。

```powershell
docker compose up -d --wait db
npm --prefix web ci
npm --prefix web run build
mvn "-Dmaven.test.skip=true" package
java "-Dfile.encoding=UTF-8" -cp "target/classes;target/dependency/*" studio.Studio
```

打开 [校园展映](http://127.0.0.1:8080/) 即可看片。首次使用空数据卷时，[初始化脚本](db/07-demo.sql)会载入 3 个演示账号、3 部短片和 3 个岗位。

<details>
<summary><strong>macOS 与 Linux 启动命令、日常开发和数据保存</strong></summary>

macOS 与 Linux 的前四条命令相同。最后一步改用冒号分隔类路径。

```bash
java -Dfile.encoding=UTF-8 -cp 'target/classes:target/dependency/*' studio.Studio
```

- **再次启动**　代码和依赖未变时，只需运行第一条数据库命令和最后一条 Java 命令。按 `Ctrl+C` 停止应用，用 `docker compose stop db` 停止数据库。
- **前端开发**　保持 Java 服务运行，另开终端执行 `npm --prefix web run dev`。生产构建包含 `vue-tsc --noEmit` 类型检查。
- **数据库**　MySQL 监听 `127.0.0.1:33306`，库名和用户名均为 `studio`。自定义 `DB_PASSWORD` 时，首次建库和启动 Java 需使用同一个值。已有数据卷不会自动重放 SQL。
- **媒体文件**　上传上限为 MP4 100 MB、WebVTT 1 MB。上传文件放在 `media/`，本地迁移时与数据库一起备份。随仓库提供的[演示样片](samples)独立保存。

</details>

## 五分钟演示

先以观众身份打开[《雨停之前》](http://127.0.0.1:8080/#/watch/3)，点「分镜对照」跳到第 7 秒，再点主创林远，看看他在两部影片中分别做了什么。

三个本机演示账号共用密码 `studio2026`。要同时演示报名和录用，请用普通窗口和无痕窗口分别登录。

| 角色 | 账号 | 可以试试 |
| --- | --- | --- |
| 陈夏 · 申请人 | `sound` | 打开[现场收音](http://127.0.0.1:8080/#/jobs/1)，申请周六的岗位，再看「我的申请」 |
| 林远 · 导演 | `director` | 进入[剧组招募](http://127.0.0.1:8080/#/film/1/crew)录用陈夏，在「拍摄」里查看第二镜的补拍备注 |
| 周舟 · 剪辑 | `editor` | 进入[审片](http://127.0.0.1:8080/#/film/1/review)，点 `00:17` 定位意见，再上传新版对比 |

> [!NOTE]
> 这是东华理工大学企业级应用开发 SSM 课程作品，供本机演示。人物和招募为虚构数据，三部样片均为 22 秒的无声静帧视频，配有中文字幕。伞扣声是剧本和审片意见里的示例。

<details>
<summary><strong>可选功能</strong>　从剧本选段生成分镜建议</summary>

默认可手工完成全部流程。要启用 AI 建议，在 Java 进程的环境变量里设置 `AI_URL`（兼容 Chat Completions 的完整地址）、`AI_MODEL` 和 `AI_KEY`，然后重启应用。密钥只放在服务端。

保存场次后，选择最多 2,000 字并确认接收服务。系统只发送已确认的选段，建议可逐条修改和采纳。未配置外部模型时仍可手工建镜。

</details>

## 项目文档

| 想了解什么 | 从这里开始 |
| --- | --- |
| 为什么围绕一部影片组织协作 | [产品故事](PRODUCT.md) · [领域术语](GLOSSARY.md) · [设计决策](docs/adr/0001-film-as-project.md) |
| 从展映片单到拍摄工作台 | [界面设计](docs/UX.md) · [系统架构图](docs/ARCHITECTURE.md) · [接口与表结构](docs/API.md) |
| 课程实现与验收记录 | [公开版课程报告（Word）](docs/东理片场课程报告-公开版.docx) · [阶段记录](docs/ROADMAP.md) · [问题与修复](docs/ISSUES.md) |

截图中的东华理工大学主楼连廊由 Cooper Yang 拍摄，按 CC BY-SA 4.0 使用。校园照片与演示剧照的原图、作者和许可见[素材说明](web/public/stills/CREDITS.md)。
