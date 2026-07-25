package org.vgstd.blogsystem.dto;

import lombok.Data;
import java.util.List;

/**
 * 分类拖拽排序请求
 */
@Data
public class CategorySortRequest {
    /** 排序的分类列表（按新顺序排列） */
    private List<SortItem> items;

    @Data
    public static class SortItem {
        private Long id;
        private Long parentId;
        private Integer sortOrder;
    }
}
