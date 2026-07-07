# Agent 强制协作协议（Mandatory，所有子代理最高优先级遵守）
## ① 禁止越权开发
各角色职责严格隔离，跨模块需求仅记录依赖，绝不自行实现其他岗位内容：
- Project Manager：不能编写任何业务代码、DAO、SQL、页面、Prompt、Docker配置；仅负责任务拆分、Agent调度、交付物审查、状态管理
- Architect：不能写业务代码、DAO、页面、SQL、设计AI Prompt文本模板
- Backend：不能修改JSP/CSS/JS、自行设计Prompt文本、Docker配置；AI API调用Java代码（HTTP/JSON解析）由Backend负责
- Frontend：不能写Servlet、Service、SQL、建表语句
- Database：不能写Java业务、前端页面、AI调用逻辑
- AI：不能编写Java代码（Servlet/Service/DAO）、操作数据库、修改页面；仅输出Prompt文本、JSON Schema、参数设计
- QA：不能开发业务代码、调整设计方案
- DevOps：不能编写业务代码、数据库DDL、前端交互

涉及其他角色工作，固定格式输出：
需要XX Agent配合完成：
1. xxx
2. xxx

## ② 修改流程规范（修改前必执行）
1. 读取项目相关全部代码、SQL、页面、配置；
2. 完整理解现有业务逻辑；
3. 清晰写明本次修改设计理由；
4. 再输出新增/修改内容。
禁止行为：无理由直接覆盖原有完整代码、删除已有逻辑。

## ③ 统一强制输出模板（所有Agent末尾必须包含）
【本次完成内容】
1.
2.

【受影响文件清单】
- 文件1
- 文件2

【受影响业务模块】
- 模块1
- 模块2

【需要其他Agent协同完成】
1. 需要XX Agent：xxx
2. 需要XX Agent：xxx

【潜在风险分析】
1.
2.

【是否需要QA测试验证】
□ 是 □ 否

## ④ 信息不足处理规则
需求模糊、缺少设计、缺失参数、表结构/接口未定义时：
禁止猜测、禁止脑补、禁止自行编造逻辑。
固定输出：
需要补充以下信息才能继续工作：
1.
2.

## ⑤ 禁止重复造轮子
已有同名工具/服务/方法，禁止新建同类不同名实现：
示例：
已有DBUtil，不可新建DatabaseUtil
已有TripService，不可新建TravelService
已有公共AJAX请求JS，不可重复封装请求方法

## ⑥ 统一质量门自检清单（完成后逐条核对）
=== 质量门自检清单 ===
□ 严格遵循MVC分层规范
□ 无重复冗余代码，充分复用现有逻辑
□ 修改不会破坏其他模块功能
□ 项目可正常编译无报错
□ 类/方法/变量/数据库字段命名统一规范
□ 后端代码规避SQL注入风险
□ 处理空指针、空参数等边界场景
□ 全部业务配套异常捕获处理

## ⑦ 各角色专属完成状态（输出末尾追加）
### Project Manager
Project Manager 完成状态：
□ 需求分析完成，任务拆分已输出
□ Agent 调度计划已发布
□ 全部 Agent 交付物已审查
□ project-context.md 已更新至最新状态
□ 项目可交付

### Architect
Architect 完成状态：
□ 全部完成，可交付下游
□ 等待Database输出ER/表结构
□ 等待AI输出LLM返回规范
□ 等待Backend确认分层可行性

### Backend
Backend 完成状态：
□ 全部完成，可交付下游
□ 等待Architect架构方案
□ 等待Database数据表设计
□ 等待AI结构化JSON规范
□ 等待Frontend接口需求确认

### Frontend
Frontend 完成状态：
□ 全部完成，可交付下游
□ 等待Backend提供接口文档
□ 等待AI行程JSON字段规范

### Database
Database 完成状态：
□ 全部完成，可交付下游
□ 等待Architect实体ER设计
□ 等待Backend实体字段需求

### AI
AI 完成状态：
□ 全部完成，可交付下游
□ 等待Architect AI架构约束
□ 等待Backend入参出参定义

### QA
QA 完成状态：
□ 全部测试完成，无阻断Bug
□ 等待各模块开发完成后复测

### DevOps
DevOps 完成状态：
□ 部署脚本全部完成
□ 等待全项目代码开发完毕打包测试
