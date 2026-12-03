package com.chengchuan.erp.service.impl;

import static com.chengchuan.erp.common.BusinessRules.*;

import com.chengchuan.erp.common.CurrentActor;
import com.chengchuan.erp.dto.*;
import com.chengchuan.erp.entity.AppUser;
import com.chengchuan.erp.mapper.AppUserMapper;
import com.chengchuan.erp.service.*;
import com.chengchuan.erp.vo.*;

import lombok.RequiredArgsConstructor;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {
    private final AppUserMapper userMapper;
    private final PasswordEncoder encoder;
    private final AuditService audit;
    private final IdempotencyService idempotency;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ActionResult create(UserCreateRequest request, String key) {
        return idempotency.execute(
                key,
                "users",
                request,
                () -> {
                    AppUser user =
                            new AppUser()
                                    .setUsername(request.username())
                                    .setDisplayName(request.displayName())
                                    .setPasswordHash(encoder.encode(password(request.password())))
                                    .setRole(request.role())
                                    .setActive(true)
                                    .setAuthVersion(1);
                    userMapper.insert(user);
                    audit.record("创建用户", "USER", user.getUsername(), "分配角色 " + user.getRole());
                    return ActionResult.of(user.getId());
                });
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ActionResult update(long id, UserUpdateRequest request, String key) {
        return idempotency.execute(
                key,
                "users/" + id,
                request,
                () -> {
                    AppUser user = found(userMapper.selectForUpdate(id));
                    require(
                            !user.getUsername().equals(CurrentActor.username())
                                    || (request.active() && request.role().equals(user.getRole())),
                            "不能停用自己或更改自己的角色");
                    if ("ADMIN".equals(user.getRole())
                            && (!request.active() || !"ADMIN".equals(request.role()))) {
                        require(
                                userMapper.selectActiveAdministratorsForUpdate().size() > 1,
                                "必须保留至少一个可用管理员");
                    }
                    user.setDisplayName(request.displayName())
                            .setRole(request.role())
                            .setActive(request.active())
                            .setAuthVersion(user.getAuthVersion() + 1);
                    if (request.password() != null && !request.password().isBlank())
                        user.setPasswordHash(encoder.encode(password(request.password())));
                    userMapper.updateById(user);
                    audit.record("更新用户", "USER", user.getUsername(), "角色及状态更新，撤销原会话");
                    return ActionResult.of(id);
                });
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public SessionStatusVO changePassword(long id, PasswordChangeRequest request) {
        AppUser user = found(userMapper.selectForUpdate(id));
        require(encoder.matches(request.oldPassword(), user.getPasswordHash()), "原密码不正确");
        userMapper.updateById(
                user.setPasswordHash(encoder.encode(password(request.password())))
                        .setAuthVersion(user.getAuthVersion() + 1));
        audit.record("修改密码", "USER", user.getUsername(), "已撤销旧会话");
        return new SessionStatusVO(true);
    }
}
