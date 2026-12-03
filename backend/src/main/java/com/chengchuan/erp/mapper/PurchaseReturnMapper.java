package com.chengchuan.erp.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.chengchuan.erp.entity.*;
import com.chengchuan.erp.vo.*;

import org.apache.ibatis.annotations.*;

import java.util.List;

/** purchase_return 表的数据访问接口，业务规则不在此层实现。 */
public interface PurchaseReturnMapper extends BaseMapper<PurchaseReturn> {
    @Select("SELECT * FROM purchase_return WHERE id=#{id} FOR UPDATE")
    PurchaseReturn selectForUpdate(@Param("id") long id);

    @Select("SELECT * FROM purchase_return WHERE purchase_id=#{purchaseId} ORDER BY id DESC")
    List<PurchaseReturn> selectByPurchase(@Param("purchaseId") long purchaseId);
}
