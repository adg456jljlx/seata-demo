package com.jl.seata.stock.service;

import com.jl.seata.stock.api.StorageService;
import com.jl.seata.stock.dao.StorageRepository;
import lombok.extern.slf4j.Slf4j;
import org.apache.dubbo.config.annotation.DubboService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
@DubboService
@Slf4j
public class StorageServiceImpl implements StorageService {

    @Autowired
    StorageRepository storageRepository;

    @Override
    public void deduct(String commodityCode, int count) {
        log.info("开始请求库存扣减，请求参数：commodityCode={}，count={}", commodityCode, count);
        storageRepository.deduct(commodityCode, count);
    }

}
