package org.vgstd.blogsystem.dto;

import lombok.Data;
import java.util.List;

/**
 * 标签批量编辑请求
 */
@Data
public class TagBatchUpdateRequest {
    /** 要更新的标签ID列表 */
    private List<Long> ids;
    /** 新颜色 */
    private String color;
    /** 新所属标签组ID */
    private Long groupId;
}
