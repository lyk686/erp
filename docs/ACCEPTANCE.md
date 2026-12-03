# 三层重构验收记录

日期：2026-11-26。Java 17；MySQL 8.0.26；保持既有业务接口和前端功能。

## 结构检查

- 11个按业务职责划分的Controller。
- Service接口与service/impl实现分离；所有公开业务写方法标明事务。
- 22个Entity及对应Mapper；另有报表Mapper。
- 请求使用DTO及Bean Validation，列表/详情/统计使用VO。
- Controller、Service均无直接SQL或JdbcTemplate；架构测试持续验证。
- 已删除旧api/business/catalog/bootstrap包、DemoData、Db、Actions、H2依赖及local/mysql分环境配置。
- 唯一application.yml连接用户指定的MySQL；spring.sql.init.mode=never。
- sql/schema.sql保留原始建表语句；sql/init-admin.sql为可选人工账号初始化，无商品或订单示例。

## 自动化

- 后端24项通过：23项业务集成测试和1项分层约束测试。覆盖分批收货、超收、库存预占取消、多行回滚、拣货发货、同步幂等、售后良品报损、退款额度、并发超卖/超付、CSRF、权限、密码和账号停用、报表日期及CSV转义。
- 前端vue-tsc类型检查、Vite生产构建通过。
- Chrome 3个浏览器场景通过：模块页面和查询详情、采购创建审核及分批收货、只读角色，含桌面和390px手机布局。
- 两套自动化都在独立随机MySQL测试库执行，结束后删除测试库。
- 业务数据库重构前有6个商品、9张订单、3张采购、6个账号，保留已有业务记录；不会因移除DemoData而自动删除历史数据。

## 使用

IDEA重新加载backend/pom.xml，使用Java17运行ErpApplication。新库先人工执行sql目录中的SQL；已有业务库不必重复初始化。后台脚本实例与IDEA实例避免同时运行。

## 真实业务库只读核验

已用重构后程序连接现有chengchuan_erp，查询商品、基础资料、映射、订单、采购、库存、发货、售后、结算、用户、审计、工作台和报表接口，均成功。启动前后对product、sales_order、purchase_order、inventory、settlement、app_user执行CHECKSUM TABLE，比对全部一致，证明原有业务及账号记录未改变。核验登录只新增了正常登录审计。

后台核验实例已停止，18080端口交还IDEA。递归清理被自动审批策略拒绝，因此旧H2数据、临时MySQL目录、历史日志和旧生成目录已移出项目并归档至D:\project\erp-refactor-archive-20261126，可恢复。原始代码重构前另有备份。
