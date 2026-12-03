package com.chengchuan.erp.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.chengchuan.erp.entity.*;
import com.chengchuan.erp.vo.*;

import org.apache.ibatis.annotations.*;

/** receipt_line 表的数据访问接口，业务规则不在此层实现。 */
public interface ReceiptLineMapper extends BaseMapper<ReceiptLine> {
    @Select("SELECT * FROM receipt_line WHERE id=#{id} FOR UPDATE")
    ReceiptLine selectForUpdate(@Param("id") long id);
}
