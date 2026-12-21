-- =============================================================================
-- V1.9.2 — mate-shop 种子数据
--
-- 4 个会员套餐(对齐参考页: 体验卡/连续包季/12个月/1个月) + 2 张演示券。
-- 固定 id(非雪花)保证幂等: INSERT ... 已由 V1.9.1 建表, 重复执行安全靠
-- Flyway 版本化机制保证, 这里直接 INSERT。
-- =============================================================================

-- ---- 会员套餐(type=1) --------------------------------------------------------
INSERT INTO `mate_shop_product`
    (`id`, `name`, `subtitle`, `type`, `price`, `original_price`, `duration_days`, `points_gift`, `tag`, `benefits`, `status`, `sort`)
VALUES
    ('sp_vip_trial', 'VIP体验卡',   '7天VIP体验, 到期自动续费可关闭', 1, 2.00, 40.00, 7,   200, '超值特惠', '["享文档+AI权益","AI点数200点"]', 1, 1),
    ('sp_vip_quarter', '连续包季',   '每季度自动续费30元, 可随时取消', 1, 30.00, 40.00, 90,  500, NULL,     '["享文档+AI权益","赠5次下载特权"]', 1, 2),
    ('sp_vip_year',  '12个月',      '年度会员, 单月低至11.5元',      1, 138.00, 190.00, 365, 2000, NULL,    '["享文档+AI权益","AI点数1000点"]', 1, 3),
    ('sp_vip_month', '1个月',       '月度会员',                      1, 39.00, NULL,  30,  500, NULL,     '["33次下载特权"]', 1, 4);

-- ---- 演示优惠券 --------------------------------------------------------------
-- 满减券: 满30减5, 领取后30天有效, 每人1张
INSERT INTO `mate_shop_coupon`
    (`id`, `name`, `tag`, `desc_text`, `coupon_type`, `discount`, `min_amount`, `total_count`, `per_limit`, `receive_type`, `time_type`, `days`, `scope`, `status`)
VALUES
    ('sc_full_30_5', '会员满减券', '限时', '满30元可用', 1, 5.00, 30.00, 1000, 1, 0, 1, 30, 0, 1);

-- 折扣券: 9.5折(8.5=85折口径, 9.5=95折), 满9.9可用, 抵扣上限50, 固定期 2026 全年
INSERT INTO `mate_shop_coupon`
    (`id`, `name`, `tag`, `desc_text`, `coupon_type`, `discount`, `min_amount`, `max_discount`, `total_count`, `per_limit`, `receive_type`, `time_type`, `start_at`, `end_at`, `scope`, `status`)
VALUES
    ('sc_rate_95', '新人9.5折券', '新人专用', '满9.9元可用, 最多减50元', 2, 9.5, 9.90, 50.00, 0, 1, 0, 2, '2026-01-01 00:00:00', '2026-12-31 23:59:59', 0, 1);
