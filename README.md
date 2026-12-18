# MiniShop 多端全栈电商系统（Spring Boot 3 + Vue 3）

![Java](https://img.shields.io/badge/Java-21-orange?logo=openjdk\&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.3.5-6DB33F?logo=springboot\&logoColor=white)
![MyBatis-Plus](https://img.shields.io/badge/MyBatis--Plus-3.5.9-2C5F2D)
![Vue](https://img.shields.io/badge/Vue-3.5-42B883?logo=vuedotjs\&logoColor=white)
![TypeScript](https://img.shields.io/badge/TypeScript-5.6-3178C6?logo=typescript\&logoColor=white)
![TDesign](https://img.shields.io/badge/TDesign-Vue%20Next-0052D9)
![MySQL](https://img.shields.io/badge/MySQL-8.0-4479A1?logo=mysql\&logoColor=white)
![Docker](https://img.shields.io/badge/Docker-Compose-2496ED?logo=docker\&logoColor=white)
![Nginx](https://img.shields.io/badge/Nginx-1.27-009639?logo=nginx\&logoColor=white)

基于 **Spring Boot 3 + MyBatis-Plus + MySQL 8** 与 **Vue 3 + TypeScript + TDesign Vue Next + ECharts** 构建的多端全栈电商系统，覆盖 **PC 买家商城、Seller 商家中心、Admin 平台管理端** 三端及 AI 智能客服，支持 **Docker 一键启动** 与 **本地源码开发**。

> **快速导航**：[在线演示](#一在线演示与核心特性) · [Docker 服务器一键部署（推荐）](#方式-1docker-compose-服务器一键部署linux推荐) · [本地源码开发](#方式-2本地源码开发) · [三端演示账号](#三三端入口与演示账号) · [环境变量](#四环境变量说明) · [常见问题](#六常见问题)

***

## 一、在线演示与核心特性

> **线上演示**：<https://aws.lae.de5.net>（演示账号见[第三节](#三三端入口与演示账号)）

- **PC 买家商城**：首页轮播与楼层推荐、搜索筛选、多规格 SKU、店铺主页、购物车、结算与余额支付、优惠券、限时秒杀、评价、售后退款、悬浮式 AI 智能客服。
- **Seller 商家中心**：ECharts 经营工作台、商品与 SKU 发布（支持图片上传）、订单发货、售后审核、评价回复、营销活动、店铺设置。
- **Admin 平台管理端**：ECharts 运营看板、商品 / 店铺审核、分类与品牌、订单 / 售后管理、轮播 / 优惠券 / 秒杀装修、用户管理。
- **工程与安全**：严格三层架构（`Controller → Service → Converter → Mapper`）、三端独立 JWT 共存与 `token_version` 踢旧、Jsoup + DOMPurify + CSP 三层 XSS 防护、登录限流、CORS 白名单、Swagger / OpenAPI 文档。

| 层次     | 技术选型                                                                                         |
| :----- | :------------------------------------------------------------------------------------------- |
| **后端** | JDK 21、Spring Boot 3.3.5、MyBatis-Plus 3.5.9、MySQL 8.0、JJWT 0.12.6、SpringDoc 2.6、Jsoup、Lombok |
| **前端** | Vue 3.5、TypeScript 5.6、Vite 5、Pinia、Vue Router 4、TDesign Vue Next、ECharts 5、Axios、DOMPurify  |
| **部署** | Docker、Docker Compose v2、Nginx 1.27 Alpine、多阶段构建                                             |

***

## 二、快速启动

### 方式 1：Docker Compose 一键部署（Linux，推荐）

> **环境要求**：需提前安装dokcer

**1. 克隆项目并准备 `.env` 与初始 SQL**

```bash
git clone https://github.com/renzituo96/minishop.git && cd minishop
cp .env.example .env
mkdir -p sql
cp backend/src/main/resources/sql/schema.sql sql/01-schema.sql
cp backend/src/main/resources/sql/data.sql sql/02-data.sql
```

**2. 修改 `.env` 中的生产配置**

编辑 `.env`（如 `vim .env`），将以下 3 项替换为你的真实配置（密码与密钥建议用纯字母数字，勿含 `$`）：

```dotenv
MYSQL_ROOT_PASSWORD=替换为强密码
MINISHOP_JWT_SECRET=替换为至少32位随机强密钥
MINISHOP_CORS_ORIGINS=http://你的服务器公网IP
```

**3. 一键启动并访问**

```bash
docker compose up -d
```

等待约 30~60 秒（首次启动自动建表并导入演示数据，可执行 `docker compose ps` 确认 3 个容器均为 `Up / healthy`），确保云安全组已放行 `80` 端口后，浏览器访问 **`http://你的服务器公网IP`** 即可。

<br />

- **80 端口被占用**：将 `.env` 中 `WEB_PORT` 改为 `8088`，并在 `MINISHOP_CORS_ORIGINS` 改为 `http://你的服务器公网IP:8088`，重新执行 `docker compose up -d`（同时安全组放行 `8088`）。

  <br />

***

### 方式 2：本地源码开发

> **环境要求**：JDK 21+ · Maven 3.8+ · Node.js 22+（pnpm 11 要求 >= 22.13）· pnpm 10+/11+ · MySQL 8.0

**1. 克隆项目并导入数据库（库名 `shop`）**

```bash
git clone https://github.com/renzituo96/minishop.git && cd minishop
mysql -u root -p --default-character-set=utf8mb4 < backend/src/main/resources/sql/schema.sql
mysql -u root -p --default-character-set=utf8mb4 < backend/src/main/resources/sql/data.sql
```

**2. 启动后端（端口 `8080`，Swagger：`http://localhost:8080/swagger-ui.html`）**

```bash
cd backend
mvn spring-boot:run
# 若本地 MySQL root 有密码，改用下面这行覆盖（无需改配置文件）：
# mvn spring-boot:run -Dspring-boot.run.arguments="--spring.datasource.password=你的密码"
```

**3. 启动前端（端口 `5173`，访问 `http://localhost:5173/`）**

```bash
cd frontend
pnpm install
pnpm run dev
```

***

## 三、三端入口与演示账号

| 端别              | 访问路径            | 演示账号                  | 自行部署初始密码 | 线上演示密码   |
| :-------------- | :-------------- | :-------------------- | :------- | :------- |
| **PC 买家商城**     | `/`             | `buyer1` / `buyer2`   | `123456` | `123456` |
| **Seller 商家中心** | `/seller/login` | `seller1` / `seller2` | `123456` | `123456` |
| **Admin 平台管理端** | `/admin/login`  | `admin`               | `123456` | 请联系作者获取  |

> **提示**：
>
> - 前端支持三端 Token 共存，可在同一浏览器同时登录买家、商家、管理员三端联调；自助注册买家默认获赠 ¥1000 演示余额与 100 积分。

***

## 四、环境变量说明

所有敏感配置均通过根目录 `.env` 或系统环境变量注入（完整模板见 [.env.example](./.env.example)，密码与密钥建议用纯字母数字，勿含 `$`）：

| 变量名                                     | 说明                             | 默认值                         |
| :-------------------------------------- | :----------------------------- | :-------------------------- |
| `MYSQL_ROOT_PASSWORD`                   | **必填**，MySQL root 密码           | 查看.env文件获取                  |
| `MINISHOP_JWT_SECRET`                   | **必填**，32 位以上 JWT 签名强密钥        | 本地开发有默认值                    |
| `MINISHOP_CORS_ORIGINS`                 | 允许跨域的前端地址白名单（逗号分隔）             | `http://localhost:5173,...` |
| `WEB_PORT`                              | Docker 对外 Web 端口               | `80`                        |
| `MINISHOP_AI_API_URL` / `KEY` / `MODEL` | 可选，OpenAI 兼容 Base URL（如 `https://.../api/v1`，自动补全 `/chat/completions`，留空自动降级为内置导购） | 空 |

***

## 五、项目结构与架构规范

```text
minishop/
├── .env.example                 # 环境变量模板（复制为 .env 使用）
├── Dockerfile.backend           # 后端多阶段构建（Maven + JRE 21）
├── Dockerfile.web               # 前端多阶段构建（Node 22 + pnpm + Nginx）
├── docker-compose.yml           # 三容器编排（mysql / backend / web）
├── nginx.conf                   # Nginx SPA 路由与 /api、/uploads 反代配置
├── backend/                     # Spring Boot 3 后端
│   ├── pom.xml
│   └── src/
│       ├── main/java/com/minishop/   # controller / service / converter / entity / mapper / dto / vo / common / config
│       ├── main/resources/           # application.yml / application-prod.yml / sql/{schema.sql, data.sql}
│       └── test/java/com/minishop/   # 集成测试与缺陷回归测试
└── frontend/                    # Vue 3 + Vite + TS 前端
    ├── public/images/           # 本地静态图片素材
    └── src/                     # api / components / layouts / router / stores / views/{pc, seller, admin}
```

**后端三层规范**：`Controller` 仅接参返 `Result<T>` 不写业务；`Service` 按「校验 → `Converter` 转换 → `Mapper` 持久化 → 返回 VO/ID」执行并加 `@Transactional`；`Entity` 使用 MyBatis-Plus 注解与逻辑删除。

<br />

```bash
# 1. 后端打包 -> backend/target/mini-shop-backend-1.0.0.jar
cd backend && mvn clean package -DskipTests
java -jar target/mini-shop-backend-1.0.0.jar --spring.profiles.active=prod --server.port=8080

# 2. 前端打包 -> frontend/dist/
cd frontend && pnpm install --frozen-lockfile && pnpm run build
```

Nginx 反代与 SPA 路由回退可直接参考仓库根目录的 [nginx.conf](./nginx.conf)（将 `backend:8080` 改为 `127.0.0.1:8080`）。

<br />

***

## 六、常见问题

| 现象                                   | 解决方法                                                                                                      |
| :----------------------------------- | :-------------------------------------------------------------------------------------------------------- |
| Docker 提示 80 端口被占用                   | 修改 `.env` 中 `WEB_PORT=8088` 并将 `MINISHOP_CORS_ORIGINS` 改为 `http://你的服务器IP:8088`，重跑 `docker compose up -d` |
| 后端报错 `Unknown database 'shop'`       | 忘记在首次启动前复制 `sql/01-schema.sql` 与 `02-data.sql`；补齐后执行 `docker compose down -v && docker compose up -d`     |
| 本地 `pnpm install` 报 `node:sqlite` 错误 | 本地 pnpm 11 要求 Node.js >= 22.13，升级 Node 到 22 LTS 或切 pnpm 10                                                |
| 接口返回跨域（CORS）或 `403`                  | 在 `.env` 的 `MINISHOP_CORS_ORIGINS` 补全浏览器当前访问的地址（含端口）后重启服务                                                 |
