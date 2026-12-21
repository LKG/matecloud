-- =============================================================================
-- V1.9.8 — 套餐卡角标文案差异化(后台"商品管理-角标文案"可随时修改)
--
-- 每个套餐展示不同角标: 体验卡=超值特惠 / 连续包季=推荐 / 12个月=最划算 /
-- 1个月不展示角标。C 端 plans.vue 角标直接渲染 tag 字段, 无硬编码文案。
-- =============================================================================

UPDATE `mate_shop_product` SET `tag` = '超值特惠' WHERE `id` = 'sp_vip_trial';
UPDATE `mate_shop_product` SET `tag` = '推荐'     WHERE `id` = 'sp_vip_quarter';
UPDATE `mate_shop_product` SET `tag` = '最划算'   WHERE `id` = 'sp_vip_year';
UPDATE `mate_shop_product` SET `tag` = NULL       WHERE `id` = 'sp_vip_month';
