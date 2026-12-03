package com.chengchuan.erp.common;

public class BusinessException extends RuntimeException {
    public final int status;

    public BusinessException(String message) {
        this(409, message);
    }

    public BusinessException(int status, String message) {
        super(message);
        this.status = status;
    }
}
