-- ============================================================
-- 个人博客管理系统 (BlogSystem) - MySQL 数据库初始化脚本
-- 版本: v3.0
-- 数据库名称: blog_system
-- 字符集: utf8mb4 / utf8mb4_unicode_ci
-- 适用: Spring Boot 4.x + JPA/Hibernate (ddl-auto=update)
--
-- 说明:
--   本脚本用于手动初始化数据库。若 application.properties 中
--   spring.jpa.hibernate.ddl-auto=update，JPA 会自动建表，
--   本脚本主要用于参考表结构和初始化种子数据。
-- ============================================================

-- 创建数据库
CREATE DATABASE IF NOT EXISTS blog_system
    DEFAULT CHARACTER SET utf8mb4
    DEFAULT COLLATE utf8mb4_unicode_ci;

USE blog_system;

-- ============================================================
-- 1. 用户表 (bs_user)
--    角色: ADMIN / EDITOR / USER
--    状态: ACTIVE / DISABLED
-- ============================================================
DROP TABLE IF EXISTS bs_user;
CREATE TABLE bs_user (
    id          BIGINT          AUTO_INCREMENT  PRIMARY KEY     COMMENT '用户ID',
    username    VARCHAR(50)     NOT NULL        UNIQUE          COMMENT '用户名',
    password    VARCHAR(255)    NOT NULL                        COMMENT '密码',
    nickname    VARCHAR(50)                                    COMMENT '昵称',
    email       VARCHAR(100)                                   COMMENT '邮箱',
    role        VARCHAR(20)     DEFAULT 'USER'                 COMMENT '角色: ADMIN/EDITOR/USER',
    avatar      VARCHAR(255)                                   COMMENT '头像URL',
    status      VARCHAR(20)     DEFAULT 'ACTIVE'               COMMENT '状态: ACTIVE/DISABLED',
    create_time DATETIME        DEFAULT CURRENT_TIMESTAMP      COMMENT '创建时间',
    update_time DATETIME        DEFAULT CURRENT_TIMESTAMP
                                ON UPDATE CURRENT_TIMESTAMP    COMMENT '更新时间',
    INDEX idx_bs_user_status (status),
    INDEX idx_bs_user_role (role)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户表';


-- ============================================================
-- 2. 分类表 (bs_category)
--    支持无限级树形结构，parent_id=0 表示顶级
-- ============================================================
DROP TABLE IF EXISTS bs_category;
CREATE TABLE bs_category (
    id          BIGINT          AUTO_INCREMENT  PRIMARY KEY     COMMENT '分类ID',
    name        VARCHAR(50)     NOT NULL                        COMMENT '分类名称',
    parent_id   BIGINT          DEFAULT 0                       COMMENT '上级分类ID，0表示顶级',
    sort_order  INT             DEFAULT 0                       COMMENT '排序号',
    create_time DATETIME        DEFAULT CURRENT_TIMESTAMP      COMMENT '创建时间',
    INDEX idx_bs_category_parent (parent_id),
    INDEX idx_bs_category_sort (sort_order)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='分类表';


-- ============================================================
-- 3. 标签表 (bs_tag)
--    支持标签组归类 (group_id 关联 bs_tag_group)
-- ============================================================
DROP TABLE IF EXISTS bs_tag;
CREATE TABLE bs_tag (
    id            BIGINT        AUTO_INCREMENT  PRIMARY KEY     COMMENT '标签ID',
    name          VARCHAR(50)   NOT NULL        UNIQUE          COMMENT '标签名称',
    color         VARCHAR(100)  DEFAULT '#409EFF'               COMMENT '标签颜色',
    group_id      BIGINT        DEFAULT NULL                    COMMENT '所属标签组ID',
    article_count INT           DEFAULT 0                       COMMENT '关联文章数',
    create_time   DATETIME      DEFAULT CURRENT_TIMESTAMP      COMMENT '创建时间',
    INDEX idx_bs_tag_group (group_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='标签表';


-- ============================================================
-- 4. 文章表 (bs_article)
--    状态: DRAFT(草稿) / PUBLISHED(已发布)
-- ============================================================
DROP TABLE IF EXISTS bs_article;
CREATE TABLE bs_article (
    id            BIGINT        AUTO_INCREMENT  PRIMARY KEY     COMMENT '文章ID',
    title         VARCHAR(200)  NOT NULL                        COMMENT '文章标题',
    content       TEXT                                         COMMENT '文章内容(Markdown/纯文本)',
    summary       TEXT                                         COMMENT '文章摘要',
    cover_image   VARCHAR(500)                                 COMMENT '封面图URL',
    category_id   BIGINT                                       COMMENT '分类ID',
    author_id     BIGINT                                       COMMENT '作者ID',
    author_name   VARCHAR(50)                                  COMMENT '作者名称',
    status        VARCHAR(20)   DEFAULT 'DRAFT'                COMMENT '状态: DRAFT/PUBLISHED',
    view_count    INT           DEFAULT 0                       COMMENT '阅读量',
    comment_count INT           DEFAULT 0                       COMMENT '评论数(仅统计已通过)',
    is_top        TINYINT(1)    DEFAULT 0                       COMMENT '是否置顶: 0=否/1=是',
    create_time   DATETIME      DEFAULT CURRENT_TIMESTAMP      COMMENT '创建时间',
    update_time   DATETIME      DEFAULT CURRENT_TIMESTAMP
                                ON UPDATE CURRENT_TIMESTAMP    COMMENT '更新时间',
    INDEX idx_bs_article_category (category_id),
    INDEX idx_bs_article_status (status),
    INDEX idx_bs_article_author (author_id),
    INDEX idx_bs_article_top_time (is_top, create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='文章表';


-- ============================================================
-- 5. 文章-标签关联表 (bs_article_tag)
--    多对多中间表
-- ============================================================
DROP TABLE IF EXISTS bs_article_tag;
CREATE TABLE bs_article_tag (
    id          BIGINT  AUTO_INCREMENT  PRIMARY KEY     COMMENT '关联ID',
    article_id  BIGINT  NOT NULL                        COMMENT '文章ID',
    tag_id      BIGINT  NOT NULL                        COMMENT '标签ID',
    INDEX idx_at_article (article_id),
    INDEX idx_at_tag (tag_id),
    UNIQUE KEY uk_article_tag (article_id, tag_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='文章-标签关联表';


-- ============================================================
-- 6. 评论表 (bs_comment)
--    支持树形回复: parent_id(父评论) / reply_to_id(被回复评论)
--    状态: PENDING(待审核) / APPROVED(已通过) / REJECTED(已拒绝)
-- ============================================================
DROP TABLE IF EXISTS bs_comment;
CREATE TABLE bs_comment (
    id               BIGINT       AUTO_INCREMENT  PRIMARY KEY     COMMENT '评论ID',
    article_id       BIGINT       NOT NULL                        COMMENT '所属文章ID',
    parent_id        BIGINT                                       COMMENT '父评论ID(NULL=一级评论)',
    reply_to_id      BIGINT                                       COMMENT '被回复的评论ID',
    user_id          BIGINT                                       COMMENT '评论用户ID(登录用户)',
    username         VARCHAR(50)                                  COMMENT '评论用户名称',
    email            VARCHAR(100)                                 COMMENT '评论用户邮箱',
    reply_to_username VARCHAR(50)                                 COMMENT '被回复用户名称',
    content          TEXT         NOT NULL                        COMMENT '评论内容',
    status           VARCHAR(20)  DEFAULT 'PENDING'               COMMENT '状态: PENDING/APPROVED/REJECTED',
    create_time      DATETIME     DEFAULT CURRENT_TIMESTAMP      COMMENT '创建时间',
    INDEX idx_bs_comment_article (article_id),
    INDEX idx_bs_comment_parent (parent_id),
    INDEX idx_bs_comment_status (status),
    INDEX idx_bs_comment_time (create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='评论表';


-- ============================================================
-- 7. 友情链接表 (bs_friend_link)
--    支持点击量统计与最后点击时间追踪
--    状态: ACTIVE(启用) / DISABLED(禁用)
-- ============================================================
DROP TABLE IF EXISTS bs_friend_link;
CREATE TABLE bs_friend_link (
    id             BIGINT          AUTO_INCREMENT  PRIMARY KEY     COMMENT '友链ID',
    name           VARCHAR(100)    NOT NULL                        COMMENT '网站名称',
    url            VARCHAR(500)    NOT NULL                        COMMENT '网站链接',
    logo           VARCHAR(500)                                   COMMENT 'LOGO图片URL',
    description    VARCHAR(255)                                   COMMENT '网站描述',
    sort_order     INT             DEFAULT 0                       COMMENT '排序号(越小越前)',
    click_count    BIGINT          DEFAULT 0                       COMMENT '累计点击量',
    last_click_time DATETIME                                      COMMENT '最后点击时间',
    status         VARCHAR(20)     DEFAULT 'ACTIVE'               COMMENT '状态: ACTIVE/DISABLED',
    create_time    DATETIME        DEFAULT CURRENT_TIMESTAMP      COMMENT '创建时间',
    INDEX idx_bs_fl_status (status),
    INDEX idx_bs_fl_sort (sort_order)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='友情链接表';


-- ============================================================
-- 8. 友情链接点击日志表 (bs_friend_link_click_log)
--    记录每次点击的详细信息，支持按时间/链接聚合分析
-- ============================================================
DROP TABLE IF EXISTS bs_friend_link_click_log;
CREATE TABLE bs_friend_link_click_log (
    id          BIGINT          AUTO_INCREMENT  PRIMARY KEY     COMMENT '日志ID',
    link_id     BIGINT          NOT NULL                        COMMENT '友链ID',
    link_name   VARCHAR(100)                                   COMMENT '友链名称(冗余，方便查询)',
    ip          VARCHAR(50)                                    COMMENT '点击者IP',
    create_time DATETIME        DEFAULT CURRENT_TIMESTAMP      COMMENT '点击时间',
    INDEX idx_bs_fcl_link (link_id),
    INDEX idx_bs_fcl_time (create_time),
    INDEX idx_bs_fcl_link_time (link_id, create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='友情链接点击日志表';


-- ============================================================
-- 9. 操作日志表 (bs_operation_log)
--    由 AOP 切面 (@LogOperation) 自动记录
--    状态: SUCCESS / FAIL
-- ============================================================
DROP TABLE IF EXISTS bs_operation_log;
CREATE TABLE bs_operation_log (
    id              BIGINT          AUTO_INCREMENT  PRIMARY KEY     COMMENT '日志ID',
    module          VARCHAR(100)                                   COMMENT '操作模块(如: 文章管理)',
    action          VARCHAR(50)                                    COMMENT '操作类型(如: 新增/编辑/删除)',
    description     VARCHAR(500)                                   COMMENT '操作描述',
    operator_id     BIGINT                                         COMMENT '操作人ID',
    operator_name   VARCHAR(50)                                    COMMENT '操作人名称',
    ip              VARCHAR(50)                                    COMMENT '操作IP地址',
    request_method  VARCHAR(10)                                    COMMENT '请求方法: GET/POST/PUT/DELETE',
    request_url     VARCHAR(500)                                   COMMENT '请求URL',
    method_name     VARCHAR(200)                                   COMMENT '执行方法全限定名',
    execution_time  BIGINT                                         COMMENT '执行耗时(毫秒)',
    error_message   TEXT                                           COMMENT '异常信息(仅FAIL时记录)',
    status          VARCHAR(20)     DEFAULT 'SUCCESS'              COMMENT '状态: SUCCESS/FAIL',
    create_time     DATETIME        DEFAULT CURRENT_TIMESTAMP      COMMENT '创建时间',
    INDEX idx_bs_ol_module (module),
    INDEX idx_bs_ol_action (action),
    INDEX idx_bs_ol_operator (operator_id),
    INDEX idx_bs_ol_time (create_time),
    INDEX idx_bs_ol_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='操作日志表';


-- ============================================================
-- 10. 标签组表 (bs_tag_group)
--     用于将标签归类管理
-- ============================================================
DROP TABLE IF EXISTS bs_tag_group;
CREATE TABLE bs_tag_group (
    id          BIGINT          AUTO_INCREMENT  PRIMARY KEY     COMMENT '标签组ID',
    name        VARCHAR(50)     NOT NULL                        COMMENT '标签组名称',
    color       VARCHAR(100)    DEFAULT '#409EFF'               COMMENT '标签组颜色',
    sort_order  INT             DEFAULT 0                       COMMENT '排序号',
    create_time DATETIME        DEFAULT CURRENT_TIMESTAMP      COMMENT '创建时间',
    INDEX idx_bs_tg_sort (sort_order)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='标签组表';


-- ============================================================
-- 11. 分类-标签绑定表 (bs_category_tag_binding)
--     双向绑定，实现分类与标签的联动筛选
-- ============================================================
DROP TABLE IF EXISTS bs_category_tag_binding;
CREATE TABLE bs_category_tag_binding (
    id          BIGINT  AUTO_INCREMENT  PRIMARY KEY     COMMENT '绑定ID',
    category_id BIGINT  NOT NULL                        COMMENT '分类ID',
    tag_id      BIGINT  NOT NULL                        COMMENT '标签ID',
    UNIQUE KEY uk_category_tag (category_id, tag_id),
    INDEX idx_ctb_category (category_id),
    INDEX idx_ctb_tag (tag_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='分类-标签绑定表';


-- ============================================================
-- 初始化默认数据（种子数据）
-- ============================================================

-- ----------------------------
-- 默认管理员账号
--   用户名: admin  密码: 123456
-- ----------------------------
INSERT INTO bs_user (username, password, nickname, email, role, status)
VALUES ('admin', '123456', '管理员', 'admin@blog.com', 'ADMIN', 'ACTIVE');

-- ----------------------------
-- 默认编辑账号
--   用户名: editor  密码: 123456
-- ----------------------------
INSERT INTO bs_user (username, password, nickname, email, role, status)
VALUES ('editor', '123456', '编辑员', 'editor@blog.com', 'EDITOR', 'ACTIVE');

-- ----------------------------
-- 标签组（4组）
-- ----------------------------
INSERT INTO bs_tag_group (name, color, sort_order) VALUES
('编程语言',   '#E74C3C', 1),
('框架',       '#27AE60', 2),
('数据库技术', '#F39C12', 3),
('文章类型',   '#95A5A6', 4);

-- ----------------------------
-- 标签（8个，含 group_id 归属）
-- ----------------------------
INSERT INTO bs_tag (name, color, group_id) VALUES
('Java',       '#E74C3C', 1),   -- 编程语言
('Spring',     '#27AE60', 2),   -- 框架
('Vue',        '#3498DB', 2),   -- 框架
('MySQL',      '#F39C12', 3),   -- 数据库技术
('前端',       '#9B59B6', 2),   -- 框架
('后端',       '#1ABC9C', 2),   -- 框架
('教程',       '#E67E22', 4),   -- 文章类型
('随笔',       '#95A5A6', 4);   -- 文章类型

-- ----------------------------
-- 分类（8个，树形结构）
--   技术(1) ─┬─ Java(3)
--            ├─ Spring Boot(4)
--            ├─ Vue.js(5)
--            └─ 数据库(6)
--   生活(2) ─┬─ 旅行(7)
--            └─ 美食(8)
-- ----------------------------
INSERT INTO bs_category (name, parent_id, sort_order) VALUES
('技术',         0, 1),
('生活',         0, 2),
('Java',         1, 1),
('Spring Boot',  1, 2),
('Vue.js',       1, 3),
('数据库',       1, 4),
('旅行',         2, 1),
('美食',         2, 2);

-- ----------------------------
-- 分类-标签绑定（示例关联）
--   技术 → Java, Spring, 后端, 教程
--   Java  → Java, 后端
--   前端相关 → Vue, 前端
-- ----------------------------
INSERT INTO bs_category_tag_binding (category_id, tag_id) VALUES
(1, 1), (1, 2), (1, 6), (1, 7),   -- 技术: Java, Spring, 后端, 教程
(3, 1), (3, 6),                     -- Java: Java, 后端
(5, 3), (5, 5);                     -- Vue.js: Vue, 前端

-- ----------------------------
-- 友情链接（示例数据）
-- ----------------------------
INSERT INTO bs_friend_link (name, url, logo, description, sort_order, status) VALUES
('Spring 官网',    'https://spring.io',          '', 'Spring 官方文档',                   1, 'ACTIVE'),
('Vue.js',         'https://cn.vuejs.org',       '', 'Vue.js 中文文档',                   2, 'ACTIVE'),
('Element UI',     'https://element.eleme.cn',   '', 'Element UI 组件库',                 3, 'ACTIVE'),
('MySQL 官方',     'https://dev.mysql.com',      '', 'MySQL 数据库文档',                  4, 'ACTIVE'),
('GitHub',         'https://github.com',         '', '全球最大的代码托管平台',            5, 'ACTIVE');

-- ============================================================
-- 完成
-- ============================================================
