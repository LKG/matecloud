-- =============================================================================
-- V1.8.7 — mate_member 增加 VIP 到期时间
--
-- 背景: mate-shop 商城下单开通会员, 支付成功后按套餐 duration_days
-- 续期(is_vip=1, vip_expire_at = max(now, 现值) + days)。
-- 历史导入的 is_vip 标记无到期概念, vip_expire_at 保持 NULL(视为长期有效
-- 的历史 VIP, 后台可手动设置到期时间)。
-- =============================================================================

ALTER TABLE `mate_member`
    ADD COLUMN `vip_expire_at` DATETIME DEFAULT NULL COMMENT 'VIP到期时间(NULL=非VIP或历史长期VIP), 商城订单支付后续期';

ALTER TABLE `mate_member` ADD INDEX `idx_member_vip_expire` (`vip_expire_at`);
