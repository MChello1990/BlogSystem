package org.vgstd.blogsystem.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.util.List;

/**
 * 分类校验结果
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class CategoryValidationResult {
    /** 是否有循环引用 */
    private boolean hasCircularReference;
    /** 循环引用详情 */
    private List<String> circularDetails;
    /** 孤立节点ID列表（父节点不存在的分类） */
    private List<Long> orphanNodeIds;
    /** 空分类ID列表（没有文章的叶子分类） */
    private List<Long> emptyCategoryIds;
    /** 无效的parentId（指向不存在的分类） */
    private List<Long> invalidParentIds;
    /** 总体是否有效 */
    private boolean valid;
}
