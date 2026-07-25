package org.vgstd.blogsystem.dto;

import lombok.Data;
import java.util.List;

/**
 * 智能推荐请求
 */
@Data
public class TagRecommendRequest {
    /** 文章标题（用于推荐相关标签） */
    private String title;
    /** 文章摘要/内容（用于推荐相关标签） */
    private String content;
    /** 已选择的标签ID列表（用于排除） */
    private List<Long> existingTagIds;
    /** 推荐数量上限 */
    private Integer limit = 5;
}
