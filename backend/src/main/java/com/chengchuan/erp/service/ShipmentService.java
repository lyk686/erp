package com.chengchuan.erp.service;

import com.chengchuan.erp.dto.*;
import com.chengchuan.erp.vo.ActionResult;

public interface ShipmentService {
    ActionResult pick(long id, String key);

    ActionResult ship(long id, ShipmentRequest request, String key);

    ActionResult track(long id, TrackingRequest request, String key);
}
