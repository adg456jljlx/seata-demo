# AT 模式请求示例

## 发起请求

四个服务启动完毕后，使用 `postman` 或 `curl` 命令发起请求即可

```shell
curl --location 'http://127.0.0.1:8080/business/at/xiadan' \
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

从日志可以看出在实际处理业务逻辑之前，我们开启了一个全局事务，事务的`xid`=`169.254.9.217:8091:7891090605794967599`，当所有远程分支事务成功执行结束后，全局事务被提交，事务结束。
```text
2026-06-17 22:57:03.634 [http-nio-8080-exec-1] INFO  c.jl.seata.business.controller.BusinessController - 开始处理下单请求，模式：AT，req={"commodityCode":"cc001","orderCount":2,"userId":"10086"}
2026-06-17 22:57:03.639 [http-nio-8080-exec-1] INFO  org.apache.seata.tm.TransactionManagerHolder - TransactionManager Singleton org.apache.seata.tm.DefaultTransactionManager@29c4c58a
2026-06-17 22:57:03.666 [http-nio-8080-exec-1] INFO  org.apache.seata.tm.api.DefaultGlobalTransaction - Begin new global transaction [169.254.9.217:8091:7891090605794967599]
2026-06-17 22:57:03.666 [http-nio-8080-exec-1] INFO  com.jl.seata.business.service.BusinessServiceImpl - 开始处理购买请求: userId=10086, commodityCode=cc001, orderCount=2
2026-06-17 22:57:03.666 [http-nio-8080-exec-1] DEBUG com.jl.seata.business.service.BusinessServiceImpl - 扣减库存: commodityCode=cc001, orderCount=2
2026-06-17 22:57:04.084 [http-nio-8080-exec-1] DEBUG com.jl.seata.business.service.BusinessServiceImpl - 生成订单: userId=10086, commodityCode=cc001, orderCount=2
2026-06-17 22:57:04.620 [http-nio-8080-exec-1] INFO  org.apache.seata.tm.api.DefaultGlobalTransaction - transaction 169.254.9.217:8091:7891090605794967599 will be commit
2026-06-17 22:57:04.625 [http-nio-8080-exec-1] INFO  org.apache.seata.tm.api.DefaultGlobalTransaction - transaction end, xid = 169.254.9.217:8091:7891090605794967599
2026-06-17 22:57:04.626 [http-nio-8080-exec-1] INFO  org.apache.seata.tm.api.DefaultGlobalTransaction - [169.254.9.217:8091:7891090605794967599] commit status: Committed
```

### stock-server

`business`服务中首先请求的是库存扣减服务，在库存扣减服务操作数据库时，由于识别到当前是在全局事务处理里过程中，故会向TC申请开启分支事务。在数据库操作完成并成功后，RM 会向 TC 提交分支事务的状态。
```text
2026-06-17 22:56:08.323 [NettyServerWorker-5-1] INFO  o.a.d.r.transport.netty4.NettyChannelHandler -  [DUBBO] The connection [id: 0x85f3b3d0, L:/192.168.1.6:50053 - R:/192.168.1.6:51603] of 192.168.1.6:51603 -> 192.168.1.6:50053 is established., dubbo version: 3.3.0, current host: 192.168.1.6
2026-06-17 22:57:03.716 [DubboServerHandler-192.168.1.6:50053-thread-3] INFO  com.jl.seata.stock.service.StorageServiceImpl - 开始请求库存扣减，请求参数：commodityCode=cc001，count=2
2026-06-17 22:57:03.718 [DubboServerHandler-192.168.1.6:50053-thread-3] INFO  com.jl.seata.stock.dao.StorageRepository - 库存扣减，请求参数：commodityCode=cc001，count=2
2026-06-17 22:57:04.063 [DubboServerHandler-192.168.1.6:50053-thread-3] INFO  org.apache.seata.rm.AbstractResourceManager - branch register success, xid:169.254.9.217:8091:7891090605794967599, branchId:7891090605794967600, lockKeys:storage_tbl:1
2026-06-17 22:57:04.066 [DubboServerHandler-192.168.1.6:50053-thread-3] WARN  o.a.s.c.l.EnhancedServiceLoader$InnerEnhancedServiceLoader - Load [org.apache.seata.rm.datasource.undo.parser.ProtostuffUndoLogParser] class fail: io/protostuff/runtime/IdStrategy
2026-06-17 22:57:04.066 [DubboServerHandler-192.168.1.6:50053-thread-3] WARN  o.a.s.c.l.EnhancedServiceLoader$InnerEnhancedServiceLoader - Load [org.apache.seata.rm.datasource.undo.parser.ForyUndoLogParser] class fail: org/apache/fory/ThreadSafeFory
2026-06-17 22:57:04.067 [DubboServerHandler-192.168.1.6:50053-thread-3] INFO  o.a.s.c.l.EnhancedServiceLoader$InnerEnhancedServiceLoader - Load compatible class io.seata.rm.datasource.undo.parser.spi.JacksonSerializer
2026-06-17 22:57:04.080 [DubboServerHandler-192.168.1.6:50053-thread-3] INFO  com.jl.seata.stock.dao.StorageRepository - 商品库存扣减成功
2026-06-17 22:57:04.671 [rpcDispatch_RMROLE_1_1_22] INFO  o.a.s.c.r.processor.client.RmBranchCommitProcessor - rm client handle branch commit process:BranchCommitRequest{xid='169.254.9.217:8091:7891090605794967599', branchId=7891090605794967600, branchType=AT, resourceId='jdbc:mysql://localhost:3306/seata_stock', applicationData='null'}
2026-06-17 22:57:04.672 [rpcDispatch_RMROLE_1_1_22] INFO  org.apache.seata.rm.AbstractRMHandler - Branch committing: 169.254.9.217:8091:7891090605794967599 7891090605794967600 jdbc:mysql://localhost:3306/seata_stock null
2026-06-17 22:57:04.672 [rpcDispatch_RMROLE_1_1_22] INFO  org.apache.seata.rm.AbstractRMHandler - Branch commit result: PhaseTwo_Committed
```

### order-server

库存扣减后我们需要开始生成订单，在订单生成之前，我需要对用户的账户进行扣款操作以便锁定金额。从订单服务的日志可以看出，账户扣款后，开启了自己的分支事务，订单生成成功后，数据库操作完毕，RM 向 TC 提交自己的分支事务状态。
```text
2026-06-17 22:57:04.103 [DubboServerHandler-192.168.1.6:50052-thread-2] INFO  com.jl.seata.order.service.OrderServiceImpl - 开始账户扣款，并生成订单
2026-06-17 22:57:04.103 [DubboServerHandler-192.168.1.6:50052-thread-2] INFO  com.jl.seata.order.service.OrderServiceImpl - 账户扣款，用户id:10086，扣款金额:100
2026-06-17 22:57:04.400 [DubboServerHandler-192.168.1.6:50052-thread-2] INFO  com.jl.seata.order.service.OrderServiceImpl - 开始生成订单
2026-06-17 22:57:04.580 [DubboServerHandler-192.168.1.6:50052-thread-2] INFO  o.a.s.c.l.EnhancedServiceLoader$InnerEnhancedServiceLoader - Load compatible class io.seata.rm.datasource.exec.InsertExecutor
2026-06-17 22:57:04.602 [DubboServerHandler-192.168.1.6:50052-thread-2] INFO  org.apache.seata.rm.AbstractResourceManager - branch register success, xid:169.254.9.217:8091:7891090605794967599, branchId:7891090605794967602, lockKeys:order_tbl:5
2026-06-17 22:57:04.604 [DubboServerHandler-192.168.1.6:50052-thread-2] WARN  o.a.s.c.l.EnhancedServiceLoader$InnerEnhancedServiceLoader - Load [org.apache.seata.rm.datasource.undo.parser.ProtostuffUndoLogParser] class fail: io/protostuff/runtime/IdStrategy
2026-06-17 22:57:04.605 [DubboServerHandler-192.168.1.6:50052-thread-2] WARN  o.a.s.c.l.EnhancedServiceLoader$InnerEnhancedServiceLoader - Load [org.apache.seata.rm.datasource.undo.parser.ForyUndoLogParser] class fail: org/apache/fory/ThreadSafeFory
2026-06-17 22:57:04.606 [DubboServerHandler-192.168.1.6:50052-thread-2] INFO  o.a.s.c.l.EnhancedServiceLoader$InnerEnhancedServiceLoader - Load compatible class io.seata.rm.datasource.undo.parser.spi.JacksonSerializer
2026-06-17 22:57:04.618 [DubboServerHandler-192.168.1.6:50052-thread-2] INFO  com.jl.seata.order.service.OrderServiceImpl - 订单生成成功
2026-06-17 22:57:04.686 [rpcDispatch_RMROLE_1_1_22] INFO  o.a.s.c.r.processor.client.RmBranchCommitProcessor - rm client handle branch commit process:BranchCommitRequest{xid='169.254.9.217:8091:7891090605794967599', branchId=7891090605794967602, branchType=AT, resourceId='jdbc:mysql://localhost:3306/seata_order', applicationData='null'}
2026-06-17 22:57:04.686 [rpcDispatch_RMROLE_1_1_22] INFO  org.apache.seata.rm.AbstractRMHandler - Branch committing: 169.254.9.217:8091:7891090605794967599 7891090605794967602 jdbc:mysql://localhost:3306/seata_order null
2026-06-17 22:57:04.686 [rpcDispatch_RMROLE_1_1_22] INFO  org.apache.seata.rm.AbstractRMHandler - Branch commit result: PhaseTwo_Committed
```

### account-server

账户服务只有对用户账户的操作，由于操作了数据库，故也开启了一个分支事务并最终完成提交。

```text
2026-06-17 22:57:04.138 [DubboServerHandler-192.168.1.6:50051-thread-3] INFO  com.jl.seata.account.service.AccountServiceImpl - 账户金额扣减，用户id:10086，扣减金额:100
2026-06-17 22:57:04.383 [DubboServerHandler-192.168.1.6:50051-thread-3] INFO  org.apache.seata.rm.AbstractResourceManager - branch register success, xid:169.254.9.217:8091:7891090605794967599, branchId:7891090605794967601, lockKeys:account_tbl:1
2026-06-17 22:57:04.385 [DubboServerHandler-192.168.1.6:50051-thread-3] WARN  o.a.s.c.l.EnhancedServiceLoader$InnerEnhancedServiceLoader - Load [org.apache.seata.rm.datasource.undo.parser.ProtostuffUndoLogParser] class fail: io/protostuff/runtime/IdStrategy
2026-06-17 22:57:04.386 [DubboServerHandler-192.168.1.6:50051-thread-3] WARN  o.a.s.c.l.EnhancedServiceLoader$InnerEnhancedServiceLoader - Load [org.apache.seata.rm.datasource.undo.parser.ForyUndoLogParser] class fail: org/apache/fory/ThreadSafeFory
2026-06-17 22:57:04.386 [DubboServerHandler-192.168.1.6:50051-thread-3] INFO  o.a.s.c.l.EnhancedServiceLoader$InnerEnhancedServiceLoader - Load compatible class io.seata.rm.datasource.undo.parser.spi.JacksonSerializer
2026-06-17 22:57:04.397 [DubboServerHandler-192.168.1.6:50051-thread-3] INFO  com.jl.seata.account.service.AccountServiceImpl - 账户金额扣减成功
2026-06-17 22:57:04.682 [rpcDispatch_RMROLE_1_1_22] INFO  o.a.s.c.r.processor.client.RmBranchCommitProcessor - rm client handle branch commit process:BranchCommitRequest{xid='169.254.9.217:8091:7891090605794967599', branchId=7891090605794967601, branchType=AT, resourceId='jdbc:mysql://localhost:3306/seata_account', applicationData='null'}
2026-06-17 22:57:04.683 [rpcDispatch_RMROLE_1_1_22] INFO  org.apache.seata.rm.AbstractRMHandler - Branch committing: 169.254.9.217:8091:7891090605794967599 7891090605794967601 jdbc:mysql://localhost:3306/seata_account null
2026-06-17 22:57:04.683 [rpcDispatch_RMROLE_1_1_22] INFO  org.apache.seata.rm.AbstractRMHandler - Branch commit result: PhaseTwo_Committed
```

## 失败情况

现在假设我们在订单生成的时候出现了异常，即抛出了订单生成失败的异常，在代码上我们直接 `throw` 一个异常进行模拟，调用接口再看看结果。从日志可以看出，TM 事务管理者感知到异常后会向 TC 发起回滚操作。TC 收到回滚通知后会通知所有的 RM 进行分支事务的回滚操作。

### order-server
```text
2026-06-17 23:52:26.697 [DubboServerHandler-169.254.218.41:50052-thread-2] INFO  com.jl.seata.order.service.OrderServiceImpl - 开始账户扣款，并生成订单
2026-06-17 23:52:26.698 [DubboServerHandler-169.254.218.41:50052-thread-2] INFO  com.jl.seata.order.service.OrderServiceImpl - 账户扣款，用户id:10086，扣款金额:100
2026-06-17 23:52:26.752 [DubboServerHandler-169.254.218.41:50052-thread-2] INFO  com.jl.seata.order.service.OrderServiceImpl - 开始生成订单
2026-06-17 23:52:26.752 [DubboServerHandler-169.254.218.41:50052-thread-2] DEBUG com.jl.seata.order.service.OrderServiceImpl - 生成订单异常了
2026-06-17 23:52:26.752 [DubboServerHandler-169.254.218.41:50052-thread-2] ERROR org.apache.dubbo.rpc.filter.ExceptionFilter -  [DUBBO] Got unchecked and undeclared exception which called by 169.254.218.41. service: com.jl.seata.order.api.OrderService, method: createOrder, exception: java.lang.RuntimeException: 订单生成异常了, dubbo version: 3.3.0, current host: 169.254.218.41, error code: 5-36. This may be caused by , go to https://dubbo.apache.org/faq/5/36 to find instructions. 
java.lang.RuntimeException: 订单生成异常了
	at com.jl.seata.order.service.OrderServiceImpl.createOrder(OrderServiceImpl.java:45)
	at com.jl.seata.order.service.OrderServiceImplDubboWrap0.invokeMethod(OrderServiceImplDubboWrap0.java)
	at org.apache.dubbo.rpc.proxy.javassist.JavassistProxyFactory$1.doInvoke(JavassistProxyFactory.java:89)
	at org.apache.dubbo.rpc.proxy.AbstractProxyInvoker.invoke(AbstractProxyInvoker.java:100)
	at org.apache.dubbo.config.invoker.DelegateProviderMetaDataInvoker.invoke(DelegateProviderMetaDataInvoker.java:55)
	at org.apache.dubbo.rpc.protocol.InvokerWrapper.invoke(InvokerWrapper.java:56)
	at org.apache.dubbo.rpc.filter.ClassLoaderCallbackFilter.invoke(ClassLoaderCallbackFilter.java:38)
	at org.apache.dubbo.rpc.cluster.filter.FilterChainBuilder$CopyOfFilterChainNode.invoke(FilterChainBuilder.java:349)
	at org.apache.dubbo.rpc.protocol.tri.h12.HttpContextCallbackFilter.invoke(HttpContextCallbackFilter.java:37)
	at org.apache.dubbo.rpc.cluster.filter.FilterChainBuilder$CopyOfFilterChainNode.invoke(FilterChainBuilder.java:349)
	at org.apache.dubbo.rpc.protocol.tri.rest.filter.RestFilterAdapter.invoke(RestFilterAdapter.java:38)
	at org.apache.dubbo.rpc.cluster.filter.FilterChainBuilder$CopyOfFilterChainNode.invoke(FilterChainBuilder.java:349)
	at com.alibaba.dubbo.rpc.Invoker$CompatibleInvoker.invoke(Invoker.java:77)
	at org.apache.seata.integration.dubbo.alibaba.AlibabaDubboTransactionProviderFilter.invoke(AlibabaDubboTransactionProviderFilter.java:46)
	at com.alibaba.dubbo.rpc.Filter.invoke(Filter.java:34)
	at org.apache.dubbo.rpc.cluster.filter.FilterChainBuilder$CopyOfFilterChainNode.invoke(FilterChainBuilder.java:349)
	at org.apache.dubbo.rpc.protocol.dubbo.filter.TraceFilter.invoke(TraceFilter.java:80)
	at org.apache.dubbo.rpc.cluster.filter.FilterChainBuilder$CopyOfFilterChainNode.invoke(FilterChainBuilder.java:349)
	at org.apache.dubbo.rpc.filter.TimeoutFilter.invoke(TimeoutFilter.java:45)
	at org.apache.dubbo.rpc.cluster.filter.FilterChainBuilder$CopyOfFilterChainNode.invoke(FilterChainBuilder.java:349)
	at org.apache.dubbo.seata.SeataTransactionPropagationProviderFilter.invoke(SeataTransactionPropagationProviderFilter.java:66)
	at org.apache.dubbo.rpc.cluster.filter.FilterChainBuilder$CopyOfFilterChainNode.invoke(FilterChainBuilder.java:349)
	at org.apache.dubbo.monitor.support.MonitorFilter.invoke(MonitorFilter.java:109)
	at org.apache.dubbo.rpc.cluster.filter.FilterChainBuilder$CopyOfFilterChainNode.invoke(FilterChainBuilder.java:349)
	at org.apache.dubbo.rpc.filter.ExceptionFilter.invoke(ExceptionFilter.java:55)
	at org.apache.dubbo.rpc.cluster.filter.FilterChainBuilder$CopyOfFilterChainNode.invoke(FilterChainBuilder.java:349)
	at org.apache.dubbo.rpc.filter.AccessLogFilter.invoke(AccessLogFilter.java:120)
	at org.apache.dubbo.rpc.cluster.filter.FilterChainBuilder$CopyOfFilterChainNode.invoke(FilterChainBuilder.java:349)
	at org.apache.dubbo.rpc.filter.GenericFilter.invoke(GenericFilter.java:222)
	at org.apache.dubbo.rpc.cluster.filter.FilterChainBuilder$CopyOfFilterChainNode.invoke(FilterChainBuilder.java:349)
	at org.apache.dubbo.rpc.protocol.tri.h12.HttpContextFilter.invoke(HttpContextFilter.java:50)
	at org.apache.dubbo.rpc.cluster.filter.FilterChainBuilder$CopyOfFilterChainNode.invoke(FilterChainBuilder.java:349)
	at org.apache.dubbo.rpc.filter.ClassLoaderFilter.invoke(ClassLoaderFilter.java:54)
	at org.apache.dubbo.rpc.cluster.filter.FilterChainBuilder$CopyOfFilterChainNode.invoke(FilterChainBuilder.java:349)
	at org.apache.dubbo.rpc.filter.EchoFilter.invoke(EchoFilter.java:41)
	at org.apache.dubbo.rpc.cluster.filter.FilterChainBuilder$CopyOfFilterChainNode.invoke(FilterChainBuilder.java:349)
	at org.apache.dubbo.metrics.filter.MetricsFilter.invoke(MetricsFilter.java:86)
	at org.apache.dubbo.metrics.filter.MetricsProviderFilter.invoke(MetricsProviderFilter.java:37)
	at org.apache.dubbo.rpc.cluster.filter.FilterChainBuilder$CopyOfFilterChainNode.invoke(FilterChainBuilder.java:349)
	at org.apache.dubbo.tracing.filter.ObservationReceiverFilter.invoke(ObservationReceiverFilter.java:59)
	at org.apache.dubbo.rpc.cluster.filter.FilterChainBuilder$CopyOfFilterChainNode.invoke(FilterChainBuilder.java:349)
	at org.apache.dubbo.rpc.filter.ProfilerServerFilter.invoke(ProfilerServerFilter.java:66)
	at org.apache.dubbo.rpc.cluster.filter.FilterChainBuilder$CopyOfFilterChainNode.invoke(FilterChainBuilder.java:349)
	at org.apache.dubbo.rpc.filter.ContextFilter.invoke(ContextFilter.java:191)
	at org.apache.dubbo.rpc.cluster.filter.FilterChainBuilder$CopyOfFilterChainNode.invoke(FilterChainBuilder.java:349)
	at org.apache.dubbo.rpc.cluster.filter.FilterChainBuilder$CallbackRegistrationInvoker.invoke(FilterChainBuilder.java:197)
	at org.apache.dubbo.rpc.protocol.tri.h12.AbstractServerCallListener.invoke(AbstractServerCallListener.java:69)
	at org.apache.dubbo.rpc.protocol.tri.h12.UnaryServerCallListener.onComplete(UnaryServerCallListener.java:50)
	at org.apache.dubbo.rpc.protocol.tri.h12.http2.GenericHttp2ServerTransportListener$Http2StreamingDecodeListener.onClose(GenericHttp2ServerTransportListener.java:201)
	at org.apache.dubbo.remoting.http12.message.DefaultListeningDecoder.close(DefaultListeningDecoder.java:47)
	at org.apache.dubbo.remoting.http12.message.StreamingDecoder$DefaultFragmentListener.onClose(StreamingDecoder.java:60)
	at org.apache.dubbo.remoting.http12.message.LengthFieldStreamingDecoder.deliver(LengthFieldStreamingDecoder.java:135)
	at org.apache.dubbo.remoting.http12.message.LengthFieldStreamingDecoder.close(LengthFieldStreamingDecoder.java:81)
	at org.apache.dubbo.rpc.protocol.tri.h12.http2.GenericHttp2ServerTransportListener.onDataCompletion(GenericHttp2ServerTransportListener.java:143)
	at org.apache.dubbo.rpc.protocol.tri.h12.http2.GenericHttp2ServerTransportListener.onDataCompletion(GenericHttp2ServerTransportListener.java:49)
	at org.apache.dubbo.rpc.protocol.tri.h12.AbstractServerTransportListener.doOnData(AbstractServerTransportListener.java:187)
	at org.apache.dubbo.rpc.protocol.tri.h12.AbstractServerTransportListener.lambda$onData$1(AbstractServerTransportListener.java:171)
	at org.apache.dubbo.common.threadpool.serial.SerializingExecutor.run(SerializingExecutor.java:105)
	at java.base/java.util.concurrent.ThreadPoolExecutor.runWorker(ThreadPoolExecutor.java:1090)
	at java.base/java.util.concurrent.ThreadPoolExecutor$Worker.run(ThreadPoolExecutor.java:614)
	at org.apache.dubbo.common.threadlocal.InternalRunnable.run(InternalRunnable.java:39)
	at java.base/java.lang.Thread.run(Thread.java:1474)

```

### account-server
```text
2026-06-17 23:52:26.721 [DubboServerHandler-192.168.1.6:50051-thread-11] INFO  com.jl.seata.account.service.AccountServiceImpl - 账户金额扣减，用户id:10086，扣减金额:100
2026-06-17 23:52:26.744 [DubboServerHandler-192.168.1.6:50051-thread-11] INFO  org.apache.seata.rm.AbstractResourceManager - branch register success, xid:169.254.9.217:8091:7891090605794967607, branchId:7891090605794967609, lockKeys:account_tbl:1
2026-06-17 23:52:26.749 [DubboServerHandler-192.168.1.6:50051-thread-11] INFO  com.jl.seata.account.service.AccountServiceImpl - 账户金额扣减成功
2026-06-17 23:52:26.783 [rpcDispatch_RMROLE_1_3_22] INFO  o.a.s.c.r.p.client.RmBranchRollbackProcessor - rm handle branch rollback process:BranchRollbackRequest{xid='169.254.9.217:8091:7891090605794967607', branchId=7891090605794967609, branchType=AT, resourceId='jdbc:mysql://localhost:3306/seata_account', applicationData='null'}
2026-06-17 23:52:26.783 [rpcDispatch_RMROLE_1_3_22] INFO  org.apache.seata.rm.AbstractRMHandler - Branch Rollbacking: 169.254.9.217:8091:7891090605794967607 7891090605794967609 jdbc:mysql://localhost:3306/seata_account
2026-06-17 23:52:26.813 [rpcDispatch_RMROLE_1_3_22] INFO  o.a.s.rm.datasource.undo.AbstractUndoLogManager - xid 169.254.9.217:8091:7891090605794967607 branch 7891090605794967609, undo_log deleted with GlobalFinished
2026-06-17 23:52:26.814 [rpcDispatch_RMROLE_1_3_22] INFO  org.apache.seata.rm.datasource.DataSourceManager - branch rollback success, xid:169.254.9.217:8091:7891090605794967607, branchId:7891090605794967609
2026-06-17 23:52:26.814 [rpcDispatch_RMROLE_1_3_22] INFO  org.apache.seata.rm.AbstractRMHandler - Branch Rollbacked result: PhaseTwo_Rollbacked

```

### stock-server
```text
2026-06-17 23:52:26.721 [DubboServerHandler-192.168.1.6:50051-thread-11] INFO  com.jl.seata.account.service.AccountServiceImpl - 账户金额扣减，用户id:10086，扣减金额:100
2026-06-17 23:52:26.744 [DubboServerHandler-192.168.1.6:50051-thread-11] INFO  org.apache.seata.rm.AbstractResourceManager - branch register success, xid:169.254.9.217:8091:7891090605794967607, branchId:7891090605794967609, lockKeys:account_tbl:1
2026-06-17 23:52:26.749 [DubboServerHandler-192.168.1.6:50051-thread-11] INFO  com.jl.seata.account.service.AccountServiceImpl - 账户金额扣减成功
2026-06-17 23:52:26.783 [rpcDispatch_RMROLE_1_3_22] INFO  o.a.s.c.r.p.client.RmBranchRollbackProcessor - rm handle branch rollback process:BranchRollbackRequest{xid='169.254.9.217:8091:7891090605794967607', branchId=7891090605794967609, branchType=AT, resourceId='jdbc:mysql://localhost:3306/seata_account', applicationData='null'}
2026-06-17 23:52:26.783 [rpcDispatch_RMROLE_1_3_22] INFO  org.apache.seata.rm.AbstractRMHandler - Branch Rollbacking: 169.254.9.217:8091:7891090605794967607 7891090605794967609 jdbc:mysql://localhost:3306/seata_account
2026-06-17 23:52:26.813 [rpcDispatch_RMROLE_1_3_22] INFO  o.a.s.rm.datasource.undo.AbstractUndoLogManager - xid 169.254.9.217:8091:7891090605794967607 branch 7891090605794967609, undo_log deleted with GlobalFinished
2026-06-17 23:52:26.814 [rpcDispatch_RMROLE_1_3_22] INFO  org.apache.seata.rm.datasource.DataSourceManager - branch rollback success, xid:169.254.9.217:8091:7891090605794967607, branchId:7891090605794967609
2026-06-17 23:52:26.814 [rpcDispatch_RMROLE_1_3_22] INFO  org.apache.seata.rm.AbstractRMHandler - Branch Rollbacked result: PhaseTwo_Rollbacked
```

### business-server
```text
2026-06-17 23:52:26.217 [http-nio-8080-exec-3] INFO  c.jl.seata.business.controller.BusinessController - 开始处理下单请求，模式：AT，req={"commodityCode":"cc001","orderCount":2,"userId":"10086"}
2026-06-17 23:52:26.237 [http-nio-8080-exec-3] INFO  org.apache.seata.tm.api.DefaultGlobalTransaction - Begin new global transaction [169.254.9.217:8091:7891090605794967607]
2026-06-17 23:52:26.237 [http-nio-8080-exec-3] INFO  com.jl.seata.business.service.BusinessServiceImpl - 开始处理购买请求: userId=10086, commodityCode=cc001, orderCount=2
2026-06-17 23:52:26.237 [http-nio-8080-exec-3] DEBUG com.jl.seata.business.service.BusinessServiceImpl - 扣减库存: commodityCode=cc001, orderCount=2
2026-06-17 23:52:26.644 [http-nio-8080-exec-3] DEBUG com.jl.seata.business.service.BusinessServiceImpl - 生成订单: userId=10086, commodityCode=cc001, orderCount=2
2026-06-17 23:52:26.773 [http-nio-8080-exec-3] INFO  org.apache.seata.tm.api.DefaultGlobalTransaction - transaction 169.254.9.217:8091:7891090605794967607 will be rollback
2026-06-17 23:52:26.841 [http-nio-8080-exec-3] INFO  org.apache.seata.tm.api.DefaultGlobalTransaction - transaction end, xid = 169.254.9.217:8091:7891090605794967607
2026-06-17 23:52:26.841 [http-nio-8080-exec-3] INFO  org.apache.seata.tm.api.DefaultGlobalTransaction - [169.254.9.217:8091:7891090605794967607] rollback status: Rollbacked
2026-06-17 23:52:26.844 [http-nio-8080-exec-3] ERROR o.a.c.c.C.[.[localhost].[/].[dispatcherServlet] - Servlet.service() for servlet [dispatcherServlet] in context with path [] threw exception [Request processing failed: java.lang.RuntimeException: 订单生成异常了] with root cause
java.lang.RuntimeException: 订单生成异常了
	at com.jl.seata.order.service.OrderServiceImpl.createOrder(OrderServiceImpl.java:45)
	at com.jl.seata.order.service.OrderServiceImplDubboWrap0.invokeMethod(OrderServiceImplDubboWrap0.java)
	at org.apache.dubbo.rpc.proxy.javassist.JavassistProxyFactory$1.doInvoke(JavassistProxyFactory.java:89)
	at org.apache.dubbo.rpc.proxy.AbstractProxyInvoker.invoke(AbstractProxyInvoker.java:100)
	at org.apache.dubbo.config.invoker.DelegateProviderMetaDataInvoker.invoke(DelegateProviderMetaDataInvoker.java:55)
	at org.apache.dubbo.rpc.protocol.InvokerWrapper.invoke(InvokerWrapper.java:56)
	at org.apache.dubbo.rpc.filter.ClassLoaderCallbackFilter.invoke(ClassLoaderCallbackFilter.java:38)
	at org.apache.dubbo.rpc.cluster.filter.FilterChainBuilder$CopyOfFilterChainNode.invoke(FilterChainBuilder.java:349)
	at org.apache.dubbo.rpc.protocol.tri.h12.HttpContextCallbackFilter.invoke(HttpContextCallbackFilter.java:37)
	at org.apache.dubbo.rpc.cluster.filter.FilterChainBuilder$CopyOfFilterChainNode.invoke(FilterChainBuilder.java:349)
	at org.apache.dubbo.rpc.protocol.tri.rest.filter.RestFilterAdapter.invoke(RestFilterAdapter.java:38)
	at org.apache.dubbo.rpc.cluster.filter.FilterChainBuilder$CopyOfFilterChainNode.invoke(FilterChainBuilder.java:349)
	at com.alibaba.dubbo.rpc.Invoker$CompatibleInvoker.invoke(Invoker.java:77)
	at org.apache.seata.integration.dubbo.alibaba.AlibabaDubboTransactionProviderFilter.invoke(AlibabaDubboTransactionProviderFilter.java:46)
	at com.alibaba.dubbo.rpc.Filter.invoke(Filter.java:34)
	at org.apache.dubbo.rpc.cluster.filter.FilterChainBuilder$CopyOfFilterChainNode.invoke(FilterChainBuilder.java:349)
	at org.apache.dubbo.rpc.protocol.dubbo.filter.TraceFilter.invoke(TraceFilter.java:80)
	at org.apache.dubbo.rpc.cluster.filter.FilterChainBuilder$CopyOfFilterChainNode.invoke(FilterChainBuilder.java:349)
	at org.apache.dubbo.rpc.filter.TimeoutFilter.invoke(TimeoutFilter.java:45)
	at org.apache.dubbo.rpc.cluster.filter.FilterChainBuilder$CopyOfFilterChainNode.invoke(FilterChainBuilder.java:349)
	at org.apache.dubbo.seata.SeataTransactionPropagationProviderFilter.invoke(SeataTransactionPropagationProviderFilter.java:66)
	at org.apache.dubbo.rpc.cluster.filter.FilterChainBuilder$CopyOfFilterChainNode.invoke(FilterChainBuilder.java:349)
	at org.apache.dubbo.monitor.support.MonitorFilter.invoke(MonitorFilter.java:109)
	at org.apache.dubbo.rpc.cluster.filter.FilterChainBuilder$CopyOfFilterChainNode.invoke(FilterChainBuilder.java:349)
	at org.apache.dubbo.rpc.filter.ExceptionFilter.invoke(ExceptionFilter.java:55)
	at org.apache.dubbo.rpc.cluster.filter.FilterChainBuilder$CopyOfFilterChainNode.invoke(FilterChainBuilder.java:349)
	at org.apache.dubbo.rpc.filter.AccessLogFilter.invoke(AccessLogFilter.java:120)
	at org.apache.dubbo.rpc.cluster.filter.FilterChainBuilder$CopyOfFilterChainNode.invoke(FilterChainBuilder.java:349)
	at org.apache.dubbo.rpc.filter.GenericFilter.invoke(GenericFilter.java:222)
	at org.apache.dubbo.rpc.cluster.filter.FilterChainBuilder$CopyOfFilterChainNode.invoke(FilterChainBuilder.java:349)
	at org.apache.dubbo.rpc.protocol.tri.h12.HttpContextFilter.invoke(HttpContextFilter.java:50)
	at org.apache.dubbo.rpc.cluster.filter.FilterChainBuilder$CopyOfFilterChainNode.invoke(FilterChainBuilder.java:349)
	at org.apache.dubbo.rpc.filter.ClassLoaderFilter.invoke(ClassLoaderFilter.java:54)
	at org.apache.dubbo.rpc.cluster.filter.FilterChainBuilder$CopyOfFilterChainNode.invoke(FilterChainBuilder.java:349)
	at org.apache.dubbo.rpc.filter.EchoFilter.invoke(EchoFilter.java:41)
	at org.apache.dubbo.rpc.cluster.filter.FilterChainBuilder$CopyOfFilterChainNode.invoke(FilterChainBuilder.java:349)
	at org.apache.dubbo.metrics.filter.MetricsFilter.invoke(MetricsFilter.java:86)
	at org.apache.dubbo.metrics.filter.MetricsProviderFilter.invoke(MetricsProviderFilter.java:37)
	at org.apache.dubbo.rpc.cluster.filter.FilterChainBuilder$CopyOfFilterChainNode.invoke(FilterChainBuilder.java:349)
	at org.apache.dubbo.tracing.filter.ObservationReceiverFilter.invoke(ObservationReceiverFilter.java:59)
	at org.apache.dubbo.rpc.cluster.filter.FilterChainBuilder$CopyOfFilterChainNode.invoke(FilterChainBuilder.java:349)
	at org.apache.dubbo.rpc.filter.ProfilerServerFilter.invoke(ProfilerServerFilter.java:66)
	at org.apache.dubbo.rpc.cluster.filter.FilterChainBuilder$CopyOfFilterChainNode.invoke(FilterChainBuilder.java:349)
	at org.apache.dubbo.rpc.filter.ContextFilter.invoke(ContextFilter.java:191)
	at org.apache.dubbo.rpc.cluster.filter.FilterChainBuilder$CopyOfFilterChainNode.invoke(FilterChainBuilder.java:349)
	at org.apache.dubbo.rpc.cluster.filter.FilterChainBuilder$CallbackRegistrationInvoker.invoke(FilterChainBuilder.java:197)
	at org.apache.dubbo.rpc.protocol.tri.h12.AbstractServerCallListener.invoke(AbstractServerCallListener.java:69)
	at org.apache.dubbo.rpc.protocol.tri.h12.UnaryServerCallListener.onComplete(UnaryServerCallListener.java:50)
	at org.apache.dubbo.rpc.protocol.tri.h12.http2.GenericHttp2ServerTransportListener$Http2StreamingDecodeListener.onClose(GenericHttp2ServerTransportListener.java:201)
	at org.apache.dubbo.remoting.http12.message.DefaultListeningDecoder.close(DefaultListeningDecoder.java:47)
	at org.apache.dubbo.remoting.http12.message.StreamingDecoder$DefaultFragmentListener.onClose(StreamingDecoder.java:60)
	at org.apache.dubbo.remoting.http12.message.LengthFieldStreamingDecoder.deliver(LengthFieldStreamingDecoder.java:135)
	at org.apache.dubbo.remoting.http12.message.LengthFieldStreamingDecoder.close(LengthFieldStreamingDecoder.java:81)
	at org.apache.dubbo.rpc.protocol.tri.h12.http2.GenericHttp2ServerTransportListener.onDataCompletion(GenericHttp2ServerTransportListener.java:143)
	at org.apache.dubbo.rpc.protocol.tri.h12.http2.GenericHttp2ServerTransportListener.onDataCompletion(GenericHttp2ServerTransportListener.java:49)
	at org.apache.dubbo.rpc.protocol.tri.h12.AbstractServerTransportListener.doOnData(AbstractServerTransportListener.java:187)
	at org.apache.dubbo.rpc.protocol.tri.h12.AbstractServerTransportListener.lambda$onData$1(AbstractServerTransportListener.java:171)
	at org.apache.dubbo.common.threadpool.serial.SerializingExecutor.run(SerializingExecutor.java:105)
	at java.base/java.util.concurrent.ThreadPoolExecutor.runWorker(ThreadPoolExecutor.java:1090)
	at java.base/java.util.concurrent.ThreadPoolExecutor$Worker.run(ThreadPoolExecutor.java:614)
	at org.apache.dubbo.common.threadlocal.InternalRunnable.run(InternalRunnable.java:39)
	at java.base/java.lang.Thread.run(Thread.java:1474)

```