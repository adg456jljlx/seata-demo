package com.jl.seata.account.api;

public interface AccountService {

    /**
     * 从账户中借出
     *
     * @param userId 用户id
     * @param money  金额
     */
    void debit(String userId, int money);

}
