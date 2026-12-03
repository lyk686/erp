package com.chengchuan.erp.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.chengchuan.erp.entity.*;
import com.chengchuan.erp.vo.*;

import org.apache.ibatis.annotations.*;

/** idempotency_record 表的数据访问接口，业务规则不在此层实现。 */
public interface IdempotencyRecordMapper extends BaseMapper<IdempotencyRecord> {
    @Select("SELECT * FROM idempotency_record WHERE id=#{id} FOR UPDATE")
    IdempotencyRecord selectForUpdate(@Param("id") long id);

    @Select(
            "SELECT * FROM idempotency_record WHERE username=#{username} AND"
                + " request_key=#{requestKey}")
    IdempotencyRecord selectByKey(
            @Param("username") String username, @Param("requestKey") String requestKey);
}
