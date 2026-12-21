-- =============================================================================
-- V1.9.3 — mate-shop 多图/视频/品类 + 券品类范围 + 新老用户口径
--
-- 1) 商品: images 轮播图JSON数组 + video_url 主视频 + category 业务品类
--    (与 type 并存: type 决定履约方式(会员/虚拟/实物), category 用于
--    列表过滤与优惠券"指定品类"范围)。cover_url 保留, 为空时取 images[0]。
-- 2) 券: scope 扩为 0=全场 1=指定商品 2=指定品类(scope_values 存品类数组);
--    user_scope 0=新老同享 1=仅新用户 2=仅老用户, 口径=有无已支付订单
--    (mate_shop_order status IN (1,2)), 领取时校验, 下单不复检, 定向发放不拦截。
-- =============================================================================

ALTER TABLE `mate_shop_product`
    ADD COLUMN `images`     JSON         DEFAULT NULL COMMENT '轮播图URL数组, 如 ["a.jpg","b.jpg"]' AFTER `benefits`,
    ADD COLUMN `video_url`  VARCHAR(512) DEFAULT NULL COMMENT '主视频URL(可选)' AFTER `cover_url`,
    ADD COLUMN `category`   VARCHAR(32)  DEFAULT NULL COMMENT '业务品类(券 scope=2 按此匹配)' AFTER `type`;

ALTER TABLE `mate_shop_product`
    ADD KEY `idx_product_category` (`category`);

ALTER TABLE `mate_shop_coupon`
    MODIFY COLUMN `scope` TINYINT NOT NULL DEFAULT 0 COMMENT '0=全场 1=指定商品 2=指定品类(scope_values存品类数组)',
    MODIFY COLUMN `scope_values` JSON DEFAULT NULL COMMENT 'scope=1商品ID数组 / scope=2品类数组',
    ADD COLUMN `user_scope` TINYINT NOT NULL DEFAULT 0 COMMENT '0=新老同享 1=仅新用户 2=仅老用户(口径:有无已支付订单)' AFTER `receive_type`;

ALTER TABLE `mate_shop_member_coupon`
    MODIFY COLUMN `scope` TINYINT NOT NULL DEFAULT 0 COMMENT '范围快照 0全场/1指定商品/2指定品类',
    MODIFY COLUMN `scope_values` JSON DEFAULT NULL COMMENT '范围值快照(商品ID或品类数组)';
