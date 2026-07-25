package org.vgstd.blogsystem.dto;

import lombok.Data;
import java.util.List;

/**
 * 标签合并请求
 */
@Data
public class TagMergeRequest {
    /** 要合并的源标签ID列表（这些标签将被删除） */
    private List<Long> sourceTagIds;
    /** 目标标签ID（合并后保留的标签） */
    private Long targetTagId;
}
