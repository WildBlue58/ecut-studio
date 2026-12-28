-- 本机课程演示，账号与密码见 README。
SET NAMES utf8mb4;
SET @demo = '$2b$11$YdnyXAP.CwVvZmjQHfGzmOCs089pzxM0SJ6hkBSTxDKestRsBXcVG';
INSERT INTO users (id,username,name,bio,password_hash) VALUES
(1,'director','林远','喜欢拍雨和长镜头。',@demo),
(2,'sound','陈夏','随身带着录音笔。',@demo),
(3,'editor','周舟','校园短片剪辑。',@demo);

INSERT INTO films (id,owner_id,title,synopsis,cover) VALUES
(1,1,'雨停之前','教学楼前，雨停了。小林收起伞，听见身后有人叫自己的名字。他没有回头。','rain'),
(2,2,'海风来信','三个朋友，四年时间，一场关于毕业的约定。','sea'),
(3,3,'下一站是海','从最后一堂晚课出发，在走过无数次的街道上听见潮声。','night');
INSERT INTO members (film_id,user_id) VALUES (1,1),(1,3),(2,2),(3,3),(3,1);
INSERT INTO scenes (id,film_id,position,title,script) VALUES
(1,1,1,'教学楼连廊 · 傍晚 · 外','教学楼门口，雨停了。小林把伞合上，听到身后有人叫自己的名字。他没有回头。');
INSERT INTO shots (scene_id,position,description,framing,sound,seconds) VALUES
(1,1,'雨滴沿透明伞檐滑落，远处路灯亮起。','特写','雨点渐疏',7),
(1,2,'小林停在路口，手指轻按伞扣。','中景','伞扣轻响',8),
(1,3,'空出半个画面，他没有回头。','背面近景','画外有人喊小林',7);
UPDATE shots SET still=CASE position WHEN 1 THEN 'night' WHEN 2 THEN 'rain' ELSE 'campus' END WHERE scene_id=1;
INSERT INTO shoot_takes (shot_id,take_no,note,chosen) VALUES
(1,1,'雨滴清晰，伞檐高光保留。',TRUE),
(2,1,'合伞时有风噪，补录伞扣声。',FALSE);
INSERT INTO crew_jobs (film_id,film_title,role_name,capacity,campus,weekday,start_time,end_time,equipment,description,cover) VALUES
(1,'雨停之前','现场收音',1,'广兰校区','周六','16:00','18:00','剧组有录音笔，可自带防风罩','补录雨声与合伞声。需要跟拍三个短镜头，第一次参加也欢迎。','rain'),
(2,'海风来信','配音',2,'枫林校区','周日','09:00','11:00','无需自备设备','为毕业回忆片补录一段旁白，提前熟悉两页台词。','sea'),
(3,'下一站是海','场记',1,'广兰校区','周五','18:30','20:30','手机即可','记录夜景补拍镜号及条次，跟组两小时。','night');
INSERT INTO shoot_calls (id,film_id,title,start_at,location,scene_info,note) VALUES
(1,1,'连廊雨戏补拍',TIMESTAMP(DATE_ADD(CURDATE(),INTERVAL 3 DAY),'16:00:00'),'广兰校区三教西侧连廊','第 1 场 · 教学楼连廊','带一把深色长柄伞。');
INSERT INTO shoot_attendees (call_id,user_id) VALUES (1,1),(1,3);
INSERT INTO cuts (id,film_id,version_no,uploaded_by,file_name,caption_name,duration_ms,approved) VALUES
(1,1,1,3,'demo-rain.mp4','demo-rain.vtt',22000,TRUE),
(2,2,1,2,'demo-sea.mp4','demo-sea.vtt',22000,TRUE),
(3,3,1,3,'demo-night.mp4','demo-night.vtt',22000,TRUE);
INSERT INTO review_notes (cut_id,author_id,time_ms,content,resolved) VALUES (1,1,17000,'试着把伞扣声提前一点。',TRUE);
INSERT INTO credits (film_id,user_id,screen_name,duties,confirmed) VALUES
(1,1,'林远','导演、摄影',TRUE),(1,3,'周舟','剪辑',TRUE),(2,2,'陈夏','编剧、导演',TRUE),
(3,3,'周舟','导演、剪辑',TRUE),(3,1,'林远','编剧',TRUE);
INSERT INTO screenings (id,film_id,cut_id,title,cover,introduction,ai_note,frame_text,at_second) VALUES
(1,3,3,'下一站是海','night','沿着走过无数次的街道回家，他在第三个路口听见了潮声。','','在夜色中跟随一把透明的伞。',7),
(2,2,2,'海风来信','sea','毕业那天，三个朋友约定每年都回到同一片海滩。第四年，有人终于赴约。','','逆光，三个人站在海边。',15),
(3,1,1,'雨停之前','rain','教学楼前，最后一滴雨落下。小林听见身后有人叫他的名字，却没有回头。','','中景。小林停在路口，伞檐遮住了他的表情。',7);
INSERT INTO billing (screening_id,user_id,revision) SELECT s.id,c.user_id,c.revision
FROM screenings s JOIN credits c ON c.film_id=s.film_id AND c.confirmed;
