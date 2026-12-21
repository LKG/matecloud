-- =============================================================================
-- V1.9.1 — mate-shop 初始化 Schema
--
-- 商城 6 张表(前缀 mate_shop_, 可插拔规范 §1: 只 DDL 自己的表)。
-- 主线: 商品(含会员套餐) → 购物车 → 优惠券(模板+实例双表, 参考 litemall
-- litemall_coupon / litemall_coupon_user) → 订单(主从表+商品快照, 状态机
-- 0待支付/1已支付/2已完成/3已取消, 超时惰性取消参考 litemall 103)。
-- 无物理外键(应用层维护关系)。id 统一 VARCHAR(64) 雪花, 与 mate_member_* 惯例一致。
-- =============================================================================

-- ---- 1. 商品(含会员套餐) ------------------------------------------------------
CREATE TABLE IF NOT EXISTS `mate_shop_product` (
    `id`             VARCHAR(64)   NOT NULL,
    `tenant_id`      VARCHAR(32)   NOT NULL DEFAULT '1' COMMENT 'Tenant ID',
    `name`           VARCHAR(128)  NOT NULL COMMENT '商品名称',
    `subtitle`       VARCHAR(256)  DEFAULT NULL COMMENT '副标题/卖点',
    `type`           TINYINT       NOT NULL DEFAULT 2 COMMENT '1=会员套餐(支付后按duration_days开通VIP) 2=虚拟商品 3=实物商品(预留)',
    `price`          DECIMAL(10,2) NOT NULL COMMENT '售价(元)',
    `original_price` DECIMAL(10,2) DEFAULT NULL COMMENT '划线价(元)',
    `duration_days`  INT           NOT NULL DEFAULT 0 COMMENT '会员天数(type=1时有效, 0=不发会员)',
    `points_gift`    INT           NOT NULL DEFAULT 0 COMMENT '支付成功后赠送积分',
    `tag`            VARCHAR(64)   DEFAULT NULL COMMENT '角标文案, 如 超值特惠',
    `benefits`       JSON          DEFAULT NULL COMMENT '权益标签JSON数组, 如 ["享文档+AI权益","33次下载特权"]',
    `cover_url`      VARCHAR(512)  DEFAULT NULL COMMENT '主图URL',
    `detail`         TEXT          DEFAULT NULL COMMENT '详情(富文本/纯文本)',
    `status`         TINYINT       NOT NULL DEFAULT 1 COMMENT '1上架/2下架',
    `sort`           INT           NOT NULL DEFAULT 0 COMMENT '排序(小在前)',
    `sales`          INT           NOT NULL DEFAULT 0 COMMENT '销量(支付成功累加)',
    `remark`         VARCHAR(512)  DEFAULT NULL,
    `created_at`     DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `updated_at`     DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    `deleted`        TINYINT  NOT NULL DEFAULT 0,
    PRIMARY KEY (`id`),
    KEY `idx_product_status_sort` (`status`, `sort`),
    KEY `idx_product_type` (`type`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='商城商品(含会员套餐)';

-- ---- 2. 购物车 ----------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `mate_shop_cart` (
    `id`         VARCHAR(64) NOT NULL,
    `tenant_id`  VARCHAR(32) NOT NULL DEFAULT '1' COMMENT 'Tenant ID',
    `member_id`  VARCHAR(64) NOT NULL COMMENT '会员ID',
    `product_id` VARCHAR(64) NOT NULL COMMENT '商品ID',
    `quantity`   INT         NOT NULL DEFAULT 1 COMMENT '数量',
    `selected`   TINYINT     NOT NULL DEFAULT 1 COMMENT '1=结算时勾选',
    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    `deleted`    TINYINT  NOT NULL DEFAULT 0,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_cart_member_product` (`member_id`, `product_id`),
    KEY `idx_cart_member` (`member_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='购物车(一人一商品一行, 唯一键防重)';

-- ---- 3. 优惠券模板 -------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `mate_shop_coupon` (
    `id`             VARCHAR(64)   NOT NULL,
    `tenant_id`      VARCHAR(32)   NOT NULL DEFAULT '1' COMMENT 'Tenant ID',
    `name`           VARCHAR(128)  NOT NULL COMMENT '优惠券名称',
    `tag`            VARCHAR(64)   DEFAULT NULL COMMENT '标签文案, 如 新人专用',
    `desc_text`      VARCHAR(256)  DEFAULT NULL COMMENT '使用限制说明(展示用)',
    `coupon_type`    TINYINT       NOT NULL DEFAULT 1 COMMENT '1=满减券 2=折扣券',
    `discount`       DECIMAL(10,2) NOT NULL COMMENT '满减=减免金额(元); 折扣=折扣率(8.5=85折)',
    `min_amount`     DECIMAL(10,2) NOT NULL DEFAULT 0 COMMENT '使用门槛: 满X元可用(0=无门槛)',
    `max_discount`   DECIMAL(10,2) DEFAULT NULL COMMENT '折扣券抵扣上限(元), 防高客单打穿; 空=不限',
    `total_count`    INT           NOT NULL DEFAULT 0 COMMENT '发放总量(0=不限量)',
    `received_count` INT           NOT NULL DEFAULT 0 COMMENT '已领取/已发放数量',
    `per_limit`      INT           NOT NULL DEFAULT 1 COMMENT '每人限领张数(0=不限)',
    `receive_type`   TINYINT       NOT NULL DEFAULT 0 COMMENT '0=通用可领 1=注册赠 3=仅后台定向发放',
    `time_type`      TINYINT       NOT NULL DEFAULT 1 COMMENT '1=领取后相对天数有效 2=固定起止时间(参考 litemall time_type)',
    `days`           INT           NOT NULL DEFAULT 30 COMMENT 'time_type=1: 领取后有效天数',
    `start_at`       DATETIME      DEFAULT NULL COMMENT 'time_type=2: 固定生效时间',
    `end_at`         DATETIME      DEFAULT NULL COMMENT 'time_type=2: 固定失效时间',
    `scope`          TINYINT       NOT NULL DEFAULT 0 COMMENT '0=全场 1=指定商品(参考 litemall goods_type)',
    `scope_values`   JSON          DEFAULT NULL COMMENT 'scope=1 时商品ID数组',
    `status`         TINYINT       NOT NULL DEFAULT 1 COMMENT '1=启用 2=停用(下架)',
    `created_at`     DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `updated_at`     DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    `deleted`        TINYINT  NOT NULL DEFAULT 0,
    PRIMARY KEY (`id`),
    KEY `idx_coupon_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='优惠券模板';

-- ---- 4. 会员优惠券(券实例) ------------------------------------------------------
CREATE TABLE IF NOT EXISTS `mate_shop_member_coupon` (
    `id`           VARCHAR(64)   NOT NULL,
    `tenant_id`    VARCHAR(32)   NOT NULL DEFAULT '1' COMMENT 'Tenant ID',
    `member_id`    VARCHAR(64)   NOT NULL COMMENT '会员ID',
    `coupon_id`    VARCHAR(64)   NOT NULL COMMENT '券模板ID',
    `code`         VARCHAR(64)   NOT NULL COMMENT '券编号(雪花, 展示用)',
    `name`         VARCHAR(128)  NOT NULL COMMENT '名称快照',
    `coupon_type`  TINYINT       NOT NULL COMMENT '类型快照 1满减/2折扣',
    `discount`     DECIMAL(10,2) NOT NULL COMMENT '优惠值快照',
    `min_amount`   DECIMAL(10,2) NOT NULL DEFAULT 0 COMMENT '门槛快照',
    `max_discount` DECIMAL(10,2) DEFAULT NULL COMMENT '抵扣上限快照',
    `scope`        TINYINT       NOT NULL DEFAULT 0 COMMENT '范围快照 0全场/1指定',
    `scope_values` JSON          DEFAULT NULL COMMENT '范围商品ID快照',
    `source`       TINYINT       NOT NULL DEFAULT 1 COMMENT '来源 1=用户领取 2=注册赠送 3=后台发放',
    `status`       TINYINT       NOT NULL DEFAULT 1 COMMENT '1=未使用 2=已使用 3=已过期',
    `expire_at`    DATETIME      NOT NULL COMMENT '该券失效时间(领取时按模板规则算出)',
    `order_id`     VARCHAR(64)   DEFAULT NULL COMMENT '核销订单ID',
    `used_at`      DATETIME      DEFAULT NULL COMMENT '使用时间',
    `created_at`   DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `updated_at`   DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    `deleted`      TINYINT  NOT NULL DEFAULT 0,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_mc_code` (`code`),
    KEY `idx_mc_member_status` (`member_id`, `status`),
    KEY `idx_mc_coupon` (`coupon_id`),
    KEY `idx_mc_expire` (`expire_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='会员优惠券实例(含模板快照, 免join)';

-- ---- 5. 订单主表 ---------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `mate_shop_order` (
    `id`              VARCHAR(64)   NOT NULL,
    `order_no`        VARCHAR(32)   NOT NULL COMMENT '订单号(对外, yyyyMMddHHmmss+随机)',
    `tenant_id`       VARCHAR(32)   NOT NULL DEFAULT '1' COMMENT 'Tenant ID',
    `member_id`       VARCHAR(64)   NOT NULL COMMENT '会员ID',
    `member_name`     VARCHAR(64)   DEFAULT NULL COMMENT '会员昵称冗余',
    `product_type`    TINYINT       NOT NULL DEFAULT 2 COMMENT '首商品类型冗余(1=会员订单)',
    `total_amount`    DECIMAL(10,2) NOT NULL COMMENT '商品总额',
    `discount_amount` DECIMAL(10,2) NOT NULL DEFAULT 0 COMMENT '优惠券减免',
    `pay_amount`      DECIMAL(10,2) NOT NULL COMMENT '实付金额 = total - discount',
    `pay_type`        VARCHAR(16)   DEFAULT NULL COMMENT 'wechat/alipay/mock',
    `trade_no`        VARCHAR(64)   DEFAULT NULL COMMENT '支付流水号(模拟)',
    `status`          TINYINT       NOT NULL DEFAULT 0 COMMENT '0=待支付 1=已支付 2=已完成 3=已取消',
    `member_coupon_id` VARCHAR(64)  DEFAULT NULL COMMENT '使用的券实例ID',
    `points_gift`     INT           NOT NULL DEFAULT 0 COMMENT '本单应赠积分',
    `pay_at`          DATETIME      DEFAULT NULL COMMENT '支付时间',
    `finish_at`       DATETIME      DEFAULT NULL COMMENT '完成时间(虚拟/会员支付即完成)',
    `cancel_at`       DATETIME      DEFAULT NULL COMMENT '取消时间',
    `cancel_reason`   VARCHAR(256)  DEFAULT NULL COMMENT '取消原因(用户/超时/后台关闭)',
    `expire_at`       DATETIME      DEFAULT NULL COMMENT '支付截止时间(超时惰性取消)',
    `remark`          VARCHAR(256)  DEFAULT NULL COMMENT '买家留言',
    `created_at`      DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `updated_at`      DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    `deleted`         TINYINT  NOT NULL DEFAULT 0,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_order_no` (`order_no`),
    KEY `idx_order_member_status` (`member_id`, `status`),
    KEY `idx_order_created` (`created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='商城订单(主表)';

-- ---- 6. 订单商品明细(快照) ------------------------------------------------------
CREATE TABLE IF NOT EXISTS `mate_shop_order_item` (
    `id`            VARCHAR(64)   NOT NULL,
    `tenant_id`     VARCHAR(32)   NOT NULL DEFAULT '1' COMMENT 'Tenant ID',
    `order_id`      VARCHAR(64)   NOT NULL COMMENT '订单ID',
    `product_id`    VARCHAR(64)   NOT NULL COMMENT '商品ID',
    `product_name`  VARCHAR(128)  NOT NULL COMMENT '商品名快照',
    `product_type`  TINYINT       NOT NULL DEFAULT 2 COMMENT '类型快照 1=会员套餐',
    `duration_days` INT           NOT NULL DEFAULT 0 COMMENT '会员天数快照',
    `cover_url`     VARCHAR(512)  DEFAULT NULL COMMENT '主图快照',
    `price`         DECIMAL(10,2) NOT NULL COMMENT '成交单价快照',
    `quantity`      INT           NOT NULL DEFAULT 1,
    `subtotal`      DECIMAL(10,2) NOT NULL COMMENT '小计 = price * quantity',
    `created_at`    DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `updated_at`    DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    `deleted`       TINYINT  NOT NULL DEFAULT 0,
    PRIMARY KEY (`id`),
    KEY `idx_item_order` (`order_id`),
    KEY `idx_item_product` (`product_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='订单商品明细(仅追加+快照)';
