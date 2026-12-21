-- =============================================================================
-- V1.8.1 — mate-member 初始化 Schema
--
-- 电商会员体系 8 张表(前缀 mate_member_,可插拔规范 §1: 只 DDL 自己的表)。
-- 主线: 会员(C端账号) → 等级(成长值阈值) → 签到(连签奖励) → 积分/成长值流水;
-- 辅助: 签到规则、标签画像(电商预留)。
-- 无物理外键(应用层维护关系)。id 统一 VARCHAR(64) 雪花, 与 mate_crm_* 惯例一致。
-- =============================================================================

-- ---- 1. 会员 ----------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `mate_member` (
    `id`                   VARCHAR(64)  NOT NULL,
    `member_no`            VARCHAR(64)  NOT NULL COMMENT '会员编号(对外展示, 雪花)',
    `tenant_id`            VARCHAR(32)  NOT NULL DEFAULT '1' COMMENT 'Tenant ID',
    `username`             VARCHAR(64)  DEFAULT NULL COMMENT '用户名(登录键, 唯一)',
    `mobile`               VARCHAR(32)  NOT NULL COMMENT '手机号(登录键, 唯一)',
    `password`             VARCHAR(128) DEFAULT NULL COMMENT 'BCrypt 密码哈希',
    `nickname`             VARCHAR(64)  DEFAULT NULL COMMENT '昵称',
    `avatar`               VARCHAR(512) DEFAULT NULL COMMENT '头像URL',
    `gender`               TINYINT      NOT NULL DEFAULT 0 COMMENT '0未知/1男/2女',
    `birthday`             DATE         DEFAULT NULL COMMENT '生日(营销预留)',
    `status`               TINYINT      NOT NULL DEFAULT 1 COMMENT '1正常/2冻结/3注销',
    `level_id`             VARCHAR(64)  DEFAULT NULL COMMENT '当前等级ID(mate_member_level.id)',
    `level_name`           VARCHAR(64)  DEFAULT NULL COMMENT '等级名称冗余(列表免join)',
    `points`               INT          NOT NULL DEFAULT 0 COMMENT '可用积分',
    `growth`               INT          NOT NULL DEFAULT 0 COMMENT '累计成长值(只增, 等级判定依据)',
    `register_source`      VARCHAR(32)  NOT NULL DEFAULT 'H5' COMMENT '注册来源: H5/APP/MINISHOP/ADMIN',
    `last_login_at`        DATETIME     DEFAULT NULL COMMENT '最近登录时间',
    `last_sign_in_date`    DATE         DEFAULT NULL COMMENT '最近签到日期(连签判定依据)',
    `continuous_sign_days` INT          NOT NULL DEFAULT 0 COMMENT '当前连续签到天数',
    `total_sign_days`      INT          NOT NULL DEFAULT 0 COMMENT '累计签到天数',
    `remark`               VARCHAR(512) DEFAULT NULL COMMENT '备注',
    `created_at`           DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `updated_at`           DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    `deleted`              TINYINT  NOT NULL DEFAULT 0,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_member_no` (`member_no`),
    UNIQUE KEY `uk_member_username` (`username`),
    UNIQUE KEY `uk_member_mobile` (`mobile`),
    KEY `idx_member_level` (`level_id`),
    KEY `idx_member_tenant_status` (`tenant_id`, `status`),
    KEY `idx_member_created` (`created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='会员(C端账号)';

-- ---- 2. 会员等级 -------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `mate_member_level` (
    `id`               VARCHAR(64)  NOT NULL,
    `name`             VARCHAR(64)  NOT NULL COMMENT '等级名称',
    `level_no`         INT          NOT NULL COMMENT '等级序号(1..N, 唯一)',
    `growth_threshold` INT          NOT NULL DEFAULT 0 COMMENT '达成所需累计成长值',
    `discount_rate`    DECIMAL(4,2) NOT NULL DEFAULT 10.00 COMMENT '折扣率(10=无折扣, 8.5=85折)',
    `points_earn_rate` DECIMAL(4,2) NOT NULL DEFAULT 1.00 COMMENT '积分获取倍率',
    `privileges`       JSON         DEFAULT NULL COMMENT '权益清单JSON(免邮/专属客服等)',
    `is_default`       TINYINT      NOT NULL DEFAULT 0 COMMENT '1=新用户默认等级',
    `created_at`       DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `updated_at`       DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    `deleted`          TINYINT  NOT NULL DEFAULT 0,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_level_no` (`level_no`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='会员等级配置';

-- ---- 3. 签到记录 -------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `mate_member_sign_in` (
    `id`              VARCHAR(64) NOT NULL,
    `member_id`       VARCHAR(64) NOT NULL COMMENT '会员ID',
    `member_name`     VARCHAR(64) DEFAULT NULL COMMENT '会员昵称冗余',
    `sign_date`       DATE        NOT NULL COMMENT '签到日期',
    `points`          INT         NOT NULL DEFAULT 0 COMMENT '本次获得积分(基础+连签奖励)',
    `continuous_days` INT         NOT NULL DEFAULT 1 COMMENT '签到后的连续天数',
    `reward_bonus`    INT         NOT NULL DEFAULT 0 COMMENT '本次连签奖励积分',
    `created_at`      DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `updated_at`      DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    `deleted`         TINYINT  NOT NULL DEFAULT 0,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_sign_member_date` (`member_id`, `sign_date`),
    KEY `idx_sign_date` (`sign_date`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='会员签到记录(唯一键天然防重)';

-- ---- 4. 签到连签奖励规则 ------------------------------------------------------
CREATE TABLE IF NOT EXISTS `mate_member_sign_rule` (
    `id`               VARCHAR(64) NOT NULL,
    `continuous_days`  INT NOT NULL COMMENT '达到该连签天数时触发',
    `reward_bonus`     INT NOT NULL COMMENT '额外奖励积分',
    `created_at`       DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `updated_at`       DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    `deleted`          TINYINT  NOT NULL DEFAULT 0,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_rule_days` (`continuous_days`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='签到连签奖励规则';

-- ---- 5. 积分流水 -------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `mate_member_points_log` (
    `id`            VARCHAR(64)  NOT NULL,
    `member_id`     VARCHAR(64)  NOT NULL COMMENT '会员ID',
    `member_name`   VARCHAR(64)  DEFAULT NULL COMMENT '会员昵称冗余',
    `change_type`   TINYINT      NOT NULL COMMENT '1签到/2购物/3后台调整/4过期/5注册赠送',
    `change_points` INT          NOT NULL COMMENT '变动值(正加负减)',
    `balance_after` INT          NOT NULL COMMENT '变动后余额',
    `source_id`     VARCHAR(64)  DEFAULT NULL COMMENT '来源单据ID(签到记录/订单)',
    `remark`        VARCHAR(256) DEFAULT NULL COMMENT '备注',
    `operator_id`   VARCHAR(64)  DEFAULT NULL COMMENT '操作人(后台调整时)',
    `created_at`    DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `updated_at`    DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    `deleted`       TINYINT  NOT NULL DEFAULT 0,
    PRIMARY KEY (`id`),
    KEY `idx_plog_member` (`member_id`, `created_at`),
    KEY `idx_plog_type` (`change_type`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='积分流水(仅追加)';

-- ---- 6. 成长值流水 -----------------------------------------------------------
CREATE TABLE IF NOT EXISTS `mate_member_growth_log` (
    `id`            VARCHAR(64)  NOT NULL,
    `member_id`     VARCHAR(64)  NOT NULL COMMENT '会员ID',
    `member_name`   VARCHAR(64)  DEFAULT NULL COMMENT '会员昵称冗余',
    `change_type`   TINYINT      NOT NULL COMMENT '1签到/2购物/3后台调整/5注册赠送',
    `change_growth` INT          NOT NULL COMMENT '变动值(正加负减)',
    `balance_after` INT          NOT NULL COMMENT '变动后成长值',
    `source_id`     VARCHAR(64)  DEFAULT NULL COMMENT '来源单据ID',
    `remark`        VARCHAR(256) DEFAULT NULL COMMENT '备注',
    `operator_id`   VARCHAR(64)  DEFAULT NULL COMMENT '操作人(后台调整时)',
    `created_at`    DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `updated_at`    DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    `deleted`       TINYINT  NOT NULL DEFAULT 0,
    PRIMARY KEY (`id`),
    KEY `idx_glog_member` (`member_id`, `created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='成长值流水(仅追加)';

-- ---- 7. 会员标签 -------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `mate_member_tag` (
    `id`         VARCHAR(64) NOT NULL,
    `name`       VARCHAR(64) NOT NULL COMMENT '标签名(唯一)',
    `color`      VARCHAR(32) DEFAULT NULL COMMENT '展示颜色',
    `remark`     VARCHAR(256) DEFAULT NULL,
    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    `deleted`    TINYINT  NOT NULL DEFAULT 0,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_tag_name` (`name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='会员标签';

-- ---- 8. 会员-标签关联 ---------------------------------------------------------
CREATE TABLE IF NOT EXISTS `mate_member_tag_rel` (
    `id`         VARCHAR(64) NOT NULL,
    `member_id`  VARCHAR(64) NOT NULL,
    `tag_id`     VARCHAR(64) NOT NULL,
    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    `deleted`    TINYINT  NOT NULL DEFAULT 0,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_tag_rel` (`member_id`, `tag_id`),
    KEY `idx_tag_rel_tag` (`tag_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='会员标签关联';
