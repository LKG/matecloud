-- =============================================================================
-- V1.9.5 — 补签卡商品: product 增加权益发放键 + 补签卡虚拟商品种子
--
-- benefit_key='makeup_card' 的商品支付成功后, 按购买数量向会员发放补签卡
-- (经 MemberVipPort.grantMakeupCards, 与 VIP/赠积分同一履约链路)。
-- =============================================================================

ALTER TABLE `mate_shop_product`
    ADD COLUMN `benefit_key` VARCHAR(32) DEFAULT NULL COMMENT '权益发放键: makeup_card=补签卡(支付成功按件发放)' AFTER `category`;

-- ---- 补签卡(虚拟商品, 会员端"虚拟商品"tab 可购) -------------------------------
INSERT INTO `mate_shop_product`
    (`id`, `name`, `subtitle`, `type`, `category`, `benefit_key`, `price`, `original_price`, `points_gift`, `tag`, `benefits`, `images`, `cover_url`, `detail`, `status`, `sort`)
VALUES
    ('sp_virtual_makeup_card', '签到补签卡', '漏签不求人, 补签当月任意一天', 2, '权益', 'makeup_card', 3.00, 8.00, 0, '权益', '["补签当月漏签日","连签记录不断档"]',
     '["https://picsum.photos/seed/shopmakeup1/750/750","https://picsum.photos/seed/shopmakeup2/750/750"]',
     'https://picsum.photos/seed/shopmakeup1/750/750',
     '购买后自动到账, 也可在挂历卡用 200 积分/张兑换。补签仅回填签到记录, 不产生当日积分与成长值。', 1, 14);
