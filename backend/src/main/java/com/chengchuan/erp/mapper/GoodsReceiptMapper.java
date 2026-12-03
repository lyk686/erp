package com.chengchuan.erp.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.chengchuan.erp.entity.*;
import com.chengchuan.erp.vo.*;

import org.apache.ibatis.annotations.*;

import java.util.List;

/** goods_receipt 表的数据访问接口，业务规则不在此层实现。 */
public interface GoodsReceiptMapper extends BaseMapper<GoodsReceipt> {
    @Select("SELECT * FROM goods_receipt WHERE id=#{id} FOR UPDATE")
    GoodsReceipt selectForUpdate(@Param("id") long id);

    @Select("SELECT * FROM goods_receipt WHERE purchase_id=#{purchaseId} ORDER BY id DESC")
    List<GoodsReceipt> selectByPurchase(@Param("purchaseId") long purchaseId);
}
