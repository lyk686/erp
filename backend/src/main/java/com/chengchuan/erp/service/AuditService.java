package com.chengchuan.erp.service;

public interface AuditService {
    void record(String action, String objectType, String objectNo, String detail);

    void recordAs(String actor, String action, String objectType, String objectNo, String detail);
}
