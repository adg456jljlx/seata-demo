# TCC 模式请求示例

## 发起请求

四个服务启动完毕后，使用 `postman` 或 `curl` 命令发起请求即可

```shell
curl --location 'http://127.0.0.1:8080/business/tcc/xiadan' \
--header 'Content-Type: application/json' \
--data '{
    "userId": "10086",
    "commodityCode": "cc001",
    "orderCount": 2
}'
```

## 成功情况

依次观察项目控制台，我们可以看到如下输出：

### business-server

从日志可以看出在实际处理业务逻辑之前，我们开启了一个全局事务，事务的`xid`=`192.168.1.6:8091:9161113500853108755`，并逐步执行本地或远程分支事务的Try阶段，当所有分支事务的Try阶段都执行成功后，作为TM会发起二阶段提交操作。
```text
2026-06-18 17:55:07.025 [http-nio-8080-exec-2] INFO  c.jl.seata.business.controller.BusinessController - 开始处理下单请求，模式：TCC，req={"commodityCode":"cc001","orderCount":2,"userId":"10086"}
2026-06-18 17:55:07.028 [http-nio-8080-exec-2] INFO  org.apache.seata.tm.TransactionManagerHolder - TransactionManager Singleton org.apache.seata.tm.DefaultTransactionManager@2375f16f
2026-06-18 17:55:07.033 [http-nio-8080-exec-2] INFO  org.apache.seata.tm.api.DefaultGlobalTransaction - Begin new global transaction [192.168.1.6:8091:9161113500853108755]
2026-06-18 17:55:07.033 [http-nio-8080-exec-2] INFO  com.jl.seata.business.service.BusinessServiceImpl - === TCC模式开始处理购买请求 ===
2026-06-18 17:55:07.033 [http-nio-8080-exec-2] INFO  com.jl.seata.business.service.BusinessServiceImpl - 用户ID: 10086, 商品编码: cc001, 购买数量: 2
2026-06-18 17:55:07.033 [http-nio-8080-exec-2] INFO  com.jl.seata.business.service.BusinessServiceImpl - TCC Try阶段 - 冻结库存...
2026-06-18 17:55:07.169 [http-nio-8080-exec-2] INFO  com.jl.seata.business.service.BusinessServiceImpl - TCC Try阶段 - 创建待确认订单...
2026-06-18 17:55:07.241 [http-nio-8080-exec-2] INFO  com.jl.seata.business.service.BusinessServiceImpl - TCC Try阶段 - 冻结账户金额...
2026-06-18 17:55:07.319 [http-nio-8080-exec-2] INFO  com.jl.seata.business.service.BusinessServiceImpl - === TCC Try阶段完成，Seata将自动协调Confirm/Cancel阶段 ===
2026-06-18 17:55:07.319 [http-nio-8080-exec-2] INFO  org.apache.seata.tm.api.DefaultGlobalTransaction - transaction 192.168.1.6:8091:9161113500853108755 will be commit
2026-06-18 17:55:07.348 [http-nio-8080-exec-2] INFO  org.apache.seata.tm.api.DefaultGlobalTransaction - transaction end, xid = 192.168.1.6:8091:9161113500853108755
2026-06-18 17:55:07.348 [http-nio-8080-exec-2] INFO  org.apache.seata.tm.api.DefaultGlobalTransaction - [192.168.1.6:8091:9161113500853108755] commit status: Committed
2026-06-18 17:55:07.348 [http-nio-8080-exec-2] INFO  c.jl.seata.business.controller.BusinessController - TCC模式购买成功
```

### stock-server

`stock`服务在Try阶段进行了库存冻结操作，实际在二阶段提交的时候才进行冻结库存的扣减
```text
2026-06-18 17:55:07.136 [DubboServerHandler-169.254.140.244:50053-thread-2] INFO  o.a.s.c.l.EnhancedServiceLoader$InnerEnhancedServiceLoader - Load compatible class io.seata.integration.tx.api.json.JsonParser
2026-06-18 17:55:07.139 [DubboServerHandler-169.254.140.244:50053-thread-2] INFO  org.apache.seata.rm.AbstractResourceManager - branch register success, xid:192.168.1.6:8091:9161113500853108755, branchId:9161113500853108756, lockKeys:null
2026-06-18 17:55:07.143 [DubboServerHandler-169.254.140.244:50053-thread-2] INFO  com.jl.seata.stock.service.StorageServiceTccImpl - === TCC模式 - 库存服务 Try阶段 ===
2026-06-18 17:55:07.143 [DubboServerHandler-169.254.140.244:50053-thread-2] INFO  com.jl.seata.stock.service.StorageServiceTccImpl - 商品编码: cc001, 冻结数量: 2
2026-06-18 17:55:07.150 [DubboServerHandler-169.254.140.244:50053-thread-2] INFO  com.jl.seata.stock.service.StorageServiceTccImpl - 库存冻结成功！商品：cc001, 冻结数量：2
2026-06-18 17:55:07.151 [DubboServerHandler-169.254.140.244:50053-thread-2] INFO  com.jl.seata.stock.service.StorageServiceTccImpl - 冻结后状态 - 可用库存：999975, 冻结库存：10
2026-06-18 17:55:07.324 [rpcDispatch_RMROLE_1_1_22] INFO  o.a.s.c.r.processor.client.RmBranchCommitProcessor - rm client handle branch commit process:BranchCommitRequest{xid='192.168.1.6:8091:9161113500853108755', branchId=9161113500853108756, branchType=TCC, resourceId='storageTcc', applicationData='{"actionContext":{"action-start-time":1781776507135,"useTCCFence":false,"sys::prepare":"prepareDeduct","commodityCode":"cc001","count":2,"sys::rollback":"rollback","sys::commit":"commit","isolation":-1,"host-name":"169.254.140.244","actionName":"storageTcc"}}'}
2026-06-18 17:55:07.324 [rpcDispatch_RMROLE_1_1_22] INFO  org.apache.seata.rm.AbstractRMHandler - Branch committing: 192.168.1.6:8091:9161113500853108755 9161113500853108756 storageTcc {"actionContext":{"action-start-time":1781776507135,"useTCCFence":false,"sys::prepare":"prepareDeduct","commodityCode":"cc001","count":2,"sys::rollback":"rollback","sys::commit":"commit","isolation":-1,"host-name":"169.254.140.244","actionName":"storageTcc"}}
2026-06-18 17:55:07.325 [rpcDispatch_RMROLE_1_1_22] INFO  com.jl.seata.stock.service.StorageServiceTccImpl - === TCC模式 - 库存服务 Confirm阶段 ===
2026-06-18 17:55:07.325 [rpcDispatch_RMROLE_1_1_22] INFO  com.jl.seata.stock.service.StorageServiceTccImpl - 全局事务ID: 192.168.1.6:8091:9161113500853108755, 商品：cc001, 确认扣减数量：2
2026-06-18 17:55:07.327 [rpcDispatch_RMROLE_1_1_22] INFO  com.jl.seata.stock.service.StorageServiceTccImpl - 冻结库存扣减成功！商品：cc001, 扣减数量：2
2026-06-18 17:55:07.327 [rpcDispatch_RMROLE_1_1_22] INFO  com.jl.seata.stock.service.StorageServiceTccImpl - 扣减后状态 - 剩余冻结库存：8
2026-06-18 17:55:07.328 [rpcDispatch_RMROLE_1_1_22] INFO  org.apache.seata.rm.AbstractResourceManager - TCC resource commit result : true, xid: 192.168.1.6:8091:9161113500853108755, branchId: 9161113500853108756, resourceId: storageTcc
2026-06-18 17:55:07.329 [rpcDispatch_RMROLE_1_1_22] INFO  org.apache.seata.rm.AbstractRMHandler - Branch commit result: PhaseTwo_Committed
```

### order-server

订单服务在Try阶段主要是生成一个 PENDING 状态的订单，二阶段提交订单更新成 CONFIRMED。二阶段如果是回滚，则更新成 CANCELLED
```text
2026-06-18 17:55:07.218 [DubboServerHandler-169.254.140.244:50052-thread-2] INFO  o.a.s.c.l.EnhancedServiceLoader$InnerEnhancedServiceLoader - Load compatible class io.seata.integration.tx.api.json.JsonParser
2026-06-18 17:55:07.221 [DubboServerHandler-169.254.140.244:50052-thread-2] INFO  org.apache.seata.rm.AbstractResourceManager - branch register success, xid:192.168.1.6:8091:9161113500853108755, branchId:9161113500853108757, lockKeys:null
2026-06-18 17:55:07.225 [DubboServerHandler-169.254.140.244:50052-thread-2] INFO  com.jl.seata.order.service.OrderServiceTccImpl - === TCC模式 - 订单服务 Try阶段 ===
2026-06-18 17:55:07.225 [DubboServerHandler-169.254.140.244:50052-thread-2] INFO  com.jl.seata.order.service.OrderServiceTccImpl - 用户ID: 10086, 商品编码: cc001, 订单数量: 2
2026-06-18 17:55:07.230 [DubboServerHandler-169.254.140.244:50052-thread-2] INFO  com.jl.seata.order.service.OrderServiceTccImpl - 待确认订单创建成功！订单ID：11, XID：192.168.1.6:8091:9161113500853108755, 状态：PENDING
2026-06-18 17:55:07.233 [DubboServerHandler-169.254.140.244:50052-thread-2] INFO  com.jl.seata.order.service.OrderServiceTccImpl - 订单详情：订单ID：11, 用户：10086, 商品：cc001, 数量：2, 状态：PENDING, 模式：TCC, XID：192.168.1.6:8091:9161113500853108755
2026-06-18 17:55:07.335 [rpcDispatch_RMROLE_1_1_22] INFO  o.a.s.c.r.processor.client.RmBranchCommitProcessor - rm client handle branch commit process:BranchCommitRequest{xid='192.168.1.6:8091:9161113500853108755', branchId=9161113500853108757, branchType=TCC, resourceId='orderTcc', applicationData='{"actionContext":{"action-start-time":1781776507216,"useTCCFence":false,"sys::prepare":"prepareCreate","commodityCode":"cc001","count":2,"sys::rollback":"rollback","sys::commit":"commit","isolation":-1,"host-name":"169.254.140.244","userId":"10086","actionName":"orderTcc"}}'}
2026-06-18 17:55:07.335 [rpcDispatch_RMROLE_1_1_22] INFO  org.apache.seata.rm.AbstractRMHandler - Branch committing: 192.168.1.6:8091:9161113500853108755 9161113500853108757 orderTcc {"actionContext":{"action-start-time":1781776507216,"useTCCFence":false,"sys::prepare":"prepareCreate","commodityCode":"cc001","count":2,"sys::rollback":"rollback","sys::commit":"commit","isolation":-1,"host-name":"169.254.140.244","userId":"10086","actionName":"orderTcc"}}
2026-06-18 17:55:07.336 [rpcDispatch_RMROLE_1_1_22] INFO  com.jl.seata.order.service.OrderServiceTccImpl - === TCC模式 - 订单服务 Confirm阶段 ===
2026-06-18 17:55:07.336 [rpcDispatch_RMROLE_1_1_22] INFO  com.jl.seata.order.service.OrderServiceTccImpl - 全局事务ID: 192.168.1.6:8091:9161113500853108755, 用户ID：10086, 商品：cc001, 数量：2
2026-06-18 17:55:07.339 [rpcDispatch_RMROLE_1_1_22] INFO  com.jl.seata.order.service.OrderServiceTccImpl - 订单确认成功！全局事务ID：192.168.1.6:8091:9161113500853108755
2026-06-18 17:55:07.340 [rpcDispatch_RMROLE_1_1_22] INFO  com.jl.seata.order.service.OrderServiceTccImpl - 订单当前状态：CONFIRMED
2026-06-18 17:55:07.341 [rpcDispatch_RMROLE_1_1_22] INFO  org.apache.seata.rm.AbstractResourceManager - TCC resource commit result : true, xid: 192.168.1.6:8091:9161113500853108755, branchId: 9161113500853108757, resourceId: orderTcc
2026-06-18 17:55:07.341 [rpcDispatch_RMROLE_1_1_22] INFO  org.apache.seata.rm.AbstractRMHandler - Branch commit result: PhaseTwo_Committed
```

### account-server

账户服务和库存服务一样，Try阶段主要是冻结金额，二阶段提交扣减冻结金额，二阶段回滚恢复冻结金额到总额度中。

```text
2026-06-18 17:55:07.287 [DubboServerHandler-169.254.140.244:50051-thread-3] INFO  o.a.s.c.l.EnhancedServiceLoader$InnerEnhancedServiceLoader - Load compatible class io.seata.integration.tx.api.json.JsonParser
2026-06-18 17:55:07.290 [DubboServerHandler-169.254.140.244:50051-thread-3] INFO  org.apache.seata.rm.AbstractResourceManager - branch register success, xid:192.168.1.6:8091:9161113500853108755, branchId:9161113500853108758, lockKeys:null
2026-06-18 17:55:07.294 [DubboServerHandler-169.254.140.244:50051-thread-3] INFO  c.jl.seata.account.service.AccountServiceTccImpl - TCC模式 - 账户Try阶段：冻结用户金额, userId=10086, money=200
2026-06-18 17:55:07.305 [DubboServerHandler-169.254.140.244:50051-thread-3] INFO  c.jl.seata.account.service.AccountServiceTccImpl - 金额冻结成功
2026-06-18 17:55:07.343 [rpcDispatch_RMROLE_1_1_22] INFO  o.a.s.c.r.processor.client.RmBranchCommitProcessor - rm client handle branch commit process:BranchCommitRequest{xid='192.168.1.6:8091:9161113500853108755', branchId=9161113500853108758, branchType=TCC, resourceId='accountTcc', applicationData='{"actionContext":{"action-start-time":1781776507286,"useTCCFence":false,"money":200,"sys::prepare":"prepareFrozen","sys::rollback":"rollback","sys::commit":"commit","isolation":-1,"host-name":"169.254.140.244","userId":"10086","actionName":"accountTcc"}}'}
2026-06-18 17:55:07.344 [rpcDispatch_RMROLE_1_1_22] INFO  org.apache.seata.rm.AbstractRMHandler - Branch committing: 192.168.1.6:8091:9161113500853108755 9161113500853108758 accountTcc {"actionContext":{"action-start-time":1781776507286,"useTCCFence":false,"money":200,"sys::prepare":"prepareFrozen","sys::rollback":"rollback","sys::commit":"commit","isolation":-1,"host-name":"169.254.140.244","userId":"10086","actionName":"accountTcc"}}
2026-06-18 17:55:07.344 [rpcDispatch_RMROLE_1_1_22] INFO  c.jl.seata.account.service.AccountServiceTccImpl - TCC模式 - 账户Confirm阶段：确认扣减冻结金额, xid=192.168.1.6:8091:9161113500853108755, userId=10086, money=200
2026-06-18 17:55:07.345 [rpcDispatch_RMROLE_1_1_22] INFO  c.jl.seata.account.service.AccountServiceTccImpl - 冻结金额扣减成功
2026-06-18 17:55:07.346 [rpcDispatch_RMROLE_1_1_22] INFO  org.apache.seata.rm.AbstractResourceManager - TCC resource commit result : true, xid: 192.168.1.6:8091:9161113500853108755, branchId: 9161113500853108758, resourceId: accountTcc
2026-06-18 17:55:07.346 [rpcDispatch_RMROLE_1_1_22] INFO  org.apache.seata.rm.AbstractRMHandler - Branch commit result: PhaseTwo_Committed
```