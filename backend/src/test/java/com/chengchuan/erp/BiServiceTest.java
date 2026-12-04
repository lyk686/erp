package com.chengchuan.erp;

import com.chengchuan.erp.common.BusinessException;
import com.chengchuan.erp.dto.BiQuery;
import com.chengchuan.erp.mapper.BiMapper;
import com.chengchuan.erp.service.impl.BiServiceImpl;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class BiServiceTest {
    @Test
    void oversizedExportIsRejectedBeforeLoadingRows() {
        BiMapper mapper = mock(BiMapper.class);
        BiQuery query = new BiQuery();
        when(mapper.countDetails(query)).thenReturn(50001L);
        var error = assertThrows(BusinessException.class, () -> new BiServiceImpl(mapper).export(query));
        assertTrue(error.getMessage().contains("50000"));
        verify(mapper, never()).details(any(), anyInt(), anyInt());
    }
}
