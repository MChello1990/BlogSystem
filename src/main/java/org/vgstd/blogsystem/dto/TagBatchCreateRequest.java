package org.vgstd.blogsystem.dto;

import lombok.Data;
import java.util.List;

/**
 * 标签批量创建请求
 */
@Data
public class TagBatchCreateRequest {
    /** 批量标签名称列表 */
    private List<String> names;
    /** 默认颜色（可选） */
    private String color;
    /** 所属标签组ID（可选） */
    private Long groupId;
}
