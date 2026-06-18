package com.jl.seata.stock.service;

import com.jl.seata.stock.api.StorageServiceTcc;
import com.jl.seata.stock.dao.StorageRepository;
import lombok.extern.slf4j.Slf4j;
import org.apache.dubbo.config.annotation.DubboService;
import org.apache.seata.rm.tcc.api.BusinessActionContext;
import org.apache.seata.rm.tcc.api.BusinessActionContextParameter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@DubboService
@Slf4j
public class StorageServiceTccImpl implements StorageServiceTcc {

    @Autowired
    StorageRepository storageRepository;

    @Transactional
    @Override
    public boolean prepareDeduct(@BusinessActionContextParameter(paramName = "commodityCode") String commodityCode,
                                 @BusinessActionContextParameter(paramName = "count") int count) {
        log.info("=== TCC模式 - 库存服务 Try阶段 ===");
        log.info("商品编码: {}, 冻结数量: {}", commodityCode, count);

        // 参数校验
        if (commodityCode == null || count <= 0) {
            log.error("Try阶段参数不合法: commodityCode={}, count={}", commodityCode, count);
            throw new IllegalArgumentException("参数不合法");
        }

        // 1. 检查库存是否充足
        Integer availableStock = storageRepository.getAvailableStock(commodityCode);
        if (availableStock == null) {
            log.error("商品不存在: {}", commodityCode);
            throw new RuntimeException("商品不存在");
        }

        if (availableStock < count) {
            log.error("库存不足，无法冻结。当前库存：{}, 需要冻结：{}", availableStock, count);
            throw new RuntimeException("库存不足，可用库存：" + availableStock + "，需要：" + count);
        }

        // 2. 冻结库存：从可用库存转入冻结库存
        int updated = storageRepository.freezeStock(commodityCode, count);
        if (updated > 0) {
            log.info("库存冻结成功！商品：{}, 冻结数量：{}", commodityCode, count);

            // 记录冻结后的状态
            Integer newAvailableStock = storageRepository.getAvailableStock(commodityCode);
            Integer frozenStock = storageRepository.getFrozenStock(commodityCode);
            log.info("冻结后状态 - 可用库存：{}, 冻结库存：{}", newAvailableStock, frozenStock);

            return true;
        }

        log.error("库存冻结失败");
        return false;
    }

    @Transactional
    @Override
    public boolean commit(BusinessActionContext context) {
        String commodityCode = (String) context.getActionContext("commodityCode");
        Integer count = (Integer) context.getActionContext("count");
        String xid = context.getXid();

        log.info("=== TCC模式 - 库存服务 Confirm阶段 ===");
        log.info("全局事务ID: {}, 商品：{}, 确认扣减数量：{}", xid, commodityCode, count);

        // Confirm阶段参数校验
        if (commodityCode == null || count == null) {
            log.error("Confirm阶段参数为空，无法继续执行");
            return false;
        }

        // 1. 检查冻结库存是否足够
        Integer frozenStock = storageRepository.getFrozenStock(commodityCode);
        if (frozenStock == null || frozenStock < count) {
            log.error("冻结库存不足，无法扣减。当前冻结库存：{}", frozenStock);
            return false;
        }

        // 2. 真正扣减库存：从冻结库存中扣除
        int updated = storageRepository.deductFrozenStock(commodityCode, count);
        if (updated > 0) {
            log.info("冻结库存扣减成功！商品：{}, 扣减数量：{}", commodityCode, count);

            // 记录扣减后的状态
            Integer remainingFrozenStock = storageRepository.getFrozenStock(commodityCode);
            log.info("扣减后状态 - 剩余冻结库存：{}", remainingFrozenStock);

            return true;
        }

        log.error("冻结库存扣减失败");
        return false;
    }

    @Transactional
    @Override
    public boolean rollback(BusinessActionContext context) {
        String commodityCode = (String) context.getActionContext("commodityCode");
        Integer count = (Integer) context.getActionContext("count");
        String xid = context.getXid();

        log.info("=== TCC模式 - 库存服务 Cancel阶段 ===");
        log.info("全局事务ID: {}, 商品：{}, 释放冻结数量：{}", xid, commodityCode, count);

        // 空回滚处理：如果Try阶段没有成功执行，参数会为null
        if (commodityCode == null || count == null) {
            log.warn("Cancel阶段参数为空，可能Try阶段未成功执行，执行空回滚直接返回成功");
            return true; // 空回滚，直接返回成功
        }

        // 1. 检查是否有足够的冻结库存可以释放
        Integer frozenStock = storageRepository.getFrozenStock(commodityCode);
        if (frozenStock == null || frozenStock < count) {
            log.warn("冻结库存不足或为空，可能已回滚。当前冻结库存：{}", frozenStock);
            // 这里可以认为是幂等回滚，直接返回成功
            return true;
        }

        // 2. 释放冻结库存：从冻结库存转回可用库存
        int updated = storageRepository.unfreezeStock(commodityCode, count);
        if (updated > 0) {
            log.info("冻结库存释放成功！商品：{}, 释放数量：{}", commodityCode, count);

            // 记录释放后的状态
            Integer newAvailableStock = storageRepository.getAvailableStock(commodityCode);
            Integer remainingFrozenStock = storageRepository.getFrozenStock(commodityCode);
            log.info("释放后状态 - 可用库存：{}, 冻结库存：{}", newAvailableStock, remainingFrozenStock);

            return true;
        }

        log.error("冻结库存释放失败");
        return false;
    }
}
