-- =============================================================================
-- V1.8.6 — mate_member 画像扩展 + 账号必填 + 旧密码兼容 + 强制改密标记
--
-- 背景: 新建 C 端会员登录/注册/个人中心, 并导入历史 dic_frame_user(5059 行)
-- 作为基础数据。历史用户密码为 MD5+salt, 需兼容校验并在首登自动升级 BCrypt。
--
-- 本迁移只做 DDL + 必要的存量修复(回填 NULL 用户名), 不删业务数据。
-- 清除测试会员并灌入基础数据由一次性脚本 scripts/member-import-dic.ps1 负责。
-- =============================================================================

-- ---- 1. 新增画像/兼容列 ----------------------------------------------------
ALTER TABLE `mate_member`
    ADD COLUMN `email`              VARCHAR(128) DEFAULT NULL COMMENT '邮箱(登录辅助键, 可空)',
    ADD COLUMN `pwd_algo`           VARCHAR(16)  NOT NULL DEFAULT 'BCRYPT' COMMENT '密码算法: BCRYPT/MD5(历史导入)',
    ADD COLUMN `pwd_salt`           VARCHAR(64)  DEFAULT NULL COMMENT '历史 MD5 盐值(salt_key), 升级 BCrypt 后清空',
    ADD COLUMN `referee`            VARCHAR(64)  DEFAULT NULL COMMENT '推荐人',
    ADD COLUMN `qq`                 VARCHAR(32)  DEFAULT NULL COMMENT 'QQ 号',
    ADD COLUMN `channel`            VARCHAR(32)  DEFAULT NULL COMMENT '注册渠道(web 等, 原样保留)',
    ADD COLUMN `real_name`          VARCHAR(64)  DEFAULT NULL COMMENT '真实姓名',
    ADD COLUMN `id_card`            VARCHAR(32)  DEFAULT NULL COMMENT '身份证号',
    ADD COLUMN `is_vip`             TINYINT      DEFAULT NULL COMMENT '是否 VIP(历史标记)',
    ADD COLUMN `require_pwd_change` TINYINT      NOT NULL DEFAULT 0 COMMENT '1=要求下次登录强制改密(沉睡导入账号加固)';

-- ---- 2. 邮箱索引 -----------------------------------------------------------
ALTER TABLE `mate_member` ADD INDEX `idx_member_email` (`email`);

-- ---- 3. 账号(username)改为必填 ---------------------------------------------
-- 先把存量空用户名回填为占位账号, 保证 NOT NULL 约束可施加(幂等, 不动已有值)。
UPDATE `mate_member` SET `username` = CONCAT('u_', `id`)
    WHERE `username` IS NULL OR `username` = '';
ALTER TABLE `mate_member` MODIFY COLUMN `username` VARCHAR(64) NOT NULL COMMENT '用户名(登录键, 唯一, 必填)';
