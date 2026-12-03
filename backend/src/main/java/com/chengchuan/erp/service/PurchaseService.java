package com.chengchuan.erp.service;

import com.chengchuan.erp.dto.*;
import com.chengchuan.erp.vo.ActionResult;

public interface PurchaseService {
    ActionResult create(PurchaseCreateRequest request, String key);

    ActionResult approve(long id, String key);

    ActionResult cancel(long id, String key);

    ActionResult receive(long id, PurchaseReceiveRequest request, String key);

    ActionResult returnGoods(long id, PurchaseReturnRequest request, String key);
}
