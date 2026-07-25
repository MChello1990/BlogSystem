package org.vgstd.blogsystem.entity;

import jakarta.persistence.*;
import lombok.Data;

/**
 * 分类-标签绑定实体（双向绑定与联动筛选）
 */
@Data
@Entity
@Table(name = "bs_category_tag_binding")
public class CategoryTagBinding {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "category_id", nullable = false)
    private Long categoryId;

    @Column(name = "tag_id", nullable = false)
    private Long tagId;
}
