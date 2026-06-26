-- =============================================================
-- 研途助手 开发测试数据
-- 仅用于开发环境，不要在生产执行。
-- 执行前请先执行 schema.sql 建库建表。
--
-- 默认账号（密码均为明文，仅开发用）：
--   admin    / Admin12345     (ADMIN)
--   student1 / Student12345   (STUDENT)
--   student2 / Student12345   (STUDENT)
--
-- 密码使用 BCrypt cost=12 哈希，非明文存储。
-- 日期使用 CURDATE() 偏移，保证任意时间执行都覆盖最近 7 天。
-- =============================================================

USE yantu_assistant;

SET FOREIGN_KEY_CHECKS = 0;
TRUNCATE TABLE resource_file;
TRUNCATE TABLE wrong_question;
TRUNCATE TABLE checkin;
TRUNCATE TABLE study_record;
TRUNCATE TABLE study_plan;
TRUNCATE TABLE app_user;
SET FOREIGN_KEY_CHECKS = 1;

-- ---------- 用户 ----------
INSERT INTO app_user (username, password_hash, nickname, email, role, status)
VALUES ('admin', '$2a$12$5zpc5o9BB1GbCW3fUcIBVOPcBDudWFNVPtBdJmiXMrESWj77gS54G',
        '管理员', 'admin@example.com', 'ADMIN', 'ACTIVE');

INSERT INTO app_user (username, password_hash, nickname, email, role, status)
VALUES ('student1', '$2a$12$jchE/fRoGCErTIpWRtCW4u7nEmekXLhcymBhGB1eu0c6GXiaQr24O',
        '小明', 'student1@example.com', 'STUDENT', 'ACTIVE');

INSERT INTO app_user (username, password_hash, nickname, email, role, status)
VALUES ('student2', '$2a$12$jchE/fRoGCErTIpWRtCW4u7nEmekXLhcymBhGB1eu0c6GXiaQr24O',
        '小红', 'student2@example.com', 'STUDENT', 'DISABLED');

-- ---------- 学习计划 ----------
INSERT INTO study_plan (user_id, plan_name, subject, target_minutes_per_day, start_date, target_date, status, remark)
VALUES ((SELECT id FROM app_user WHERE username = 'student1'),
        '数学强化阶段', '数学', 120, DATE_SUB(CURDATE(), INTERVAL 6 DAY),
        DATE_ADD(CURDATE(), INTERVAL 23 DAY), 'ACTIVE', '高数 + 线代');

INSERT INTO study_plan (user_id, plan_name, subject, target_minutes_per_day, start_date, target_date, status, remark)
VALUES ((SELECT id FROM app_user WHERE username = 'student2'),
        '英语阅读专项', '英语', 90, DATE_SUB(CURDATE(), INTERVAL 6 DAY),
        DATE_ADD(CURDATE(), INTERVAL 23 DAY), 'PAUSED', '每日两篇阅读');

-- ---------- 学习记录（最近 7 天，COMPLETED） ----------
-- student1：数学番茄钟 7 天，每天 50 分钟
INSERT INTO study_record (user_id, plan_id, subject, record_type, status, planned_minutes, start_time, end_time, duration_minutes, note)
SELECT u.id,
       (SELECT id FROM study_plan WHERE user_id = u.id AND subject = '数学' LIMIT 1),
       '数学', 'POMODORO', 'COMPLETED', 50,
       DATE_ADD(CURDATE(), INTERVAL -n DAY),
       DATE_ADD(DATE_ADD(CURDATE(), INTERVAL -n DAY), INTERVAL 50 MINUTE),
       50, '番茄钟完成'
FROM app_user u
JOIN (SELECT 0 AS n UNION SELECT 1 UNION SELECT 2 UNION SELECT 3
      UNION SELECT 4 UNION SELECT 5 UNION SELECT 6) days
WHERE u.username = 'student1';

-- student1：一条已取消的番茄钟（不计入统计）
INSERT INTO study_record (user_id, plan_id, subject, record_type, status, planned_minutes, start_time, end_time, duration_minutes, note)
SELECT u.id, NULL, '英语', 'POMODORO', 'CANCELLED', 50,
       DATE_SUB(CURDATE(), INTERVAL 1 DAY), NULL, 0, '提前结束'
FROM app_user u WHERE u.username = 'student1';

-- student2：手工记录 3 天
INSERT INTO study_record (user_id, plan_id, subject, record_type, status, planned_minutes, start_time, end_time, duration_minutes, note)
SELECT u.id,
       (SELECT id FROM study_plan WHERE user_id = u.id LIMIT 1),
       '英语', 'MANUAL', 'COMPLETED', NULL,
       DATE_ADD(CURDATE(), INTERVAL -n DAY),
       DATE_ADD(DATE_ADD(CURDATE(), INTERVAL -n DAY), INTERVAL m MINUTE),
       m, '手工记录'
FROM app_user u
JOIN (SELECT 0 AS n, 60 AS m UNION SELECT 2 AS n, 45 AS m UNION SELECT 4 AS n, 30 AS m) days
WHERE u.username = 'student2';

-- ---------- 每日打卡 ----------
-- student1：连续 7 天打卡
INSERT INTO checkin (user_id, checkin_date, checkin_time, note)
SELECT u.id, DATE_SUB(CURDATE(), INTERVAL n DAY), DATE_SUB(CURDATE(), INTERVAL n DAY), '坚持'
FROM app_user u
JOIN (SELECT 0 AS n UNION SELECT 1 UNION SELECT 2 UNION SELECT 3
      UNION SELECT 4 UNION SELECT 5 UNION SELECT 6) days
WHERE u.username = 'student1';

-- student2：3 天打卡
INSERT INTO checkin (user_id, checkin_date, checkin_time, note)
SELECT u.id, DATE_SUB(CURDATE(), INTERVAL n DAY), DATE_SUB(CURDATE(), INTERVAL n DAY), NULL
FROM app_user u
JOIN (SELECT 0 AS n UNION SELECT 2 UNION SELECT 4) days
WHERE u.username = 'student2';

-- ---------- 错题本 ----------
INSERT INTO wrong_question (user_id, subject, question_text, answer_text, analysis_text, difficulty, mastery_status)
VALUES ((SELECT id FROM app_user WHERE username = 'student1'),
        '数学', '求极限 lim(x→0) sin x / x', '1', '等价无穷小替换', 'EASY', 'MASTERED');

INSERT INTO wrong_question (user_id, subject, question_text, answer_text, analysis_text, difficulty, mastery_status)
VALUES ((SELECT id FROM app_user WHERE username = 'student1'),
        '数学', '计算 ∫ x·e^x dx', 'x·e^x - e^x + C', '分部积分法', 'MEDIUM', 'REVIEWING');

INSERT INTO wrong_question (user_id, subject, question_text, answer_text, analysis_text, difficulty, mastery_status)
VALUES ((SELECT id FROM app_user WHERE username = 'student2'),
        '英语', 'The author''s attitude toward the topic is ___.', 'objective', '定位作者用词倾向', 'HARD', 'UNREVIEWED');

-- ---------- 资料中心（覆盖全部状态） ----------
-- PENDING：待审核
INSERT INTO resource_file (title, description, original_name, stored_name, file_path, file_size, file_type, upload_user_id, status)
VALUES ('高等数学习题集', '含详细解答', 'math-exercises.pdf', 'seed-math-exercises.pdf',
        'resources/2026/06/seed-math-exercises.pdf', 102400, 'pdf',
        (SELECT id FROM app_user WHERE username = 'student1'), 'PENDING');

-- APPROVED：已通过
INSERT INTO resource_file (title, description, original_name, stored_name, file_path, file_size, file_type, upload_user_id, status, reject_reason, review_user_id, review_time, download_count)
VALUES ('英语长难句解析', '阅读必备', 'english-sentences.pdf', 'seed-english-sentences.pdf',
        'resources/2026/06/seed-english-sentences.pdf', 204800, 'pdf',
        (SELECT id FROM app_user WHERE username = 'student2'), 'APPROVED', NULL,
        (SELECT id FROM app_user WHERE username = 'admin'),
        DATE_SUB(CURDATE(), INTERVAL 2 DAY), 5);

-- REJECTED：已拒绝
INSERT INTO resource_file (title, description, original_name, stored_name, file_path, file_size, file_type, upload_user_id, status, reject_reason, review_user_id, review_time)
VALUES ('草稿笔记', '内容不完整', 'draft.docx', 'seed-draft.docx',
        'resources/2026/06/seed-draft.docx', 51200, 'docx',
        (SELECT id FROM app_user WHERE username = 'student1'), 'REJECTED', '资料内容不清晰，请补充完整',
        (SELECT id FROM app_user WHERE username = 'admin'),
        DATE_SUB(CURDATE(), INTERVAL 1 DAY));

-- OFFLINE：已下架
INSERT INTO resource_file (title, description, original_name, stored_name, file_path, file_size, file_type, upload_user_id, status, reject_reason, review_user_id, review_time, download_count)
VALUES ('过期真题', '已过时', 'old-exam.pdf', 'seed-old-exam.pdf',
        'resources/2026/06/seed-old-exam.pdf', 81920, 'pdf',
        (SELECT id FROM app_user WHERE username = 'student2'), 'OFFLINE', NULL,
        (SELECT id FROM app_user WHERE username = 'admin'),
        DATE_SUB(CURDATE(), INTERVAL 3 DAY), 12);
