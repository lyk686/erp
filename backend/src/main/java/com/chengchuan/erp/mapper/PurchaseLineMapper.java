package com.chengchuan.erp.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.chengchuan.erp.entity.*;
import com.chengchuan.erp.vo.*;

import org.apache.ibatis.annotations.*;

import java.util.List;

/** purchase_line 表的数据访问接口，业务规则不在此层实现。 */
public interface PurchaseLineMapper extends BaseMapper<PurchaseLine> {
    @Select("SELECT * FROM purchase_line WHERE id=#{id} FOR UPDATE")
    PurchaseLine selectForUpdate(@Param("id") long id);

    @Select("SELECT * FROM purchase_line WHERE purchase_id=#{purchaseId} ORDER BY product_id")
    List<PurchaseLine> selectByPurchase(@Param("purchaseId") long purchaseId);

    @Select("SELECT COUNT(*) FROM purchase_line WHERE purchase_id=#{purchaseId} AND received<qty")
    long countUnreceived(@Param("purchaseId") long purchaseId);
}
