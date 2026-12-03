package com.chengchuan.erp.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.chengchuan.erp.dto.PageQuery;
import com.chengchuan.erp.entity.*;
import com.chengchuan.erp.vo.*;

import org.apache.ibatis.annotations.*;

import java.util.List;

/** app_user 表的数据访问接口，业务规则不在此层实现。 */
public interface AppUserMapper extends BaseMapper<AppUser> {
    @Select("SELECT * FROM app_user WHERE id=#{id} FOR UPDATE")
    AppUser selectForUpdate(@Param("id") long id);

    @Select("SELECT * FROM app_user WHERE username=#{username}")
    AppUser selectByUsername(@Param("username") String username);

    @Select("SELECT * FROM app_user WHERE role='ADMIN' AND active=TRUE ORDER BY id FOR UPDATE")
    List<AppUser> selectActiveAdministratorsForUpdate();

    List<UserVO> selectPageRows(
            @Param("query") PageQuery query,
            @Param("limit") int limit,
            @Param("offset") int offset);

    long countPageRows(@Param("query") PageQuery query);
}
