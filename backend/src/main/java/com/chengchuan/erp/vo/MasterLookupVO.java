package com.chengchuan.erp.vo;

/** 表单选择项不携带联系人、电话等完整业务档案。 */
public record MasterLookupVO(Long id, String kind, String code, String name, Boolean active) {}
