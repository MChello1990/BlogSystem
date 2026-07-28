package org.vgstd.blogsystem.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@Entity
@Table(name = "bs_friend_link_click_log")
public class FriendLinkClickLog {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "link_id", nullable = false)
    private Long linkId;

    @Column(name = "link_name", length = 100)
    private String linkName;

    @Column(length = 50)
    private String ip;

    @Column(name = "create_time")
    private LocalDateTime createTime = LocalDateTime.now();
}
