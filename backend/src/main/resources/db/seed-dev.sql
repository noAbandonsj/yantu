USE yantu_assistant_v2;

INSERT INTO sys_user(username, password_hash, nickname, email, role, status)
VALUES
  ('admin', '$2a$12$5zpc5o9BB1GbCW3fUcIBVOPcBDudWFNVPtBdJmiXMrESWj77gS54G', '管理员', 'admin@example.com', 'ADMIN', 'ACTIVE'),
  ('student', '$2a$12$jchE/fRoGCErTIpWRtCW4u7nEmekXLhcymBhGB1eu0c6GXiaQr24O', '学生', 'student@example.com', 'STUDENT', 'ACTIVE');

INSERT INTO system_setting
  (user_id, subjects_json, default_subject, music_id, music_enabled, default_pomodoro_minutes, theme)
SELECT id, JSON_ARRAY('数学', '英语', '政治', '专业课'), '数学', 'none', 0, 25, 'ink'
FROM sys_user
WHERE username IN ('admin', 'student')
ON DUPLICATE KEY UPDATE
  subjects_json = VALUES(subjects_json),
  default_subject = VALUES(default_subject),
  music_id = VALUES(music_id),
  music_enabled = VALUES(music_enabled),
  default_pomodoro_minutes = VALUES(default_pomodoro_minutes),
  theme = VALUES(theme);

INSERT INTO study_plan(user_id, title, subject, daily_target_minutes, start_date, target_date, status, remark)
SELECT id, '数学强化阶段', '数学', 120, DATE_SUB(CURDATE(), INTERVAL 6 DAY), DATE_ADD(CURDATE(), INTERVAL 23 DAY), 'ACTIVE', '高数 + 线代'
FROM sys_user WHERE username = 'student';

INSERT INTO study_record(user_id, plan_id, subject, record_type, status, planned_minutes, start_time, end_time, duration_minutes, study_date, remark)
SELECT u.id, p.id, '数学', 'POMODORO', 'COMPLETED', 50,
       DATE_ADD(CURDATE(), INTERVAL -n DAY),
       DATE_ADD(DATE_ADD(CURDATE(), INTERVAL -n DAY), INTERVAL 50 MINUTE),
       50,
       DATE_SUB(CURDATE(), INTERVAL n DAY),
       '番茄钟完成'
FROM sys_user u
JOIN study_plan p ON p.user_id = u.id
JOIN (SELECT 0 AS n UNION SELECT 1 UNION SELECT 2 UNION SELECT 3 UNION SELECT 4 UNION SELECT 5 UNION SELECT 6) d
WHERE u.username = 'student';

INSERT INTO checkin(user_id, checkin_date, study_minutes, remark)
SELECT u.id, DATE_SUB(CURDATE(), INTERVAL n DAY), 50, '坚持'
FROM sys_user u
JOIN (SELECT 0 AS n UNION SELECT 1 UNION SELECT 2 UNION SELECT 3 UNION SELECT 4 UNION SELECT 5 UNION SELECT 6) d
WHERE u.username = 'student';

INSERT INTO wrong_question(user_id, subject, title, content, answer, analysis, difficulty, mastery_status)
SELECT id, '数学', '极限基础题', '求极限 lim(x->0) sin x / x', '1', '等价无穷小替换', 'EASY', 'MASTERED'
FROM sys_user WHERE username = 'student';

INSERT INTO resource(title, category, description, original_name, storage_path, file_size, file_type, uploader_id, status, download_count)
SELECT '英语长难句解析', '英语', '阅读必备', 'english-sentences.pdf', 'resources/2026/06/seed-english-sentences.pdf',
       204800, 'pdf', id, 'APPROVED', 5
FROM sys_user WHERE username = 'student';
