package org.vgstd.blogsystem.dto;

import lombok.Data;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 标签组 DTO（含子标签）
 */
@Data
public class TagGroupDTO {
    private Long id;
    private String name;
    private String color;
    private Integer sortOrder;
    private LocalDateTime createTime;
    /** 标签组下的标签列表 */
    private List<TagBriefDTO> tags;
}
