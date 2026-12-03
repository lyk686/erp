package com.chengchuan.erp.service;

import com.chengchuan.erp.dto.*;
import com.chengchuan.erp.vo.*;

import java.util.List;

public interface UserService {
    List<String> ROLES = List.of("ADMIN", "OPERATOR", "BUYER", "WAREHOUSE", "FINANCE", "VIEWER");

    ActionResult create(UserCreateRequest request, String key);

    ActionResult update(long id, UserUpdateRequest request, String key);

    SessionStatusVO changePassword(long id, PasswordChangeRequest request);
}
