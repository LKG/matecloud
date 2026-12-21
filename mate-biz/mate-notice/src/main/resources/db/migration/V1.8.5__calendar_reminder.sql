-- mate-notice Flyway V1.8.5 日历提醒表（登录用户自定义提醒, 归属 user_id 由网关注入身份头解析）
-- 幂等: CREATE TABLE IF NOT EXISTS
-- 单体/微服务共用 matecloud 库; 版本号高于已应用的 V1.7.0 / 本线 V1.8.4
SET NAMES utf8mb4;

CREATE TABLE IF NOT EXISTS `mate_calendar_reminder` (
  `id`           BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
  `user_id`      BIGINT       NOT NULL COMMENT '归属用户ID(网关注入 X-User-Id)',
  `title`        VARCHAR(120) NOT NULL COMMENT '提醒标题',
  `content`      VARCHAR(500) DEFAULT NULL COMMENT '备注内容',
  `remind_date`  DATE         NOT NULL COMMENT '提醒日期',
  `remind_time`  DATETIME     DEFAULT NULL COMMENT '提醒时间点(可空, 仅标日)',
  `repeat_type`  VARCHAR(16)  NOT NULL DEFAULT 'NONE' COMMENT '重复: NONE/DAILY/WEEKLY/MONTHLY/YEARLY',
  `color`        VARCHAR(16)  DEFAULT NULL COMMENT '展示颜色(十六进制或主题名)',
  `done`         TINYINT      NOT NULL DEFAULT '0' COMMENT '是否已完成 0否1是',
  `created_at`   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at`   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `deleted`      TINYINT      NOT NULL DEFAULT '0',
  PRIMARY KEY (`id`),
  KEY `idx_car_user_date` (`user_id`, `remind_date`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='日历提醒表(登录用户自定义)';
