-- Chỉ ván hoàn thành đủ điều kiện kể từ khi hệ thống tiến trình hoạt động mới có mốc này.
ALTER TABLE game_sessions ADD COLUMN progression_at INTEGER;

-- @next

CREATE INDEX progression_by_owner_time ON game_sessions(user_id,progression_at)
WHERE progression_at IS NOT NULL;

-- @next

INSERT INTO achievements(code,name,description,icon,rule_json) VALUES
('classic-1','Bước đầu tiên','Thắng ván Classic hợp lệ','⚑','{"group":"SKILL","metric":"CLASSIC","target":1,"nameEn":"First steps","descriptionEn":"Win eligible Classic games","gold":15,"xp":30}'),
('classic-10','Người dò mìn','Thắng ván Classic hợp lệ','⚑','{"group":"SKILL","metric":"CLASSIC","target":10,"nameEn":"Minesweeper","descriptionEn":"Win eligible Classic games","gold":20,"xp":40}'),
('classic-50','Chuyên gia chiến thuật','Thắng ván Classic hợp lệ','⚑','{"group":"SKILL","metric":"CLASSIC","target":50,"nameEn":"Tactical expert","descriptionEn":"Win eligible Classic games","gold":25,"xp":50}'),
('speed-30','Tốc độ ánh sáng','Thắng Classic Beginner trong dưới 30 giây','⚑','{"group":"SKILL","metric":"SPEED","target":30,"nameEn":"Light speed","descriptionEn":"Win Classic Beginner in under 30 seconds","gold":15,"xp":30}'),
('expert','Chinh phục Expert','Thắng Classic Expert hợp lệ','⚑','{"group":"SKILL","metric":"EXPERT","target":1,"nameEn":"Expert conqueror","descriptionEn":"Win an eligible Classic Expert game","gold":20,"xp":40}'),
('logic-1','Không cần may mắn','Thắng ván No Guess hợp lệ','◈','{"group":"CHALLENGE","metric":"NO_GUESS","target":1,"nameEn":"No luck needed","descriptionEn":"Win eligible No Guess games","gold":25,"xp":50}'),
('logic-10','Bậc thầy suy luận','Thắng ván No Guess hợp lệ','◈','{"group":"CHALLENGE","metric":"NO_GUESS","target":10,"nameEn":"Master of deduction","descriptionEn":"Win eligible No Guess games","gold":15,"xp":30}'),
('timed-1','Chạy đua thời gian','Thắng ván Time Attack hợp lệ','◈','{"group":"CHALLENGE","metric":"TIME_ATTACK","target":1,"nameEn":"Against the clock","descriptionEn":"Win eligible Time Attack games","gold":20,"xp":40}'),
('timed-10','Chiến thắng tốc độ','Thắng ván Time Attack hợp lệ','◈','{"group":"CHALLENGE","metric":"TIME_ATTACK","target":10,"nameEn":"Speed victor","descriptionEn":"Win eligible Time Attack games","gold":25,"xp":50}'),
('daily-1','Thử thách đầu tiên','Thắng Daily Challenge chính thức','◈','{"group":"CHALLENGE","metric":"DAILY","target":1,"nameEn":"First challenge","descriptionEn":"Win official Daily Challenges","gold":15,"xp":30}'),
('chapter-1','Nhà thám hiểm','Hoàn thành các chương Adventure','▲','{"group":"CAMPAIGN","metric":"CHAPTERS","target":1,"nameEn":"Explorer","descriptionEn":"Complete Adventure chapters","gold":20,"xp":40}'),
('chapter-2','Thợ săn khoáng sản','Hoàn thành các chương Adventure','▲','{"group":"CAMPAIGN","metric":"CHAPTERS","target":2,"nameEn":"Mineral hunter","descriptionEn":"Complete Adventure chapters","gold":25,"xp":50}'),
('chapter-3','Bí mật cổ đại','Hoàn thành các chương Adventure','▲','{"group":"CAMPAIGN","metric":"CHAPTERS","target":3,"nameEn":"Ancient secrets","descriptionEn":"Complete Adventure chapters","gold":15,"xp":30}'),
('chapter-4','Chinh phục băng giá','Hoàn thành các chương Adventure','▲','{"group":"CAMPAIGN","metric":"CHAPTERS","target":4,"nameEn":"Ice conqueror","descriptionEn":"Complete Adventure chapters","gold":20,"xp":40}'),
('campaign','Chinh phục thế giới','Hoàn thành đủ 30 màn Adventure','▲','{"group":"CAMPAIGN","metric":"STAGES","target":30,"nameEn":"World conqueror","descriptionEn":"Complete all 30 Adventure stages","gold":25,"xp":50}'),
('stars-15','Người săn sao','Đạt tổng sao tốt nhất Adventure','★','{"group":"EXPLORATION","metric":"STARS","target":15,"nameEn":"Star hunter","descriptionEn":"Earn total best Adventure stars","gold":15,"xp":30}'),
('stars-45','Nhà sưu tập sao','Đạt tổng sao tốt nhất Adventure','★','{"group":"EXPLORATION","metric":"STARS","target":45,"nameEn":"Star collector","descriptionEn":"Earn total best Adventure stars","gold":20,"xp":40}'),
('stars-90','Hoàn hảo','Đạt tổng sao tốt nhất Adventure','★','{"group":"EXPLORATION","metric":"STARS","target":90,"nameEn":"Perfection","descriptionEn":"Earn total best Adventure stars","gold":25,"xp":50}'),
('survivor','Người sống sót','Thắng một màn khi còn đúng 1 HP','★','{"group":"EXPLORATION","metric":"ONE_HP","target":1,"nameEn":"Survivor","descriptionEn":"Clear a stage with exactly 1 HP","gold":15,"xp":30}'),
('unscathed','Không một vết xước','Thắng màn có mìn mà không nhận sát thương','★','{"group":"EXPLORATION","metric":"UNDAMAGED","target":1,"nameEn":"Unscathed","descriptionEn":"Clear a stage with mines without taking damage","gold":20,"xp":40}'),
('buyer','Khách hàng đầu tiên','Mua một vật phẩm trong Cửa hàng','◆','{"group":"ECONOMY","metric":"PURCHASES","target":1,"nameEn":"First customer","descriptionEn":"Buy an item in the shop","gold":25,"xp":50}'),
('collector','Nhà sưu tập','Sở hữu đồng thời tám loại vật phẩm','◆','{"group":"ECONOMY","metric":"OWNED","target":8,"nameEn":"Collector","descriptionEn":"Own all eight kinds of items at once","gold":15,"xp":30}'),
('item-20','Người sử dụng chiến thuật','Dùng thành công vật phẩm hỗ trợ','◆','{"group":"ECONOMY","metric":"USES","target":20,"nameEn":"Tactical item user","descriptionEn":"Use support items successfully","gold":20,"xp":40}'),
('gold-10000','Triệu phú','Kiếm Gold tích lũy từ sổ thưởng','◆','{"group":"ECONOMY","metric":"GOLD","target":10000,"nameEn":"Fortune maker","descriptionEn":"Earn lifetime Gold from rewards","gold":25,"xp":50}'),
('style','Phong cách riêng','Trang bị trang trí đã sở hữu','◆','{"group":"ECONOMY","metric":"EQUIPPED","target":1,"nameEn":"Personal style","descriptionEn":"Equip an owned cosmetic","gold":15,"xp":30}'),
('streak-10','Bất bại','Thắng liên tiếp các ván bàn hợp lệ đã kết thúc','✦','{"group":"GROWTH","metric":"STREAK","target":10,"nameEn":"Unbeaten","descriptionEn":"Win consecutive eligible board games","gold":20,"xp":40}'),
('daily-streak','Thói quen hằng ngày','Thắng Daily Challenge chính thức trong các ngày liên tiếp','✦','{"group":"GROWTH","metric":"DAILY_STREAK","target":7,"nameEn":"Daily habit","descriptionEn":"Win official Daily Challenges on consecutive days","gold":25,"xp":50}'),
('missions-10','Nhà thực hiện nhiệm vụ','Hoàn thành nhiệm vụ ngày hoặc tuần','✦','{"group":"GROWTH","metric":"MISSIONS","target":10,"nameEn":"Mission regular","descriptionEn":"Complete daily or weekly missions","gold":15,"xp":30}'),
('missions-50','Chuyên gia nhiệm vụ','Hoàn thành nhiệm vụ ngày hoặc tuần','✦','{"group":"GROWTH","metric":"MISSIONS","target":50,"nameEn":"Mission expert","descriptionEn":"Complete daily or weekly missions","gold":20,"xp":40}'),
('level-max','Cấp độ tối đa','Đạt cấp 50','✦','{"group":"GROWTH","metric":"LEVEL","target":50,"nameEn":"Maximum level","descriptionEn":"Reach level 50","gold":200,"xp":200}'),
('treasure-1','Kho báu đầu tiên','Thu thập kho báu trong các màn Adventure thắng','★','{"group":"EXPLORATION","metric":"TREASURES","target":1,"nameEn":"First treasure","descriptionEn":"Collect treasures in successful Adventure runs","gold":15,"xp":30}'),
('treasure-20','Người tìm kho báu','Thu thập kho báu trong các màn Adventure thắng','★','{"group":"EXPLORATION","metric":"TREASURES","target":20,"nameEn":"Treasure hunter","descriptionEn":"Collect treasures in successful Adventure runs","gold":20,"xp":40}'),
('treasure-100','Kho báu huyền thoại','Thu thập kho báu trong các màn Adventure thắng','★','{"group":"EXPLORATION","metric":"TREASURES","target":100,"nameEn":"Legendary hoard","descriptionEn":"Collect treasures in successful Adventure runs","gold":25,"xp":50}'),
('wins-1','Chiến thắng đầu tiên','Thắng ván bàn hợp lệ','⚑','{"group":"SKILL","metric":"WINS","target":1,"nameEn":"First victory","descriptionEn":"Win eligible board games","gold":15,"xp":30}'),
('wins-10','Mười chiến thắng','Thắng ván bàn hợp lệ','⚑','{"group":"SKILL","metric":"WINS","target":10,"nameEn":"Ten victories","descriptionEn":"Win eligible board games","gold":20,"xp":40}'),
('wins-50','Năm mươi chiến thắng','Thắng ván bàn hợp lệ','⚑','{"group":"SKILL","metric":"WINS","target":50,"nameEn":"Fifty victories","descriptionEn":"Win eligible board games","gold":25,"xp":50}'),
('speed-180','Về đích nhanh','Thắng Classic Beginner trong thời gian cho phép','⚑','{"group":"SKILL","metric":"SPEED","target":180,"nameEn":"Quick finish","descriptionEn":"Win Classic Beginner within the time limit","gold":15,"xp":30}'),
('speed-120','Hai phút','Thắng Classic Beginner trong thời gian cho phép','⚑','{"group":"SKILL","metric":"SPEED","target":120,"nameEn":"Two minutes","descriptionEn":"Win Classic Beginner within the time limit","gold":20,"xp":40}'),
('speed-60','Một phút','Thắng Classic Beginner trong thời gian cho phép','⚑','{"group":"SKILL","metric":"SPEED","target":60,"nameEn":"One minute","descriptionEn":"Win Classic Beginner within the time limit","gold":25,"xp":50}'),
('streak-3','Ba ván liên tiếp','Thắng liên tiếp các ván bàn hợp lệ đã kết thúc','✦','{"group":"GROWTH","metric":"STREAK","target":3,"nameEn":"Three in a row","descriptionEn":"Win consecutive eligible board games","gold":15,"xp":30}'),
('streak-5','Năm ván liên tiếp','Thắng liên tiếp các ván bàn hợp lệ đã kết thúc','✦','{"group":"GROWTH","metric":"STREAK","target":5,"nameEn":"Five in a row","descriptionEn":"Win consecutive eligible board games","gold":20,"xp":40}'),
('logic-5','Suy luận bền bỉ','Thắng ván No Guess hợp lệ','◈','{"group":"CHALLENGE","metric":"NO_GUESS","target":5,"nameEn":"Steady deduction","descriptionEn":"Win eligible No Guess games","gold":25,"xp":50}'),
('logic-20','Suy luận lão luyện','Thắng ván No Guess hợp lệ','◈','{"group":"CHALLENGE","metric":"NO_GUESS","target":20,"nameEn":"Veteran deduction","descriptionEn":"Win eligible No Guess games","gold":15,"xp":30}'),
('stages-1','Màn đầu tiên','Hoàn thành các màn Adventure khác nhau','▲','{"group":"CAMPAIGN","metric":"STAGES","target":1,"nameEn":"First stage","descriptionEn":"Complete distinct Adventure stages","gold":20,"xp":40}'),
('stages-12','Mười hai màn','Hoàn thành các màn Adventure khác nhau','▲','{"group":"CAMPAIGN","metric":"STAGES","target":12,"nameEn":"Twelve stages","descriptionEn":"Complete distinct Adventure stages","gold":25,"xp":50}'),
('stars-3','Ba sao đầu tiên','Đạt tổng sao tốt nhất Adventure','★','{"group":"EXPLORATION","metric":"STARS","target":3,"nameEn":"First three stars","descriptionEn":"Earn total best Adventure stars","gold":15,"xp":30}'),
('stars-30','Ba mươi sao','Đạt tổng sao tốt nhất Adventure','★','{"group":"EXPLORATION","metric":"STARS","target":30,"nameEn":"Thirty stars","descriptionEn":"Earn total best Adventure stars","gold":20,"xp":40}'),
('gold-100','Túi Gold đầu tiên','Kiếm Gold tích lũy từ sổ thưởng','◆','{"group":"ECONOMY","metric":"GOLD","target":100,"nameEn":"First purse","descriptionEn":"Earn lifetime Gold from rewards","gold":25,"xp":50}'),
('gold-1000','Kho Gold','Kiếm Gold tích lũy từ sổ thưởng','◆','{"group":"ECONOMY","metric":"GOLD","target":1000,"nameEn":"Gold reserve","descriptionEn":"Earn lifetime Gold from rewards","gold":15,"xp":30}'),
('gold-5000','Năm nghìn Gold','Kiếm Gold tích lũy từ sổ thưởng','◆','{"group":"ECONOMY","metric":"GOLD","target":5000,"nameEn":"Five thousand Gold","descriptionEn":"Earn lifetime Gold from rewards","gold":20,"xp":40}'),
('item-1','Lần hỗ trợ đầu tiên','Dùng thành công vật phẩm hỗ trợ','◆','{"group":"ECONOMY","metric":"USES","target":1,"nameEn":"First boost","descriptionEn":"Use support items successfully","gold":25,"xp":50}'),
('item-10','Mười lượt hỗ trợ','Dùng thành công vật phẩm hỗ trợ','◆','{"group":"ECONOMY","metric":"USES","target":10,"nameEn":"Ten boosts","descriptionEn":"Use support items successfully","gold":15,"xp":30}'),
('item-50','Chuyên gia tiếp tế','Dùng thành công vật phẩm hỗ trợ','◆','{"group":"ECONOMY","metric":"USES","target":50,"nameEn":"Supply expert","descriptionEn":"Use support items successfully","gold":20,"xp":40}'),
('daily-7','Bảy thử thách','Thắng Daily Challenge chính thức','◈','{"group":"CHALLENGE","metric":"DAILY","target":7,"nameEn":"Seven challenges","descriptionEn":"Win official Daily Challenges","gold":25,"xp":50}'),
('daily-30','Ba mươi thử thách','Thắng Daily Challenge chính thức','◈','{"group":"CHALLENGE","metric":"DAILY","target":30,"nameEn":"Thirty challenges","descriptionEn":"Win official Daily Challenges","gold":15,"xp":30}');

-- @next

INSERT INTO missions(code,name,period,rule_json) VALUES
('day-classic','Dò mìn mỗi ngày','DAY','{"metric":"CLASSIC","target":3,"description":"Thắng ván Classic hợp lệ","nameEn":"Daily minesweeping","descriptionEn":"Win eligible Classic games","gold":35,"xp":65}'),
('day-logic','Một ngày suy luận','DAY','{"metric":"NO_GUESS","target":1,"description":"Thắng ván No Guess hợp lệ","nameEn":"Daily deduction","descriptionEn":"Win eligible No Guess games","gold":35,"xp":65}'),
('day-timed','Hai lượt đua tốc độ','DAY','{"metric":"TIME_ATTACK","target":2,"description":"Thắng ván Time Attack hợp lệ","nameEn":"Two timed wins","descriptionEn":"Win eligible Time Attack games","gold":40,"xp":75}'),
('day-adventure','Hai cuộc phiêu lưu','DAY','{"metric":"ADVENTURE","target":2,"description":"Thắng màn Adventure chính thức","nameEn":"Two expeditions","descriptionEn":"Clear official Adventure stages","gold":30,"xp":55}'),
('day-challenge','Thử thách hôm nay','DAY','{"metric":"DAILY","target":1,"description":"Thắng Daily Challenge chính thức","nameEn":"Today''s challenge","descriptionEn":"Win an official Daily Challenge","gold":35,"xp":65}'),
('day-treasures','Săn kho báu','DAY','{"metric":"TREASURES","target":5,"description":"Thu kho báu trong các màn Adventure thắng","nameEn":"Treasure hunt","descriptionEn":"Collect treasures in successful Adventure runs","gold":30,"xp":55}'),
('day-star','Màn chơi ba sao','DAY','{"metric":"PERFECT","target":1,"description":"Thắng màn Adventure với ba sao","nameEn":"Three-star stage","descriptionEn":"Clear an Adventure stage with three stars","gold":30,"xp":55}'),
('week-wins','Tuần chiến thắng','WEEK','{"metric":"WINS","target":15,"description":"Thắng ván bàn hợp lệ","nameEn":"Winning week","descriptionEn":"Win eligible board games","gold":140,"xp":220}'),
('week-exploration','Tuần phiêu lưu','WEEK','{"metric":"ADVENTURE","target":10,"description":"Thắng màn Adventure chính thức","nameEn":"Adventure week","descriptionEn":"Clear official Adventure stages","gold":120,"xp":200}'),
('week-perfection','Năm màn ba sao','WEEK','{"metric":"PERFECT","target":5,"description":"Đạt ba sao ở các màn Adventure khác nhau","nameEn":"Five three-star stages","descriptionEn":"Earn three stars in distinct Adventure stages","gold":130,"xp":210}'),
('week-daily','Năm ngày thử thách','WEEK','{"metric":"DAILY","target":5,"description":"Thắng Daily Challenge chính thức ở năm ngày khác nhau","nameEn":"Five challenge days","descriptionEn":"Win official Daily Challenges on five different dates","gold":140,"xp":220}'),
('week-reasoning','Tuần suy luận','WEEK','{"metric":"NO_GUESS","target":5,"description":"Thắng ván No Guess hợp lệ","nameEn":"Deduction week","descriptionEn":"Win eligible No Guess games","gold":120,"xp":200}'),
('week-classic','Tuần Classic','WEEK','{"metric":"CLASSIC","target":10,"description":"Thắng ván Classic hợp lệ","nameEn":"Classic week","descriptionEn":"Win eligible Classic games","gold":120,"xp":200}');
