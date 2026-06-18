package com.jl.seata.order.api;

public interface OrderService {

    void createOrder(String userId, String commodityCode, int count);

}
