ALTER TABLE game_sessions ADD COLUMN gold_eligible INTEGER NOT NULL DEFAULT 0 CHECK(gold_eligible IN (0,1));
-- @next
INSERT INTO items(code,name,kind,effect_json) VALUES
    ('shield','Khiên bảo vệ','CONSUMABLE','{"effect":"SHIELD","hits":1}'),
    ('heal','Bình hồi phục','CONSUMABLE','{"effect":"HEAL","hp":1}'),
    ('detector','Máy dò mìn','CONSUMABLE','{"effect":"DETECTOR","mines":1}'),
    ('lantern','Đèn soi đường','CONSUMABLE','{"effect":"LANTERN","safeCells":1}'),
    ('extra-time','Đồng hồ thời gian','CONSUMABLE','{"effect":"EXTRA_TIME","seconds":30}'),
    ('undo','Thẻ hoàn tác','CONSUMABLE','{"effect":"UNDO","actions":1}'),
    ('outfit-ranger','Trang phục kiểm lâm','OUTFIT','{"effect":"OUTFIT","style":"ranger"}'),
    ('theme-dusk','Chủ đề hoàng hôn','THEME','{"effect":"THEME","style":"dusk"}')
ON CONFLICT(code) DO NOTHING;
-- @next
INSERT INTO shop_items(item_code,price) VALUES
    ('shield',150),
    ('heal',100),
    ('detector',200),
    ('lantern',120),
    ('extra-time',180),
    ('undo',250),
    ('outfit-ranger',500),
    ('theme-dusk',750)
ON CONFLICT(item_code) DO NOTHING;
-- @next
CREATE INDEX transactions_owner_time ON transactions(user_id,created_at DESC);
