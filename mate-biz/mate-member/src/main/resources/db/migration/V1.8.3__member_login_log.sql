-- mate-member schema V1.8.3: 会员登录日志表
-- 由 mate-member (MemberAuditRecorder) 写入, B 端只读分页查询。
-- 惯例对齐 mate_login_log: InnoDB / utf8mb4 / created_at; IF NOT EXISTS 保证共享库安全执行。

CREATE TABLE IF NOT EXISTS `mate_member_login_log` (
    `id`         VARCHAR(64)  NOT NULL,
    `member_id`  VARCHAR(64)  DEFAULT NULL COMMENT '会员ID(失败且账号不存在时为空)',
    `member_no`  VARCHAR(64)  DEFAULT NULL COMMENT '会员编号',
    `mobile`     VARCHAR(20)  DEFAULT NULL COMMENT '登录手机号',
    `nickname`   VARCHAR(64)  DEFAULT NULL COMMENT '会员昵称',
    `login_type` VARCHAR(32)  DEFAULT NULL COMMENT 'PASSWORD/REGISTER/MOBILE',
    `client_ip`  VARCHAR(64)  DEFAULT NULL,
    `user_agent` VARCHAR(512) DEFAULT NULL,
    `status`     TINYINT      NOT NULL DEFAULT 0 COMMENT '0=成功, 1=失败',
    `fail_msg`   VARCHAR(256) DEFAULT NULL COMMENT '失败原因',
    `created_at` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    KEY `idx_member_id` (`member_id`),
    KEY `idx_mobile` (`mobile`),
    KEY `idx_created_at` (`created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='会员登录日志';
