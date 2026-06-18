package com.jl.seata.account.service;

import com.jl.seata.account.api.AccountServiceTcc;
import com.jl.seata.account.dao.AccountRepository;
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
public class AccountServiceTccImpl implements AccountServiceTcc {

    @Autowired
    AccountRepository accountRepository;

    @Transactional
    @Override
    public boolean prepareFrozen(@BusinessActionContextParameter(paramName = "userId") String userId,
                                 @BusinessActionContextParameter(paramName = "money") int money) {
        log.info("TCC模式 - 账户Try阶段：冻结用户金额, userId={}, money={}", userId, money);

        // 参数校验
        if (userId == null || userId.trim().isEmpty() || money <= 0) {
            log.error("Try阶段参数不合法: userId={}, money={}", userId, money);
            throw new IllegalArgumentException("参数不合法");
        }

        // 检查账户余额是否充足
        int balance = accountRepository.getBalance(userId);
        if (balance < money) {
            log.error("账户余额不足，无法冻结。当前余额：{}, 需要冻结： {} ", balance, money);
            throw new RuntimeException("账户余额不足");
        }

        // 冻结金额
        int updated = accountRepository.freezeMoney(userId, money);
        if (updated > 0) {
            log.info("金额冻结成功");
            return true;
        }

        log.error("金额冻结失败");
        return false;
    }

    @Transactional
    @Override
    public boolean commit(BusinessActionContext context) {
        String userId = (String) context.getActionContext("userId");
        Integer money = (Integer) context.getActionContext("money");
        String xid = context.getXid();

        log.info("TCC模式 - 账户Confirm阶段：确认扣减冻结金额, xid={}, userId={}, money={}", xid, userId, money);

        // Confirm阶段参数校验
        if (userId == null || money == null || money <= 0) {
            log.error("Confirm阶段参数不合法: userId={}, money={}", userId, money);
            return false;
        }

        // 真正扣款：从冻结金额中扣除
        int updated = accountRepository.deductFrozenMoney(userId, money);
        if (updated > 0) {
            log.info("冻结金额扣减成功");
            return true;
        }

        log.error("冻结金额扣减失败");
        return false;
    }

    @Transactional
    @Override
    public boolean rollback(BusinessActionContext context) {
        String userId = (String) context.getActionContext("userId");
        Integer money = (Integer) context.getActionContext("money");
        String xid = context.getXid();

        log.info("TCC模式 - 账户Cancel阶段：释放冻结金额, xid={}, userId={}, money={}", xid, userId, money);

        // 空回滚处理：如果Try阶段没有成功执行，参数会为null
        if (userId == null || money == null) {
            log.warn("Cancel阶段参数为空，可能Try阶段未成功执行，执行空回滚直接返回成功");
            return true; // 空回滚，直接返回成功
        }

        // 释放冻结金额
        int updated = accountRepository.unfreezeMoney(userId, money);
        if (updated > 0) {
            log.info("冻结金额释放成功");
            return true;
        }

        log.warn("冻结金额释放失败或已释放（幂等处理）");
        return false; // 幂等处理，返回成功
    }
}
