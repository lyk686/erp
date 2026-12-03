package com.chengchuan.erp.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.chengchuan.erp.entity.*;
import com.chengchuan.erp.vo.*;

import org.apache.ibatis.annotations.*;

import java.util.List;

/** payment_record 表的数据访问接口，业务规则不在此层实现。 */
public interface PaymentRecordMapper extends BaseMapper<PaymentRecord> {
    @Select("SELECT * FROM payment_record WHERE id=#{id} FOR UPDATE")
    PaymentRecord selectForUpdate(@Param("id") long id);

    @Select("SELECT * FROM payment_record WHERE settlement_id=#{settlementId} ORDER BY id DESC")
    List<PaymentRecord> selectBySettlement(@Param("settlementId") long settlementId);
}
