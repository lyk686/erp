package com.chengchuan.erp.common;

import com.chengchuan.erp.service.AuditService;
import com.chengchuan.erp.vo.ApiError;

import jakarta.servlet.http.HttpServletRequest;

import lombok.RequiredArgsConstructor;

import org.springframework.dao.*;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;

@RestControllerAdvice
@RequiredArgsConstructor
public class GlobalExceptionHandler {
    private final AuditService audit;

    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<ApiError> business(BusinessException exception) {
        return error(exception.status, exception.getMessage());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiError> validation(MethodArgumentNotValidException exception) {
        String message =
                exception.getBindingResult().getFieldErrors().stream()
                        .map(field -> field.getField() + "：" + field.getDefaultMessage())
                        .findFirst()
                        .orElse("请求参数不正确");
        return error(400, message);
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ApiError> integrity(Exception exception) {
        return error(409, "编码已存在、关联数据无效或数据范围不正确");
    }

    @ExceptionHandler(PessimisticLockingFailureException.class)
    public ResponseEntity<ApiError> concurrent(Exception exception) {
        return error(409, "记录正由其他操作修改，请刷新后重试");
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ApiError> denied(
            AccessDeniedException exception, HttpServletRequest request) {
        audit.record("拒绝访问", "SECURITY", request.getRequestURI(), "当前角色无权操作");
        return error(403, "当前角色无权操作");
    }

    @ExceptionHandler({
        org.springframework.http.converter.HttpMessageNotReadableException.class,
        org.springframework.web.method.annotation.MethodArgumentTypeMismatchException.class,
        org.springframework.web.bind.MissingRequestHeaderException.class
    })
    public ResponseEntity<ApiError> invalidInput(Exception exception) {
        return error(400, "请求格式或必要请求头不正确");
    }

    private ResponseEntity<ApiError> error(int status, String message) {
        return ResponseEntity.status(status).body(new ApiError(message, status));
    }
}
