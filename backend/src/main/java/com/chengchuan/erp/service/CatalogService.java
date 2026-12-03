package com.chengchuan.erp.service;

import com.chengchuan.erp.dto.*;
import com.chengchuan.erp.entity.*;
import com.chengchuan.erp.vo.ActionResult;

public interface CatalogService {
    MasterData requireMaster(long id, String kind, boolean enabled);

    Product requireProduct(long id, boolean enabled);

    ActionResult saveMaster(Long id, MasterDataRequest request, String key);

    ActionResult saveProduct(Long id, ProductRequest request, String key);

    ActionResult saveMapping(Long id, SkuMappingRequest request, String key);
}
