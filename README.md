# 澄川 ERP

Java 17 + Spring Boot + MyBatis-Plus + MySQL + Vue 3。后端按 Controller / Service / ServiceImpl / Mapper 分层，业务接口使用 DTO 和 VO。

## IDEA 启动

1. 将 `backend/pom.xml` 导入为 Maven 项目，SDK 选择 Java 17，重新加载 Maven 依赖。
2. 数据库配置集中在 `backend/src/main/resources/application.yml`，默认连接本机3306的 `chengchuan_erp`，使用用户指定的本机 root 账号。可以通过 `ERP_DB_URL`、`ERP_DB_USER`、`ERP_DB_PASSWORD` 覆盖。
3. 已有数据库可直接使用。新库请先手动执行下方 SQL。
4. 运行 `com.chengchuan.erp.ErpApplication`。工作目录推荐 `D:\project\erp`。
5. 访问 `http://127.0.0.1:18080`。前端静态资源随后端一起打包，也可以单独启动前端开发服务器。

项目不再区分 local/mysql 配置，不包含 H2 依赖，不在启动时创建表、创建账号或插入演示业务。数据库中现存数据会保留。

## 手动初始化 SQL

仅新数据库需要初始化：

1. 在 MySQL 中创建专用库 `chengchuan_erp`（utf8mb4）。
2. 选择这个数据库，手动执行 `sql/schema.sql`：22张表的原始建表语句，不含商品、订单等演示数据。
3. 如需初始化网页登录账号，手动执行 `sql/init-admin.sql`：仅创建缺失的管理员 admin，初始密码 `Erp@123456`。已有 admin 不覆盖、不重置。

MySQL连接账号与ERP网页账号相互独立。运行时 `spring.sql.init.mode=never`，不会自动执行这两个文件。需要业务资料时，通过页面新增。

## 后端结构

```text
backend/src/main/java/com/chengchuan/erp/
├── controller/      HTTP接口，接收DTO并返回VO
├── service/         业务接口
│   └── impl/        业务实现与事务边界
├── mapper/          MyBatis数据库访问，固定SQL和BaseMapper
├── entity/          数据库表对应的实体
├── dto/             请求参数、明细及校验注解
├── vo/              分页、列表、详情、统计返回对象
├── config/          Spring Security配置
├── security/        当前登录用户模型
├── common/          业务异常、公共校验、当前操作人
└── ErpApplication.java
backend/src/main/resources/
├── application.yml  唯一运行配置
└── mapper/          联表、分页查询的Mapper XML
sql/
├── schema.sql       手动建表
└── init-admin.sql   可选的手动管理员初始化
```

SQL在Mapper接口注解或Mapper XML中，Service不直接执行SQL。商品、订单等请求都有独立DTO，返回字段有明确的VO；仅通用CSV序列化使用动态列。

示例阅读路径：`OrderController.approve` → `OrderService` → `OrderServiceImpl.approve` → `InventoryServiceImpl.change` → `SalesOrderMapper` / `InventoryMapper`。

## 前端开发与构建

开发页面时，后端运行后执行：

```powershell
cd D:\project\erp\frontend
npm.cmd ci
npm.cmd run dev
```

访问 `http://127.0.0.1:15173`，开发服务器转发 `/api` 到18080。只体验系统无需单独启动前端。

完整构建：

```powershell
cd D:\project\erp
.\scripts\build.ps1
```

产物为 `backend/target/erp-1.0.0.jar`，已包含前端。使用脚本启动、停止：

```powershell
.\scripts\start.ps1
.\scripts\stop.ps1
```

IDEA启动和脚本启动二选一，避免端口冲突。脚本只停止经身份核验的本项目进程。

## 测试

```powershell
cd D:\project\erp\backend
mvn.cmd -s ..\.mvn\settings.xml test
```

24项检查包含业务流程、并发一致性、权限校验和分层约束。测试自行创建 `chengchuan_erp_test_<随机值>` 专用MySQL库，手动装载建表SQL，结束后只删除本次创建的测试库，不连接业务库执行测试写入。MySQL需允许本机测试账号创建测试库。

浏览器测试在重新构建后执行：

```powershell
cd D:\project\erp\frontend
npm.cmd run test:e2e
```

它会在18081启动独立测试后端，创建独立MySQL测试库及测试资料，结束后自动停止测试后端并删除该测试库。使用本机Chrome；测试截图与报告写到系统临时目录，可通过 `ERP_TEST_ARTIFACTS` 指定目录。

测试账号默认使用本机提供的数据库账号；可用 `ERP_TEST_DB_USER` / `ERP_TEST_DB_PASSWORD` 覆盖。Java测试的管理连接可通过 `ERP_TEST_ADMIN_DB_URL` 指定；浏览器测试可设置 `ERP_MYSQL_CLIENT`、`ERP_TEST_DB_HOST`、`ERP_TEST_DB_PORT`。

## 业务范围

九模块：基础资料、采购、销售订单、库存仓储、发货物流、售后、收支结算、报表工作台、系统权限，另有业务学习页面。平台订单同步和物流回传为明确标记的本地模拟；收付款仅记台账，不实际划转资金。单组织、人民币、整数件数、整单发货。Redis、RocketMQ、AI、制造和会计总账不在当前版本范围。

详细需求见 `docs/PRD.md`，结构说明见 `docs/ARCHITECTURE.md`，本次验证见 `docs/ACCEPTANCE.md`。
