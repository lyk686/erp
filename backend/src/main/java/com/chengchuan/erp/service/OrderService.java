package com.chengchuan.erp.service;

import com.chengchuan.erp.dto.*;
import com.chengchuan.erp.vo.ActionResult;

public interface OrderService {
    ActionResult create(OrderCreateRequest request, String key);

    ActionResult synchronize(OrderSyncRequest request, String key);

    ActionResult approve(long id, String key);

    ActionResult cancel(long id, String key);
}
