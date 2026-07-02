-- 创建交通记录表
CREATE TABLE IF NOT EXISTS traffic_record (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    north VARCHAR(10) COMMENT '北向灯色',
    south VARCHAR(10) COMMENT '南向灯色',
    east VARCHAR(10) COMMENT '东向灯色',
    west VARCHAR(10) COMMENT '西向灯色',
    duration INT COMMENT '持续时间(秒)',
    create_time DATETIME COMMENT '创建时间'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
