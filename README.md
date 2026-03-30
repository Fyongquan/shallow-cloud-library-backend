# 浅度云图库后端（微服务）

本项目是 **浅度云图库** 的后端服务集，基于 Spring Boot + Spring Cloud Alibaba + MyBatis-Plus，实现用户、空间、图片、网关等核心能力。

## 主要作用

- 用户登录注册、鉴权与会话
- 个人空间 / 团队空间管理
- 图片上传、编辑、审核、分享到公共图库
- 评论、点赞、收藏、消息通知
- 网关统一转发与接口聚合

## 技术栈

- Java 21
- Spring Boot 3.2.x
- Spring Cloud 2023.x
- Nacos（注册发现）
- MySQL 8.0
- Redis 7
- Maven 多模块

## 模块说明

- `shallow-cloud-library-backend-user-service`：用户与账号相关能力
- `shallow-cloud-library-backend-space-service`：空间与成员管理
- `shallow-cloud-library-backend-picture-service`：图片与互动能力
- `shallow-cloud-library-backend-gateway`：网关与路由入口
- `shallow-cloud-library-backend-common/model/support/service-client`：共享模型与公共能力

## 本地开发启动

### 1. 准备依赖

- JDK 21
- Maven 3.9+
- MySQL 8.0（默认库：`shallow-cloud-library`）
- Redis 7
- Nacos 2.x

### 2. 配置文件

各服务默认通过 `application.yml` + `application-dev.yml` 读取配置。  
建议先确认以下配置值：

- Nacos 地址、账号密码
- MySQL 地址、库名、账号密码
- Redis 地址、密码
- COS 与 AI 相关密钥（若启用对应功能）

### 3. 打包

在后端根目录执行：

```bash
mvn -pl shallow-cloud-library-backend-user-service,shallow-cloud-library-backend-space-service,shallow-cloud-library-backend-picture-service,shallow-cloud-library-backend-gateway -am clean package -DskipTests
```

### 4. 启动方式（开发期）

可直接在 IDEA 分别启动 4 个服务主类，或通过 `java -jar` 启动各模块 `target` 下 jar。

## 服务器部署（Docker Compose）

生产部署文件建议使用目录：`/opt/shallow-cloud-library/backend`。

启动命令：

```bash
cd /opt/shallow-cloud-library/backend
docker compose --env-file .env.prod up -d
```

初始化数据库（首次）：

```bash
docker exec -i shallow-mysql mysql -uroot -p<MYSQL_PASSWORD> shallow-cloud-library < /opt/shallow-cloud-library/backend/sql/create_table.sql
```

## 常用排查命令

```bash
docker ps
docker logs --tail 100 shallow-gateway
docker logs --tail 100 shallow-user-service
docker logs --tail 100 shallow-picture-service
docker logs --tail 100 shallow-nginx
```

## 说明

- 本仓库为后端源码仓库，前端说明请看前端仓库 `README.md`。
- 如果出现端口占用、配置编码（BOM/CRLF）问题，优先检查 nginx 配置与容器日志。
