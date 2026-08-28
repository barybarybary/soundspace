-- ============================================================
-- 性能优化索引
-- 说明：play_records / community_posts / likes / follow 等表
--       已有较完善的索引（idx_user_play、idx_song_play、
--       idx_user_time、idx_parent_created 等），此处仅补齐
--       分析后确认缺失的两个索引。
-- 可重复执行（已存在索引会报 duplicate key，可忽略）
-- ============================================================
USE soundscape;

-- 帖子列表：按类型 + 时间倒序分页（首页/榜单/社区流）
-- 原索引只有 (user_id, created_at)，缺少 type 维度的查询路径
CREATE INDEX idx_community_posts_type_time ON community_posts (type, created_at);

-- 搜索历史：按用户查最近搜索
CREATE INDEX idx_search_history_user ON search_history (user_id, search_time);
