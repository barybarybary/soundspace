-- ============================================================
-- SoundScape 造数据脚本（仅供开发/性能演示使用）
-- 生成：50万播放记录 / 1万帖子 / 1万评论 / 3万点赞 / 5千关注
-- 通过 users × songs 真实表 CROSS JOIN，保证外键有效
-- 可重复执行（重复执行会追加更多数据）
-- ============================================================
USE soundscape;

SET SESSION cte_max_recursion_depth = 1000000;

-- 1) 播放记录 50 万条（近 90 天随机时间）
INSERT INTO play_records (user_id, song_id, play_time, duration_played, ip_address, created_at)
SELECT
    u.id,
    s.id,
    DATE_SUB(NOW(), INTERVAL FLOOR(RAND() * 90) DAY)
        - INTERVAL FLOOR(RAND() * 24) HOUR,
    FLOOR(RAND() * 300),
    CONCAT('192.168.', FLOOR(RAND()*255), '.', FLOOR(RAND()*255)),
    NOW()
FROM users u
CROSS JOIN songs s
CROSS JOIN (WITH RECURSIVE seq AS (SELECT 1 AS n UNION ALL SELECT n+1 FROM seq WHERE n < 567) SELECT n FROM seq) t
LIMIT 500000;

-- 2) 帖子 1 万条（每条关联一首真实歌曲）
SET @post_start = (SELECT IFNULL(MAX(id), 0) FROM community_posts);
INSERT INTO community_posts
    (user_id, content, type, song_id, like_count, comment_count, share_count,
     is_pinned, is_deleted, view_count, hot_score, created_at, updated_at)
SELECT
    u.id,
    CONCAT('每日音乐分享 #', n, '：今天循环的第 ', n, ' 首，旋律很上头，推荐给大家'),
    IF(RAND() < 0.5, 'post', 'audio'),
    s.id,
    FLOOR(RAND() * 800), FLOOR(RAND() * 300), FLOOR(RAND() * 150),
    0, 0, FLOOR(RAND() * 8000), FLOOR(RAND() * 6000),
    DATE_SUB(NOW(), INTERVAL FLOOR(RAND() * 180) DAY), NOW()
FROM users u
CROSS JOIN songs s
CROSS JOIN (WITH RECURSIVE seq AS (SELECT 1 AS n UNION ALL SELECT n+1 FROM seq WHERE n < 12) SELECT n FROM seq) t
LIMIT 10000;
SET @post_end = (SELECT MAX(id) FROM community_posts);

-- 3) 评论 1 万条（挂在刚生成的帖子上）
INSERT INTO community_posts
    (user_id, content, type, parent_id, like_count, comment_count, share_count,
     is_pinned, is_deleted, view_count, hot_score, created_at, updated_at)
SELECT
    u.id,
    CONCAT('这也太好听了，已循环 ', n, ' 遍', REPEAT('！', 1 + FLOOR(RAND()*3))),
    'comment',
    @post_start + 1 + FLOOR(RAND() * (@post_end - @post_start)),
    FLOOR(RAND() * 200), 0, 0,
    0, 0, FLOOR(RAND() * 500), FLOOR(RAND() * 800),
    DATE_SUB(NOW(), INTERVAL FLOOR(RAND() * 60) DAY), NOW()
FROM users u
CROSS JOIN (WITH RECURSIVE seq AS (SELECT 1 AS n UNION ALL SELECT n+1 FROM seq WHERE n < 477) SELECT n FROM seq) t
LIMIT 10000;

-- 4) 歌曲点赞（user-song 有唯一约束，插入所有唯一组合，忽略已存在）
INSERT IGNORE INTO likes (user_id, song_id, created_at)
SELECT
    u.id,
    s.id,
    DATE_SUB(NOW(), INTERVAL FLOOR(RAND() * 90) DAY)
FROM users u
CROSS JOIN songs s;

-- 5) 关注关系（user-target-type 有唯一约束，INSERT IGNORE 去重）
INSERT IGNORE INTO follow (userid, target_id, target_type, created)
SELECT
    u.id,
    1 + FLOOR(RAND() * 40),
    ELT(1 + FLOOR(RAND() * 4), 'user', 'topic', 'event', 'playlist'),
    NOW()
FROM users u
CROSS JOIN (WITH RECURSIVE seq AS (SELECT 1 AS n UNION ALL SELECT n+1 FROM seq WHERE n < 239) SELECT n FROM seq) t
LIMIT 5000;

-- 结果统计
SELECT 'play_records' AS tbl, COUNT(*) AS cnt FROM play_records
UNION ALL SELECT 'community_posts', COUNT(*) FROM community_posts
UNION ALL SELECT 'likes', COUNT(*) FROM likes
UNION ALL SELECT 'follow', COUNT(*) FROM follow;
