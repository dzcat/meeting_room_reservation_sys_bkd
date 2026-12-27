-- 基于Spring Boot的会议室预定系统 数据库初始化脚本
-- 适用MySQL 8.0，字符集utf8mb4
-- 用法示例：mysql --default-character-set=utf8mb4 -u root -p < sql/init.sql
-- 脚本会创建mrrs库、5张表和对应的索引、外键，并写入初始账号、会议室和公告
-- 初始账号：管理员admin_0、admin_1、admin_2，普通用户user_1~user_7，密码均为123456
-- 初始数据使用INSERT IGNORE写入，已存在的记录不会被覆盖；如要重新初始化，请先自行备份并删除mrrs库
-- 默认密码仅用于课程演示，实际使用时请自行修改

CREATE DATABASE IF NOT EXISTS `mrrs` DEFAULT CHARACTER SET utf8mb4;
USE `mrrs`;

SET NAMES utf8mb4;

CREATE TABLE IF NOT EXISTS `user` (
  `id` BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键',
  `username` VARCHAR(50) COMMENT '登录名',
  `password` VARCHAR(100) COMMENT '密码，BCrypt 密文',
  `real_name` VARCHAR(50) COMMENT '真实姓名',
  `phone` VARCHAR(20) COMMENT '手机号',
  `email` VARCHAR(100) COMMENT '邮箱',
  `role` TINYINT COMMENT '角色：0 普通用户，1 管理员',
  `status` TINYINT COMMENT '账号状态：0 禁用，1 可用',
  `create_time` DATETIME COMMENT '创建时间',
  `update_time` DATETIME COMMENT '更新时间',
  UNIQUE INDEX `uk_user_username` (`username`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户';

CREATE TABLE IF NOT EXISTS `meeting_room` (
  `id` BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键',
  `room_name` VARCHAR(100) COMMENT '会议室名称',
  `capacity` INT COMMENT '容纳人数',
  `location` VARCHAR(100) COMMENT '所在位置',
  `equipment` VARCHAR(255) COMMENT '可用设备，逗号分隔',
  `status` TINYINT COMMENT '状态：0 停用，1 启用',
  `remark` VARCHAR(500) COMMENT '备注',
  `create_time` DATETIME COMMENT '创建时间',
  `update_time` DATETIME COMMENT '更新时间'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='会议室';

CREATE TABLE IF NOT EXISTS `meeting_book` (
  `id` BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键',
  `user_id` BIGINT COMMENT '申请人',
  `room_id` BIGINT COMMENT '会议室',
  `start_time` DATETIME COMMENT '开始时间',
  `end_time` DATETIME COMMENT '结束时间',
  `purpose` VARCHAR(255) COMMENT '会议用途',
  `participant_num` INT COMMENT '参会人数',
  `status` TINYINT COMMENT '状态：0 待审核，1 审核通过，2 审核驳回，3 已取消，4 已完成',
  `audit_msg` VARCHAR(500) COMMENT '审核意见，驳回时为必填理由',
  `audit_time` DATETIME COMMENT '审核时间',
  `create_time` DATETIME COMMENT '创建时间',
  `update_time` DATETIME COMMENT '更新时间',
  INDEX `idx_book_user` (`user_id`),
  INDEX `idx_book_room` (`room_id`),
  INDEX `idx_book_room_start` (`room_id`, `start_time`),
  CONSTRAINT `fk_book_user` FOREIGN KEY (`user_id`) REFERENCES `user` (`id`),
  CONSTRAINT `fk_book_room` FOREIGN KEY (`room_id`) REFERENCES `meeting_room` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='预定订单';

CREATE TABLE IF NOT EXISTS `notice` (
  `id` BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键',
  `title` VARCHAR(100) COMMENT '标题',
  `content` TEXT COMMENT '内容',
  `user_id` BIGINT COMMENT '发布人',
  `status` TINYINT COMMENT '状态：0 已下架，1 已发布',
  `publish_time` DATETIME COMMENT '发布时间',
  `update_time` DATETIME COMMENT '更新时间',
  INDEX `idx_notice_user` (`user_id`),
  CONSTRAINT `fk_notice_user` FOREIGN KEY (`user_id`) REFERENCES `user` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='公告';

CREATE TABLE IF NOT EXISTS `user_session` (
  `id` BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键',
  `token` VARCHAR(64) COMMENT '会话令牌',
  `user_id` BIGINT COMMENT '所属用户',
  `create_time` DATETIME COMMENT '创建时间，即登录时间',
  `expire_time` DATETIME COMMENT '过期时间',
  INDEX `idx_session_token` (`token`),
  INDEX `idx_session_user` (`user_id`),
  CONSTRAINT `fk_session_user` FOREIGN KEY (`user_id`) REFERENCES `user` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='登录会话';

-- 初始账号：普通用户user_1~user_7和管理员admin_0、admin_1、admin_2，密码均为123456
-- 密码保存的是BCrypt密文，下面各账号使用同一密文
INSERT IGNORE INTO `user`
  (`id`, `username`, `password`, `real_name`, `phone`, `email`, `role`, `status`, `create_time`, `update_time`)
VALUES
  (1,  'admin_0', '$2a$10$AnTuAT.175ORwPpYeYOy8e3tUTDDZOWuDkz6CuZN7wzetQVhlgNkm', 'ADMIN-0', NULL, NULL, 1, 1, NOW(), NOW()),
  (7,  'user_1',  '$2a$10$AnTuAT.175ORwPpYeYOy8e3tUTDDZOWuDkz6CuZN7wzetQVhlgNkm', 'OMORI',   NULL, NULL, 0, 1, NOW(), NOW()),
  (10, 'user_2',  '$2a$10$AnTuAT.175ORwPpYeYOy8e3tUTDDZOWuDkz6CuZN7wzetQVhlgNkm', 'SUNNY',   NULL, NULL, 0, 1, NOW(), NOW()),
  (41, 'user_3',  '$2a$10$AnTuAT.175ORwPpYeYOy8e3tUTDDZOWuDkz6CuZN7wzetQVhlgNkm', 'BASIL',   NULL, NULL, 0, 1, NOW(), NOW()),
  (42, 'admin_1', '$2a$10$AnTuAT.175ORwPpYeYOy8e3tUTDDZOWuDkz6CuZN7wzetQVhlgNkm', 'ADMIN-1', NULL, NULL, 1, 1, NOW(), NOW()),
  (43, 'admin_2', '$2a$10$AnTuAT.175ORwPpYeYOy8e3tUTDDZOWuDkz6CuZN7wzetQVhlgNkm', 'ADMIN-2', NULL, NULL, 1, 1, NOW(), NOW()),
  (44, 'user_4',  '$2a$10$AnTuAT.175ORwPpYeYOy8e3tUTDDZOWuDkz6CuZN7wzetQVhlgNkm', 'AUBREY',  NULL, NULL, 0, 1, NOW(), NOW()),
  (45, 'user_5',  '$2a$10$AnTuAT.175ORwPpYeYOy8e3tUTDDZOWuDkz6CuZN7wzetQVhlgNkm', 'KEL',     NULL, NULL, 0, 1, NOW(), NOW()),
  (46, 'user_6',  '$2a$10$AnTuAT.175ORwPpYeYOy8e3tUTDDZOWuDkz6CuZN7wzetQVhlgNkm', 'MARI',    NULL, NULL, 0, 1, NOW(), NOW()),
  (47, 'user_7',  '$2a$10$AnTuAT.175ORwPpYeYOy8e3tUTDDZOWuDkz6CuZN7wzetQVhlgNkm', 'HERO',    NULL, NULL, 0, 1, NOW(), NOW());

-- 初始会议室
INSERT IGNORE INTO `meeting_room`
  (`id`, `room_name`, `capacity`, `location`, `equipment`, `status`, `remark`, `create_time`, `update_time`)
VALUES
  (11, '101 大会议室',   40, '1层东侧',       '多媒体,话筒,音响,饮水机,空调',                 1, '适合部门周会、全员培训及演讲',               NOW(), NOW()),
  (12, '102 接待室',     8,  '1层前台边',     '多媒体,饮水机,空调',                           1, '优先用于外部客户接待及访客洽谈',             NOW(), NOW()),
  (13, '201 小会议室',   6,  '2层研发部',     '显示器,白板,空调',                             1, '适合日常组会',                               NOW(), NOW()),
  (14, '202 小会议室',   6,  '2层研发部',     '显示屏,白板,空调',                             1, '适合日常组会',                               NOW(), NOW()),
  (15, '203 小会议室',   6,  '2层研发部',     '显示屏,白板,空调',                             1, '适合日常组会',                               NOW(), NOW()),
  (16, '204 中会议室',   14, '2层研发部',     '多媒体,空调,饮水机,话筒',                     1, '支持远程视频会议，适合需求评审',             NOW(), NOW()),
  (17, '301 小会议室',   4,  '3层市场部',     '白板,空调',                                    1, '隔音良好，适合1对1沟通',                     NOW(), NOW()),
  (18, '302 中会议室',   16, '3层市场部',     '多媒体,空调,饮水机,话筒,卫生间',              1, '多用于较长时间的大型事务的研讨商议',         NOW(), NOW()),
  (19, '303 培训室',     30, '3层西侧',       '独立桌椅,多媒体,空调,饮水机,话筒,音响,讲台',  1, '大规模规培与讲座',                           NOW(), NOW()),
  (20, '401 行政会议室', 16, '4层行政部',     '显示屏,空调,饮水机,卫生间',                  1, '多用于管理层例会',                           NOW(), NOW()),
  (21, '402 小会议室',   4,  '4层行政部',     '显示屏,白板,空调',                             1, '靠近人事与财务，适合汇报对账',               NOW(), NOW()),
  (22, 'B101 活动厅',    20, 'B1活动区',      '独立桌椅,沙发,空调,饮水机,卫生间,多媒体,话筒,音响', 1, '团建活动',                              NOW(), NOW()),
  (23, 'B102 小多功能厅', 26, 'B1活动区东侧', '多媒体,讲台,独立桌椅,空调,话筒,音响',         1, '小型综合设施多功能厅',                       NOW(), NOW());

-- 初始公告（发布人分别是上面的admin_0、admin_1、admin_2）
INSERT IGNORE INTO `notice`
  (`id`, `title`, `content`, `user_id`, `status`, `publish_time`, `update_time`)
VALUES
  (17, 'MRRS今日起开始试运行',
   'MRRS的全称为Meeting Room Reservation System，开发环境于2026-12-25开始本地测试',
   1, 1, '2026-12-25 15:48:32', '2026-12-25 15:48:58'),
  (18, '会议室使用须知',
   '请各位老师在预定会议室后按时使用，离开时关闭投影仪、空调和灯光，并将桌椅恢复原位。如需取消预定，请至少提前两小时在系统中操作，以免影响他人使用。',
   1, 1, '2026-12-12 09:00:00', '2026-12-12 09:00:00'),
  (19, '关于规范会议室预定的补充说明',
   '近期发现部分预定未填写会议用途。自即日起，预定申请请如实填写会议用途与参会人数，便于管理员审核和统筹安排。',
   42, 1, '2026-12-15 14:30:00', '2026-12-15 14:30:00'),
  (20, '期末考试周会议室开放时间调整',
   '2026年12月29日至2027年1月8日考试周期间，各会议室开放时间调整为每日08:00至21:00；考试期间请保持安静，严禁在会议室内进行与考试无关的活动。',
   1, 1, '2026-12-18 16:20:00', '2026-12-18 16:20:00'),
  (21, '年终会议高峰期间会议室安排',
   '临近年终，会议预定较为集中。建议提前一至两天提交申请，并在使用前一天确认审核结果；如需调整时间，请取消后重新提交。',
   42, 1, '2026-12-21 09:15:00', '2026-12-21 09:15:00'),
  (22, '系统维护通知（12月23日晚）',
   '系统将于2026年12月23日22:00至23:30进行维护，期间可能短暂无法访问。给大家带来不便，敬请谅解。',
   42, 1, '2026-12-23 18:00:00', '2026-12-23 18:00:00'),
  (23, '元旦假期会议室开放安排',
   '2027年1月1日至1月3日放假期间，仅开放行政楼一楼两间会议室，开放时间为09:00至17:00，请提前一天在系统中提交预定申请。',
   43, 1, '2026-12-24 10:00:00', '2026-12-24 10:00:00'),
  (24, '旧版会议室分布说明',
   '原行政楼三楼会议室分布图已停止使用，请以系统首页最新会议室信息为准。',
   43, 0, '2026-11-28 10:00:00', '2026-12-20 09:00:00'),
  (25, '会议室设备升级完成公告',
   '行政楼与教学楼共六间会议室已完成投影仪和视频会议终端升级，欢迎大家预约使用。',
   42, 0, '2026-12-05 15:00:00', '2026-12-22 11:00:00');
