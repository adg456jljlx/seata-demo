package com.jl.seata.stock.api;

public interface StorageService {

    /**
     * 扣除存储数量
     */
    void deduct(String commodityCode, int count);

}
