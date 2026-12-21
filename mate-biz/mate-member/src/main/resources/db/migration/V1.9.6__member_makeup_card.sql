-- =============================================================================
-- V1.9.6 — 补签功能: 会员补签卡持有数 + 签到记录补签标记(单体版本线: 需高于已应用的 shop 1.9.x)
--
-- 补签卡来源: 商城虚拟商品(benefit_key=makeup_card)购买履约 / 积分兑换;
-- 消耗: 补签当月漏签日, 每次 1 张, 不产生积分与成长值。
-- =============================================================================

ALTER TABLE `mate_member`
    ADD COLUMN `makeup_cards` INT NOT NULL DEFAULT 0 COMMENT '补签卡持有数(购买/兑换增加, 补签消耗)' AFTER `total_sign_days`;

ALTER TABLE `mate_member_sign_in`
    ADD COLUMN `is_makeup` TINYINT NOT NULL DEFAULT 0 COMMENT '0正常签到/1补签(补签不产生积分)' AFTER `reward_bonus`;
