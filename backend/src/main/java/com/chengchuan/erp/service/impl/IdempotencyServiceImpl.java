package com.chengchuan.erp.service.impl;

import static com.chengchuan.erp.common.BusinessRules.*;

import com.chengchuan.erp.common.*;
import com.chengchuan.erp.entity.IdempotencyRecord;
import com.chengchuan.erp.mapper.AppUserMapper;
import com.chengchuan.erp.mapper.IdempotencyRecordMapper;
import com.chengchuan.erp.service.IdempotencyService;
import com.chengchuan.erp.vo.ActionResult;
import com.fasterxml.jackson.databind.ObjectMapper;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.function.Supplier;

@Service
@RequiredArgsConstructor
public class IdempotencyServiceImpl implements IdempotencyService {
    private final AppUserMapper userMapper;
    private final IdempotencyRecordMapper recordMapper;
    private final ObjectMapper objectMapper;

    /** 必须由已开启事务的业务 Service 调用，重放记录和业务结果一起提交。 */
    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public ActionResult execute(
            String key, String operation, Object request, Supplier<ActionResult> action) {
        if (key == null || !key.matches("[a-zA-Z0-9_-]{8,100}")) {
            throw new BusinessException(400, "缺少有效 Idempotency-Key");
        }
        String username = CurrentActor.username();
        var actor = found(userMapper.selectByUsername(username));
        userMapper.selectForUpdate(actor.getId());
        try {
            String fingerprint =
                    HexFormat.of()
                            .formatHex(
                                    MessageDigest.getInstance("SHA-256")
                                            .digest(
                                                    (operation
                                                                    + objectMapper
                                                                            .writeValueAsString(
                                                                                    request))
                                                            .getBytes(StandardCharsets.UTF_8)));
            var previous = recordMapper.selectByKey(username, key);
            if (previous != null) {
                require(previous.getFingerprint().equals(fingerprint), "同一个幂等键不能用于不同请求");
                return objectMapper.readValue(previous.getResponseBody(), ActionResult.class);
            }
            ActionResult result = action.get();
            recordMapper.insert(
                    new IdempotencyRecord()
                            .setUsername(username)
                            .setRequestKey(key)
                            .setFingerprint(fingerprint)
                            .setResponseBody(objectMapper.writeValueAsString(result)));
            return result;
        } catch (BusinessException | org.springframework.dao.DataAccessException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new IllegalStateException("幂等请求处理失败", exception);
        }
    }
}
