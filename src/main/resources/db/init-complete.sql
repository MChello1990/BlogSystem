-- ============================================================
-- 个人博客管理系统 (BlogSystem) - 完整数据库初始化脚本
-- 版本: v3.0 (整合版)
-- 数据库名称: blog_system
-- 字符集: utf8mb4 / utf8mb4_unicode_ci
-- 适用: Spring Boot 4.x + JPA/Hibernate
--
-- 说明:
--   本脚本整合了 init-mysql.sql（建表+基础种子数据）和
--   sample-data.sql（测试样例数据），只需执行一次即可获得
--   完整的、带测试数据的数据库环境。
-- ============================================================

-- ============================================================
-- 第一部分：创建数据库
-- ============================================================
DROP DATABASE IF EXISTS blog_system;
CREATE DATABASE blog_system
    DEFAULT CHARACTER SET utf8mb4
    DEFAULT COLLATE utf8mb4_unicode_ci;

USE blog_system;


-- ============================================================
-- 第二部分：建表（共 11 张表）
-- ============================================================

-- ----------------------------
-- 1. 用户表 (bs_user)
--    角色: ADMIN / EDITOR / USER
--    状态: ACTIVE / DISABLED
-- ----------------------------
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


-- ----------------------------
-- 2. 分类表 (bs_category)
--    支持无限级树形结构，parent_id=0 表示顶级
-- ----------------------------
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


-- ----------------------------
-- 3. 标签表 (bs_tag)
--    支持标签组归类 (group_id 关联 bs_tag_group)
-- ----------------------------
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


-- ----------------------------
-- 4. 文章表 (bs_article)
--    状态: DRAFT(草稿) / PUBLISHED(已发布)
-- ----------------------------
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


-- ----------------------------
-- 5. 文章-标签关联表 (bs_article_tag)
--    多对多中间表
-- ----------------------------
DROP TABLE IF EXISTS bs_article_tag;
CREATE TABLE bs_article_tag (
    id          BIGINT  AUTO_INCREMENT  PRIMARY KEY     COMMENT '关联ID',
    article_id  BIGINT  NOT NULL                        COMMENT '文章ID',
    tag_id      BIGINT  NOT NULL                        COMMENT '标签ID',
    INDEX idx_at_article (article_id),
    INDEX idx_at_tag (tag_id),
    UNIQUE KEY uk_article_tag (article_id, tag_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='文章-标签关联表';


-- ----------------------------
-- 6. 评论表 (bs_comment)
--    支持树形回复: parent_id(父评论) / reply_to_id(被回复评论)
--    状态: PENDING(待审核) / APPROVED(已通过) / REJECTED(已拒绝)
-- ----------------------------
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


-- ----------------------------
-- 7. 友情链接表 (bs_friend_link)
--    支持点击量统计与最后点击时间追踪
--    状态: ACTIVE(启用) / DISABLED(禁用)
-- ----------------------------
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


-- ----------------------------
-- 8. 友情链接点击日志表 (bs_friend_link_click_log)
--    记录每次点击的详细信息，支持按时间/链接聚合分析
-- ----------------------------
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


-- ----------------------------
-- 9. 操作日志表 (bs_operation_log)
--    由 AOP 切面 (@LogOperation) 自动记录
--    状态: SUCCESS / FAIL
-- ----------------------------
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


-- ----------------------------
-- 10. 标签组表 (bs_tag_group)
--     用于将标签归类管理
-- ----------------------------
DROP TABLE IF EXISTS bs_tag_group;
CREATE TABLE bs_tag_group (
    id          BIGINT          AUTO_INCREMENT  PRIMARY KEY     COMMENT '标签组ID',
    name        VARCHAR(50)     NOT NULL                        COMMENT '标签组名称',
    color       VARCHAR(100)    DEFAULT '#409EFF'               COMMENT '标签组颜色',
    sort_order  INT             DEFAULT 0                       COMMENT '排序号',
    create_time DATETIME        DEFAULT CURRENT_TIMESTAMP      COMMENT '创建时间',
    INDEX idx_bs_tg_sort (sort_order)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='标签组表';


-- ----------------------------
-- 11. 分类-标签绑定表 (bs_category_tag_binding)
--     双向绑定，实现分类与标签的联动筛选
-- ----------------------------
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
-- 第三部分：种子数据（基础数据 + 测试样例数据）
-- ============================================================

-- ----------------------------
-- 3.1 用户（管理员 + 4个普通用户）
-- ----------------------------
INSERT INTO bs_user (username, password, nickname, email, role, status) VALUES
-- 默认管理员
('admin',       '123456', '管理员',   'admin@blog.com',       'ADMIN',  'ACTIVE'),
-- 编辑与普通用户
('editor_test', '123456', '编辑小明', 'editor_test@blog.com',  'EDITOR', 'ACTIVE'),
('zhangsan',    '123456', '张三',     'zhangsan@blog.com',     'USER',   'ACTIVE'),
('lisi',        '123456', '李四',     'lisi@blog.com',         'USER',   'ACTIVE'),
('wangwu',      '123456', '王五',     'wangwu@blog.com',       'USER',   'ACTIVE');


-- ----------------------------
-- 3.2 标签组（4组）
-- ----------------------------
INSERT INTO bs_tag_group (name, color, sort_order) VALUES
('编程语言',   '#E74C3C', 1),
('框架',       '#27AE60', 2),
('数据库技术', '#F39C12', 3),
('文章类型',   '#95A5A6', 4);


-- ----------------------------
-- 3.3 标签（8个，含 group_id 归属）
-- ----------------------------
INSERT INTO bs_tag (name, color, group_id) VALUES
('Java',   '#E74C3C', 1),   -- 编程语言
('Spring', '#27AE60', 2),   -- 框架
('Vue',    '#3498DB', 2),   -- 框架
('MySQL',  '#F39C12', 3),   -- 数据库技术
('前端',   '#9B59B6', 2),   -- 框架
('后端',   '#1ABC9C', 2),   -- 框架
('教程',   '#E67E22', 4),   -- 文章类型
('随笔',   '#95A5A6', 4);   -- 文章类型


-- ----------------------------
-- 3.4 分类（8个，树形结构）
--     技术(1) ─┬─ Java(3)
--              ├─ Spring Boot(4)
--              ├─ Vue.js(5)
--              └─ 数据库(6)
--     生活(2) ─┬─ 旅行(7)
--              └─ 美食(8)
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
-- 3.5 分类-标签绑定（示例关联）
-- ----------------------------
INSERT INTO bs_category_tag_binding (category_id, tag_id) VALUES
(1, 1), (1, 2), (1, 6), (1, 7),   -- 技术: Java, Spring, 后端, 教程
(3, 1), (3, 6),                     -- Java: Java, 后端
(5, 3), (5, 5);                     -- Vue.js: Vue, 前端


-- ----------------------------
-- 3.6 友情链接（5条）
-- ----------------------------
INSERT INTO bs_friend_link (name, url, logo, description, sort_order, status) VALUES
('Spring 官网', 'https://spring.io',        '', 'Spring 官方文档',            1, 'ACTIVE'),
('Vue.js',      'https://cn.vuejs.org',     '', 'Vue.js 中文文档',            2, 'ACTIVE'),
('Element UI',  'https://element.eleme.cn', '', 'Element UI 组件库',          3, 'ACTIVE'),
('MySQL 官方',  'https://dev.mysql.com',    '', 'MySQL 数据库文档',           4, 'ACTIVE'),
('GitHub',      'https://github.com',       '', '全球最大的代码托管平台',     5, 'ACTIVE');


-- ----------------------------
-- 3.7 文章（8篇，含不同状态/分类/作者）
--     author_id 参考: admin=1, editor_test=2, zhangsan=3, lisi=4, wangwu=5
-- ----------------------------
INSERT INTO bs_article (title, content, summary, cover_image, category_id, author_id, author_name, status, view_count, comment_count, is_top, create_time, update_time) VALUES

-- 文章1 | 置顶 | Spring Boot (分类4)
('Spring Boot 3.x 新特性详解',
 'Spring Boot 3.x 带来了许多令人兴奋的新特性。首先，它全面迁移到了 Jakarta EE 10，这意味着所有 javax.* 包名都改为了 jakarta.*。其次，原生镜像支持得到了大幅增强，通过 GraalVM 可以将 Spring Boot 应用编译成原生可执行文件，启动时间从秒级降低到毫秒级。此外，虚拟线程（Virtual Threads）的引入让异步编程变得更加简单高效。本文将逐一介绍这些新特性，并附带完整的示例代码，帮助开发者快速上手 Spring Boot 3.x。',
 '本文详细介绍了 Spring Boot 3.x 的主要新特性，包括 Jakarta EE 10 迁移、原生镜像支持、虚拟线程等内容。',
 NULL, 4, 2, '编辑小明', 'PUBLISHED', 380, 0, 1, '2026-07-10 09:00:00', '2026-07-10 09:00:00'),

-- 文章2 | Vue.js (分类5)
('Vue 3 Composition API 实战指南',
 'Vue 3 的 Composition API 彻底改变了我们组织组件逻辑的方式。通过 setup() 函数，我们可以将相关的响应式状态、计算属性和方法逻辑组合在一起，而不是分散在 data、computed、methods 等选项中。本文将带你从实际项目出发，深入理解 ref、reactive、computed、watch 等核心 API 的使用，并通过一个完整的 Todo 应用案例展示如何利用 Composables 实现逻辑复用。',
 '从实战角度出发，深入讲解 Vue 3 Composition API 的核心概念和最佳实践。',
 NULL, 5, 2, '编辑小明', 'PUBLISHED', 256, 0, 0, '2026-07-12 14:30:00', '2026-07-12 14:30:00'),

-- 文章3 | 置顶 | 数据库 (分类6)
('MySQL 索引优化：从入门到精通',
 '数据库索引是提升查询性能的关键手段。本文将系统地介绍 MySQL 中各类索引的原理和使用场景。B+Tree 索引是最常用的索引类型，适合等值查询和范围查询；Hash 索引只支持等值查询但速度极快；全文索引适用于文本搜索场景。我们还将深入讨论联合索引的最左前缀原则、覆盖索引的优势，以及如何通过 EXPLAIN 分析查询执行计划。最后通过一个千万级数据表的实际案例，演示索引优化带来的性能飞跃。',
 '系统讲解 MySQL 索引类型、优化策略和常见误区，附带大量实战案例。',
 NULL, 6, 2, '编辑小明', 'PUBLISHED', 412, 0, 1, '2026-07-05 10:00:00', '2026-07-05 10:00:00'),

-- 文章4 | 旅行 (分类7)
('日本关西七日游记',
 '大阪的道顿崛美食街让人流连忘返，章鱼烧、大阪烧、串炸每一样都值得尝试。京都的清水寺和金阁寺展现了日本传统建筑的美学，穿着和服漫步在花见小路，仿佛穿越回了平安时代。奈良公园里的小鹿非常亲人，只要拿出鹿仙贝它们就会围过来鞠躬讨食。最后一天去了宇治，抹茶冰淇淋和抹茶荞麦面是不可错过的美味。七天时间虽短，但关西的美景和美食已经深深印在脑海中。',
 '大阪、京都、奈良七日深度游，美食与文化的完美结合。',
 NULL, 7, 3, '张三', 'PUBLISHED', 189, 0, 0, '2026-07-18 20:00:00', '2026-07-18 20:00:00'),

-- 文章5 | 全栈教程 (分类3=Java)
('手把手教你搭建个人博客系统',
 '想要拥有一个属于自己的博客吗？本教程将从零开始，带你使用 Spring Boot + Vue.js + MySQL 搭建一个功能完善的个人博客系统。后端采用 Spring Boot 提供 RESTful API，前端使用 Vue.js + Element UI 构建 SPA 应用，数据库使用 MySQL 存储数据。教程涵盖：项目初始化、数据库设计、RESTful API 开发、前端 SPA 开发、文件上传、CORS 配置、AOP 日志等完整内容。即使你是初学者，也能一步步跟着做出来。',
 '从零开始搭建个人博客，涵盖后端、前端、数据库完整技术栈。',
 NULL, 3, 2, '编辑小明', 'PUBLISHED', 520, 0, 0, '2026-07-01 08:00:00', '2026-07-01 08:00:00'),

-- 文章6 | 美食 (分类8)
('程序员的美食地图：北京篇',
 '作为一名程序员，加班是常态，但寻找美食是一种生活态度。北京的簋街是夜宵圣地，胡大饭馆的麻辣小龙虾配上冰啤酒，是所有程序员的深夜慰藉。中关村附近隐藏着很多地道的兰州拉面馆，一碗热腾腾的牛肉面配上几串羊肉串，就是最好的加班餐。周末去牛街尝尝正宗的北京涮羊肉，铜锅炭火配上手切鲜羊肉，蘸上芝麻酱和韭菜花，那味道绝了！',
 '记录北京各区域的美食探索，程序员的美食不将就。',
 NULL, 8, 4, '李四', 'PUBLISHED', 140, 0, 0, '2026-07-15 19:30:00', '2026-07-15 19:30:00'),

-- 文章7 | 草稿 | 微服务 (分类1=技术)
('浅谈微服务架构的设计原则',
 '微服务架构已经成为现代软件开发的标配。但如何设计一个好的微服务系统？本文总结了四个核心原则：1) 单一职责——每个服务只负责一个业务领域；2) 数据自治——每个服务拥有自己的数据库；3) 弹性设计——服务应该能容忍依赖服务的故障；4) DevOps 文化——开发团队负责服务的全生命周期。此外还会讨论服务拆分粒度、API 网关选型、服务间通信方式等常见架构决策。',
 '探讨微服务架构的四大核心设计原则和实践中的常见陷阱。',
 NULL, 1, 2, '编辑小明', 'DRAFT', 25, 0, 0, '2026-07-22 16:00:00', '2026-07-22 16:00:00'),

-- 文章8 | 前端 (分类5=Vue.js)
('前端性能优化的十个技巧',
 '网站性能直接影响用户体验和SEO排名。以下是十个实用的前端优化技巧：1) 图片懒加载——减少首屏加载时间；2) 代码分割——按路由拆分 bundle；3) CDN 加速——静态资源走 CDN；4) 缓存策略——合理设置 HTTP 缓存头；5) 压缩资源——开启 Gzip/Brotli；6) 字体优化——使用 font-display: swap；7) 关键 CSS 内联——首屏样式直接嵌入 HTML；8) 预加载关键资源——使用 preload/prefetch；9) 减少重绘回流——批量操作 DOM；10) Web Worker——将耗时计算移到后台线程。每个技巧都附有代码示例和效果对比。',
 '从图片优化到代码分割，全面覆盖前端性能优化的关键技巧。',
 NULL, 5, 2, '编辑小明', 'PUBLISHED', 198, 0, 0, '2026-07-20 11:00:00', '2026-07-20 11:00:00');


-- ----------------------------
-- 3.8 文章-标签关联
--     tag_id: Java(1) Spring(2) Vue(3) MySQL(4) 前端(5) 后端(6) 教程(7) 随笔(8)
-- ----------------------------
INSERT INTO bs_article_tag (article_id, tag_id) VALUES
-- 文章1: Spring Boot 3.x → Spring, Java, 后端, 教程
(1, 2), (1, 1), (1, 6), (1, 7),
-- 文章2: Vue 3 Composition API → Vue, 前端, 教程
(2, 3), (2, 5), (2, 7),
-- 文章3: MySQL 索引优化 → MySQL, 后端, 教程
(3, 4), (3, 6), (3, 7),
-- 文章4: 日本关西游记 → 随笔
(4, 8),
-- 文章5: 搭建博客 → Java, Spring, Vue, MySQL, 教程
(5, 1), (5, 2), (5, 3), (5, 4), (5, 7),
-- 文章6: 美食地图 → 随笔
(6, 8),
-- 文章7: 微服务 → Java, Spring, 后端
(7, 1), (7, 2), (7, 6),
-- 文章8: 前端性能 → Vue, 前端, 教程
(8, 3), (8, 5), (8, 7);

-- 更新标签文章计数
UPDATE bs_tag SET article_count = (SELECT COUNT(*) FROM bs_article_tag WHERE tag_id = bs_tag.id);


-- ----------------------------
-- 3.9 评论（16条，含嵌套回复、待审核、已拒绝）
--     user_id: admin=1, editor_test=2, zhangsan=3, lisi=4, wangwu=5
-- ----------------------------

-- 文章1 的评论（4条 + 1条已拒绝）
INSERT INTO bs_comment (article_id, parent_id, reply_to_id, user_id, username, email, reply_to_username, content, status, create_time) VALUES
(1, NULL, NULL,  3, '张三',       'zhangsan@test.com', NULL,    '写得非常好！Spring Boot 3.x 的原生镜像支持确实是一个杀手级特性，启动速度提升了十几倍。', 'APPROVED', '2026-07-15 10:30:00'),
(1, 1,    1,     2, '编辑小明',   NULL,                '张三',  '感谢支持！原生镜像确实很强大，不过目前还有一些第三方库的兼容性问题需要注意。',      'APPROVED', '2026-07-15 11:00:00'),
(1, NULL, NULL,  4, '李四',       'lisi@test.com',     NULL,    '虚拟线程这块能展开讲讲吗？对现有的 @Async 注解有什么影响？',                        'APPROVED', '2026-07-16 09:00:00'),
(1, 3,    3,     2, '编辑小明',   NULL,                '李四',  '好问题！虚拟线程和 @Async 可以结合使用，只需配置一个虚拟线程的 TaskExecutor 即可。',    'APPROVED', '2026-07-16 09:30:00'),
(1, NULL, NULL,  NULL, '推广小号', NULL,               NULL,    '加微信xxxxx，日赚千元不是梦！',                                                      'REJECTED', '2026-07-17 03:00:00');

-- 文章2 的评论（2条）
INSERT INTO bs_comment (article_id, parent_id, reply_to_id, user_id, username, email, reply_to_username, content, status, create_time) VALUES
(2, NULL, NULL,  5, '王五',       'wangwu@test.com',  NULL,    'Composition API 刚开始确实不太习惯，但用久了发现比 Options API 灵活太多了。',       'APPROVED', '2026-07-18 14:00:00'),
(2, 6,    6,     2, '编辑小明',   NULL,               '王五',  '同感！特别是逻辑复用方面，composables 比 mixins 清晰太多了。',                       'APPROVED', '2026-07-18 15:00:00');

-- 文章3 的评论（2条 + 1条待审核）
INSERT INTO bs_comment (article_id, parent_id, reply_to_id, user_id, username, email, reply_to_username, content, status, create_time) VALUES
(3, NULL, NULL,  3, '张三',       NULL,               NULL,    '联合索引的最左前缀原则一直搞不太清楚，这篇文章终于讲明白了！',                         'APPROVED', '2026-07-10 10:00:00'),
(3, NULL, NULL,  4, '李四',       NULL,               NULL,    '请问覆盖索引在 InnoDB 和 MyISAM 中的行为有什么区别吗？',                               'PENDING',  '2026-07-11 08:00:00'),
(3, NULL, NULL,  NULL, '路人甲',  NULL,               NULL,    '这篇文章真的很有帮助，学到了很多知识。',                                                 'PENDING',  '2026-07-25 16:00:00');

-- 文章4 的评论（2条）
INSERT INTO bs_comment (article_id, parent_id, reply_to_id, user_id, username, email, reply_to_username, content, status, create_time) VALUES
(4, NULL, NULL,  2, '编辑小明',   NULL,               NULL,    '照片拍得太美了！想问一下用的什么相机？',                                                 'APPROVED', '2026-07-20 10:00:00'),
(4, 11,   11,    3, '张三',       NULL,               '编辑小明', '谢谢夸奖！用的是索尼 A7M4 + 24-70mm f/2.8 GM II，后期用 Lightroom 调色。',           'APPROVED', '2026-07-20 10:30:00');

-- 文章5 的评论（2条）
INSERT INTO bs_comment (article_id, parent_id, reply_to_id, user_id, username, email, reply_to_username, content, status, create_time) VALUES
(5, NULL, NULL,  5, '王五',       NULL,               NULL,    '跟着教程做了一遍，成功部署上线了！感谢博主！',                                           'APPROVED', '2026-07-05 20:00:00'),
(5, NULL, NULL,  4, '李四',       NULL,               NULL,    '建议加上 Docker 部署的部分，现在容器化部署是主流。',                                     'APPROVED', '2026-07-06 12:00:00');

-- 文章6 的评论（1条）
INSERT INTO bs_comment (article_id, parent_id, reply_to_id, user_id, username, email, reply_to_username, content, status, create_time) VALUES
(6, NULL, NULL,  2, '编辑小明',   NULL,               NULL,    '簋街的小龙虾是真的绝，推荐试试胡大的蒜蓉味！',                                           'APPROVED', '2026-07-16 21:00:00');

-- 文章8 的评论（1条）
INSERT INTO bs_comment (article_id, parent_id, reply_to_id, user_id, username, email, reply_to_username, content, status, create_time) VALUES
(8, NULL, NULL,  3, '张三',       NULL,               NULL,    '补充一点：WebP 格式的图片比 JPEG 小 30% 左右，兼容性也越来越好了。',                     'APPROVED', '2026-07-22 14:00:00');

-- 更新文章评论数（仅统计 APPROVED）
UPDATE bs_article SET comment_count = (
    SELECT COUNT(*) FROM bs_comment
    WHERE bs_comment.article_id = bs_article.id AND bs_comment.status = 'APPROVED'
);


-- ----------------------------
-- 3.10 友情链接点击日志 + 更新友链统计数据
--     为每个友链生成约 20 条随机点击记录（最近30天）
-- ----------------------------
INSERT INTO bs_friend_link_click_log (link_id, link_name, ip, create_time)
SELECT
    fl.id,
    fl.name,
    CONCAT('192.168.', FLOOR(1 + RAND() * 254), '.', FLOOR(1 + RAND() * 254)),
    DATE_SUB(NOW(), INTERVAL FLOOR(RAND() * 720) HOUR)
FROM bs_friend_link fl
CROSS JOIN (SELECT 1 AS n UNION SELECT 2 UNION SELECT 3 UNION SELECT 4 UNION SELECT 5
             UNION SELECT 6 UNION SELECT 7 UNION SELECT 8 UNION SELECT 9 UNION SELECT 10
             UNION SELECT 11 UNION SELECT 12 UNION SELECT 13 UNION SELECT 14 UNION SELECT 15
             UNION SELECT 16 UNION SELECT 17 UNION SELECT 18 UNION SELECT 19 UNION SELECT 20) AS numbers
WHERE fl.status = 'ACTIVE';

-- 更新友链的累计点击量和最后点击时间
UPDATE bs_friend_link fl SET
    click_count = (SELECT COUNT(*) FROM bs_friend_link_click_log WHERE link_id = fl.id),
    last_click_time = (SELECT MAX(create_time) FROM bs_friend_link_click_log WHERE link_id = fl.id);


-- ----------------------------
-- 3.11 操作日志（60条，涵盖6个模块，最近90天）
-- ----------------------------
INSERT INTO bs_operation_log (module, action, description, operator_id, operator_name, ip, request_method, request_url, method_name, execution_time, status, error_message, create_time) VALUES

-- 用户管理 (10条)
('用户管理', '查询', '查询用户列表',       2, '编辑小明', '10.0.0.15',  'GET',    '/api/user',          'UserController.list',          25,  'SUCCESS', NULL, DATE_SUB(NOW(), INTERVAL 88 DAY)),
('用户管理', '新增', '新增用户',           2, '编辑小明', '10.0.0.15',  'POST',   '/api/user',          'UserController.save',          120, 'SUCCESS', NULL, DATE_SUB(NOW(), INTERVAL 85 DAY)),
('用户管理', '编辑', '编辑用户',           2, '编辑小明', '10.0.0.15',  'PUT',    '/api/user/3',        'UserController.update',        45,  'SUCCESS', NULL, DATE_SUB(NOW(), INTERVAL 80 DAY)),
('用户管理', '编辑', '批量修改用户状态',   2, '编辑小明', '10.0.0.15',  'PUT',    '/api/user/batch-status', 'UserController.batchStatus', 80,  'SUCCESS', NULL, DATE_SUB(NOW(), INTERVAL 75 DAY)),
('用户管理', '删除', '批量删除用户',       2, '编辑小明', '10.0.0.15',  'DELETE', '/api/user/batch',    'UserController.batchDelete',    200, 'SUCCESS', NULL, DATE_SUB(NOW(), INTERVAL 70 DAY)),
('用户管理', '查询', '查询用户列表',       2, '编辑小明', '10.0.0.16',  'GET',    '/api/user',          'UserController.list',          18,  'SUCCESS', NULL, DATE_SUB(NOW(), INTERVAL 50 DAY)),
('用户管理', '编辑', '编辑用户',           2, '编辑小明', '10.0.0.16',  'PUT',    '/api/user/3',        'UserController.update',        52,  'SUCCESS', NULL, DATE_SUB(NOW(), INTERVAL 45 DAY)),
('用户管理', '查询', '查询用户列表',       2, '编辑小明', '10.0.0.16',  'GET',    '/api/user',          'UserController.list',          22,  'SUCCESS', NULL, DATE_SUB(NOW(), INTERVAL 20 DAY)),
('用户管理', '新增', '新增用户',           2, '编辑小明', '10.0.0.16',  'POST',   '/api/user',          'UserController.save',          105, 'SUCCESS', NULL, DATE_SUB(NOW(), INTERVAL 15 DAY)),
('用户管理', '查询', '查询用户列表',       2, '编辑小明', '10.0.0.17',  'GET',    '/api/user',          'UserController.list',          15,  'SUCCESS', NULL, DATE_SUB(NOW(), INTERVAL 1 DAY)),

-- 文章管理 (11条)
('文章管理', '新增', '新增文章',           2, '编辑小明', '10.0.0.15',  'POST',   '/api/article',       'ArticleController.save',       350, 'SUCCESS', NULL, DATE_SUB(NOW(), INTERVAL 86 DAY)),
('文章管理', '查询', '查询文章列表',       2, '编辑小明', '10.0.0.15',  'GET',    '/api/article',       'ArticleController.list',       30,  'SUCCESS', NULL, DATE_SUB(NOW(), INTERVAL 84 DAY)),
('文章管理', '编辑', '编辑文章',           2, '编辑小明', '10.0.0.15',  'PUT',    '/api/article/1',     'ArticleController.update',     280, 'SUCCESS', NULL, DATE_SUB(NOW(), INTERVAL 82 DAY)),
('文章管理', '新增', '新增文章',           2, '编辑小明', '10.0.0.15',  'POST',   '/api/article',       'ArticleController.save',       420, 'SUCCESS', NULL, DATE_SUB(NOW(), INTERVAL 78 DAY)),
('文章管理', '新增', '新增文章',           2, '编辑小明', '10.0.0.15',  'POST',   '/api/article',       'ArticleController.save',       310, 'SUCCESS', NULL, DATE_SUB(NOW(), INTERVAL 72 DAY)),
('文章管理', '查询', '查询文章列表',       2, '编辑小明', '10.0.0.16',  'GET',    '/api/article',       'ArticleController.list',       28,  'SUCCESS', NULL, DATE_SUB(NOW(), INTERVAL 65 DAY)),
('文章管理', '编辑', '编辑文章',           2, '编辑小明', '10.0.0.16',  'PUT',    '/api/article/2',     'ArticleController.update',     245, 'SUCCESS', NULL, DATE_SUB(NOW(), INTERVAL 55 DAY)),
('文章管理', '删除', '删除文章',           2, '编辑小明', '10.0.0.16',  'DELETE', '/api/article/9',     'ArticleController.delete',     150, 'SUCCESS', NULL, DATE_SUB(NOW(), INTERVAL 40 DAY)),
('文章管理', '查询', '查询文章列表',       2, '编辑小明', '10.0.0.16',  'GET',    '/api/article',       'ArticleController.list',       32,  'SUCCESS', NULL, DATE_SUB(NOW(), INTERVAL 30 DAY)),
('文章管理', '新增', '新增文章',           2, '编辑小明', '10.0.0.17',  'POST',   '/api/article',       'ArticleController.save',       380, 'SUCCESS', NULL, DATE_SUB(NOW(), INTERVAL 10 DAY)),
('文章管理', '编辑', '编辑文章',           2, '编辑小明', '10.0.0.17',  'PUT',    '/api/article/3',     'ArticleController.update',     260, 'SUCCESS', NULL, DATE_SUB(NOW(), INTERVAL 5 DAY)),

-- 分类管理 (10条)
('分类管理', '查询', '查询分类列表',       2, '编辑小明', '10.0.0.15',  'GET',    '/api/category',      'CategoryController.list',      20,  'SUCCESS', NULL, DATE_SUB(NOW(), INTERVAL 83 DAY)),
('分类管理', '新增', '新增分类',           2, '编辑小明', '10.0.0.15',  'POST',   '/api/category',      'CategoryController.save',      65,  'SUCCESS', NULL, DATE_SUB(NOW(), INTERVAL 80 DAY)),
('分类管理', '编辑', '编辑分类',           2, '编辑小明', '10.0.0.15',  'PUT',    '/api/category/9',    'CategoryController.update',    48,  'SUCCESS', NULL, DATE_SUB(NOW(), INTERVAL 75 DAY)),
('分类管理', '编辑', '移动分类节点',       2, '编辑小明', '10.0.0.15',  'PUT',    '/api/category/enhanced/move', 'CategoryEnhancedController.moveCategory', 72, 'SUCCESS', NULL, DATE_SUB(NOW(), INTERVAL 70 DAY)),
('分类管理', '新增', '绑定标签',           2, '编辑小明', '10.0.0.15',  'POST',   '/api/category/enhanced/bind-tags', 'CategoryEnhancedController.bindTags', 55, 'FAIL', 'RuntimeException: 目标分类不存在', DATE_SUB(NOW(), INTERVAL 68 DAY)),
('分类管理', '查询', '查询分类列表',       2, '编辑小明', '10.0.0.16',  'GET',    '/api/category',      'CategoryController.list',      18,  'SUCCESS', NULL, DATE_SUB(NOW(), INTERVAL 50 DAY)),
('分类管理', '编辑', '拖拽排序',           2, '编辑小明', '10.0.0.16',  'PUT',    '/api/category/enhanced/sort', 'CategoryEnhancedController.updateSortOrder', 90, 'SUCCESS', NULL, DATE_SUB(NOW(), INTERVAL 35 DAY)),
('分类管理', '查询', '数据校验',           2, '编辑小明', '10.0.0.16',  'GET',    '/api/category/enhanced/validate', 'CategoryEnhancedController.validateAll', 45, 'SUCCESS', NULL, DATE_SUB(NOW(), INTERVAL 25 DAY)),
('分类管理', '编辑', '清理空分类',         2, '编辑小明', '10.0.0.17',  'POST',   '/api/category/enhanced/clean-empty', 'CategoryEnhancedController.cleanEmptyCategories', 120, 'SUCCESS', NULL, DATE_SUB(NOW(), INTERVAL 8 DAY)),
('分类管理', '查询', '查询分类列表',       2, '编辑小明', '10.0.0.17',  'GET',    '/api/category',      'CategoryController.list',      12,  'SUCCESS', NULL, DATE_SUB(NOW(), INTERVAL 2 DAY)),

-- 标签管理 (10条)
('标签管理', '查询', '查询标签列表',       2, '编辑小明', '10.0.0.15',  'GET',    '/api/tag',           'TagController.list',           15,  'SUCCESS', NULL, DATE_SUB(NOW(), INTERVAL 82 DAY)),
('标签管理', '新增', '新增标签',           2, '编辑小明', '10.0.0.15',  'POST',   '/api/tag',           'TagController.save',           55,  'SUCCESS', NULL, DATE_SUB(NOW(), INTERVAL 78 DAY)),
('标签管理', '新增', '批量创建标签',       2, '编辑小明', '10.0.0.15',  'POST',   '/api/tag/enhanced/batch-create', 'TagEnhancedController.batchCreate', 180, 'SUCCESS', NULL, DATE_SUB(NOW(), INTERVAL 74 DAY)),
('标签管理', '编辑', '编辑标签',           2, '编辑小明', '10.0.0.15',  'PUT',    '/api/tag/9',         'TagController.update',         42,  'SUCCESS', NULL, DATE_SUB(NOW(), INTERVAL 60 DAY)),
('标签管理', '编辑', '合并标签',           2, '编辑小明', '10.0.0.16',  'POST',   '/api/tag/enhanced/merge', 'TagEnhancedController.mergeTags', 250, 'FAIL', 'RuntimeException: 源标签与目标标签不能相同', DATE_SUB(NOW(), INTERVAL 45 DAY)),
('标签管理', '编辑', '合并标签',           2, '编辑小明', '10.0.0.16',  'POST',   '/api/tag/enhanced/merge', 'TagEnhancedController.mergeTags', 230, 'SUCCESS', NULL, DATE_SUB(NOW(), INTERVAL 44 DAY)),
('标签管理', '删除', '批量删除标签',       2, '编辑小明', '10.0.0.16',  'DELETE', '/api/tag/enhanced/batch-delete', 'TagEnhancedController.batchDelete', 160, 'SUCCESS', NULL, DATE_SUB(NOW(), INTERVAL 30 DAY)),
('标签管理', '查询', '查询标签列表',       2, '编辑小明', '10.0.0.16',  'GET',    '/api/tag',           'TagController.list',           14,  'SUCCESS', NULL, DATE_SUB(NOW(), INTERVAL 18 DAY)),
('标签管理', '新增', '新增标签',           2, '编辑小明', '10.0.0.17',  'POST',   '/api/tag',           'TagController.save',           60,  'SUCCESS', NULL, DATE_SUB(NOW(), INTERVAL 6 DAY)),
('标签管理', '查询', '查询标签列表',       2, '编辑小明', '10.0.0.17',  'GET',    '/api/tag',           'TagController.list',           16,  'SUCCESS', NULL, DATE_SUB(NOW(), INTERVAL 1 DAY)),

-- 评论管理 (9条)
('评论管理', '查询', '查询评论列表',       2, '编辑小明', '10.0.0.15',  'GET',    '/api/comment',       'CommentController.list',       35,  'SUCCESS', NULL, DATE_SUB(NOW(), INTERVAL 70 DAY)),
('评论管理', '审核', '审核评论',           2, '编辑小明', '10.0.0.15',  'PUT',    '/api/comment/1/status', 'CommentController.updateStatus', 40, 'SUCCESS', NULL, DATE_SUB(NOW(), INTERVAL 68 DAY)),
('评论管理', '批量审核', '批量审核评论',   2, '编辑小明', '10.0.0.16',  'PUT',    '/api/comment/batch-status', 'CommentController.batchUpdateStatus', 120, 'SUCCESS', NULL, DATE_SUB(NOW(), INTERVAL 55 DAY)),
('评论管理', '删除', '删除评论',           2, '编辑小明', '10.0.0.16',  'DELETE', '/api/comment/5',     'CommentController.delete',     50,  'SUCCESS', NULL, DATE_SUB(NOW(), INTERVAL 52 DAY)),
('评论管理', '查询', '查询评论列表',       2, '编辑小明', '10.0.0.16',  'GET',    '/api/comment',       'CommentController.list',       28,  'SUCCESS', NULL, DATE_SUB(NOW(), INTERVAL 38 DAY)),
('评论管理', '审核', '审核评论',           2, '编辑小明', '10.0.0.16',  'PUT',    '/api/comment/8/status', 'CommentController.updateStatus', 35, 'SUCCESS', NULL, DATE_SUB(NOW(), INTERVAL 22 DAY)),
('评论管理', '批量删除', '批量删除评论',   2, '编辑小明', '10.0.0.17',  'DELETE', '/api/comment/batch', 'CommentController.batchDelete', 180, 'SUCCESS', NULL, DATE_SUB(NOW(), INTERVAL 12 DAY)),
('评论管理', '查询', '查询评论列表',       2, '编辑小明', '10.0.0.17',  'GET',    '/api/comment',       'CommentController.list',       24,  'SUCCESS', NULL, DATE_SUB(NOW(), INTERVAL 3 DAY)),
('评论管理', '审核', '审核评论',           2, '编辑小明', '10.0.0.17',  'PUT',    '/api/comment/3/status', 'CommentController.updateStatus', 38, 'SUCCESS', NULL, DATE_SUB(NOW(), INTERVAL 1 DAY)),

-- 友情链接 (10条)
('友情链接', '查询', '查询友链列表',       2, '编辑小明', '10.0.0.15',  'GET',    '/api/friend-link',   'FriendLinkController.list',    20,  'SUCCESS', NULL, DATE_SUB(NOW(), INTERVAL 80 DAY)),
('友情链接', '新增', '新增友链',           2, '编辑小明', '10.0.0.15',  'POST',   '/api/friend-link',   'FriendLinkController.save',    85,  'SUCCESS', NULL, DATE_SUB(NOW(), INTERVAL 75 DAY)),
('友情链接', '编辑', '编辑友链',           2, '编辑小明', '10.0.0.15',  'PUT',    '/api/friend-link/1', 'FriendLinkController.update',  55,  'SUCCESS', NULL, DATE_SUB(NOW(), INTERVAL 70 DAY)),
('友情链接', '查询', '查询友链列表',       2, '编辑小明', '10.0.0.16',  'GET',    '/api/friend-link',   'FriendLinkController.list',    18,  'SUCCESS', NULL, DATE_SUB(NOW(), INTERVAL 55 DAY)),
('友情链接', '编辑', '编辑友链',           2, '编辑小明', '10.0.0.16',  'PUT',    '/api/friend-link/3', 'FriendLinkController.update',  60,  'SUCCESS', NULL, DATE_SUB(NOW(), INTERVAL 48 DAY)),
('友情链接', '新增', '新增友链',           2, '编辑小明', '10.0.0.16',  'POST',   '/api/friend-link',   'FriendLinkController.save',    95,  'SUCCESS', NULL, DATE_SUB(NOW(), INTERVAL 35 DAY)),
('友情链接', '删除', '删除友链',           2, '编辑小明', '10.0.0.16',  'DELETE', '/api/friend-link/5', 'FriendLinkController.delete',  40,  'FAIL', 'RuntimeException: 存在关联数据无法删除', DATE_SUB(NOW(), INTERVAL 33 DAY)),
('友情链接', '删除', '删除友链',           2, '编辑小明', '10.0.0.16',  'DELETE', '/api/friend-link/5', 'FriendLinkController.delete',  35,  'SUCCESS', NULL, DATE_SUB(NOW(), INTERVAL 32 DAY)),
('友情链接', '查询', '查询友链列表',       2, '编辑小明', '10.0.0.17',  'GET',    '/api/friend-link',   'FriendLinkController.list',    16,  'SUCCESS', NULL, DATE_SUB(NOW(), INTERVAL 10 DAY)),
('友情链接', '编辑', '编辑友链',           2, '编辑小明', '10.0.0.17',  'PUT',    '/api/friend-link/2', 'FriendLinkController.update',  48,  'SUCCESS', NULL, DATE_SUB(NOW(), INTERVAL 4 DAY));


-- ============================================================
-- 第四部分：完成统计
-- ============================================================
SELECT '========================================' AS '';
SELECT '  数据库初始化完成！' AS '';
SELECT '  ' AS '';
SELECT '  表结构:  11 张表' AS '';
SELECT '  用户:    5 人 (1管理员 + 1编辑 + 3用户)' AS '';
SELECT '  分类:    8 个 (2顶级 + 6子级)' AS '';
SELECT '  标签:    8 个 (4个标签组)' AS '';
SELECT '  文章:    8 篇 (6已发布 + 1草稿 + 1已发布)' AS '';
SELECT '  评论:    16 条 (含回复/待审核/已拒绝)' AS '';
SELECT '  友链:    5 条 (含点击日志约100条)' AS '';
SELECT '  操作日志: 60 条 (含成功/失败)' AS '';
SELECT '  ' AS '';
SELECT '  管理员账号: admin / 123456' AS '';
SELECT '  编辑账号:   editor_test / 123456' AS '';
SELECT '========================================' AS '';
