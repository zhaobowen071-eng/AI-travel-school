# 旅行攻略与 AI 行程规划

输入目的地、天数、预算和同行人数，生成一份按天安排的旅行计划。每一天分上午、下午、晚上三个时段，可以修改景点和活动，保存后导出为 TXT。

下面是两个人去东京玩三天的例子。第一天从浅草寺出发，沿隅田川散步，傍晚到晴空塔看夜景。截图来自本地运行的页面，行程内容使用模拟数据。

![东京三日行程详情，包含每天的安排、费用和出行提示](docs/images/itinerary.png)

<details>
<summary>查看行程填写页</summary>

![填写东京、三天、标准预算和两人出行](docs/images/plan.png)

</details>

## 一份行程怎么保存

以东京三日游为例，浏览器向 `POST /api/trips/generate` 发送以下请求。

```json
{
  "destination": "东京",
  "days": 3,
  "budget": "standard",
  "people": "两人"
}
```

如果模型返回的三天编号是 `1、1、3`，只看数组长度就会漏掉第二天。[行程校验](src/main/java/com/travel/platform/service/impl/AIServiceImpl.java)会检查编号的范围和重复情况，逐天核对三个时段的结构和预估费用。校验失败时，中止本次生成。

[行程服务](src/main/java/com/travel/platform/service/impl/TripServiceImpl.java)先等模型返回，再开启数据库事务。行程主表保存出行偏好和完整 JSON，明细表按天保存安排。如果某天写入失败，整次写入一起回滚。编辑行程时，更新主表和替换明细也在同一个事务中完成。

[数据库初始化脚本](database/init.sql)还收录了 7 个目的地的攻略。浏览攻略直接查询 MySQL，无需调用模型。行程中的花费为估算值，景点开放时间和票价需要出发前另行确认。

## 本地运行

后端使用 Java 11、Servlet 和 JDBC，页面使用 JSP、CSS 和原生 JavaScript。Docker Compose 启动 Tomcat 9 和 MySQL 8.0，构建时自动下载并校验 MySQL 驱动。

在仓库根目录复制配置文件。

```sh
cp .env.example .env
```

编辑 `.env`，填写数据库密码 `MYSQL_ROOT_PASSWORD` 和模型密钥 `DEEPSEEK_API_KEY`。使用支持 BuildKit 的 Docker 和 Compose v2 启动服务。

```sh
docker compose up -d --build
./scripts/smoke-test.sh
```

打开 [本地首页](http://localhost:8080/)。检查脚本会访问首页、攻略和行程列表。点击「生成行程」会调用 DeepSeek，可能产生费用。

当前版本没有账号隔离，能访问服务的人都可以查看和修改行程。请在可信网络内使用，云端部署时按[部署指南](docs/阿里云Linux部署指南.md)限制访问来源。

## 相关代码

- [模型请求](src/main/java/com/travel/platform/ai/DeepSeekClient.java)处理连接超时、读取超时和失败重试。
- [行程读写](src/main/java/com/travel/platform/dao/impl/TripDAOImpl.java)负责分页查询和每日明细的批量写入。
- [文本导出](src/main/java/com/travel/platform/util/TextExportUtil.java)把行程整理成可离线阅读的文本。

行程数据结构的设计参考了 OpenClaw Tour Planner。
