# 东理片场协作约定

这是三人小组提交的 SSM 课程作业，仓库按单人开发流程维护。用简体中文写文档、回复和提交说明。产品里的剧组协作与仓库的开发方式分开。

- 先看[产品目标](PRODUCT.md)和[开发计划](docs/ROADMAP.md)。进入开发后，在用户授权范围内按阶段连续实现、直接提交，常规取舍自行处理，无需逐阶段停下确认。
- 优先采用能完成作业的简单方案。跳过 TDD、SDD 和单独的 spec，不写测试文件，不引入测试框架，不逐次或逐阶段跑测试。
- 全部代码完成后再统一做功能测试。浏览器操作优先使用 `ego-browser`，先阅读技能并运行 `ego-browser skill`。
- 仓库只保留公开版报告。实名报告和课程提交包放在仓库外，提交前检查正文、文件名、截图和文档属性，确保不含成员姓名、学号或班级。

## Agent skills

### Issue tracker

单人开发，按本地阶段计划在 `main` 直接提交。详见 [工作跟踪约定](docs/agents/issue-tracker.md)。

### Domain docs

全仓共用 [GLOSSARY.md](GLOSSARY.md) 和 [docs/adr/](docs/adr/)，按[领域文档约定](docs/agents/domain.md)查阅与更新。
