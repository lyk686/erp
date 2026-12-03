package com.chengchuan.erp.service.impl;

import com.chengchuan.erp.common.CurrentActor;
import com.chengchuan.erp.entity.AuditLog;
import com.chengchuan.erp.mapper.AuditLogMapper;
import com.chengchuan.erp.service.AuditService;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AuditServiceImpl implements AuditService {
    private final AuditLogMapper auditLogMapper;

    @Override
    public void record(String action, String objectType, String objectNo, String detail) {
        recordAs(CurrentActor.username(), action, objectType, objectNo, detail);
    }

    @Override
    public void recordAs(
            String actor, String action, String objectType, String objectNo, String detail) {
        auditLogMapper.insert(
                new AuditLog()
                        .setActor(actor)
                        .setAction(action)
                        .setObjectType(objectType)
                        .setObjectNo(objectNo)
                        .setDetail(detail));
    }
}
