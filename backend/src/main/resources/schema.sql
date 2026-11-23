-- ============================================================
-- 学生管理系统 建表脚本（H2 MODE=MySQL，由 init Runner 在启动时执行）
-- 规则：幂等（IF NOT EXISTS），只用 H2 MySQL 模式可接受的标准语法；
--       时间一律 DATETIME DEFAULT CURRENT_TIMESTAMP（不加 ON UPDATE）；
--       字符/长度用 VARCHAR；避免使用 MySQL 专有函数、CHECK 约束、存储过程。
-- 负责人：init。其他人禁止修改（CI sql-guard 会拦）。
-- ============================================================

-- 1) 学生表
CREATE TABLE IF NOT EXISTS sys_student (
    id           BIGINT PRIMARY KEY AUTO_INCREMENT,
    student_no   VARCHAR(20)  NOT NULL,
    name         VARCHAR(50)  NOT NULL,
    gender       VARCHAR(4)   DEFAULT '男',
    grade        VARCHAR(10),
    major        VARCHAR(50),
    phone        VARCHAR(20),
    create_time  DATETIME     DEFAULT CURRENT_TIMESTAMP,
    deleted      TINYINT      DEFAULT 0,
    CONSTRAINT uk_student_no UNIQUE (student_no)
);

-- 2) 课程表
CREATE TABLE IF NOT EXISTS sys_course (
    id           BIGINT PRIMARY KEY AUTO_INCREMENT,
    course_code  VARCHAR(20)  NOT NULL,
    course_name  VARCHAR(100) NOT NULL,
    credit       DECIMAL(3,1) DEFAULT 0.0,
    teacher      VARCHAR(50),
    capacity     INT          DEFAULT 60,
    semester     VARCHAR(20),
    create_time  DATETIME     DEFAULT CURRENT_TIMESTAMP,
    deleted      TINYINT      DEFAULT 0,
    CONSTRAINT uk_course_code UNIQUE (course_code)
);

-- 3) 选课/成绩表（选课事务在此模块演示 @Transactional 回滚）
CREATE TABLE IF NOT EXISTS sys_enrollment (
    id           BIGINT PRIMARY KEY AUTO_INCREMENT,
    student_id   BIGINT       NOT NULL,
    course_id    BIGINT       NOT NULL,
    score        DECIMAL(5,2),
    enroll_time  DATETIME     DEFAULT CURRENT_TIMESTAMP,
    status       VARCHAR(10)  DEFAULT '已选',
    deleted      TINYINT      DEFAULT 0,
    CONSTRAINT uk_student_course UNIQUE (student_id, course_id)
);

-- 4) 系统用户（第 7 章登录认证的简化底座：init 负责人预留）
CREATE TABLE IF NOT EXISTS sys_user (
    id           BIGINT PRIMARY KEY AUTO_INCREMENT,
    username     VARCHAR(50)  NOT NULL,
    password     VARCHAR(100) NOT NULL,
    role         VARCHAR(20)  DEFAULT 'ROLE_USER',
    student_id   BIGINT,
    create_time  DATETIME     DEFAULT CURRENT_TIMESTAMP,
    deleted      TINYINT      DEFAULT 0,
    CONSTRAINT uk_username UNIQUE (username)
);