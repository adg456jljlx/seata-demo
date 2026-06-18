package com.jl.seata.stock.dao;

public class Storage {

    private int id;

    private String  commodity_code;

    private int count;

    public Storage() {
    }

    public Storage(int id, String commodity_code, int count) {
        this.id = id;
        this.commodity_code = commodity_code;
        this.count = count;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getCommodity_code() {
        return commodity_code;
    }

    public void setCommodity_code(String commodity_code) {
        this.commodity_code = commodity_code;
    }

    public int getCount() {
        return count;
    }

    public void setCount(int count) {
        this.count = count;
    }
}
