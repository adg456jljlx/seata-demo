# Seata 分布式事务示例项目

[![Seata](https://img.shields.io/badge/Seata-2.6.0-blue.svg)](https://seata.io/)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.2.3-green.svg)](https://spring.io/projects/spring-boot)
[![Dubbo](https://img.shields.io/badge/Dubbo-3.3.0-orange.svg)](https://dubbo.apache.org/)
[![JDK](https://img.shields.io/badge/JDK-25-purple.svg)](https://openjdk.org/)

## 📋 项目简介

本项目是一个基于 **Seata 2.6.0** 的分布式事务示例，演示了在 Dubbo + Spring Boot 微服务架构下，**AT** 与 **TCC** 两种事务模式的完整用法。

### 🎯 主要功能

模拟电商下单场景，由 `business-server` 编排三个分支服务：

- **库存扣减**（stock-server）
- **订单创建**（order-server）
- **账户扣款**（account-server）

任一环节失败，Seata 都会触发全局回滚（AT 模式自动补偿；TCC 模式调用各分支的 `rollback`）。

> 📐 详细架构请见 [`ARCHITECTURE.md`](./ARCHITECTURE.md)。AT/TCC 模式对比及实现细节见 [`AT.md`](./AT.md) 与 [`TCC.md`](./TCC.md)。

## 🏗️ 项目架构

### 模块说明

| 模块 | HTTP | Dubbo | 职责 | 数据库 |
| --- | --- | --- | --- | --- |
| **business-server** | 8080 | 50050 | 全局事务发起方（HTTP 入口 + `@GlobalTransactional`） | - |
| **account-server** | 8081 | 50051 | 账户服务（AT + TCC 实现） | seata_account |
| **order-server** | 8082 | 50052 | 订单服务（AT + TCC 实现） | seata_order |
| **stock-server** | 8083 | 50053 | 库存服务（AT + TCC 实现） | seata_stock |
| **account-api / order-api / stock-api** | - | - | Dubbo 接口契约（同时定义 AT 与 TCC 两套） | - |

### 调用结构

```
HTTP POST /business/at/xiadan        HTTP POST /business/tcc/xiadan
                │                                  │
                ▼                                  ▼
        BusinessServiceImpl  ←─── @GlobalTransactional ───┐
                │                                          │
   ┌────────────┼────────────┐                ┌────────────┼────────────┐
   ▼            ▼            ▼                ▼            ▼            ▼
StorageService OrderService AccountService  StorageTcc  OrderTcc   AccountTcc
   (AT)         (AT)         (AT)         prepare/commit/rollback 三阶段
```

## 🔧 技术栈

- **Spring Boot**: 3.2.3
- **Apache Dubbo**: 3.3.0（Triple 协议）
- **Seata**: 2.6.0（AT + TCC）
- **Nacos**: 服务注册与发现
- **MySQL** + Spring `JdbcTemplate` + HikariCP
- **JDK**: 25
- **Lombok**

## 📦 环境准备

### 1. 启动 Seata Server

```bash
wget https://github.com/seata/seata/releases/download/v2.6.0/seata-server-2.6.0.zip
unzip seata-server-2.6.0.zip
cd seata-server-2.6.0
sh bin/seata-server.sh        # 默认端口 8091
```

### 2. 启动 Nacos Server

```bash
wget https://github.com/alibaba/nacos/releases/download/2.4.1/nacos-server-2.4.1.zip
unzip nacos-server-2.4.1.zip
cd nacos/bin
./startup.sh -m standalone    # 默认端口 8848
```

### 3. 初始化数据库

`sql/` 目录下提供了三个独立库的建表脚本（Navicat 导出，仅含表结构，不含测试数据）：

```bash
mysql -uroot -p -e "CREATE DATABASE IF NOT EXISTS seata_account; CREATE DATABASE IF NOT EXISTS seata_order; CREATE DATABASE IF NOT EXISTS seata_stock;"

mysql -uroot -p seata_account < sql/seata_account.sql
mysql -uroot -p seata_order   < sql/seata_order.sql
mysql -uroot -p seata_stock   < sql/seata_stock.sql
```

每个脚本都会建对应的业务表 + `undo_log` 表。表结构已包含 AT / TCC / SAGA 各模式所需字段：

- `account_tbl`：`money` + `frozen_money`（TCC）+ `last_order_id`（SAGA）
- `storage_tbl`：`count` + `frozen_count`（TCC）+ `storage_status`（SAGA）
- `order_tbl`：`money / count` + `transaction_mode / order_status / xid`（TCC、SAGA）+ `account_transferred / stock_deducted`（SAGA）

执行完脚本后**记得灌入测试数据**：

```sql
INSERT INTO seata_account.account_tbl (user_id, money, frozen_money)
VALUES ('10086', 10000, 0), ('10087', 5000, 0);

INSERT INTO seata_stock.storage_tbl (commodity_code, count, frozen_count)
VALUES ('PRODUCT_001', 100, 0);
```

## 🚀 快速开始

### 1. 编译

```bash
mvn clean install -DskipTests
```

### 2. 配置（一般无需改动）

各服务 `src/main/resources/application.yml`：

- 数据库：`spring.datasource.url / username / password`
- Nacos：`dubbo.registry.address`
- Seata：`seata.service.grouplist.default`

### 3. 启动顺序

按 **account → stock → order → business** 依次启动（IDE 跑 `XxxApplication`，或 `mvn -pl xxx-server spring-boot:run`）。

> 多网卡 / VPN 环境如果发现 Dubbo 注册到 `169.254.x.x`，请在 provider 的 `application.yml` 显式指定 `dubbo.protocol.host`，或设置 `DUBBO_IP_TO_REGISTRY` / `DUBBO_IP_TO_BIND` 环境变量。

## 🧪 接口测试

`business-server` 暴露了 AT 和 TCC 两个入口，参数完全一致：

| 接口 | 模式 |
| --- | --- |
| `POST /business/at/xiadan`  | Seata AT  |
| `POST /business/tcc/xiadan` | Seata TCC |

请求体：

```json
{
  "userId": "10086",
  "commodityCode": "PRODUCT_001",
  "orderCount": 1
}
```

参数说明：

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| userId | String | 用户 ID（对应 `account_tbl.user_id`） |
| commodityCode | String | 商品编码（对应 `storage_tbl.commodity_code`） |
| orderCount | int | 购买数量（TCC 模式按 100 元/件计算金额） |

### 测试场景

#### ① AT 模式正常下单

```bash
curl -X POST http://localhost:8080/business/at/xiadan \
  -H "Content-Type: application/json" \
  -d '{"userId":"10086","commodityCode":"PRODUCT_001","orderCount":1}'
```

预期：库存 -1、订单新增、`undo_log` 在事务提交后被清理。

#### ② TCC 模式正常下单

```bash
curl -X POST http://localhost:8080/business/tcc/xiadan \
  -H "Content-Type: application/json" \
  -d '{"userId":"10086","commodityCode":"PRODUCT_001","orderCount":1}'
```

预期日志依次出现：
- 库存：`Try阶段` → `Confirm阶段`
- 订单：`Try阶段` → `Confirm阶段`，`order_status` 由 `PENDING` 变为 `CONFIRMED`
- 账户：`Try阶段` → `Confirm阶段`，`frozen_money` 增减、`money` 最终扣减成功

#### ③ 异常回滚（库存或余额不足）

把 `orderCount` 改成 `200`，或将 `userId` 换成 `10087`（默认余额 5000，不够买 100 件）：

- AT 模式：Seata 通过 `undo_log` 自动反向补偿
- TCC 模式：依次调用各分支的 `rollback`，订单置为 `CANCELLED`、冻结资源被释放

## 🎯 核心代码

### 全局事务发起方

```java
@GlobalTransactional(name = "tcc-purchase", timeoutMills = 300000)
@Override
public void tccPurchase(String userId, String commodityCode, int orderCount) {
    int totalPrice = orderCount * 100;
    storageServiceTcc.prepareDeduct(commodityCode, orderCount);
    orderServiceTcc.prepareCreate(userId, commodityCode, orderCount);
    accountServiceTcc.prepareFrozen(userId, totalPrice);
}
```

### TCC 接口（注意接口与实现都要写参数注解）

```java
public interface AccountServiceTcc {
    @TwoPhaseBusinessAction(name = "accountTcc", commitMethod = "commit", rollbackMethod = "rollback")
    boolean prepareFrozen(@BusinessActionContextParameter(paramName = "userId") String userId,
                          @BusinessActionContextParameter(paramName = "money") int money);

    boolean commit(BusinessActionContext context);
    boolean rollback(BusinessActionContext context);
}
```

> **重要**：Java 不会把接口上的参数注解传到实现类，而 Seata 在 Provider 侧通过反射读实现类方法的参数注解。**实现类的方法参数上也必须重复声明 `@BusinessActionContextParameter`，否则 Confirm/Cancel 阶段拿到的全是 null。**

## 🔍 日志查看

启用 SQL 与业务日志：

```yaml
logging:
  level:
    org.springframework.jdbc: DEBUG
    com.jl.seata: DEBUG
```

事务相关关键字：

- `begin new global transaction` —— 全局事务开始
- `branch register` —— 分支事务注册
- `Try阶段` / `Confirm阶段` / `Cancel阶段` —— TCC 各阶段（项目自定义日志）
- `global transaction commit` / `branch rollback` —— 提交 / 回滚

## ⚠️ 常见问题

| 现象 | 原因 / 解决 |
| --- | --- |
| Dubbo 注册到 `169.254.x.x`、互调超时 | 多网卡环境，显式配置 `dubbo.protocol.host` 或 `DUBBO_IP_TO_REGISTRY` |
| TCC `Confirm` 阶段参数为 null | 实现类方法参数缺少 `@BusinessActionContextParameter`（接口注解不会自动继承） |
| TCC `Confirm` 报"未找到待确认订单" | 检查 `order_tbl` 是否有 `order_status / transaction_mode / xid` 三列，且 Try 阶段写入了真实 XID |
| 下单接口报商品/账户不存在 | `sql/*.sql` 仅建表不灌数据，需要先 `INSERT` 一条 `account_tbl` 和 `storage_tbl` 测试数据 |
| AT 回滚失败 | 业务库缺少 `undo_log` 表 |
| 启动失败：端口冲突 | 修改 `application.yml` 中 HTTP / Dubbo / QoS 端口 |
| 编译失败 | 确认 `JAVA_HOME` 指向 JDK 25 |

## 📝 关键配置

### Seata

```yaml
seata:
  enabled: true
  application-id: ${spring.application.name}
  tx-service-group: default_tx_group
  service:
    vgroup-mapping:
      default_tx_group: default
    grouplist:
      default: 127.0.0.1:8091
  registry:
    type: file
  config:
    type: file
```

### Dubbo

```yaml
dubbo:
  registry:
    address: nacos://localhost:8848
    register-mode: instance
  protocol:
    name: tri
    port: 50050
    # host: 192.168.1.6   # 多网卡环境建议显式指定
```

## 🛠️ 开发指南

### 新增分支服务

1. 在 `xxx-api` 中定义接口（按需提供 AT / TCC 两份）
2. 在 `xxx-server` 中实现接口；TCC 实现要补齐 **幂等 / 空回滚 / 悬挂** 三种场景
3. 在 `business-server` 中通过 `@DubboReference` 引用并加入 `@GlobalTransactional` 编排

### 调整 TCC 业务

- 改动 `XxxServiceTccImpl` 时同步检查实现类方法参数上的 `@BusinessActionContextParameter`
- DAO SQL 列名要与表结构一致（曾踩过 `status` vs `order_status` 不一致导致 Confirm 找不到记录）

## 📚 参考资料

- [Seata 官方文档](https://seata.io/)
- [Apache Dubbo 文档](https://dubbo.apache.org/)
- [Spring Boot 文档](https://spring.io/projects/spring-boot)
- [Nacos 文档](https://nacos.io/)

## 📄 许可证

Apache License 2.0

---

**作者：** Zero
**项目状态：** 学习示例项目
**最后更新：** 2026-06-18
