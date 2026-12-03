package com.chengchuan.erp.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.chengchuan.erp.dto.PageQuery;
import com.chengchuan.erp.entity.*;
import com.chengchuan.erp.vo.*;

import org.apache.ibatis.annotations.*;

import java.util.List;

/** stock_ledger 表的数据访问接口，业务规则不在此层实现。 */
public interface StockLedgerMapper extends BaseMapper<StockLedger> {
    @Select("SELECT * FROM stock_ledger WHERE id=#{id} FOR UPDATE")
    StockLedger selectForUpdate(@Param("id") long id);

    List<StockLedgerVO> selectPageRows(
            @Param("query") PageQuery query,
            @Param("limit") int limit,
            @Param("offset") int offset);

    long countPageRows(@Param("query") PageQuery query);

    List<StockLedgerVO> selectForPurchase(@Param("id") long id);

    List<StockLedgerVO> selectForOrder(@Param("id") long id, @Param("docNo") String docNo);
}
