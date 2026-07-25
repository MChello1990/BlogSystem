package org.vgstd.blogsystem.dto;

import lombok.Data;
import java.util.List;

/**
 * 分类-标签绑定请求
 */
@Data
public class CategoryTagBindingRequest {
    /** 分类ID */
    private Long categoryId;
    /** 要绑定的标签ID列表 */
    private List<Long> tagIds;
}
