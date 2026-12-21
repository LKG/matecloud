-- =============================================================================
-- V1.8.2 — mate-member 种子数据
--
-- 5 级等级 + 4 条连签规则 + 2 个演示会员(密码 admin123, BCrypt)及其流水。
-- 幂等: 全部 INSERT IGNORE, 稳定 id 直接作主键。
-- =============================================================================

-- ---- 等级: 普通/银卡/金卡/铂金/钻石 --------------------------------------------
INSERT IGNORE INTO `mate_member_level`
    (`id`, `name`, `level_no`, `growth_threshold`, `discount_rate`, `points_earn_rate`, `privileges`, `is_default`) VALUES
('lvl1', '普通会员', 1,     0, 10.00, 1.00,
 JSON_ARRAY(JSON_OBJECT('key', 'welcome',  'name', '注册欢迎礼包')),                                                            1),
('lvl2', '银卡会员', 2,   500,  9.80, 1.10,
 JSON_ARRAY(JSON_OBJECT('key', 'welcome',  'name', '注册欢迎礼包'), JSON_OBJECT('key', 'birthday', 'name', '生日双倍积分')),     0),
('lvl3', '金卡会员', 3,  2000,  9.50, 1.20,
 JSON_ARRAY(JSON_OBJECT('key', 'welcome',  'name', '注册欢迎礼包'), JSON_OBJECT('key', 'birthday', 'name', '生日双倍积分'), JSON_OBJECT('key', 'shipping', 'name', '每月3张免邮券')), 0),
('lvl4', '铂金会员', 4,  5000,  9.00, 1.50,
 JSON_ARRAY(JSON_OBJECT('key', 'welcome',  'name', '注册欢迎礼包'), JSON_OBJECT('key', 'birthday', 'name', '生日双倍积分'), JSON_OBJECT('key', 'shipping', 'name', '每月6张免邮券'), JSON_OBJECT('key', 'service', 'name', '专属客服')), 0),
('lvl5', '钻石会员', 5, 12000,  8.50, 2.00,
 JSON_ARRAY(JSON_OBJECT('key', 'welcome',  'name', '注册欢迎礼包'), JSON_OBJECT('key', 'birthday', 'name', '生日双倍积分'), JSON_OBJECT('key', 'shipping', 'name', '包邮无上限'), JSON_OBJECT('key', 'service', 'name', '专属客服'), JSON_OBJECT('key', 'return', 'name', '30天无忧退货')), 0);

-- ---- 签到连签奖励规则 (基础积分另按配置, 默认5) ---------------------------------
INSERT IGNORE INTO `mate_member_sign_rule` (`id`, `continuous_days`, `reward_bonus`) VALUES
('rule0',  0,   5),
('rule3',  3,  10),
('rule7',  7,  20),
('rule30', 30, 100);

-- ---- 演示会员 -----------------------------------------------------------------
-- 密码统一 admin123 (BCrypt strength=10), 与 admin 后台账号区分: 这是 C 端会员。
-- demo1: 银卡(growth 550), 积分 450 = 注册100 + 签到15(连签3天) + 后台调整335
-- demo2: 普通会员(growth 100), 积分 100 = 注册赠送
INSERT IGNORE INTO `mate_member`
    (`id`, `member_no`, `username`, `mobile`, `password`, `nickname`, `gender`, `status`,
     `level_id`, `level_name`, `points`, `growth`, `register_source`,
     `last_sign_in_date`, `continuous_sign_days`, `total_sign_days`) VALUES
('mem_demo1', '1000000000000001', 'demo',  '13900139000',
 '$2a$10$bX9qMO02.WO6Z9dshm38gekPgUw.c6jVOSkVcNkjo2D4/8i12AAsm', '演示会员', 1, 1,
 'lvl2', '银卡会员', 450, 550, 'H5', NULL, 0, 3),
('mem_demo2', '1000000000000002', 'test01', '13900139001',
 '$2a$10$bX9qMO02.WO6Z9dshm38gekPgUw.c6jVOSkVcNkjo2D4/8i12AAsm', '测试用户', 0, 1,
 'lvl1', '普通会员', 100, 100, 'H5', NULL, 0, 0);

-- ---- 演示流水 (与 member.points/growth 对账一致) --------------------------------
INSERT IGNORE INTO `mate_member_points_log`
    (`id`, `member_id`, `member_name`, `change_type`, `change_points`, `balance_after`, `remark`) VALUES
('plog_seed1', 'mem_demo1', '演示会员', 5,  100, 100, '注册赠送'),
('plog_seed2', 'mem_demo1', '演示会员', 1,   15, 115, '签到累计(连签3天, 含奖励10)'),
('plog_seed3', 'mem_demo1', '演示会员', 3,  335, 450, '运营活动补发'),
('plog_seed4', 'mem_demo2', '测试用户', 5,  100, 100, '注册赠送');

INSERT IGNORE INTO `mate_member_growth_log`
    (`id`, `member_id`, `member_name`, `change_type`, `change_growth`, `balance_after`, `remark`) VALUES
('glog_seed1', 'mem_demo1', '演示会员', 5, 100, 100, '注册赠送'),
('glog_seed2', 'mem_demo1', '演示会员', 1,  15, 115, '签到累计'),
('glog_seed3', 'mem_demo1', '演示会员', 3, 435, 550, '运营活动补发(已升级银卡)'),
('glog_seed4', 'mem_demo2', '测试用户', 5, 100, 100, '注册赠送');
