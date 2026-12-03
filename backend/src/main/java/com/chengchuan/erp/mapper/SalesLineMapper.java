package com.chengchuan.erp.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.chengchuan.erp.entity.*;
import com.chengchuan.erp.vo.*;

import org.apache.ibatis.annotations.*;

import java.util.List;

/** sales_line 表的数据访问接口，业务规则不在此层实现。 */
public interface SalesLineMapper extends BaseMapper<SalesLine> {
    @Select("SELECT * FROM sales_line WHERE id=#{id} FOR UPDATE")
    SalesLine selectForUpdate(@Param("id") long id);

    @Select("SELECT * FROM sales_line WHERE order_id=#{orderId} ORDER BY product_id")
    List<SalesLine> selectByOrder(@Param("orderId") long orderId);

    @Select(
            "SELECT l.*,l.qty-COALESCE((SELECT SUM(al.qty) FROM after_sale_line al JOIN after_sale"
                + " a ON a.id=al.return_id WHERE al.sales_line_id=l.id AND a.status<>'REJECTED'),0)"
                + " returnable FROM sales_line l WHERE order_id=#{orderId} ORDER BY product_id")
    List<OrderLineVO> selectDetailLines(@Param("orderId") long orderId);
}
