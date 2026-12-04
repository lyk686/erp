package com.chengchuan.erp.vo;

public record CurrentUserVO(
        long id, String username, String displayName, String role, String database,
        java.util.List<String> permissions) {}
