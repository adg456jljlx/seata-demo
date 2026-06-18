package com.jl.seata.account.service;

import com.jl.seata.account.api.AccountService;
import com.jl.seata.account.base.BusinessException;
import com.jl.seata.account.dao.AccountRepository;
import lombok.extern.slf4j.Slf4j;
import org.apache.dubbo.config.annotation.DubboService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
@DubboService
@Slf4j
public class AccountServiceImpl implements AccountService {

    @Autowired
    AccountRepository accountRepository;

    @Override
    public void debit(String userId, int money) {
        try {
            log.info("账户金额扣减，用户id:{}，扣减金额:{}", userId, money);
            int debit = accountRepository.debit(userId, money);
            if (debit > 0) {
                log.info("账户金额扣减成功");
            } else {
                log.info("账户金额扣减失败");
                throw new BusinessException(500, "账户金额扣减失败");
            }
        } catch (Exception e) {
            log.error("账户金额扣减异常", e);
            if (e instanceof BusinessException) {
                throw e;
            } else {
                throw new BusinessException(500, e.getMessage());
            }
        }

    }

}
