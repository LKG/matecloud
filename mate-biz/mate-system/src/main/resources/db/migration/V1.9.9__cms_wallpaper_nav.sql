-- =============================================================================
-- V1.9.9 — mate-system CMS 上下文: 壁纸 + 首页导航
--
-- 会员端新首页(壁纸背景 + 导航宫格)的可配置数据源。前缀 mate_cms_,
-- 与其它模块惯例一致: id VARCHAR(64) 雪花, created_at/updated_at/deleted
-- 审计三件套, 无物理外键。列命名沿用 mate_shop_* / mate_config(created_at)。
-- =============================================================================

-- ---- 1. 首页壁纸 -------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `mate_cms_wallpaper` (
    `id`         VARCHAR(64)  NOT NULL,
    `name`       VARCHAR(128) NOT NULL COMMENT '壁纸名称',
    `url`        VARCHAR(512) NOT NULL COMMENT '壁纸图片URL',
    `category`   VARCHAR(64)  DEFAULT NULL COMMENT '分类, 如 自然/城市/抽象',
    `sort`       INT          NOT NULL DEFAULT 0 COMMENT '排序(小在前)',
    `status`     TINYINT      NOT NULL DEFAULT 1 COMMENT '1=启用 0=停用',
    `remark`     VARCHAR(512) DEFAULT NULL,
    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    `deleted`    TINYINT  NOT NULL DEFAULT 0,
    PRIMARY KEY (`id`),
    KEY `idx_wallpaper_status_sort` (`status`, `sort`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='CMS 首页壁纸';

-- ---- 2. 首页导航(网址宫格) ----------------------------------------------------
CREATE TABLE IF NOT EXISTS `mate_cms_nav` (
    `id`          VARCHAR(64)  NOT NULL,
    `name`        VARCHAR(128) NOT NULL COMMENT '导航名称',
    `icon`        VARCHAR(256) DEFAULT NULL COMMENT '图标(emoji 或图片URL)',
    `url`         VARCHAR(512) NOT NULL COMMENT '跳转地址(内部路由或外链)',
    `description` VARCHAR(256) DEFAULT NULL COMMENT '描述/副标题',
    `group_name`  VARCHAR(64)  DEFAULT NULL COMMENT '分组卡片名, 如 常用功能',
    `external`    TINYINT      NOT NULL DEFAULT 0 COMMENT '0=内部路由 1=外链(window.open)',
    `sort`        INT          NOT NULL DEFAULT 0 COMMENT '排序(小在前)',
    `status`      TINYINT      NOT NULL DEFAULT 1 COMMENT '1=启用 0=停用',
    `created_at`  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `updated_at`  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    `deleted`     TINYINT  NOT NULL DEFAULT 0,
    PRIMARY KEY (`id`),
    KEY `idx_nav_status_sort` (`status`, `sort`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='CMS 首页导航宫格';

-- ---- 3. 种子数据 -------------------------------------------------------------
-- 壁纸(picsum 占位)
INSERT IGNORE INTO `mate_cms_wallpaper` (`id`, `name`, `url`, `category`, `sort`, `status`) VALUES
    ('cms_wp_1', '晨雾山林', 'https://picsum.photos/seed/mate-forest/1080/1920', '自然', 1, 1),
    ('cms_wp_2', '静谧海岸', 'https://picsum.photos/seed/mate-ocean/1080/1920', '自然', 2, 1),
    ('cms_wp_3', '都市夜景', 'https://picsum.photos/seed/mate-city/1080/1920', '城市', 3, 1),
    ('cms_wp_4', '极简抽象', 'https://picsum.photos/seed/mate-abstract/1080/1920', '抽象', 4, 1);

-- 导航(内部路由)
INSERT IGNORE INTO `mate_cms_nav` (`id`, `name`, `icon`, `url`, `description`, `group_name`, `external`, `sort`, `status`) VALUES
    ('cms_nav_1', '公共挂历', '📅', '/calendar', '今日电影·图书推荐', '常用功能', 0, 1, 1),
    ('cms_nav_2', '会员商城', '🛍️', '/shop', '套餐·虚拟商品', '常用功能', 0, 2, 1),
    ('cms_nav_3', '我的', '👤', '/user', '个人中心', '常用功能', 0, 3, 1),
    ('cms_nav_4', '我的订单', '📦', '/orders', '订单查询', '我的服务', 0, 4, 1),
    ('cms_nav_5', '优惠券', '🎫', '/coupons', '可用券包', '我的服务', 0, 5, 1),
    ('cms_nav_6', '购物车', '🛒', '/cart', '待结算商品', '我的服务', 0, 6, 1),
    ('cms_nav_7', '开通会员', '⭐', '/plans', '会员套餐', '我的服务', 0, 7, 1);

-- 导航(外链示例)
INSERT IGNORE INTO `mate_cms_nav` (`id`, `name`, `icon`, `url`, `description`, `group_name`, `external`, `sort`, `status`) VALUES
    ('cms_nav_ext_1', '帮助文档', '📖', 'https://mate.vip/docs', '使用指南', '更多', 1, 8, 1),
    ('cms_nav_ext_2', '关于我们', 'ℹ️', 'https://mate.vip/about', '团队介绍', '更多', 1, 9, 1);
