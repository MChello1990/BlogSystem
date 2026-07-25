package org.vgstd.blogsystem.dto;

import lombok.Data;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 分类树节点（增强版，含文章计数和绑定标签信息）
 */
@Data
public class CategoryTreeNode {
    private Long id;
    private String name;
    private Long parentId;
    private Integer sortOrder;
    private LocalDateTime createTime;
    /** 子分类列表 */
    private List<CategoryTreeNode> children;
    /** 该分类下的文章数量 */
    private Integer articleCount;
    /** 该分类绑定的标签列表 */
    private List<TagBriefDTO> boundTags;
    /** 是否有子节点 */
    private boolean hasChildren;
    /** 层级深度（0=根节点） */
    private int depth;
}
