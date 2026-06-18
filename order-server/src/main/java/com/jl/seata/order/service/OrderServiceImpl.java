package com.jl.seata.order.service;

import com.jl.seata.account.api.AccountService;
import com.jl.seata.order.api.OrderService;
import com.jl.seata.order.dao.Order;
import com.jl.seata.order.dao.OrderRepository;
import lombok.extern.slf4j.Slf4j;
import org.apache.dubbo.config.annotation.DubboReference;
import org.apache.dubbo.config.annotation.DubboService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
@DubboService
@Slf4j
public class OrderServiceImpl implements OrderService {

    @Autowired
    OrderRepository orderRepository;

    @DubboReference(check = false)
    AccountService accountService;


    @Override
    public void createOrder(String userId, String commodityCode, int orderCount) {
        log.info("开始账户扣款，并生成订单");
        //商品金额
        int orderMoney = calculate(commodityCode, orderCount);

        //账户扣款
        log.info("账户扣款，用户id:{}，扣款金额:{}", userId, orderMoney);
        accountService.debit(userId, orderMoney);

        //生成订单
        log.info("开始生成订单");
        Order order = new Order();
        order.setUserId(userId);
        order.setCommodityCode(commodityCode);
        order.setCount(orderCount);
        order.setMoney(orderMoney);

        //模拟执行异常触发TM向TC发起全局回滚操作

        /*if (true) {
            log.debug("生成订单异常了");
            throw new RuntimeException("订单生成异常了");
        }*/

        orderRepository.createOrder(order);
        log.info("订单生成成功");
    }

    private int calculate(String commodityCode, int orderCount) {
        if (commodityCode.equals("0001")) {
            return 200 * orderCount;
        } else if (commodityCode.equals("0002")) {
            return 100 * orderCount;
        } else {
            return 50 * orderCount;
        }
    }
}
