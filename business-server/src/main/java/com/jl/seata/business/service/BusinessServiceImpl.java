package com.jl.seata.business.service;

import com.jl.seata.account.api.AccountService;
import com.jl.seata.account.api.AccountServiceTcc;
import com.jl.seata.order.api.OrderService;
import com.jl.seata.order.api.OrderServiceTcc;
import com.jl.seata.stock.api.StorageService;
import com.jl.seata.stock.api.StorageServiceTcc;
import lombok.extern.slf4j.Slf4j;
import org.apache.dubbo.config.annotation.DubboReference;
import org.apache.seata.spring.annotation.GlobalTransactional;
import org.springframework.stereotype.Service;

@Service
@Slf4j
public class BusinessServiceImpl implements BusinessService {

    /**
     * AT 模式相关RPC 服务
     */
    @DubboReference(check = false)
    StorageService storageService;

    @DubboReference(check = false)
    OrderService orderService;

    @DubboReference(check = false)
    AccountService accountService;

    /**
     * TCC 模式相关PRC 服务
     */
    @DubboReference(check = false)
    StorageServiceTcc storageServiceTcc;

    @DubboReference(check = false)
    OrderServiceTcc orderServiceTcc;

    @DubboReference(check = false)
    AccountServiceTcc accountServiceTcc;

    @GlobalTransactional(name = "at-purchase")
    @Override
    public void atPurchase(String userId, String commodityCode, int orderCount) {
        log.info("开始处理购买请求: userId={}, commodityCode={}, orderCount={}", userId, commodityCode, orderCount);

        //先扣减亏存
        log.debug("扣减库存: commodityCode={}, orderCount={}", commodityCode, orderCount);
        storageService.deduct(commodityCode, orderCount);

        //再生成订单
        log.debug("生成订单: userId={}, commodityCode={}, orderCount={}", userId, commodityCode, orderCount);
        orderService.createOrder(userId, commodityCode, orderCount);
    }

    @GlobalTransactional(name = "tcc-purchase", timeoutMills = 300000)
    @Override
    public void tccPurchase(String userId, String commodityCode, int orderCount) {
        log.info("=== TCC模式开始处理购买请求 ===");
        log.info("用户ID: {}, 商品编码: {}, 购买数量: {}", userId, commodityCode, orderCount);

        int totalPrice = orderCount * 100; //假设每个商品100元

        log.info("TCC Try阶段 - 冻结库存...");
        boolean stockResult = storageServiceTcc.prepareDeduct(commodityCode, orderCount);
        if (!stockResult) {
            throw new RuntimeException("TCC Try阶段：库存冻结失败");
        }

        // Try阶段：创建待确认订单
        log.info("TCC Try阶段 - 创建待确认订单...");
        boolean orderResult = orderServiceTcc.prepareCreate(userId, commodityCode, orderCount);
        if (!orderResult) {
            throw new RuntimeException("TCC Try阶段：订单创建失败");
        }

        // Try阶段：冻结账户金额
        log.info("TCC Try阶段 - 冻结账户金额...");
        boolean accountResult = accountServiceTcc.prepareFrozen(userId, totalPrice);
        if (!accountResult) {
            throw new RuntimeException("TCC Try阶段：账户金额冻结失败");
        }

        log.info("=== TCC Try阶段完成，Seata将自动协调Confirm/Cancel阶段 ===");

    }
}
