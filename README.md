# MiniShop 多端全栈电商系统（Spring Boot 3 + Vue 3）

![Java](https://img.shields.io/badge/Java-21-orange?logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.3.5-6DB33F?logo=springboot&logoColor=white)
![MyBatis-Plus](https://img.shields.io/badge/MyBatis--Plus-3.5.9-2C5F2D)
![Vue](https://img.shields.io/badge/Vue-3.5-42B883?logo=vuedotjs&logoColor=white)
![TypeScript](https://img.shields.io/badge/TypeScript-5.6-3178C6?logo=typescript&logoColor=white)
![TDesign](https://img.shields.io/badge/TDesign-Vue%20Next-0052D9)
![MySQL](https://img.shields.io/badge/MySQL-8.0-4479A1?logo=mysql&logoColor=white)

前端采用 **Vue 3 + TypeScript + TDesign Vue Next + ECharts**，后端采用 **Spring Boot 3 + MyBatis-Plus + MySQL 8**，包含 PC 买家商城、Seller 商家中心、Admin 平台管理端三端，覆盖商品、SKU、购物车、订单、支付、售后、评价、优惠券、秒杀等完整电商业务闭环。

---

## 一、在线演示

> **演示地址**：<https://aws.lae.de5.net>
>
> 演示数据由 `data.sql` 初始化，可直接使用下方演示账号体验完整购物闭环。

---

## 二、功能特性

### PC 买家商城

- 首页轮播、分类导航、楼层推荐，商品搜索/筛选/排序、商品详情多规格 SKU、店铺主页
- 购物车、下单结算、收银台余额支付、订单状态流转、确认收货
- 优惠券领取、限时秒杀、会员中心（余额/积分/收藏/优惠券/历史订单/收货地址）
- 商品评价、售后退款申请、会员中心及页面内的 AI 智能客服入口

### Seller 商家中心

- ECharts 经营工作台
- 商品与 SKU 多规格发布（支持商家自行上传商品主图、多图图集与 SKU 规格图）、编辑、上下架
- 订单管理与发货、售后审核、评价回复、营销活动、店铺设置（支持自定义上传店铺 Logo）

### Admin 平台管理端

- ECharts 运营看板
- 商品审核、店铺审核、分类与品牌管理
- 订单管理、售后管理、营销装修（轮播/优惠券/秒杀）、用户管理

### 工程与安全

- 严格三层架构：Controller → Service → Converter → Mapper，DTO / VO 出入参隔离
- JWT 鉴权 + 角色隔离，买家 / 商家 / 管理员三端 Token 可共存
- 富文本商品详情 XSS 三层防护：后端 Jsoup 写入/读取双白名单清洗 + 前端 DOMPurify 二次清洗 + 生产 CSP 与 API 安全响应头
- 登录失败限流、CORS 白名单、敏感配置通过 `.env` / 环境变量注入
- Swagger / OpenAPI 接口文档

---

## 三、技术栈

| 层次 | 技术选型 |
| :--- | :--- |
| **后端** | JDK 21、Spring Boot 3.3.5、MyBatis-Plus 3.5.9、MySQL 8、JJWT 0.12.6、SpringDoc OpenAPI 2.6、Jsoup、Lombok |
| **前端** | Vue 3.5、TypeScript 5.6、Vite 5、Pinia、Vue Router 4、TDesign Vue Next、ECharts 5、Axios、DOMPurify |

---

## 四、项目结构

```text
mini-shop/
├── backend/                                 # Spring Boot 3.3.5 + JDK 21 + MyBatis-Plus 3.5.9
│   ├── pom.xml
│   └── src/main/
│       ├── java/com/minishop/
│       │   ├── common/                      # Result / ResultCode / PageResult / BusinessException / 全局异常 / JWT 鉴权
│       │   ├── config/                      # MyBatis-Plus 分页插件 / CORS / 拦截器 / PasswordEncoder
│       │   ├── controller/                  # Controller 层（仅接收参数、调用 Service、返回 Result<T>）
│       │   ├── service/                     # Service 接口层
│       │   │   └── impl/                    # Service 实现层（业务校验 -> Converter 转换 -> Mapper 持久化 -> 返回 VO/ID）
│       │   ├── converter/                   # DTO <-> Entity <-> VO 静态转换器层
│       │   ├── entity/                      # MyBatis-Plus 实体类（@TableName / @TableId / @TableLogic）
│       │   ├── mapper/                      # BaseMapper<T> 持久层接口
│       │   ├── dto/                         # 入参 DTO（Jakarta Validation）
│       │   └── vo/                          # 出参 VO（过滤敏感字段）
│       └── resources/
│           ├── application.yml              # 数据源(库名 shop, root 无密码) / MyBatis-Plus / JWT / 文件上传配置
│           └── sql/
│               ├── schema.sql               # 18 张业务表建表脚本
│               ├── data.sql                 # 初始化测试账号、店铺、商品 SKU、订单、优惠券、秒杀、轮播数据
│               └── migrate_images.sql       # 存量库 SVG 路径升级为真实图片路径的幂等迁移脚本
└── frontend/                                # Vue 3 + Vite + TypeScript + Pinia + TDesign Vue Next
    ├── public/images/                       # 本地真实高清商品/轮播/店铺/品牌/头像图片素材（JPG）
    └── src/
        ├── api/                             # 分模块 Axios 接口定义
        ├── layouts/                         # PcLayout / SellerLayout / AdminLayout 三端独立布局
        ├── router/                          # 三端路由与角色守卫
        ├── stores/                          # Pinia（支持 buyer / seller / admin 三端独立 Token 共存）
        └── views/
            ├── pc/                          # PC 买家前台（首页/列表/详情/店铺/购物车/结算/收银台/秒杀/领券/会员中心）
            ├── seller/                      # Seller 商家端（工作台/商品与SKU/订单发货/售后审核/评价回复/营销/店铺设置）
            └── admin/                       # Admin 平台端（ECharts 看板/商品审核/分类/品牌/店铺审核/订单/售后/营销装修/用户管理）
```

---

## 五、后端三层架构规范（严格遵循 `三层架构流程.txt`）

1. **Controller 层**：标注 `@RestController`、`@RequestMapping("/api/...")`、`@RequiredArgsConstructor`，构造器注入 `private final XxxService`，只接收 DTO / 路径参数并返回 `Result.success(...)`；不编写业务逻辑、不调用 Mapper、不暴露 Entity。
2. **Service 层**：接口与实现分离；实现类标注 `@Service`、`@RequiredArgsConstructor`，写方法标注 `@Transactional(rollbackFor = Exception.class)`；内部按「① `LambdaQueryWrapper` 业务校验并抛出 `BusinessException(ResultCode.XXX)` → ② `XxxConverter` 完成 DTO 到 Entity 转换并设置时间 → ③ `XxxMapper` 持久化 → ④ 返回主键或 `XxxConverter.toVO(...)`」四步执行。
3. **Entity + Mapper 层**：使用 MyBatis-Plus `@TableName`、`@TableId(type = IdType.AUTO)`、`@TableLogic private Integer deleted` 与 `extends BaseMapper<T>`。

---

## 六、快速启动

### 0. 环境要求

| 依赖 | 版本要求 |
| :--- | :--- |
| JDK | 21+ |
| Maven | 3.8+ |
| Node.js | 18+ |
| pnpm | 9+ |
| MySQL | 8.0 |

### 1. 初始化数据库（MySQL 8）
已默认指向本地 MySQL 数据库 `shop`（用户名 `root`，密码为空，可在 `backend/src/main/resources/application.yml` 中按需调整）：

```powershell
Get-Content -Raw -Encoding UTF8 .\backend\src\main\resources\sql\schema.sql | mysql -u root --default-character-set=utf8mb4
Get-Content -Raw -Encoding UTF8 .\backend\src\main\resources\sql\data.sql | mysql -u root --default-character-set=utf8mb4
```

### 2. 启动后端（端口 `8080`）
```powershell
cd mini-shop/backend
mvn spring-boot:run
```
启动后接口文档地址：`http://localhost:8080/swagger-ui.html`

### 3. 启动前端（端口 `5173`，已配置 `/api` 代理至 `8080`）
```powershell
cd mini-shop/frontend
pnpm install
pnpm run dev
```

---

## 七、三端入口与演示账号（统一密码：`123456`）

| 端别 | 线上地址 | 本地地址 | 演示账号 | 密码 | 说明 |
| :--- | :--- | :--- | :--- | :--- | :--- |
| **PC 买家商城** | <https://aws.lae.de5.net/> | `http://localhost:5173/` | `buyer1` / `buyer2` | `123456` | 含余额、积分、优惠券、收藏、历史订单，支持完整购物/支付/确认收货/评价/售后 |
| **Seller 商家中心** | <https://aws.lae.de5.net/seller/login> | `http://localhost:5173/seller/login` | `seller1` / `seller2` | `123456` | 智选数码旗舰店 / 栖居生活馆，支持商品多规格发布、发货、售后退款审核、评价回复 |
| **Admin 平台管理端** | <https://aws.lae.de5.net/admin/login> | `http://localhost:5173/admin/login` | `admin` | `请联系作者获取` | ECharts 运营看板、待审商品/待审店铺审核、分类品牌、轮播装修、用户管理 |

> **提示**：前端采用分端 Token 存储，可在同一个浏览器中同时登录买家、商家、管理员三端，点击页面顶部快捷入口即可无缝切换联调完整电商闭环。

### 业务规则与接口语义说明

- **新用户注册默认权益**：通过 `/api/auth/register` 注册的买家账号默认获赠 **¥1000.00 演示余额** 与 **100 积分**，便于直接体验加购、下单、余额支付与退款回滚闭环。
- **权限隔离与错误码语义**：
  - 买家越权读取/支付他人订单或读取他人用户信息统一返回 **HTTP 403**（拒绝访问）；
  - 商家跨店回复商品评价按本店维度检索，越权记录返回 **404**；
  - 购物车接口对不存在的商品返回业务码 `3005`（`GOODS_NOT_FOUND`），对下架或待审核商品返回 `3008`（`GOODS_OFF_SHELF`），对不存在的 SKU 返回 `3006`（`SKU_NOT_FOUND`）；
  - 富文本商品详情（`detailHtml`）已启用 **后端 Jsoup 写入/读取双白名单清洗 + 前端 DOMPurify 二次清洗 + 生产 CSP 与 API 安全响应头** 三层存储型 XSS 防护。

---

## 八、AI 智能客服与环境变量配置说明

系统已在页面右下角集成悬浮式 **AI 智能客服助手**（`AiAssistantWidget.vue` -> `POST /api/ai/chat`），敏感密钥已从 `application.yml` 迁出，统一通过项目根目录 `.env` 文件或系统环境变量注入：

1. 按需填写兼容 OpenAI 格式的大模型参数后重启后端即可（若留空则自动降级为内置商城导购提示）：

```dotenv
MINISHOP_AI_API_URL=your-model-url
MINISHOP_AI_API_KEY=your-api-key-here
MINISHOP_AI_MODEL=your-model-name
```

> 后端 `application.yml` 已原生支持自动加载 `.env`（兼容在 `mini-shop/` 与 `mini-shop/backend/` 目录启动）及同名操作系统环境变量覆盖；生产环境建议同时覆盖 `MINISHOP_JWT_SECRET`、`MINISHOP_CORS_ORIGINS` 与 `SWAGGER_ENABLED=false`。

---

## 九、项目打包与生产部署

### 1. 后端打包（生成可执行 Fat JAR）

```powershell
cd mini-shop/backend
mvn clean package -DskipTests
```

- **打包产物**：`mini-shop/backend/target/mini-shop-backend-1.0.0.jar`
- **生产启动**（可通过命令行参数覆盖数据库连接与 AI 配置）：

```powershell
java -jar target/mini-shop-backend-1.0.0.jar --server.port=8080
```

### 2. 前端打包（类型检查 + Vite 生产构建）

```powershell
cd mini-shop/frontend
pnpm install
pnpm run build
```

- **打包产物**：`mini-shop/frontend/dist/`（包含 `index.html`、`assets/` 及 `public/images/` 静态资源）
- **本地预览打包结果**：

```powershell
pnpm run preview
```

### 3. Nginx 生产部署配置示例

将前端 `mini-shop/frontend/dist/` 上传至服务器（如 `/usr/share/nginx/html/mini-shop`），配合后端 JAR（`8080` 端口）配置反向代理与 Vue Router History 回退：

```nginx
server {
    listen 80;
    server_name localhost;

    root /usr/share/nginx/html/mini-shop;
    index index.html;

    # 前端 SPA 路由回退（支持 /、/seller/*、/admin/* 直接刷新）及静态页面安全响应头
    location / {
        add_header X-Content-Type-Options "nosniff" always;
        add_header X-Frame-Options "SAMEORIGIN" always;
        add_header Referrer-Policy "strict-origin-when-cross-origin" always;
        add_header Content-Security-Policy "default-src 'self'; script-src 'self'; style-src 'self' 'unsafe-inline'; img-src 'self' data: https: http:; font-src 'self' data:; connect-src 'self'; object-src 'none'; base-uri 'self'; frame-ancestors 'self'" always;
        try_files $uri $uri/ /index.html;
    }

    # 反向代理后端上传的真实图片资源
    location /uploads/ {
        proxy_pass http://127.0.0.1:8080/uploads/;
        proxy_set_header Host $host;
        proxy_set_header X-Real-IP $remote_addr;
        proxy_set_header X-Forwarded-For $proxy_add_x_forwarded_for;
        expires 7d;
    }

    # 反向代理后端 API（后端已自带 X-Content-Type-Options / X-Frame-Options: DENY / CSP 安全头）
    location /api/ {
        proxy_pass http://127.0.0.1:8080/api/;
        proxy_set_header Host $host;
        proxy_set_header X-Real-IP $remote_addr;
        proxy_set_header X-Forwarded-For $proxy_add_x_forwarded_for;
    }
}
```

---
