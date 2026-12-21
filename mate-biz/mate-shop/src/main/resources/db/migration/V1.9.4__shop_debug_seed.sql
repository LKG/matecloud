-- =============================================================================
-- V1.9.4 — mate-shop 调试种子: 虚拟/实物商品(多图+品类) + 品类券 + 新人券
--
-- 固定 id 风格同 V1.9.2。图片用 picsum 固定 seed(可复现), 仅调试用。
-- 品类约定: 虚拟=素材/课程, 实物=周边。
-- =============================================================================

-- ---- 虚拟商品(type=2) --------------------------------------------------------
INSERT INTO `mate_shop_product`
    (`id`, `name`, `subtitle`, `type`, `category`, `price`, `original_price`, `points_gift`, `tag`, `benefits`, `images`, `cover_url`, `detail`, `status`, `sort`)
VALUES
    ('sp_virtual_asset_pack', '精选设计素材包·2026', '800+ 高清素材, 商用授权', 2, '素材', 19.90, 59.00, 100, '新品', '["商用授权","终身下载"]',
     '["https://picsum.photos/seed/shopmat1/750/750","https://picsum.photos/seed/shopmat2/750/750","https://picsum.photos/seed/shopmat3/750/750"]',
     'https://picsum.photos/seed/shopmat1/750/750', '含图标/UI插画/免抠背景 800+ 张, PNG+SVG 双格式, 支持商用。', 1, 11),
    ('sp_virtual_premium_bank', '会员专属素材金库', '每月更新 50 张精修图', 2, '素材', 39.00, 99.00, 300, NULL, '["每月更新","VIP再95折"]',
     '["https://picsum.photos/seed/shopbank1/750/750","https://picsum.photos/seed/shopbank2/750/750"]',
     'https://picsum.photos/seed/shopbank1/750/750', '金库权限开通后不限次下载, 每月 1 日上新 50 张。', 1, 12),
    ('sp_virtual_course_ai', 'AI 办公实战 12 讲', '视频课程, 含课件与社群答疑', 2, '课程', 99.00, 199.00, 500, '热销', '["12节视频","配套课件"]',
     '["https://picsum.photos/seed/shopcourse1/750/750","https://picsum.photos/seed/shopcourse2/750/750","https://picsum.photos/seed/shopcourse3/750/750"]',
     'https://picsum.photos/seed/shopcourse1/750/750', '从提示词到自动化工作流, 12 讲视频 + 直播回放 + 社群答疑。', 1, 13);

-- ---- 实物商品(type=3, 预留履约) -----------------------------------------------
INSERT INTO `mate_shop_product`
    (`id`, `name`, `subtitle`, `type`, `category`, `price`, `original_price`, `points_gift`, `tag`, `benefits`, `images`, `cover_url`, `detail`, `status`, `sort`)
VALUES
    ('sp_phys_notebook', 'MateCloud 联名笔记本', 'A5 硬壳, 100g 道林纸', 3, '周边', 29.00, 45.00, 100, NULL, '["顺丰包邮(满59)"]',
     '["https://picsum.photos/seed/shopbook1/750/750","https://picsum.photos/seed/shopbook2/750/750","https://picsum.photos/seed/shopbook3/750/750","https://picsum.photos/seed/shopbook4/750/750"]',
     'https://picsum.photos/seed/shopbook1/750/750', 'A5 尺寸 80 页, 线装平摊, 附赠贴纸一张。', 1, 21),
    ('sp_phys_mug', '程序员保温马克杯', '316 不锈钢, 400ml', 3, '周边', 49.90, 89.00, 200, '限量', '["刻字服务"]',
     '["https://picsum.photos/seed/shopmug1/750/750","https://picsum.photos/seed/shopmug2/750/750"]',
     'https://picsum.photos/seed/shopmug1/750/750', '400ml 容量, 12 小时保温, 支持杯身定制刻字。', 1, 22);

-- ---- 指定品类券(scope=2, 素材品类可用) ----------------------------------------
INSERT INTO `mate_shop_coupon`
    (`id`, `name`, `tag`, `desc_text`, `coupon_type`, `discount`, `min_amount`, `total_count`, `per_limit`, `receive_type`, `time_type`, `days`, `scope`, `scope_values`, `status`)
VALUES
    ('sc_category_asset_10', '素材品类立减10', '品类券', '限"素材"品类商品使用', 1, 10.00, 15.00, 500, 1, 0, 1, 30, 2, '["素材"]', 1);

-- ---- 新人券(user_scope=1, 仅无已支付订单的会员可领) ----------------------------
INSERT INTO `mate_shop_coupon`
    (`id`, `name`, `tag`, `desc_text`, `coupon_type`, `discount`, `min_amount`, `total_count`, `per_limit`, `receive_type`, `time_type`, `days`, `scope`, `user_scope`, `status`)
VALUES
    ('sc_newbie_6_off', '新人首单立减6', '新人专享', '仅新用户可领, 全场可用', 1, 6.00, 6.01, 0, 1, 0, 1, 7, 0, 1, 1);
