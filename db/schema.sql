-- 校园AI失物招领系统 数据库结构
-- MySQL 8.0，字符集 utf8mb4

CREATE DATABASE IF NOT EXISTS lost_found DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE lost_found;

-- 用户表
CREATE TABLE IF NOT EXISTS sys_user (
    id            BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
    username      VARCHAR(50)  NOT NULL COMMENT '登录名',
    password_hash VARCHAR(100) NOT NULL COMMENT '加密后的密码',
    nickname      VARCHAR(50)  NULL COMMENT '昵称',
    phone         VARCHAR(20)  NULL COMMENT '手机号',
    role          VARCHAR(20)  NOT NULL DEFAULT 'USER' COMMENT 'USER 普通用户, ADMIN 管理员',
    created_at    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_username (username)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '用户表';

-- 物品类别表
CREATE TABLE IF NOT EXISTS category (
    id         BIGINT      NOT NULL AUTO_INCREMENT PRIMARY KEY,
    name       VARCHAR(30) NOT NULL COMMENT '类别名称',
    sort       INT         NOT NULL DEFAULT 0 COMMENT '排序',
    created_at DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_name (name)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '物品类别表';

-- 失物登记表（拾到者发布）
CREATE TABLE IF NOT EXISTS lost_item (
    id           BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
    publisher_id BIGINT       NOT NULL COMMENT '发布者（拾到者）',
    title        VARCHAR(100) NOT NULL COMMENT '物品名称',
    category_id  BIGINT       NULL COMMENT '类别',
    color        VARCHAR(30)  NULL COMMENT '颜色',
    brand        VARCHAR(50)  NULL COMMENT '品牌',
    location     VARCHAR(100) NULL COMMENT '拾取地点',
    found_time   DATETIME     NULL COMMENT '拾取时间',
    description  TEXT         NULL COMMENT '自由文本描述，语义匹配的主要输入',
    image_url    VARCHAR(255) NULL COMMENT '物品照片',
    status       VARCHAR(20)  NOT NULL DEFAULT 'OPEN' COMMENT 'OPEN 待认领, CLAIMING 认领中, CLAIMED 已认领, CLOSED 已下架',
    created_at   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    KEY idx_publisher (publisher_id),
    KEY idx_category (category_id),
    KEY idx_status (status),
    KEY idx_found_time (found_time)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '失物登记表';

-- 寻物描述表（失主发布）
CREATE TABLE IF NOT EXISTS seek_post (
    id            BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
    user_id       BIGINT       NOT NULL COMMENT '发布者（失主）',
    title         VARCHAR(100) NOT NULL COMMENT '寻物标题',
    description   TEXT         NOT NULL COMMENT '自由文本描述，语义匹配的主要输入',
    image_url     VARCHAR(255) NULL COMMENT '参考照片',
    location_hint VARCHAR(100) NULL COMMENT '可能丢失地点',
    lost_time     DATETIME     NULL COMMENT '可能丢失时间',
    status        VARCHAR(20)  NOT NULL DEFAULT 'SEARCHING' COMMENT 'SEARCHING 寻找中, FOUND 已找回, CLOSED 已关闭',
    created_at    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    KEY idx_user (user_id),
    KEY idx_status (status)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '寻物描述表';

-- 匹配记录表
CREATE TABLE IF NOT EXISTS match_record (
    id           BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
    seek_post_id BIGINT       NOT NULL COMMENT '寻物描述',
    lost_item_id BIGINT       NOT NULL COMMENT '匹配到的失物',
    score        DECIMAL(5, 2) NOT NULL DEFAULT 0 COMMENT '匹配分数 0-100',
    reason       VARCHAR(500) NULL COMMENT '匹配理由',
    source       VARCHAR(30)  NULL COMMENT '召回来源 semantic, keyword, hybrid',
    feedback     VARCHAR(20)  NULL COMMENT '用户反馈 USEFUL 或 NOT_USEFUL',
    feedback_at  DATETIME     NULL COMMENT '反馈时间',
    created_at   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_seek_item (seek_post_id, lost_item_id),
    KEY idx_lost_item (lost_item_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '匹配记录表';

-- 认领申请表
CREATE TABLE IF NOT EXISTS claim (
    id           BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
    lost_item_id BIGINT       NOT NULL COMMENT '认领的失物',
    seek_post_id BIGINT       NULL COMMENT '关联的寻物描述',
    applicant_id BIGINT       NOT NULL COMMENT '申请人',
    proof        VARCHAR(500) NOT NULL COMMENT '身份核验说明',
    status       VARCHAR(20)  NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING 待审核, APPROVED 已通过, REJECTED 已拒绝',
    created_at   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    handled_at   DATETIME     NULL COMMENT '处理时间',
    KEY idx_lost_item (lost_item_id),
    KEY idx_applicant (applicant_id),
    KEY idx_status (status)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '认领申请表';

-- 消息通知表
CREATE TABLE IF NOT EXISTS notification (
    id         BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
    user_id    BIGINT       NOT NULL COMMENT '接收者',
    type       VARCHAR(30)  NOT NULL COMMENT 'MATCH 匹配通知, CLAIM 认领通知, SYSTEM 系统通知',
    title      VARCHAR(100) NOT NULL,
    content    VARCHAR(500) NOT NULL,
    related_id BIGINT       NULL COMMENT '关联的业务 id',
    is_read    TINYINT      NOT NULL DEFAULT 0 COMMENT '0 未读, 1 已读',
    created_at DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    KEY idx_user_read (user_id, is_read)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '消息通知表';

-- 私信会话表（两人一条，user_a_id 小于 user_b_id）
CREATE TABLE IF NOT EXISTS conversation (
    id         BIGINT   NOT NULL AUTO_INCREMENT PRIMARY KEY,
    user_a_id  BIGINT   NOT NULL COMMENT '较小的用户 id',
    user_b_id  BIGINT   NOT NULL COMMENT '较大的用户 id',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_pair (user_a_id, user_b_id),
    KEY idx_user_b (user_b_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '私信会话表';

-- 私信消息表
CREATE TABLE IF NOT EXISTS message (
    id              BIGINT      NOT NULL AUTO_INCREMENT PRIMARY KEY,
    conversation_id BIGINT      NOT NULL COMMENT '会话 id',
    sender_id       BIGINT      NOT NULL COMMENT '发送者 id',
    content         TEXT        NOT NULL COMMENT '消息内容，应用层限制 2000 字符',
    is_read         TINYINT     NOT NULL DEFAULT 0 COMMENT '0 未读, 1 已读',
    created_at      DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    KEY idx_conv_time (conversation_id, created_at),
    KEY idx_conv_unread (conversation_id, sender_id, is_read)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '私信消息表';

-- 基础类别数据
INSERT INTO category (name, sort) VALUES
    ('证件卡片', 1),
    ('电子设备', 2),
    ('钥匙', 3),
    ('水杯餐具', 4),
    ('雨伞', 5),
    ('书籍文具', 6),
    ('衣物包袋', 7),
    ('其他', 99)
ON DUPLICATE KEY UPDATE sort = VALUES(sort);
