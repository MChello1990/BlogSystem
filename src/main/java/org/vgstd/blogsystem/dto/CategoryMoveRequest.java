package org.vgstd.blogsystem.dto;

import lombok.Data;

/**
 * 分类移动请求（变更父节点）
 */
@Data
public class CategoryMoveRequest {
    /** 要移动的分类ID */
    private Long categoryId;
    /** 新的父分类ID */
    private Long newParentId;
    /** 新位置排序号 */
    private Integer newSortOrder;
}
