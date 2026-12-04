# 后端分层与业务调用

## 分层职责

- Controller：按基础资料、采购、订单、库存、发货、售后、财务、系统、认证、报表分别提供接口。只接收和验证DTO、调用Service、返回VO，不写SQL或核心业务规则。
- Service：定义业务接口。实现集中在service/impl；公开写方法使用@Transactional明确事务边界。
- Mapper：每张表对应一个BaseMapper接口。单表CRUD由MyBatis-Plus处理，锁定、聚合等固定SQL放Mapper注解，联表与分页放resources/mapper/*.xml。Service中没有SQL字符串和JdbcTemplate。
- Entity：对应22张数据库表。Mapper读写实体，业务字段有明确类型；密码哈希不返回给前端。
- DTO：每个创建、收货、验收、付款请求都有明确类型，使用Jakarta Validation校验。多行商品使用明确的明细DTO，不通过任意Map读字段。
- VO：定义列表、详情、分页、工作台和统计输出。序列化保持下划线字段，兼容现有Vue页面。
- Config/Security：登录、角色鉴权、CSRF和旧会话撤销。
- Common：异常、校验及操作人，不承担数据库访问。

## 审核订单示例

```text
OrderController.approve(id, key)
    → OrderService.approve
    → OrderServiceImpl.approve  [事务开始]
        → IdempotencyService：检查重复提交
        → SalesOrderMapper：锁定订单、检查状态
        → SalesLineMapper：按商品ID读取明细
        → InventoryService.change
            → InventoryMapper：锁余额、校验并预占
            → StockLedgerMapper：写库存流水
        → SalesOrderMapper：更新订单状态
        → ShipmentMapper：创建待发货任务
        → AuditService：记录操作
    [订单、库存、流水和幂等结果一起提交或回滚]
```

## 数据一致性

实际库存on_hand >= 预占reserved >= 0；可用=实际-预占。审核增加预占，取消释放预占，发货同时扣实际和预占。收货和良品退货增加实际库存，报损不增加可售库存。

采购分批收货每批生成一张应付；销售发货生成应收；售后验收和采购退货分别生成退款台账。退款登记不得超过原业务实际已收/已付净额。财务Service先锁原单再锁台账，防止不同台账并发突破总限额。

IdempotencyService要求调用方已有事务，业务Service公开写方法负责开启事务。客户端同键重试返回已保存结果，不重复改变业务数据。不同内容复用同键被拒绝。

## 数据库与初始化

唯一运行配置application.yml直接连接MySQL。schema.sql和init-admin.sql在项目sql目录中，需人工执行；启动不执行DDL、不初始化账号和演示资料。已有数据不迁移、不清空。

## 测试隔离

后端和浏览器自动化都创建随机命名的专用MySQL库。测试装载表结构并创建测试所需资料；运行后只删除各自创建的测试库。业务库只用于人工操作，自动化不向其中新增测试单据。

## 销售 BI 分析中心（2026-12-04）

销售分析独立使用 `BiController → BiService / BiServiceImpl → BiMapper / BiMapper.xml`，不继续向通用 QueryService 堆叠分析逻辑。`BiQuery` 统一日期和店铺/仓库/商品筛选，明确的VO返回指标、对比、趋势、排行和明细。SQL将发货商品行与验收退货商品行合并为事件集合后聚合，避免一对多连接放大金额；单次请求使用只读可重复读事务。

前端 `SalesBi.vue` 从现有hash导航按需加载，图表使用封装的 `BiChart.vue`。不改变原报表及订单/售后详情入口，不增加数据库表或初始化数据。指标、查询参数和业务边界详见 `BI.md`。

## 工作区与部门权限（2026-12-04）

五个工作区由 `frontend/src/navigation.ts` 定义，按 `/api/auth/me` 返回的能力列表过滤页面和按钮。后端 `AccessPolicy` 集中定义八个角色的查询与动作权限，Spring Security对业务API默认拒绝；列表、详情、导出和写入使用同一规则。选择项及关联结算按权限裁剪，账号角色变化撤销旧会话。完整权限矩阵见 `ACCESS.md`。经营概览由 DashboardController / DashboardMapper 提供，旧 ReportController、ReportMapper、汇总VO及报表导出已删除。
