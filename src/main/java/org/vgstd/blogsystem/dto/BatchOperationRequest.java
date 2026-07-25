package org.vgstd.blogsystem.dto;

import lombok.Data;
import java.util.List;

/**
 * 批量操作请求 DTO
 */
@Data
public class BatchOperationRequest {
    private List<Long> ids;
}
