package com.chengchuan.erp.service;

import com.chengchuan.erp.dto.*;
import com.chengchuan.erp.vo.*;

import java.util.List;

public interface UserService {
    List<String> ROLES = List.of("ADMIN", "SALES", "OPERATOR", "BUYER", "WAREHOUSE", "AFTER_SALES", "FINANCE", "VIEWER");

    ActionResult create(UserCreateRequest request, String key);

    ActionResult update(long id, UserUpdateRequest request, String key);

    SessionStatusVO changePassword(long id, PasswordChangeRequest request);
}
