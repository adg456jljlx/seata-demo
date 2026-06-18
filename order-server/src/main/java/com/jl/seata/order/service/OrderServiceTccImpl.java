package com.jl.seata.order.service;

import com.jl.seata.order.api.OrderServiceTcc;
import com.jl.seata.order.dao.OrderRepository;
import lombok.extern.slf4j.Slf4j;
import org.apache.dubbo.config.annotation.DubboService;
import org.apache.seata.core.context.RootContext;
import org.apache.seata.rm.tcc.api.BusinessActionContext;
import org.apache.seata.rm.tcc.api.BusinessActionContextParameter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@DubboService
@Slf4j
public class OrderServiceTccImpl implements OrderServiceTcc {

    @Autowired
    OrderRepository orderRepository;

    @Transactional
    @Override
    public boolean prepareCreate(@BusinessActionContextParameter(paramName = "userId") String userId,
                                 @BusinessActionContextParameter(paramName = "commodityCode") String commodityCode,
                                 @BusinessActionContextParameter(paramName = "count") int count) {
        log.info("=== TCC模式 - 订单服务 Try阶段 ===");
        log.info("用户ID: {}, 商品编码: {}, 订单数量: {}", userId, commodityCode, count);

        String xid = RootContext.getXID();
        // 创建待确认订单
        Integer orderId = orderRepository.createPendingOrder(xid, userId, commodityCode, count);
        if (orderId != null && orderId > 0) {
            log.info("待确认订单创建成功！订单ID：{}, XID：{}, 状态：PENDING", orderId, xid);

            // 查询创建的订单详情
            String orderDetail = orderRepository.getOrderDetail(orderId);
            log.info("订单详情：{}", orderDetail);

            return true;
        }

        log.error("待确认订单创建失败");
        return false;
    }

    @Transactional
    @Override
    public boolean commit(BusinessActionContext context) {
        String userId = (String) context.getActionContext("userId");
        String commodityCode = (String) context.getActionContext("commodityCode");
        Integer count = (Integer) context.getActionContext("count");
        String xid = context.getXid();

        log.info("=== TCC模式 - 订单服务 Confirm阶段 ===");
        log.info("全局事务ID: {}, 用户ID：{}, 商品：{}, 数量：{}", xid, userId, commodityCode, count);

        // 确认订单：将状态从 PENDING 改为 CONFIRMED
        int updated = orderRepository.confirmOrder(xid);
        if (updated > 0) {
            log.info("订单确认成功！全局事务ID：{}", xid);

            // 查询确认后的订单状态
            String orderStatus = orderRepository.getOrderStatusByXid(xid);
            log.info("订单当前状态：{}", orderStatus);

            return true;
        }

        //如果没有找到待确认的订单，检查是否已经确认过（幂等性处理）
        String currentStatus = orderRepository.getOrderStatusByXid(xid);
        if ("CONFIRMED".equals(currentStatus)) {
            log.info("订单已经确认过，幂等返回成功");
            return true;
        }

        log.error("订单确认失败，未找到待确认订单");
        return false;
    }

    @Transactional
    @Override
    public boolean rollback(BusinessActionContext context) {
        String userId = (String) context.getActionContext("userId");
        String commodityCode = (String) context.getActionContext("commodityCode");
        Integer count = (Integer) context.getActionContext("count");
        String xid = context.getXid();

        log.info("=== TCC模式 - 订单服务 Cancel阶段 ===");
        log.info("全局事务ID: {}, 用户ID：{}, 商品：{}, 数量：{}", xid, userId, commodityCode, count);

        // 取消订单：将状态从 PENDING 改为 CANCELLED
        int updated = orderRepository.cancelOrder(xid);
        if (updated > 0) {
            log.info("订单取消成功！全局事务ID：{}", xid);

            // 查询取消后的订单状态
            String orderStatus = orderRepository.getOrderStatusByXid(xid);
            log.info("订单当前状态：{}", orderStatus);

            return true;
        }

        // 幂等性处理：检查是否已经取消过
        String currentStatus = orderRepository.getOrderStatusByXid(xid);
        if ("CANCELLED".equals(currentStatus)) {
            log.info("订单已经取消过，幂等返回成功");
            return true;
        }

        // 空回滚处理：可能Try阶段未执行
        if (currentStatus == null) {
            log.warn("空回滚：未找到对应订单，Try阶段可能未执行");
            return true;
        }

        log.error("订单取消失败");
        return false;
    }
}
