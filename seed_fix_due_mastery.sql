-- 设备演示数据修正：到期日打散 + 部分题设为已掌握（含完整复习历史）
-- 今天(12-17 00:00 CST)=1797436800000；已掌握题目 lastReviewedAt 取过去两周内、dueDate=当天0点+间隔天数(未来)

-- 1) 已掌握：11 题，SM-2 字段保持一致（reps=4, EF=2.5, interval>=21）
UPDATE question SET status='已掌握', repetitions=4, interval=38, easeFactor=2.5, lastReviewedAt=1797472800000, dueDate=1800720000000 WHERE id=3;
UPDATE question SET status='已掌握', repetitions=4, interval=34, easeFactor=2.5, lastReviewedAt=1797382800000, dueDate=1800288000000 WHERE id=5;
UPDATE question SET status='已掌握', repetitions=4, interval=30, easeFactor=2.5, lastReviewedAt=1797292800000, dueDate=1799856000000 WHERE id=8;
UPDATE question SET status='已掌握', repetitions=4, interval=42, easeFactor=2.5, lastReviewedAt=1797210000000, dueDate=1800806400000 WHERE id=10;
UPDATE question SET status='已掌握', repetitions=4, interval=26, easeFactor=2.5, lastReviewedAt=1797120000000, dueDate=1799337600000 WHERE id=12;
UPDATE question SET status='已掌握', repetitions=4, interval=45, easeFactor=2.5, lastReviewedAt=1797037200000, dueDate=1800892800000 WHERE id=13;
UPDATE question SET status='已掌握', repetitions=4, interval=24, easeFactor=2.5, lastReviewedAt=1796947200000, dueDate=1798992000000 WHERE id=14;
UPDATE question SET status='已掌握', repetitions=4, interval=40, easeFactor=2.5, lastReviewedAt=1796864400000, dueDate=1800288000000 WHERE id=16;
UPDATE question SET status='已掌握', repetitions=4, interval=36, easeFactor=2.5, lastReviewedAt=1797379200000, dueDate=1800460800000 WHERE id=18;
UPDATE question SET status='已掌握', repetitions=4, interval=32, easeFactor=2.5, lastReviewedAt=1797469200000, dueDate=1800201600000 WHERE id=20;
UPDATE question SET status='已掌握', repetitions=4, interval=44, easeFactor=2.5, lastReviewedAt=1797206400000, dueDate=1800979200000 WHERE id=21;

-- 2) 已掌握题的复习历史：清旧日志，重写 3,3,5,5 四轮（跨度约三周）
DELETE FROM review_log WHERE questionId IN (3,5,8,10,12,13,14,16,18,20,21);
INSERT INTO review_log (questionId, reviewDate, rating) VALUES
(3, 1795658400000, 3), (3, 1796263200000, 3), (3, 1796868000000, 5), (3, 1797472800000, 5),
(5, 1795568400000, 3), (5, 1796173200000, 3), (5, 1796778000000, 5), (5, 1797382800000, 5),
(8, 1795478400000, 3), (8, 1796083200000, 3), (8, 1796688000000, 5), (8, 1797292800000, 5),
(10, 1795395600000, 3), (10, 1796000400000, 3), (10, 1796605200000, 5), (10, 1797210000000, 5),
(12, 1795305600000, 3), (12, 1795910400000, 3), (12, 1796515200000, 5), (12, 1797120000000, 5),
(13, 1795222800000, 3), (13, 1795827600000, 3), (13, 1796432400000, 5), (13, 1797037200000, 5),
(14, 1795132800000, 3), (14, 1795737600000, 3), (14, 1796342400000, 5), (14, 1796947200000, 5),
(16, 1795050000000, 3), (16, 1795654800000, 3), (16, 1796259600000, 5), (16, 1796864400000, 5),
(18, 1795564800000, 3), (18, 1796169600000, 3), (18, 1796774400000, 5), (18, 1797379200000, 5),
(20, 1795654800000, 3), (20, 1796259600000, 3), (20, 1796864400000, 5), (20, 1797469200000, 5),
(21, 1795392000000, 3), (21, 1795996800000, 3), (21, 1796601600000, 5), (21, 1797206400000, 5);

-- 3) 今日到期只留 3 题（6、9、11）；今天(12-17 00:00 CST)=1797436800000
UPDATE question SET dueDate=1797436800000 WHERE id IN (6,9,11);

-- 4) 其余学习中题到期日打散到未来几天
UPDATE question SET dueDate=1797696000000 WHERE id=15;  -- 12-19
UPDATE question SET dueDate=1797868800000 WHERE id=17;  -- 12-21
UPDATE question SET dueDate=1797609600000 WHERE id=28;  -- 12-18
-- 23/26/31 已是 12-20，保持不变

-- 5) 新题到期日打散到未来 2~25 天
UPDATE question SET dueDate=1797696000000 WHERE id=7;   -- 12-19
UPDATE question SET dueDate=1797955200000 WHERE id=19;  -- 12-22
UPDATE question SET dueDate=1798214400000 WHERE id=22;  -- 12-25
UPDATE question SET dueDate=1798387200000 WHERE id=24;  -- 12-27
UPDATE question SET dueDate=1798646400000 WHERE id=25;  -- 12-30
UPDATE question SET dueDate=1798905600000 WHERE id=27;  -- 01-02
UPDATE question SET dueDate=1799164800000 WHERE id=29;  -- 01-05
UPDATE question SET dueDate=1799424000000 WHERE id=30;  -- 01-08
UPDATE question SET dueDate=1799683200000 WHERE id=32;  -- 01-11
