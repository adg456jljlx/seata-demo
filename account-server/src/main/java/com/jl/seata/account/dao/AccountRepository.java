package com.jl.seata.account.dao;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class AccountRepository {

    @Autowired
    private JdbcTemplate jdbcTemplate;


    public int debit(String userId, int money) {
        String sql = "UPDATE account_tbl SET money = money - ? WHERE user_id = ?";
        return jdbcTemplate.update(sql, money, userId);
    }

    // TCC模式相关方法

    // 获取账户余额
    public int getBalance(String userId) {
        String sql = "SELECT money FROM account_tbl WHERE user_id = ?";
        return jdbcTemplate.queryForObject(sql, Integer.class, userId);
    }

    // 冻结金额：从可用余额转入冻结余额
    public int freezeMoney(String userId, int money) {
        String sql = "UPDATE account_tbl SET money = money - ?, frozen_money = frozen_money + ? WHERE user_id = ? AND money >= ?";
        return jdbcTemplate.update(sql, money, money, userId, money);
    }

    // 扣减冻结金额：从冻结余额中扣除
    public int deductFrozenMoney(String userId, Integer money) {
        String sql = "UPDATE account_tbl SET money = money - ?, frozen_money = frozen_money + ? WHERE user_id = ? AND money >= ?";
        return jdbcTemplate.update(sql, money, money, userId, money);
    }

    // 释放冻结金额：从冻结余额转回可用余额
    public int unfreezeMoney(String userId, Integer money) {
        String sql = "UPDATE account_tbl SET money = money + ?, frozen_money = frozen_money - ? WHERE user_id = ? AND frozen_money >= ?";
        return jdbcTemplate.update(sql, money, money, userId, money);
    }
}
