# 旅行攻略与 AI 行程规划平台集成修复与部署设计

## 目标

将三个功能分支的成果完整集成到 `master`，修复已确认的编译、页面路由、参数校验、AI 响应校验和事务错误处理问题，并补齐适用于阿里云 Linux 的一键部署能力及四人协作说明。

## 范围

本次包含：

- 保留 `feature/trip-generate`、`feature/trip-manage`、`feature/strategy` 及其提交历史。
- 将现有合并结果安全落到 `master`，不丢失当前工作区已有的暂存和未跟踪内容。
- 修复集成后的 Java、Servlet、JSP、JavaScript 和 Docker 配置问题。
- 增加服务器初始化与一键部署脚本。
- 增加编译、容器启动、数据库初始化、页面和 API 冒烟验证。
- 单独交付 `docs/团队分工说明.md`，详细写明四名成员的职责、分支、文件边界、接口协作、提交规范和验收项。
- 单独交付 `docs/阿里云Linux部署指南.md`，写明服务器购买配置、安全组、Docker 安装、环境变量、部署、验证、更新、备份、恢复和故障排查。
- 更新项目总结报告和协作文档，使其与实际代码状态一致。

本次不包含：用户登录、付费、地图、天气、PDF/Excel 导出等题目范围之外的增强功能。

## Git 集成设计

当前 `master` 是已有完整合并提交 `bbef67b` 的祖先。优先采用以下流程：

1. 使用 Git stash 临时保护当前已暂存、未暂存和未跟踪内容。
2. 将 `master` 快进到 `bbef67b`，保留三个 feature commit 和三个 merge commit。
3. 恢复 stash，并在发生冲突时只处理本次集成涉及的文件，不覆盖用户已有内容。
4. 将后续修复作为独立提交，便于验收时展示迭代历史。
5. 不自动推送远程仓库；交付时给出推送命令。

## 应用修复设计

### 编译与入口

- 集成 AIService、AIServiceImpl、DeepSeekClient、六个 Servlet 和五个 JSP 页面。
- 确认 `web.xml` 中 Servlet 映射与实际类名、页面入口一致。
- 统一行程列表页为 `trips.jsp`、攻略列表页为 `strategies.jsp`，并同步总结报告。

### 行程业务校验

- 行程列表分页统一限制 `page >= 1`、`1 <= pageSize <= 100`。
- 更新行程时校验 id、目的地、天数、预算、人群信息和每日行程数据。
- 每日行程必须覆盖 `1..durationDays`，天数不能重复，费用不能为负。
- AI 结果必须包含与请求天数一致的有效 `days` 数组；字段异常时不写入数据库并返回可理解的错误。

### 事务处理

- 写入事务提交后不再将“刷新详情失败”包装成“生成/更新失败”。
- 数据库写入失败时回滚，提交成功后返回已知实体；需要刷新时间戳时单独处理。
- 连接关闭逻辑保证即使恢复 auto-commit 失败也会尝试关闭连接。

### 前端与 API

- 页面链接与文件名统一。
- 检查 JSON 请求、错误响应、导出下载和空数据状态。
- 保留现有 HTML 转义，避免将用户或 AI 返回文本直接拼接为未转义 HTML。

## 阿里云 Linux 一键部署设计

新增两个脚本：

- `scripts/aliyun-init.sh`：首次服务器准备，安装 Docker Engine 与 Compose 插件、启动 Docker、配置开机启动，并检查 8080 端口提示。
- `scripts/deploy.sh`：检查 `.env`、构建镜像、启动 MySQL 与 Tomcat、等待健康状态、执行 HTTP 冒烟检查并输出访问地址。

新增独立部署文档 `docs/阿里云Linux部署指南.md`。文档既提供首次部署的完整命令，也提供日常更新的一键命令，并明确阿里云控制台中的安全组设置、数据卷备份与回滚方式。

部署约定：

- 支持 Alibaba Cloud Linux 3、CentOS Stream 9、Rocky Linux 9 和 Ubuntu 22.04/24.04。
- 项目使用 Docker named volume `travel-mysql-data` 持久化数据。
- 安全组只需开放 SSH 22 和应用端口 8080；MySQL 3306 默认不建议公网开放。
- `.env` 由服务器管理员创建，至少包含 `MYSQL_ROOT_PASSWORD` 和 `DEEPSEEK_API_KEY`。
- 部署脚本失败时返回非零状态，并打印容器日志查看命令。

## 四人协作边界

### 成员 A：项目负责人 / 集成、质量与部署

- 维护 `master`、需求清单、接口规范和发布节奏。
- 负责合并审查、冲突处理、测试记录与最终验收。
- 主要维护共享配置、测试脚本、Docker/阿里云部署和项目文档。

### 成员 B：AI 行程生成与后端

- 负责 `feature/trip-generate`。
- 维护 DeepSeek 客户端、Prompt、AI JSON 校验、生成 Servlet 和生成链路测试。
- 负责 API 超时、重试、错误码和敏感配置处理。

### 成员 C：行程管理与数据库

- 负责 `feature/trip-manage`。
- 维护行程 CRUD、事务、JDBC DAO、数据库表、编辑和文本导出。
- 负责 MySQL 初始化、数据一致性及持久化测试。

### 成员 D：攻略与公共前端

- 负责 `feature/strategy` 及公共 JSP/CSS/JS。
- 维护攻略列表/详情、响应式页面、交互和基础可访问性。
- 维护攻略 JSP、公共 CSS/JavaScript、交互和响应式页面。

跨模块修改必须通过代码审查；共享文件由项目负责人协调，避免多人同时改动 `web.xml`、`app.js` 和 `docker-compose.yml`。

以上内容同步形成独立文档 `docs/团队分工说明.md`。每名成员均包含负责需求、主要目录、接口输入输出、分支操作、测试责任、交付物和不得越界修改的共享文件说明，便于课程答辩时展示真实协作过程。

## 验证标准

- `master` 包含三个 feature 分支提交，Git 图可清晰展示分支与合并。
- 所有 Java 源码在 JDK 11 兼容模式下编译通过。
- JavaScript 语法检查和 `web.xml` XML 校验通过。
- `docker compose config` 和 Docker 镜像构建通过。
- MySQL 健康、Tomcat 启动，首页返回 HTTP 200。
- 攻略列表可读取种子数据。
- 在有效 DeepSeek Key 下，生成行程、查询详情、编辑、导出和删除形成完整闭环。
- 数据在 `docker compose down` 后重新启动仍然存在。

## 失败处理与回退

- 集成前的用户工作区内容由 stash 保存，集成完成后恢复。
- 若现有合并提交不能编译，继续在 `master` 上修复，不重写 feature 历史。
- 若 Docker 启动失败，保留容器和数据卷用于排查，不执行 `docker compose down -v`。
- 不使用 `git reset --hard`、强制推送或删除数据库卷。
