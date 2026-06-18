package com.jl.seata.business.service;

public interface BusinessService {

    void atPurchase(String userId, String commodityCode, int orderCount);

    void tccPurchase(String userId, String commodityCode, int orderCount);

}
