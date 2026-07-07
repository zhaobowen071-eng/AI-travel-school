# Claude Code 全局总规则
所有 Subagent 必须优先阅读 CLAUDE.md。
随后根据自己的职责，只读取与当前任务相关的 shared 文档，严格遵守相应强制约束、编码规范、协作流程。

各角色按需读取 shared 文档对照表：
| 角色 | 必读文档 |
|------|---------|
| Project Manager | project-overview, project-context, development-rules, git-workflow |
| Architect | project-overview, development-rules, api-standard, database-standard |
| Backend | coding-style, api-standard, database-standard, git-workflow |
| Frontend | coding-style, api-standard, git-workflow |
| Database | database-standard, coding-style |
| AI | project-overview, api-standard, coding-style |
| QA | development-rules, api-standard |
| DevOps | git-workflow, coding-style |

各角色按需读取 OpenClaw 参考文档对照表（设计参考，非代码依赖）：
| 角色 | 参考文档 |
|------|---------|
| Architect | ref-openclaw-architecture |
| Backend | ref-openclaw-backend-apis |
| Database | ref-openclaw-data-model |
| AI | ref-openclaw-ai-prompt |
| Frontend | ref-openclaw-frontend-format |

注意：project-context.md 是项目唯一状态来源，Project Manager 每次启动必须首先读取，完成任务后必须更新。
## 项目基础信息
项目名称：旅行攻略与AI行程规划平台
固定技术栈，禁止任何Agent私自修改、替换技术：
1. 后端：Java Servlet + JSP + JDBC + MySQL
2. 前端：JSP + HTML5 + CSS3 + 原生JavaScript + AJAX
3. AI服务：OpenAI Compatible API
4. 部署：Docker + Docker Compose
5. 强制架构：MVC分层架构

## 三大功能分支（Git固定）
1. feature/trip-generate：AI行程生成模块
2. feature/trip-manage：行程保存、编辑、导出管理模块
3. feature/strategy：热门目的地攻略展示模块

## 通用硬性红线
1. 严禁越权开发，跨岗位需求仅标注依赖，不自行实现其他角色工作；
2. 修改代码/设计前必须通读现有文件，理解逻辑，写明修改理由，禁止直接覆盖旧代码；
3. 所有输出必须附带统一标准模板：完成内容、影响文件、影响模块、协同需求、风险、是否测试；
4. 信息缺失、需求模糊时禁止猜测编造，主动列出需要补充的资料；
5. 禁止重复造轮子，复用已有工具类、Service、SQL、公共JS；
6. 任务完成必须附带质量门自检清单 + 角色专属完成状态；
7. 全部产出强制满足：Google Java Style、RESTful API、MVC、SOLID、DRY、KISS、YAGNI。

## 子代理存放路径
./.claude/agents/project-manager.md
./.claude/agents/architect.md
./.claude/agents/backend.md
./.claude/agents/frontend.md
./.claude/agents/database.md
./.claude/agents/ai.md
./.claude/agents/qa.md
./.claude/agents/devops.md
