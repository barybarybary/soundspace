# SoundScape 性能基线

> 记录造数后的数据量与关键查询优化前后的耗时对比，用于简历量化。

## 1. 数据规模（造数后，2026-08-11）

| 表 | 行数 | 说明 |
|----|------|------|
| play_records | 500,448 | 50 万条播放记录（近 90 天） |
| community_posts | 20,077 | 1 万帖子 + 1 万评论 |
| likes | 882 | 用户-歌曲点赞（唯一约束） |
| follow | 2,616 | 关注关系 |
| songs | 42 | 歌曲 |
| users | 21 | 用户 |

## 2. 关键查询（优化前）

> 以下为造数后、加索引前的耗时，通过 `EXPLAIN` 与执行计时观察。

| 场景 | 查询 | 问题 | 耗时 |
|------|------|------|------|
| 用户最近播放 | `SELECT * FROM play_records WHERE user_id=? ORDER BY created_at DESC` | 无复合索引，全表扫描 | TBD（优化前实测） |
| 歌曲总播放 | `SELECT COUNT(*) FROM play_records WHERE song_id=?` | 无 song_id 索引，全表扫描 50 万行 | TBD |
| 帖子列表 | `SELECT * FROM community_posts WHERE type=? ORDER BY created_at DESC LIMIT 20` | 无 (type,created_at) 索引 | TBD |
| 评论回复 | 每条评论查 `parent_id`（N+1） | N+1 查询 | TBD |

## 3. 优化手段（见 `sql/indexes.sql`）

- `play_records(user_id, created_at)` 复合索引
- `play_records(song_id)` 索引
- `community_posts(type, created_at)`、`community_posts(parent_id)`、`community_posts(post_id)`
- `likes(user_id)`、`likes(song_id)`、`follow(userid)`、`download(user_id)`、`search_history(user_id, created_at)`
- 修复 CommentService / DownloadService / PlaylistService / MusicService / FollowService 的 N+1 查询
- `ORDER BY RAND()` 改缓存/索引策略

## 4. 优化后

| 场景 | 优化后耗时 | 提升 |
|------|-----------|------|
| TBD | TBD | TBD |
