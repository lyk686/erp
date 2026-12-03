package com.chengchuan.erp.service;

import com.chengchuan.erp.dto.*;
import com.chengchuan.erp.vo.ActionResult;

public interface ReturnService {
    ActionResult create(ReturnCreateRequest request, String key);

    ActionResult approve(long id, String key);

    ActionResult reject(long id, String key);

    ActionResult receive(long id, ReturnReceiveRequest request, String key);
}
