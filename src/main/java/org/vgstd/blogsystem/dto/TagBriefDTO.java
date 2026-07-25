package org.vgstd.blogsystem.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 标签简要信息 DTO
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class TagBriefDTO {
    private Long id;
    private String name;
    private String color;
    private Integer articleCount;
}
