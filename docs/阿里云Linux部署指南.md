# 旅行攻略与 AI 行程规划平台——阿里云 Linux 部署指南

当前版本没有登录和用户隔离，访问者可以修改行程并消耗模型额度。请限制访问来源。

## 一、推荐服务器配置

- 云服务器：阿里云 ECS。
- 操作系统：Alibaba Cloud Linux 3（x86_64）。
- 最低配置：2 vCPU、2 GiB 内存、40 GiB ESSD；建议 2 vCPU、4 GiB 内存。
- 网络：分配公网 IPv4 地址。
- 应用端口：默认 `8080`。
- 数据库：MySQL 仅供 Docker 内部和服务器本机访问，不开放公网 3306。

官方参考：[阿里云 ECS 安装 Docker 与 Docker Compose](https://help.aliyun.com/zh/ecs/user-guide/install-and-use-docker)、[Docker Engine CentOS 安装说明](https://docs.docker.com/engine/install/centos/)、[Docker Compose 插件安装说明](https://docs.docker.com/compose/install/linux/)。

## 二、配置安全组

在阿里云控制台进入“ECS → 实例 → 安全组”，添加入方向规则：

| 端口 | 协议 | 授权对象 | 用途 |
|---|---|---|---|
| 22 | TCP | 建议填写管理员当前公网 IP `/32` | SSH 管理 |
| 8080 | TCP | 仅允许演示设备的公网 IP `/32` | Web 应用 |

不要添加 3306 公网入方向规则。项目已将 MySQL 端口绑定到 `127.0.0.1`。

## 三、上传项目

### 方式一：从 Git 仓库拉取

```bash
ssh root@你的ECS公网IP
mkdir -p /opt/apps
cd /opt/apps
git clone <你的Git仓库地址> travel-platform
cd travel-platform
```

如果仓库是私有仓库，请使用 SSH Deploy Key 或个人访问令牌，不要把账号密码写进脚本。

### 方式二：从本地上传

在本地项目目录执行：

```bash
scp -r ./ root@你的ECS公网IP:/opt/apps/travel-platform/
```

## 四、首次初始化服务器

```bash
cd /opt/apps/travel-platform
chmod +x scripts/*.sh docker-entrypoint.sh
sudo APP_PORT=8080 ./scripts/aliyun-init.sh
```

脚本会完成以下操作：

1. 识别 Alibaba Cloud Linux 3、Rocky/CentOS/RHEL 或 Ubuntu。
2. 安装 Docker Engine、Buildx 和 Compose 插件。
3. 启动 Docker，并设置开机自启。
4. 将当前登录用户加入 docker 用户组。
5. 如果启用了 firewalld，则开放本机 8080 端口。

首次加入 docker 组后建议退出并重新登录 SSH。若不重新登录，部署脚本会自动尝试使用 `sudo docker`。

## 五、配置环境变量

```bash
cd /opt/apps/travel-platform
cp .env.example .env
chmod 600 .env
vi .env
```

至少填写：

```dotenv
DEEPSEEK_API_KEY=请替换为你的DeepSeek密钥
MYSQL_ROOT_PASSWORD=请设置至少16位随机强密码
```

可选配置：

```dotenv
TOMCAT_PORT=8080
MYSQL_PORT=3306
MYSQL_BIND_ADDRESS=127.0.0.1
DEEPSEEK_MODEL=deepseek-chat
DEEPSEEK_CONNECT_TIMEOUT=10000
DEEPSEEK_READ_TIMEOUT=60000
DEEPSEEK_MAX_RETRIES=3
```

`.env` 已被 Git 和 Docker 构建上下文忽略。不要将真实密钥提交到仓库，也截图前请遮挡密钥。

## 六、一键部署

环境变量填写完成后执行：

```bash
cd /opt/apps/travel-platform
./scripts/deploy.sh
```

这一个命令会自动：

1. 校验 `.env` 中的必要配置。
2. 校验 Docker Compose 配置。
3. 构建 Java/Tomcat 镜像。
4. 启动 MySQL 和 Tomcat。
5. 等待服务启动。
6. 检查首页、攻略 API 和行程列表 API。
7. 输出访问地址和日志命令。

成功后访问：

```text
http://你的ECS公网IP:8080/
```

## 七、部署后验证

```bash
docker compose ps
docker compose logs --tail=100 tomcat
curl -I http://127.0.0.1:8080/
curl 'http://127.0.0.1:8080/api/strategies?page=1&pageSize=1'
```

然后在浏览器按顺序验证：

1. 首页能正常打开。
2. 攻略列表能显示数据库种子数据。
3. 使用真实 DeepSeek Key 生成一条行程。
4. 在“我的行程”查看、编辑并保存。
5. 导出 TXT，确认中文没有乱码。
6. 删除测试行程。

## 八、日常更新

```bash
cd /opt/apps/travel-platform
git pull --ff-only origin master
./scripts/deploy.sh
```

`deploy.sh` 会重新构建并重建有变更的服务。MySQL 数据保存在 named volume `travel-mysql-data` 中，不会因普通更新丢失。

## 九、停止与重启

```bash
# 停止服务但保留数据
docker compose down

# 重新启动
docker compose up -d

# 重启单个服务
docker compose restart tomcat

# 查看实时日志
docker compose logs -f tomcat
```

严禁在有重要数据时执行 `docker compose down -v`，因为 `-v` 会删除数据库卷。

## 十、数据库备份与恢复

### 备份

```bash
mkdir -p backups
docker exec travel-mysql sh -c \
  'exec mysqldump -uroot -p"$MYSQL_ROOT_PASSWORD" --single-transaction travel_platform' \
  > "backups/travel_platform_$(date +%F_%H%M%S).sql"
```

### 恢复

```bash
cat backups/你的备份文件.sql | docker exec -i travel-mysql sh -c \
  'exec mysql -uroot -p"$MYSQL_ROOT_PASSWORD" travel_platform'
```

恢复前建议先再执行一次备份。`database/init.sql` 只会在数据库卷首次创建时自动执行，修改该文件不会自动更新已有数据库。

## 十一、常见故障排查

### Docker 无权限

```bash
sudo usermod -aG docker "$USER"
```

退出 SSH 后重新登录，或临时使用 `sudo docker compose ...`。

### 8080 无法访问

```bash
docker compose ps
curl -I http://127.0.0.1:8080/
sudo ss -lntp | grep 8080
```

若本机可以访问、公网不行，重点检查阿里云安全组和 firewalld。

### MySQL 启动失败

```bash
docker compose logs --tail=200 mysql
docker volume inspect travel-mysql-data
```

不要直接删除数据卷。先查看是否为磁盘空间、密码变化或旧数据目录问题。

### Tomcat 启动失败

```bash
docker compose logs --tail=200 tomcat
docker compose build --no-cache tomcat
docker compose up -d tomcat
```

### AI 生成失败

```bash
docker compose exec tomcat sh -c 'test -n "$DEEPSEEK_API_KEY" && echo configured'
docker compose logs --tail=200 tomcat
```

检查 DeepSeek Key、账户余额、ECS 出网能力、DNS、连接超时和 API 限流信息。日志中不应打印完整 API Key。

## 十二、正式环境建议

- 使用域名和 Nginx/Caddy 配置 HTTPS，只将 80/443 暴露公网。
- 将 8080 仅绑定到 `127.0.0.1`，由反向代理访问。
- 定期备份 MySQL，并把备份复制到 OSS。
- 每月更新 ECS 系统补丁和 Docker 镜像。
- 定期轮换 DeepSeek Key 和数据库密码。
- 生产项目应增加普通数据库账号，避免 Tomcat 长期使用 root 账号。
