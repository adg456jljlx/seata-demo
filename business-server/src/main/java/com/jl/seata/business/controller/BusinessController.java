package com.jl.seata.business.controller;

import com.alibaba.fastjson2.JSON;
import com.jl.seata.business.base.dto.XiaDanRequest;
import com.jl.seata.business.service.BusinessService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/business")
@Slf4j
public class BusinessController {

    @Autowired
    BusinessService businessService;

    @RequestMapping("/at/xiadan")
    public void atXiaDan(@RequestBody XiaDanRequest req) {
        log.info("开始处理下单请求，模式：AT，req={}", JSON.toJSONString(req));
        businessService.atPurchase(req.getUserId(), req.getCommodityCode(), req.getOrderCount());
    }

    @RequestMapping("/tcc/xiadan")
    public void tccXiaDan(@RequestBody XiaDanRequest req) {
        log.info("开始处理下单请求，模式：TCC，req={}", JSON.toJSONString(req));
        try {
            businessService.tccPurchase(req.getUserId(), req.getCommodityCode(), req.getOrderCount());
            log.info("TCC模式购买成功");
        } catch (Exception e) {
            log.error("TCC模式购买失败", e);
        }
    }

}
