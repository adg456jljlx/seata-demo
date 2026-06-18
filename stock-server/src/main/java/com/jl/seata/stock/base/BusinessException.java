package com.jl.seata.stock.base;

public class BusinessException extends RuntimeException {

    private int code;

    private String msg;

    public BusinessException(int code, String msg) {
        super();
        this.code = code;
        this.msg = msg;
    }
}
