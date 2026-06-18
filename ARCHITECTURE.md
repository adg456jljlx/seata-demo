# 项目架构说明

## 📁 项目结构

```
seata-demo/
├── README.md                    # 项目说明文档
├── ARCHITECTURE.md              # 架构说明文档
├── AT.md                        # AT 模式说明
├── TCC.md                       # TCC 模式说明
├── pom.xml                      # Maven 父 POM
├── start.sh                     # 服务启动脚本
├── test.sh                      # 测试脚本
├── sql/                         # 三个独立库的建表脚本
│   ├── seata_account.sql
│   ├── seata_order.sql
│   └── seata_stock.sql
│
├── account-api/                 # 账户服务接口模块
│   └── src/main/java/com/jl/seata/account/api/
│       ├── AccountService.java          # AT 模式接口
│       └── AccountServiceTcc.java       # TCC 模式接口
│
├── account-server/              # 账户服务实现模块
│   └── src/main/
│       ├── java/com/jl/seata/account/
│       │   ├── AccountApplication.java
│       │   ├── service/
│       │   │   ├── AccountServiceImpl.java       # AT 模式实现
│       │   │   └── AccountServiceTccImpl.java    # TCC 模式实现
│       │   ├── dao/
│       │   │   ├── Account.java
│       │   │   └── AccountRepository.java
│       │   └── base/BusinessException.java
│       └── resources/application.yml
│
├── stock-api/                   # 库存服务接口模块
│   └── src/main/java/com/jl/seata/stock/api/
│       ├── StorageService.java          # AT 模式接口
│       └── StorageServiceTcc.java       # TCC 模式接口
│
├── stock-server/                # 库存服务实现模块
│   └── src/main/
│       ├── java/com/jl/seata/stock/
│       │   ├── StockApplication.java
│       │   ├── service/
│       │   │   ├── StorageServiceImpl.java
│       │   │   └── StorageServiceTccImpl.java
│       │   ├── dao/
│       │   │   ├── Storage.java
│       │   │   └── StorageRepository.java
│       │   └── base/BusinessException.java
│       └── resources/application.yml
│
├── order-api/                   # 订单服务接口模块
│   └── src/main/java/com/jl/seata/order/api/
│       ├── OrderService.java            # AT 模式接口
│       └── OrderServiceTcc.java         # TCC 模式接口
│
├── order-server/                # 订单服务实现模块
│   └── src/main/
│       ├── java/com/jl/seata/order/
│       │   ├── OrderApplication.java
│       │   ├── service/
│       │   │   ├── OrderServiceImpl.java
│       │   │   └── OrderServiceTccImpl.java
│       │   └── dao/
│       │       ├── Order.java
│       │       └── OrderRepository.java
│       └── resources/application.yml
│
└── business-server/             # 业务编排模块（事务发起方）
    └── src/main/
        ├── java/com/jl/seata/business/
        │   ├── BusinessApplication.java
        │   ├── controller/
        │   │   └── BusinessController.java       # /business/at/xiadan、/business/tcc/xiadan
        │   ├── service/
        │   │   ├── BusinessService.java
        │   │   └── BusinessServiceImpl.java      # @GlobalTransactional 入口
        │   └── base/
        │       ├── CommonResponse.java
        │       └── dto/XiaDanRequest.java
        └── resources/application.yml
```

## 🏗️ 架构分层

### 1. API 层（account-api / stock-api / order-api）
- **职责**：定义 Dubbo 服务接口契约
- **同时提供两套接口**：
  - `XxxService`：AT 模式接口
  - `XxxServiceTcc`：TCC 模式接口（含 `@TwoPhaseBusinessAction` 与 `@BusinessActionContextParameter`）

### 2. 服务层（account-server / stock-server / order-server）
- **职责**：分支事务的具体实现
- **同时维护两套实现**：
  - `XxxServiceImpl`：AT 模式，直接读写表
  - `XxxServiceTccImpl`：TCC 模式，实现 Try / Confirm（commit）/ Cancel（rollback）三阶段
- **技术栈**：Spring Boot 3.2.3、Spring JDBC、Apache Dubbo 3.3.0、Seata 2.6.0、JDK 25

### 3. 业务编排层（business-server）
- **职责**：通过 `@DubboReference` 调用三个分支服务，使用 `@GlobalTransactional` 发起全局事务
- **入口**：
  - `POST /business/at/xiadan` → AT 模式下单
  - `POST /business/tcc/xiadan` → TCC 模式下单

## 🔄 调用链路

### AT 模式
```
POST /business/at/xiadan
    ↓
BusinessServiceImpl.atPurchase()  [@GlobalTransactional]
    ├─→ StorageService.deduct()         (stock-server)  → UPDATE storage_tbl
    └─→ OrderService.createOrder()      (order-server)  → INSERT order_tbl
                                                         → AccountService.debit() (内部 Dubbo 调用) → UPDATE account_tbl
```

### TCC 模式
```
POST /business/tcc/xiadan
    ↓
BusinessServiceImpl.tccPurchase()  [@GlobalTransactional]
    ↓ Try 阶段（依次调用各分支的 prepareXxx）
    ├─→ StorageServiceTcc.prepareDeduct()    冻结库存：count → frozen_count
    ├─→ OrderServiceTcc.prepareCreate()      创建 PENDING 订单（写入 xid）
    └─→ AccountServiceTcc.prepareFrozen()    冻结金额：money → frozen_money
    ↓
Try 全部成功 → Seata TC 协调
    ├─ Confirm：各服务 commit() → 真正扣减冻结资源、订单置为 CONFIRMED
    └─ Cancel： 各服务 rollback() → 释放冻结资源、订单置为 CANCELLED
```

## 🗄️ 数据库设计

> 三个独立库各自包含 `undo_log` 表（AT 模式必需）。下面只列业务表。建表脚本位于 `sql/` 目录，按库一一对应。

### seata_account.account_tbl
| 字段 | 类型 | 说明 |
| --- | --- | --- |
| id | int | 主键 |
| user_id | varchar(255) | 用户 ID |
| money | int | 可用余额（AT/TCC 共用） |
| frozen_money | int | 冻结金额（**TCC 模式**） |
| last_order_id | int | 最近关联订单 ID（**SAGA 模式**预留） |

### seata_stock.storage_tbl
| 字段 | 类型 | 说明 |
| --- | --- | --- |
| id | int | 主键 |
| commodity_code | varchar(255) | 商品编码（唯一索引） |
| count | int | 可用库存（AT/TCC 共用） |
| frozen_count | int | 冻结库存（**TCC 模式**） |
| storage_status | varchar(20) | 库存状态（**SAGA 模式**预留），默认 `AVAILABLE` |

### seata_order.order_tbl
| 字段 | 类型 | 说明 |
| --- | --- | --- |
| id | int | 主键 |
| user_id | varchar(255) | 用户 ID |
| commodity_code | varchar(255) | 商品编码 |
| count | int | 订单数量 |
| money | int | 订单金额 |
| transaction_mode | varchar(20) | 事务模式：AT / TCC / SAGA / XA，默认 `AT` |
| order_status | varchar(20) | 订单状态：PENDING / CONFIRMED / CANCELLED / COMPLETED，默认 `PENDING` |
| xid | varchar(128) | 全局事务 ID（**TCC/SAGA** 用于按 XID 定位订单） |
| account_transferred | tinyint | 账户是否已扣款（**SAGA 模式**预留） |
| stock_deducted | tinyint | 库存是否已扣减（**SAGA 模式**预留） |

> 索引：`order_tbl` 在 `xid / transaction_mode / order_status` 上各有单列索引，便于按 XID 查找待确认订单与按模式过滤。

> 📌 SQL 脚本由 Navicat 导出，仅包含表结构，**不包含初始化数据**。运行前请自行 `INSERT` 测试数据，例如：
> ```sql
> INSERT INTO seata_account.account_tbl (user_id, money, frozen_money) VALUES ('10086', 10000, 0), ('10087', 5000, 0);
> INSERT INTO seata_stock.storage_tbl   (commodity_code, count, frozen_count) VALUES ('PRODUCT_001', 100, 0);
> ```

## 🌐 服务端口分配

| 服务 | HTTP 端口 | Dubbo 端口 | QoS 端口 |
| --- | --- | --- | --- |
| business-server | 8080 | 50050 | 22220 |
| account-server | 8081 | 50051 | 22221 |
| order-server | 8082 | 50052 | 22222 |
| stock-server | 8083 | 50053 | 22223 |

## 🔧 核心技术组件

### 1. 服务通信
- **Dubbo Triple 协议**：基于 HTTP/2 的 RPC
- **Nacos**：服务注册与发现（`localhost:8848`）

### 2. 分布式事务
- **Seata 2.6.0**，支持两种模式并存：
  - **AT 模式**：基于 `undo_log` 自动补偿，业务无侵入
  - **TCC 模式**：业务侧自行实现 Try / Confirm / Cancel，资源以"冻结"语义占位

### 3. 数据访问
- Spring `JdbcTemplate` + HikariCP + MySQL

## 🧩 TCC 模式关键约定

1. **接口侧注解**：在 `XxxServiceTcc` 接口的 Try 方法上声明
   ```java
   @TwoPhaseBusinessAction(name = "xxxTcc", commitMethod = "commit", rollbackMethod = "rollback")
   boolean prepareXxx(@BusinessActionContextParameter(paramName = "...") ...);
   ```
2. **实现侧也必须重复 `@BusinessActionContextParameter`**：Java 不会把接口上的参数注解传递给实现类，而 Seata 在 Provider 侧通过反射读取的是实现类方法参数注解。**缺失会导致 Confirm/Cancel 阶段拿到 null 参数。**
3. **Try 阶段必须写入 `xid`**：`order_tbl` 等需要"按 xid 找记录"的场景，Try 阶段就要把 `RootContext.getXID()` 写入数据，不要在 Confirm 阶段再回填。
4. **三大幂等场景**都要处理：
   - 幂等：Confirm/Cancel 可能被重复调用
   - 空回滚：Try 未执行就触发 Cancel
   - 悬挂：Cancel 先于 Try 到达
5. **Provider 侧才会触发 TCC 拦截器**：因为 Seata 的 `DubboRemotingParser` 只识别 `ServiceBean`/`ReferenceBean`，Consumer 侧的 `@DubboReference` 代理不会触发 TCC 包装。

## 📊 事务流程

### AT 模式
1. business-server 进入 `@GlobalTransactional` 方法，TC 分配 XID
2. 各分支事务正常执行，Seata 自动写入 `undo_log`
3. 主流程成功 → TC 协调全局提交（清理 `undo_log`）
4. 主流程异常 → TC 协调全局回滚（依据 `undo_log` 反向补偿）

### TCC 模式
1. business-server 进入 `@GlobalTransactional` 方法，TC 分配 XID
2. **Try 阶段**：依次调用三个分支的 `prepareXxx`，冻结资源 / 创建 PENDING 订单
3. Try 全部成功 → TC 调度各分支的 `commit`：扣减冻结资源、订单置为 CONFIRMED
4. Try 任一失败或抛异常 → TC 调度各分支的 `rollback`：释放冻结资源、订单置为 CANCELLED

## 🚀 部署架构

```
┌────────────────────────────────────────────┐
│          基础设施                           │
│  ┌──────────────┐  ┌──────────────┐        │
│  │   Nacos      │  │  Seata TC    │        │
│  │  :8848       │  │   :8091      │        │
│  └──────────────┘  └──────────────┘        │
├────────────────────────────────────────────┤
│          应用服务                           │
│  ┌──────────┐ ┌──────────┐ ┌──────────┐   │
│  │ account  │ │  stock   │ │  order   │   │
│  │  :8081   │ │  :8083   │ │  :8082   │   │
│  └──────────┘ └──────────┘ └──────────┘   │
│           ┌──────────────┐                  │
│           │   business   │  (事务发起方)     │
│           │    :8080     │                  │
│           └──────────────┘                  │
└────────────────────────────────────────────┘
                  │
                  ↓
┌────────────────────────────────────────────┐
│          MySQL                             │
│   seata_account / seata_stock / seata_order │
│   每个库内含 undo_log 表（AT 模式使用）       │
└────────────────────────────────────────────┘
```

## 🔍 监控与调试

- **Nacos 控制台**：http://localhost:8848/nacos （nacos / nacos）
- **应用日志**：`logs/` 目录；TCC 流程关键字 `Try阶段` / `Confirm阶段` / `Cancel阶段`
- **Seata 事务日志**：搜索 `global transaction` 或 XID

### 常见问题排查
- **Dubbo 注册到 169.254.x.x 链路本地地址**：在 provider 的 `application.yml` 配置 `dubbo.protocol.host`，或设置环境变量 `DUBBO_IP_TO_REGISTRY` / `DUBBO_IP_TO_BIND` 显式指定网卡 IP。
- **TCC Confirm/Cancel 收到 null 参数**：检查实现类方法参数上是否补齐 `@BusinessActionContextParameter`（接口注解不会自动继承）。
- **Confirm 找不到待确认订单**：确认 `order_tbl` 已扩列 `order_status / transaction_mode / xid`，且 Try 阶段写入了真实 XID（`RootContext.getXID()`）。
- **执行 SQL 后查不到测试数据**：`sql/` 下脚本只建表不灌数据，需要手工 `INSERT` 一条用户、一条商品后再下单。

## 🛠️ 开发建议

### 添加新分支服务
1. 新建 `xxx-api`，根据需要分别提供 AT、TCC 接口
2. 新建 `xxx-server`，实现接口；TCC 实现需补全幂等 / 空回滚 / 悬挂处理
3. 在 business-server 中通过 `@DubboReference` 引入并加入全局事务编排

### 调整 TCC 业务
- 修改 `XxxServiceTccImpl` 时，记得同步检查实现方法参数上的 `@BusinessActionContextParameter`
- DAO 层的 SQL 列名要和数据库实际列保持一致（历史问题：曾出现过 `status` vs `order_status` 不一致导致 Confirm 失败）

## 📝 配置要点

```yaml
# Seata
seata:
  enabled: true
  application-id: ${spring.application.name}
  tx-service-group: default_tx_group

# Dubbo
dubbo:
  registry:
    address: nacos://localhost:8848
  protocol:
    name: tri
    # 多网卡 / VPN 环境建议显式指定，避免注册到 169.254.x.x
    # host: 192.168.1.6
```

---

**说明**：本项目用于学习 Seata AT / TCC 两种模式，不代表生产可用配置；生产环境还需考虑高可用、监控、限流、加密等。
