-- 追加 CMS 首页壁纸(来源: 外部壁纸导出, 共 44 条; 保留原有 4 条 picsum)
-- 必须先以 utf8mb4 连接执行: mysql --default-character-set=utf8mb4 ...
-- URL 已前缀图片服务器域名 https://web.gotab.cn (sourceStore/uploads 同源可达, 已验证 200)。
-- cms_wp_41 为必应绝对 URL, 无需前缀。
-- 幂等: 先清空 cms_wp_5 及以后, 再固定 id 重插, 可重复执行。

DELETE FROM `mate_cms_wallpaper`
 WHERE `id` LIKE 'cms\_wp\_%'
   AND `id` NOT IN ('cms_wp_1', 'cms_wp_2', 'cms_wp_3', 'cms_wp_4');

INSERT INTO `mate_cms_wallpaper` (`id`, `name`, `url`, `category`, `sort`, `status`) VALUES
    ('cms_wp_5',  '黄昏',              'https://web.gotab.cn/sourceStore/wallpaper/01KM64V15WWVGSY5Q8BWVV3H6N.jpeg', NULL, 5,  1),
    ('cms_wp_6',  '风景',              'https://web.gotab.cn/sourceStore/wallpaper/01KM64RNPXF43YQ8ZA6QRBXEDH.jpg',  NULL, 6,  1),
    ('cms_wp_7',  '绿丛中的小花',      'https://web.gotab.cn/sourceStore/wallpaper/01KM64ENMVN6P2Q5F2MGD7KKF3.jpg',  NULL, 7,  1),
    ('cms_wp_8',  '树叶',              'https://web.gotab.cn/sourceStore/wallpaper/01KM4P7RY0S1S4Y2PRM3DQ368A.webp', NULL, 8,  1),
    ('cms_wp_9',  '花',                'https://web.gotab.cn/sourceStore/wallpaper/01KM4P7GB1XNBZ00ECKF2SVNP6.webp', NULL, 9,  1),
    ('cms_wp_10', '绿意盎然',          'https://web.gotab.cn/sourceStore/wallpaper/01KM4P73DR2SYP5JF85SNR74P2.webp', NULL, 10, 1),
    ('cms_wp_11', '壁纸47',            'https://web.gotab.cn/sourceStore/wallpaper/01KM4P5JY91AFEFTN8CN44NVR4.webp', NULL, 11, 1),
    ('cms_wp_12', '猫',                'https://web.gotab.cn/sourceStore/wallpaper/01KM4P4G0SPXTY8GEDRESCB8RP.webp', NULL, 12, 1),
    ('cms_wp_13', '花',                'https://web.gotab.cn/sourceStore/wallpaper/01KK90ACVR7BAGN4ASAKMVGB2N.webp', NULL, 13, 1),
    ('cms_wp_14', '山峰',              'https://web.gotab.cn/sourceStore/wallpaper/01KK905SJSX7KM80KEQ4BNHC9S.webp', NULL, 14, 1),
    ('cms_wp_15', '马上发财',          'https://web.gotab.cn/sourceStore/wallpaper/01KK8YH0PXF4XG71DT96QP8HA3.webp', NULL, 15, 1),
    ('cms_wp_16', '马到成功',          'https://web.gotab.cn/sourceStore/wallpaper/01KK8YGN3WGDRR4H9Q18X66F5A.webp', NULL, 16, 1),
    ('cms_wp_17', '壁纸41',            'https://web.gotab.cn/sourceStore/wallpaper/01KK8XJKXF8ENSTE2F41HG27D1.webp', NULL, 17, 1),
    ('cms_wp_18', '壁纸40',            'https://web.gotab.cn/sourceStore/wallpaper/01KK1AR4A01MEY6MD2Z8YHQJ3T.webp', NULL, 18, 1),
    ('cms_wp_19', '海边',              'https://web.gotab.cn/sourceStore/wallpaper/01KK197PFYF0KDTMNJ1BQYAQ2J.jpg',  NULL, 19, 1),
    ('cms_wp_20', '壁纸38',            'https://web.gotab.cn/sourceStore/wallpaper/01KK196J70BS05D9MJ16B1BG0J.jpg',  NULL, 20, 1),
    ('cms_wp_21', '山峰',              'https://web.gotab.cn/uploads/202602/01KGE6AEJM9PD0E1WF67ATNRQS.jpg',          NULL, 21, 1),
    ('cms_wp_22', '地球',              'https://web.gotab.cn/sourceStore/wallpaper/01KJ6NFKBF7VPVQRFX73ZQFWV8.jpeg', NULL, 22, 1),
    ('cms_wp_23', '小黄人',            'https://web.gotab.cn/sourceStore/wallpaper/01KJ6NF2EX1KCMBWQ0C30PRMS1.webp', NULL, 23, 1),
    ('cms_wp_24', 'unsplash-摄影壁纸', 'https://web.gotab.cn/sourceStore/wallpaper/01KJ6MXAN82408GB9350WHST94.jpeg', NULL, 24, 1),
    ('cms_wp_25', 'dy Yik.008',        'https://web.gotab.cn/sourceStore/wallpaper/01KJ6MMJKTDVTP23NG65YYWF83.jpg',  NULL, 25, 1),
    ('cms_wp_26', 'mac系列',           'https://web.gotab.cn/uploads/202601/01KFWVTVZN9Z831SSG77T8MR6N.jpg',          NULL, 26, 1),
    ('cms_wp_27', '交错道路',          'https://web.gotab.cn/uploads/202506/01JYR6RN9VHG82TAH3D5PR0C23.webp',         NULL, 27, 1),
    ('cms_wp_28', '艺术',              'https://web.gotab.cn/sourceStore/wallpaper/01KJ0PHSYJMZ6TF1W5MBNYNDH5.webp', NULL, 28, 1),
    ('cms_wp_29', '色彩光影',          'https://web.gotab.cn/sourceStore/wallpaper/01KJ0PHC7BRQBZ7ZMNFNZM4CWG.webp', NULL, 29, 1),
    ('cms_wp_30', '朦胧霓虹',          'https://web.gotab.cn/uploads/202509/01K46RTX7KR3WSW1D45KWCZ53S.webp',         NULL, 30, 1),
    ('cms_wp_31', '天安门',            'https://web.gotab.cn/sourceStore/wallpaper/01KJ0PF2XG49DCB3SF9P05R5NA.png',  NULL, 31, 1),
    ('cms_wp_32', '色彩',              'https://web.gotab.cn/sourceStore/wallpaper/01KJ0PE8TQ05TR4MJW05BWX8YP.webp', NULL, 32, 1),
    ('cms_wp_33', '简约',              'https://web.gotab.cn/sourceStore/wallpaper/01KJ0PCHWNRYY7GXR17TF5J4HG.webp', NULL, 33, 1),
    ('cms_wp_34', '建筑',              'https://web.gotab.cn/sourceStore/wallpaper/01KJ0PBXVFPS3NDDGRFVGGWN03.jpg',  NULL, 34, 1),
    ('cms_wp_35', '绿色森林',          'https://web.gotab.cn/uploads/202512/01KD7MP36W3VEP6H4D4C8DC5NT.webp',         NULL, 35, 1),
    ('cms_wp_36', '爱上紫禁城',        'https://web.gotab.cn/uploads/202512/01KD9JYN3XK78DYN9985E1RKGH.jpg',          NULL, 36, 1),
    ('cms_wp_37', 'mac系列壁纸',       'https://web.gotab.cn/uploads/202601/01KFWWBDNTW72KCQ5ZE01ENQ6A.jpeg',         NULL, 37, 1),
    ('cms_wp_38', '向日葵🌻',          'https://web.gotab.cn/uploads/202512/01KD9MVJ488S8DZ42HFRV9DWA8.webp',         NULL, 38, 1),
    ('cms_wp_39', '海边小山',          'https://web.gotab.cn/sourceStore/website/01KJ05FPY3VH8Y7HDCDKF40WYE.jpg',    NULL, 39, 1),
    ('cms_wp_40', '特朗普',            'https://web.gotab.cn/uploads/202602/01KGE68KM7RAJFSYCQA9WYWQPF.jpeg',         NULL, 40, 1),
    ('cms_wp_41', '光照之处',          'https://www.bing.com/th?id=OHR.AdamsFirefall_ZH-CN9409143565_1920x1080.jpg&rf=LaDigue_1920x1080.jpg', NULL, 41, 1),
    ('cms_wp_42', '阴天',              'https://web.gotab.cn/uploads/202508/01K38EC1YXV7P0WAW1B6JS2M86.jpg',          NULL, 42, 1),
    ('cms_wp_43', '绿叶上的露珠',      'https://web.gotab.cn/uploads/202508/01K38N8TTK8X5D3J3D63MZRYHC.jpg',          NULL, 43, 1),
    ('cms_wp_44', '海浪 + 崖边',       'https://web.gotab.cn/sourceStore/wallpaper/01KJ0M9Z4EPCTV7JNDKAM302TV.jpg',  NULL, 44, 1),
    ('cms_wp_45', '山 + 公路',         'https://web.gotab.cn/sourceStore/wallpaper/01KJ0M7HADQHQAS7T1294SX0N1.webp', NULL, 45, 1),
    ('cms_wp_46', '地球',              'https://web.gotab.cn/sourceStore/wallpaper/01KJ0M6RZT39HRDEJ2RHBHDE9J.webp', NULL, 46, 1),
    ('cms_wp_47', '傍晚夜空',          'https://web.gotab.cn/uploads/202505/01JVVDA96GQ6V762QDNSSC4MZ8.webp',         NULL, 47, 1),
    ('cms_wp_48', 'mac壁纸',           'https://web.gotab.cn/uploads/202508/01K1W2SKNJSHWNA5VDQN0TFVJ7.webp',         NULL, 48, 1);
