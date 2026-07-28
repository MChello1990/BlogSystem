package org.vgstd.blogsystem.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@Entity
@Table(name = "bs_friend_link")
public class FriendLink {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(nullable = false, length = 500)
    private String url;

    @Column(length = 500)
    private String logo;

    @Column(length = 255)
    private String description;

    @Column(name = "sort_order")
    private Integer sortOrder = 0;

    @Column(name = "click_count")
    private Long clickCount = 0L;

    @Column(name = "last_click_time")
    private LocalDateTime lastClickTime;

    @Column(length = 20)
    private String status = "ACTIVE"; // ACTIVE, DISABLED

    @Column(name = "create_time")
    private LocalDateTime createTime = LocalDateTime.now();
}
