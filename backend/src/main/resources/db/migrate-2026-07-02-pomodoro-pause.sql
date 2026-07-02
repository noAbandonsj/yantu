USE yantu_assistant_v2;

-- 番茄钟暂停支持：paused_at 表示"当前是否暂停"（NULL=运行中），paused_seconds 累计已恢复的暂停秒数。
ALTER TABLE study_record
  ADD COLUMN paused_at DATETIME NULL AFTER end_time,
  ADD COLUMN paused_seconds INT NOT NULL DEFAULT 0 AFTER paused_at;
