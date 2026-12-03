package com.chengchuan.erp.common;

import org.springframework.security.core.context.SecurityContextHolder;

public final class CurrentActor {
    private CurrentActor() {}

    public static String username() {
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        return authentication == null ? "system" : authentication.getName();
    }
}
