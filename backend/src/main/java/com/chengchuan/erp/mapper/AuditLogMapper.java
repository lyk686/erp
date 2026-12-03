package com.chengchuan.erp.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.chengchuan.erp.dto.PageQuery;
import com.chengchuan.erp.entity.*;
import com.chengchuan.erp.vo.*;

import org.apache.ibatis.annotations.*;

import java.util.List;

/** audit_log 表的数据访问接口，业务规则不在此层实现。 */
public interface AuditLogMapper extends BaseMapper<AuditLog> {
    @Select("SELECT * FROM audit_log WHERE id=#{id} FOR UPDATE")
    AuditLog selectForUpdate(@Param("id") long id);

    @Select("SELECT * FROM audit_log WHERE object_no=#{objectNo} ORDER BY id DESC")
    List<AuditLog> selectByObjectNo(@Param("objectNo") String objectNo);

    @Select(
            "SELECT * FROM audit_log WHERE object_type NOT IN ('SECURITY','USER') ORDER BY id DESC"
                + " LIMIT 6")
    List<AuditLog> selectRecentBusiness();

    List<AuditLog> selectPageRows(
            @Param("query") PageQuery query,
            @Param("limit") int limit,
            @Param("offset") int offset);

    long countPageRows(@Param("query") PageQuery query);
}
