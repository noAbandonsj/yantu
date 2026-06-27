USE yantu_assistant_v2;

UPDATE system_setting
SET music_id = 'none',
    music_enabled = 0
WHERE music_id NOT IN ('none', 'piano_spirited_away');

ALTER TABLE system_setting DROP CHECK ck_system_setting_music;

ALTER TABLE system_setting
  ADD CONSTRAINT ck_system_setting_music
  CHECK (music_id IN ('none','piano_spirited_away'));
