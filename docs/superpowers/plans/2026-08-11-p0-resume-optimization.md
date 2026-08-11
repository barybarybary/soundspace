# P0 基础工程化 · 实现计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 完成 SoundScape 简历优化的 P0 阶段——建立 git 基线、归档电商/商户模块、去除 `com.itheima` 模板痕迹、外移敏感密钥、补齐 README 与架构文档，使项目能见人且无安全隐患。

**Architecture:** 纯工程化改造，不新增业务功能。通过 git 分支归档 + 文件删除 + 全量包名重命名 + 配置拆分实现。每个任务以 `mvn compile` 编译通过为验收门槛。

**Tech Stack:** Java 17 / Spring Boot 3.4.4 / Maven / Git

**Spec:** `docs/superpowers/specs/2026-08-11-soundscape-resume-optimization-design.md`

## Global Constraints

- 基线编译已确认通过（`mvn -q compile` exit 0），任何任务结束后必须重新编译通过
- `application.properties` 已 gitignore（含密钥），**不得**提交任何含密钥的文件到 git 历史
- `Event`（音乐活动）模块**属于音乐社区，必须保留**，不在归档范围
- 包名目标统一为 `com.soundscape`（`com.itheima.soundscape1` → `com.soundscape`）
- 归档的电商/商户模块保留在 `archive` 分支，主分支删除
- 每个任务结束提交一次（frequent commits）
- Windows / Git Bash 环境；全部使用绝对路径或项目根相对路径

---

### Task 1: 建立 git 基线 + 创建 archive 分支

**Files:**
- Modify: `.gitignore`（加 `tree.txt` 忽略）
- Delete: `tree.txt`（过期的 Maven 错误日志转储）
- Create: 无（提交现有源码）

**Interfaces:**
- Consumes: 无
- Produces: `archive` 分支 = 含电商/商户模块的完整原始代码快照；`main` 分支后续被改造

- [ ] **Step 1: 忽略并删除过期日志文件**

```bash
cd /d/SoundScape1
# 追加 tree.txt 到 .gitignore
printf '\n# 过期构建日志\ntree.txt\n' >> .gitignore
rm tree.txt
```

- [ ] **Step 2: 提交全部现有源码作为基线**

```bash
git add -A
git status --short   # 确认 application.properties 不在列表中（已 gitignore）
git commit -m "chore: baseline import of SoundScape full source"
```

Expected: 提交成功；`git status --short` 输出为空（或仅剩 .idea 等已忽略项）。

- [ ] **Step 3: 创建 archive 分支**

```bash
git branch archive
git branch   # 应同时看到 main 和 archive
```

Expected: 两个分支存在，`*` 标记仍在 main。

- [ ] **Step 4: 验证基线可编译**

```bash
mvn -q compile
echo "EXIT_CODE=$?"
```

Expected: `EXIT_CODE=0`。

- [ ] **Step 5: Commit 收尾检查**

```bash
git log --oneline | head -3
```

Expected: 包含基线提交。

---

### Task 2: 归档电商/商户模块（主分支删除）

**Files:**
- Delete（entry/，15 个）：`entry\Brand.java` `Category.java` `Contract.java` `Order.java` `OrderItem.java` `OrderStatus.java` `PaymentMethod.java` `Product.java` `ProductType.java` `ProductVariant.java` `Review.java` `ShippingAddress.java` `ShopApply.java` `ShopInfo.java` `ShoppingCartItem.java`
- Delete（repository/，12 个）：`repository\BrandRepository.java` `CategoryRepository.java` `ContractRepository.java` `OrderItemRepository.java` `OrderRepository.java` `ProductRepository.java` `ProductVariantRepository.java` `ReviewRepository.java` `ShippingAddressRepository.java` `ShopApplyRepository.java` `ShopInfoRepository.java` `ShoppingCartRepository.java`
- Delete（service/，11 个）：`service\AddressService.java` `BrandService.java` `ContractService.java` `DashboardService.java` `MerchantStatisticsService.java` `OrderService.java` `ProductService.java` `ProductVariantService.java` `ShopService.java` `ShoppingCartService.java`
- Delete（controller/，10 个）：`controller\AddressController.java` `AlipayController.java` `BrandController.java` `ContractController.java` `DashboardController.java` `MerchantStatisticsController.java` `OrderController.java` `ProductController.java` `ShopController.java` `ShoppingCartController.java`
- Delete（dto/，29 个）：`AddressDTO.java` `BatchProductStatusRequest.java` `BrandDTO.java` `BrandStatsDTO.java` `CartItemDTO.java` `CategoryStatDTO.java` `DeliveryMethodsUpdateRequest.java` `FrontendOrderRequest.java` `MerchantOrderSummaryDTO.java` `MerchantProductQueryDTO.java` `MetricsDTO.java` `OrderDTO.java` `OrderItemDTO.java` `OrderItemRequest.java` `OrderStatsDTO.java` `OrderTrendDTO.java` `PaymentDTO.java` `ProductCreateRequest.java` `ProductDTO.java` `ProductDiscountRequest.java` `ProductSalesRankDTO.java` `ProductStatusRequest.java` `ProductUpdateRequest.java` `ProductVariantDTO.java` `RefundApplyRequest.java` `RefundProcessRequest.java` `ReviewDTO.java` `ShipRequest.java` `ShippingAddressDTO.java` `DashboardDTO.java`
- Delete（config/，3 个）：`config\AlipayConfig.java` `AlipayClientConfig.java` `ScheduledTaskConfig.java`
- Modify（外科手术，3 个服务）：`service\ResourceInfoService.java` `ChatShareService.java` `PostService.java`
- Modify（字段清理，2 个）：`dto\PostDTO.java` `entry\CommunityPost.java`

> 注意：`entry\Event.java`、`EventController`、`EventService`、`EventRepository`、`FollowService`（关注活动）、共享 DTO `ChartDataDTO`、`ActivityDTO`、`PageResult`、`ResourceInfo` **全部保留**。当前路径均为 `src\main\java\com\itheima\soundscape1\` 下的相对路径。

**Interfaces:**
- Consumes: Task 1 的 archive 分支（原样保留电商代码）
- Produces: main 分支不含任何电商/商户类；3 个服务不再 import `Product`/`ProductRepository`

- [ ] **Step 1: 删除电商/商户专属文件**

```bash
cd /d/SoundScape1
BASE="src/main/java/com/itheima/soundscape1"
git rm -r \
  "$BASE/entry/Brand.java" "$BASE/entry/Category.java" "$BASE/entry/Contract.java" \
  "$BASE/entry/Order.java" "$BASE/entry/OrderItem.java" "$BASE/entry/OrderStatus.java" \
  "$BASE/entry/PaymentMethod.java" "$BASE/entry/Product.java" "$BASE/entry/ProductType.java" \
  "$BASE/entry/ProductVariant.java" "$BASE/entry/Review.java" "$BASE/entry/ShippingAddress.java" \
  "$BASE/entry/ShopApply.java" "$BASE/entry/ShopInfo.java" "$BASE/entry/ShoppingCartItem.java" \
  "$BASE/repository/BrandRepository.java" "$BASE/repository/CategoryRepository.java" \
  "$BASE/repository/ContractRepository.java" "$BASE/repository/OrderItemRepository.java" \
  "$BASE/repository/OrderRepository.java" "$BASE/repository/ProductRepository.java" \
  "$BASE/repository/ProductVariantRepository.java" "$BASE/repository/ReviewRepository.java" \
  "$BASE/repository/ShippingAddressRepository.java" "$BASE/repository/ShopApplyRepository.java" \
  "$BASE/repository/ShopInfoRepository.java" "$BASE/repository/ShoppingCartRepository.java" \
  "$BASE/service/AddressService.java" "$BASE/service/BrandService.java" "$BASE/service/ContractService.java" \
  "$BASE/service/DashboardService.java" "$BASE/service/MerchantStatisticsService.java" \
  "$BASE/service/OrderService.java" "$BASE/service/ProductService.java" "$BASE/service/ProductVariantService.java" \
  "$BASE/service/ShopService.java" "$BASE/service/ShoppingCartService.java" \
  "$BASE/controller/AddressController.java" "$BASE/controller/AlipayController.java" \
  "$BASE/controller/BrandController.java" "$BASE/controller/ContractController.java" \
  "$BASE/controller/DashboardController.java" "$BASE/controller/MerchantStatisticsController.java" \
  "$BASE/controller/OrderController.java" "$BASE/controller/ProductController.java" \
  "$BASE/controller/ShopController.java" "$BASE/controller/ShoppingCartController.java" \
  "$BASE/config/AlipayConfig.java" "$BASE/config/AlipayClientConfig.java" "$BASE/config/ScheduledTaskConfig.java"
```

然后删除 29 个电商 dto（`git rm`）：

```bash
DTO="src/main/java/com/itheima/soundscape1/dto"
for f in AddressDTO BatchProductStatusRequest BrandDTO BrandStatsDTO CartItemDTO \
         CategoryStatDTO DeliveryMethodsUpdateRequest FrontendOrderRequest \
         MerchantOrderSummaryDTO MerchantProductQueryDTO MetricsDTO OrderDTO \
         OrderItemDTO OrderItemRequest OrderStatsDTO OrderTrendDTO PaymentDTO \
         ProductCreateRequest ProductDTO ProductDiscountRequest ProductSalesRankDTO \
         ProductStatusRequest ProductUpdateRequest ProductVariantDTO RefundApplyRequest \
         RefundProcessRequest ReviewDTO ShipRequest ShippingAddressDTO DashboardDTO; do
  git rm "$DTO/$f.java"
done
```

- [ ] **Step 2: 外科手术 1 —— ResourceInfoService 移除 Product 依赖**

修改 `src/main/java/com/itheima/soundscape1/service/ResourceInfoService.java`：
- 删除第 28 行字段 `private ProductRepository productRepository;`
- 删除 import：`ProductRepository`、`Product`（若显式导入）
- 删除 `switch` 中的 `case "product": return getProductInfo(resourceId);`
- 删除 `getProductInfo(Long productId)` 整个方法（约 242 行起）

改完后 `mvn compile` 应无 `Product`/`ProductRepository` 相关报错。

- [ ] **Step 3: 外科手术 2 —— ChatShareService 移除 Product 依赖**

修改 `src/main/java/com/itheima/soundscape1/service/ChatShareService.java`：
- 删除第 7 行 import `com.itheima.soundscape1.entry.Product`、第 11 行 import `...repository.ProductRepository`
- 删除第 41 行字段 `private ProductRepository productRepository;`
- 删除 switch/分支中的 `case "product"` 相关分支（约 350、406、477、504 行处的 product 处理逻辑）

- [ ] **Step 4: 外科手术 3 —— PostService 移除 sharedProduct 逻辑**

修改 `src/main/java/com/itheima/soundscape1/service/PostService.java`：
- 删除第 5 行 import `...entry.Product`、第 9 行 import `...repository.ProductRepository`
- 删除第 53 行字段 `private ProductRepository productRepository;`
- 删除创建帖子时的 sharedProduct 相关分支（约 63、76-77、88-89 行：`request.getSharedProductId()` 相关 if 分支）
- 删除 DTO 转换中的 sharedProduct 填充（约 291-292、299-303 行）

- [ ] **Step 5: 字段清理 —— PostDTO 与 CommunityPost**

- `dto/PostDTO.java`：删除字段 `sharedProductId` `sharedProductName` `sharedProductPrice` `sharedProductCover`
- `entry/CommunityPost.java`：删除字段 `sharedProductId`（约 77 行）及其 getter/setter

- [ ] **Step 6: 编译验证**

```bash
mvn -q compile
echo "EXIT_CODE=$?"
```

Expected: `EXIT_CODE=0`。若失败，逐条解决缺失引用（多为上面 3 个服务的残留 Product 引用）。

- [ ] **Step 7: 交叉检查无残留引用**

```bash
grep -rI "Product\|product" src/main/java/com/itheima/soundscape1 --include="*.java" \
  | grep -iv "production\|protect\|property\|context\|support\|import" | head -20
```

Expected: 无针对已删电商类的编译级引用残留（少量单词命中如 property 属正常）。

- [ ] **Step 8: Commit**

```bash
git add -A
git commit -m "refactor: 归档电商/商户模块，主分支聚焦音乐社区主线"
```

---

### Task 3: 包名重命名 com.itheima.soundscape1 → com.soundscape

**Files:**
- Move: `src/main/java/com/itheima/soundscape1/` → `src/main/java/com/soundscape/`
- Move: `src/test/java/com/itheima/soundscape1/` → `src/test/java/com/soundscape/`
- Modify（全量替换）：所有 `.java`、`pom.xml`、`application.properties`（本地磁盘）
- Modify: `pom.xml` groupId

**Interfaces:**
- Consumes: Task 2 后的干净源码树
- Produces: 全部包声明/导入/扫描路径为 `com.soundscape.*`；pom groupId 为 `com.soundscape`

- [ ] **Step 1: 移动物理目录（用 git mv 保留历史）**

```bash
cd /d/SoundScape1
mkdir -p src/main/java/com src/test/java/com
git mv src/main/java/com/itheima/soundscape1 src/main/java/com/soundscape
git mv src/test/java/com/itheima/soundscape1 src/test/java/com/soundscape
# 删除空目录
rmdir -p src/main/java/com/itheima src/test/java/com/itheima 2>/dev/null || true
```

- [ ] **Step 2: 批量替换包名（先长后短，顺序关键）**

```bash
# 第 1 步：com.itheima.soundscape1 -> com.soundscape（所有 java + pom + properties）
find src pom.xml -type f \( -name "*.java" -o -name "pom.xml" -o -name "*.properties" \) \
  -exec sed -i 's/com\.itheima\.soundscape1/com.soundscape/g' {} +

# 第 2 步：剩余裸 com.itheima（pom 的 groupId）-> com.soundscape
sed -i 's/<groupId>com\.itheima<\/groupId>/<groupId>com.soundscape<\/groupId>/' pom.xml
```

- [ ] **Step 3: 验证无残留**

```bash
grep -rI "itheima" src pom.xml --include="*.java" --include="*.xml" --include="*.properties"
```

Expected: 无输出（无残留）。

- [ ] **Step 4: 编译验证**

```bash
mvn -q compile
echo "EXIT_CODE=$?"
```

Expected: `EXIT_CODE=0`。

- [ ] **Step 5: Commit**

```bash
git add -A
git commit -m "refactor: 包名 com.itheima.soundscape1 -> com.soundscape，去除模板痕迹"
```

> 提示：IntelliJ 打开项目后需 reload（Maven 面板刷新）。

---

### Task 4: 配置拆分 + 密钥外移

**Files:**
- Create: `src/main/resources/application.yml`（可提交，密钥用占位符）
- Create: `src/main/resources/application-local.yml`（gitignore，含真实密钥）
- Delete: `src/main/resources/application.properties`（已被 gitignore，磁盘上删除）
- Modify: `.gitignore`（确保 `application-local.yml` 已忽略，之前已加）

**Interfaces:**
- Consumes: Task 3 后的源码树
- Produces: 项目通过 `application.yml`（base）+ `application-local.yml`（profile=local）双文件启动；`mvn spring-boot:run` 默认激活 local profile

- [ ] **Step 1: 生成 application.yml（base，可提交）**

创建 `src/main/resources/application.yml`，内容基于当前 `application.properties` 转换，密钥字段用 `${ENV:默认值}` 占位符，中文注释改用 UTF-8：

```yaml
spring:
  application:
    name: soundscape
  profiles:
    active: local
  datasource:
    url: jdbc:mysql://localhost:3306/soundscape?useUnicode=true&characterEncoding=UTF-8&serverTimezone=Asia/Shanghai
    username: root
    password: ${DB_PASSWORD:123456}
    driver-class-name: com.mysql.cj.jdbc.Driver
    hikari:
      connection-timeout: 30000
      maximum-pool-size: 20
      minimum-idle: 5
      idle-timeout: 600000
      max-lifetime: 1800000
      connection-test-query: SELECT 1
  jpa:
    hibernate:
      ddl-auto: update
    show-sql: true
    properties:
      hibernate:
        dialect: org.hibernate.dialect.MySQL8Dialect
        format_sql: true
        jdbc:
          batch_size: 20
    open-in-view: false
  data:
    redis:
      host: localhost
      port: 6379
      database: 0
      timeout: 3000ms
      lettuce:
        pool:
          max-active: 8
          max-wait: -1ms
          max-idle: 8
          min-idle: 0
  mail:
    host: smtp.163.com
    protocol: smtp
    port: 465
    username: ${MAIL_USERNAME}
    password: ${MAIL_PASSWORD}
    default-encoding: utf-8
    properties:
      mail:
        smtp:
          auth: true
          starttls:
            enable: true
            required: true
          ssl:
            enable: true
          socketFactory:
            port: 465
            class: javax.net.ssl.SSLSocketFactory
  servlet:
    multipart:
      max-file-size: 500MB
      max-request-size: 500MB
    session:
      timeout: 300m
      cookie:
        http-only: true
        secure: false
  jackson:
    time-zone: GMT+8
    date-format: yyyy-MM-dd HH:mm:ss
    serialization:
      write-dates-as-timestamps: false
      indent_output: true

server:
  port: 8081
  servlet:
    context-path: /
  tomcat:
    connection-timeout: 30000
    max-connections: 10000
    max-threads: 200
    min-spare-threads: 10
    max-swallow-size: 500MB
    max-http-form-post-size: 500MB

logging:
  level:
    com.soundscape: INFO
  file:
    name: logs/soundscape1.log
  pattern:
    file: "%d{yyyy-MM-dd HH:mm:ss} [%thread] %-5level %logger{36} - %msg%n"

# WebSocket
websocket:
  endpoint: /ws-chat
  heartbeat-interval: 10000
  message-size-limit: 65536
  send-buffer-size-limit: 524288

# 聊天
chat:
  history:
    retention-days: 30
  unread:
    reminder-threshold: 20
  online:
    timeout-seconds: 300
  message:
    max-length: 5000
  share:
    url-expire-seconds: 604800

# 下载
download:
  url:
    expire-time: 3600

# 监控
management:
  endpoints:
    web:
      exposure:
        include: health,info,metrics
  endpoint:
    health:
      show-details: when_authorized
  metrics:
    export:
      prometheus:
        enabled: true

# 阿里云 OSS（密钥放 application-local.yml / 环境变量）
aliyun:
  oss:
    endpoint: ${ALIYUN_OSS_ENDPOINT}
    access-key-id: ${ALIYUN_OSS_ACCESS_KEY_ID}
    access-key-secret: ${ALIYUN_OSS_ACCESS_KEY_SECRET}
    bucket-name: ${ALIYUN_OSS_BUCKET_NAME:soundspace1}
    domain: ${ALIYUN_OSS_DOMAIN}

# 支付宝（密钥放 application-local.yml）
alipay:
  appId: ${ALIPAY_APP_ID}
  gateway: ${ALIPAY_GATEWAY:https://openapi-sandbox.dl.alipaydev.com/gateway.do}
  privateKey: ${ALIPAY_PRIVATE_KEY}
  alipayPublicKey: ${ALIPAY_PUBLIC_KEY}
  notifyUrl: ${ALIPAY_NOTIFY_URL:http://localhost:8080/api/alipay/notify}
  returnUrl: ${ALIPAY_RETURN_URL:http://localhost:8080/api/alipay/return}
```

- [ ] **Step 2: 生成 application-local.yml（gitignore，真实密钥）**

创建 `src/main/resources/application-local.yml`，从原 `application.properties` 抄入真实密钥（仅本机存在）：

```yaml
# 本机 local 环境真实密钥 —— 此文件已被 .gitignore 忽略，勿提交
aliyun:
  oss:
    endpoint: https://oss-cn-shenzhen.aliyuncs.com
    access-key-id: <原值>
    access-key-secret: <原值>
    bucket-name: soundspace1
    domain: https://soundspace1.oss-cn-shenzhen.aliyuncs.com

alipay:
  appId: <原值>
  privateKey: <原值>
  alipayPublicKey: <原值>
  notifyUrl: http://10gw485jo4145.vicp.fun/api/alipay/notify
  returnUrl: http://10gw485jo4145.vicp.fun/api/alipay/return

spring:
  mail:
    username: <原值>
    password: <原值>
```

- [ ] **Step 3: 删除旧配置并确认 gitignore**

```bash
cd /d/SoundScape1
rm src/main/resources/application.properties
git check-ignore src/main/resources/application-local.yml && echo "IGNORED OK"
```

Expected: `IGNORED OK`（说明 local 配置文件不会被提交）。

- [ ] **Step 4: 启动验证配置加载**

```bash
mvn -q compile
# 尝试启动，观察配置是否正确读取（即使 MySQL/Redis 未启动，也应出现 profile 激活日志）
timeout 25 mvn spring-boot:run 2>&1 | head -40
```

Expected 之一：
- 日志出现 `The following 1 profile is active: "local"`；
- 若 MySQL/Redis 未启动，失败点应在数据库连接阶段（证明配置读取成功）；
- 若本机服务齐全，应启动到 `Tomcat started on port 8081`。

- [ ] **Step 5: 轮换密钥提醒（人工动作，不入代码）**

提醒用户：去阿里云控制台重新生成 OSS AccessKey、支付宝控制台重新生成应用密钥、163 邮箱重置授权码，并更新 `application-local.yml`。本计划不代做。

- [ ] **Step 6: Commit**

```bash
git add -A
git status --short   # 确认 application-local.yml 未出现
git commit -m "chore: 配置拆分 application.yml + application-local.yml，密钥外移"
```

---

### Task 5: README + 架构文档 + 多环境说明

**Files:**
- Create: `README.md`（项目根）
- Create: `docs/architecture.md`
- Modify: `.gitignore`（如需忽略 IDEA 本地文件，已覆盖）

**Interfaces:**
- Consumes: Task 4 后的最终状态
- Produces: 可公开的 README 与架构文档

- [ ] **Step 1: 编写 README.md**

内容包含：项目简介（SoundScape 音乐社区平台）、核心功能（音乐/社区/聊天/后台分析四块）、技术栈清单、架构一句话说明、本地启动步骤（含 `--spring-boot.run.profiles=local` 说明）、目录结构、联系方式占位。中文撰写。

- [ ] **Step 2: 编写 docs/architecture.md**

包含：系统架构图（Mermaid 或 ASCII）、ER 核心实体说明（歌曲/歌单/用户/帖子/话题/聊天消息）、模块划分（音乐/社区/聊天/用户/分析）、技术要点（Redis 缓存规划、WebSocket、OSS）。

- [ ] **Step 3: 提交**

```bash
git add README.md docs/architecture.md
git commit -m "docs: 添加 README 与架构文档"
```

---

### Task 6: 全量验证 + 收尾

**Files:** 无

**Interfaces:**
- Consumes: Task 1-5 全部
- Produces: 可交付的 P0 完成状态

- [ ] **Step 1: 干净构建 + 测试**

```bash
mvn clean compile
echo "COMPILE_EXIT=$?"
mvn test
echo "TEST_EXIT=$?"
```

Expected: 两者 exit 0。

- [ ] **Step 2: 确认分支与仓库状态**

```bash
git branch
git log --oneline | head -8
git status --short
```

Expected：`main` 与 `archive` 两分支；主分支 6 个提交（基线、归档、重命名、配置、文档 + P0 之前的设计提交）；工作区干净。

- [ ] **Step 3: 确认 archive 分支保留电商代码**

```bash
git ls-tree archive --name-only src/main/java/com/itheima/soundscape1/entry | grep -i product
```

Expected: `Product.java` 存在（archive 分支保留原样）。

- [ ] **Step 4: 无密钥泄漏扫描**

```bash
git grep -l "MIIEvg\|LTAI\|qU495aCTHL9" $(git rev-list --all) | head
```

Expected: 无输出（git 历史中不存在密钥）。

---

## Self-Review 记录

- **Spec 覆盖**：设计文档 P0 的 5 项全部落到 Task 1-5（git+gitignore→Task1；归档→Task2；去模板痕迹/包名→Task3；密钥外移/配置拆分→Task4；README/架构→Task5）；成功标准中"mvn clean 启动""无 com.itheima""有 commit 历史+README"均有对应任务。
- **Placeholder 扫描**：`application-local.yml` 中密钥以 `<原值>` 标注，源自 Task 4 Step 1 读取的现有配置，属于"从现状迁移"，非待办占位。
- **类型一致性**：`com.soundscape` 包名在 Task 3 与 Task 4 的 logging 配置中一致；归档文件清单与 Explore 分析一致。
