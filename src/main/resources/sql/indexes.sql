-- ============================================================
-- 性能优化索引（可重复执行，已存在的索引自动跳过）
-- 针对高频查询：播放记录统计、帖子/评论列表、点赞、关注、下载、搜索历史
-- ============================================================
USE soundscape;

-- 播放记录：按用户查最近播放 / 按歌曲统计播放量
CREATE INDEX idx_play_records_user_time ON play_records (user_id, created_at);
CREATE INDEX idx_play_records_song ON play_records (song_id);

-- 社区帖子：列表查询（用户/类型/时间）、评论回复、帖子评论关联
CREATE INDEX idx_community_posts_user_time ON community_posts (user_id, created_at);
CREATE INDEX idx_community_posts_type_time ON community_posts (type, created_at);
CREATE INDEX idx_community_posts_parent ON community_posts (parent_id);
CREATE INDEX idx_community_posts_post ON community_posts (post_id);

-- 点赞 / 关注 / 下载 / 搜索历史
CREATE INDEX idx_likes_user ON likes (user_id);
CREATE INDEX idx_likes_song ON likes (song_id);
CREATE INDEX idx_follow_follower ON follow (userid);
CREATE INDEX idx_follow_target ON follow (target_id, target_type);
CREATE INDEX idx_download_user ON download (user_id);
CREATE INDEX idx_search_history_user ON search_history (user_id, created_at);

-- 歌单歌曲关联表
CREATE INDEX idx_playlist_songs_playlist ON playlist_songs (playlist_id, order_num);
