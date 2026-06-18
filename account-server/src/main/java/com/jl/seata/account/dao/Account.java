package com.jl.seata.account.dao;

public class Account {

    private int id;

    private String userId;

    private int money;

    public Account() {
    }

    public Account(int id, String userId, int money) {
        this.id = id;
        this.userId = userId;
        this.money = money;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }

    public int getMoney() {
        return money;
    }

    public void setMoney(int money) {
        this.money = money;
    }
}
