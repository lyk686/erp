package com.chengchuan.erp.service.impl;

import static com.chengchuan.erp.common.BusinessRules.*;

import com.chengchuan.erp.dto.*;
import com.chengchuan.erp.entity.*;
import com.chengchuan.erp.mapper.*;
import com.chengchuan.erp.service.*;
import com.chengchuan.erp.vo.ActionResult;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;

@Service
@RequiredArgsConstructor
public class CatalogServiceImpl implements CatalogService {
    private static final Set<String> MASTER_KINDS =
            Set.of("SUPPLIER", "CUSTOMER", "SHOP", "WAREHOUSE", "CHANNEL", "CATEGORY", "UNIT");
    private final MasterDataMapper masterMapper;
    private final ProductMapper productMapper;
    private final SkuMappingMapper mappingMapper;
    private final InventoryMapper inventoryMapper;
    private final IdempotencyService idempotency;
    private final AuditService audit;

    @Override
    public MasterData requireMaster(long id, String kind, boolean enabled) {
        MasterData master = found(masterMapper.selectById(id));
        require(kind.equals(master.getKind()), "基础资料类型不匹配");
        if (enabled) require(Boolean.TRUE.equals(master.getActive()), "资料已停用：" + master.getName());
        return master;
    }

    @Override
    public Product requireProduct(long id, boolean enabled) {
        Product product = found(productMapper.selectById(id));
        if (enabled)
            require(Boolean.TRUE.equals(product.getActive()), "商品已停用：" + product.getName());
        return product;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ActionResult saveMaster(Long id, MasterDataRequest request, String key) {
        return idempotency.execute(
                key,
                "masters/" + id,
                request,
                () -> {
                    require(MASTER_KINDS.contains(request.kind()), "基础资料类型不存在");
                    if (id != null) requireMaster(id, request.kind(), false);
                    MasterData master =
                            new MasterData()
                                    .setId(id)
                                    .setKind(request.kind())
                                    .setCode(request.code())
                                    .setName(request.name())
                                    .setContact(request.contact())
                                    .setPhone(request.phone())
                                    .setNotes(request.notes())
                                    .setActive(request.active());
                    if (id == null) {
                        masterMapper.insert(master);
                        if ("WAREHOUSE".equals(master.getKind())) {
                            for (Product product : productMapper.selectList(null))
                                initializeBalance(master.getId(), product.getId());
                        }
                    } else masterMapper.updateById(master);
                    audit.record(
                            "维护基础资料",
                            "MASTER",
                            master.getCode(),
                            master.getKind() + " / " + master.getName());
                    return ActionResult.of(master.getId());
                });
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ActionResult saveProduct(Long id, ProductRequest request, String key) {
        return idempotency.execute(
                key,
                "products/" + id,
                request,
                () -> {
                    require(
                            masterMapper.countEnabledName("CATEGORY", request.category()) > 0,
                            "请选择已启用商品分类");
                    require(
                            masterMapper.countEnabledName("UNIT", request.unit()) > 0,
                            "请选择已启用计量单位");
                    if (id != null) requireProduct(id, false);
                    Product product =
                            new Product()
                                    .setId(id)
                                    .setCode(request.code())
                                    .setName(request.name())
                                    .setCategory(request.category())
                                    .setSpec(request.spec())
                                    .setUnit(request.unit())
                                    .setPurchasePrice(request.purchasePrice())
                                    .setSalePrice(request.salePrice())
                                    .setSafetyStock(request.safetyStock())
                                    .setActive(request.active());
                    if (id == null) {
                        productMapper.insert(product);
                        for (MasterData master : masterMapper.selectList(null)) {
                            if ("WAREHOUSE".equals(master.getKind()))
                                initializeBalance(master.getId(), product.getId());
                        }
                    } else productMapper.updateById(product);
                    audit.record("维护商品", "PRODUCT", product.getCode(), product.getName());
                    return ActionResult.of(product.getId());
                });
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ActionResult saveMapping(Long id, SkuMappingRequest request, String key) {
        return idempotency.execute(
                key,
                "mappings/" + id,
                request,
                () -> {
                    requireMaster(request.shopId(), "SHOP", true);
                    requireProduct(request.productId(), true);
                    if (id != null) found(mappingMapper.selectById(id));
                    SkuMapping mapping =
                            new SkuMapping()
                                    .setId(id)
                                    .setShopId(request.shopId())
                                    .setProductId(request.productId())
                                    .setExternalSku(request.externalSku());
                    if (id == null) mappingMapper.insert(mapping);
                    else mappingMapper.updateById(mapping);
                    audit.record(
                            "维护SKU映射",
                            "MAPPING",
                            mapping.getExternalSku(),
                            "店铺 " + request.shopId() + " -> SKU " + request.productId());
                    return ActionResult.of(mapping.getId());
                });
    }

    private void initializeBalance(long warehouseId, long productId) {
        inventoryMapper.insert(
                new Inventory()
                        .setWarehouseId(warehouseId)
                        .setProductId(productId)
                        .setOnHand(0)
                        .setReserved(0));
    }
}
