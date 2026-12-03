package com.chengchuan.erp.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.chengchuan.erp.entity.*;
import com.chengchuan.erp.vo.*;

import org.apache.ibatis.annotations.*;

import java.util.List;

/** tracking_event 表的数据访问接口，业务规则不在此层实现。 */
public interface TrackingEventMapper extends BaseMapper<TrackingEvent> {
    @Select("SELECT * FROM tracking_event WHERE id=#{id} FOR UPDATE")
    TrackingEvent selectForUpdate(@Param("id") long id);

    @Select("SELECT * FROM tracking_event WHERE shipment_id=#{shipmentId} ORDER BY id DESC")
    List<TrackingEvent> selectByShipment(@Param("shipmentId") long shipmentId);
}
