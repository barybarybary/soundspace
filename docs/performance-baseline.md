# SoundScape 性能基线

> 造数 + SQL 优化后的实测数据，用于简历量化。环境：本机 MySQL 8.0，50 万播放记录。

## 1. 数据规模（造数后，2026-08-11）

| 表 | 行数 |
|----|------|
| play_records | 500,448 |
| community_posts | 20,077 |
| likes | 882 |
| follow | 2,616 |
| songs | 42 |
| users | 21 |

## 2. 关键查询实测（优化后，50 万行下）

| 查询 | 命中行 | 耗时 | 索引 |
|------|--------|------|------|
| `COUNT(*) FROM play_records WHERE song_id=5` | 11,910 | **2.2 ms** | `idx_song_play(song_id, play_time)` |
| `COUNT(*) FROM play_records WHERE user_id=5` | 23,814 | **5.8 ms** | `idx_user_play(user_id, play_time)` |
| `COUNT(*) FROM community_posts WHERE type='post'` | 5,097 | **1.4 ms** | `idx_community_posts_type_time`（新增） |
| 帖子分页 `type=? ORDER BY created_at DESC` | — | 走索引 | `Backward index scan` |

> 50 万行数据下，播放量/最近播放等高频聚合查询均稳定在**毫秒级**（2-6ms）。

## 3. 优化手段

### 3.1 索引分析（`sql/indexes.sql`）
先盘点全库现有索引，发现 play_records / community_posts / likes / follow 等**已有较完善索引**，仅补了 2 个真正缺失的：
- `idx_community_posts_type_time (type, created_at)` —— 帖子按类型分页
- `idx_search_history_user (user_id, search_time)` —— 搜索历史

### 3.2 N+1 查询修复（应用层，查询次数缩减）

| 服务 | 问题 | 优化前 | 优化后 |
|------|------|--------|--------|
| CommentService | 每条评论查回复 + 查点赞 | (pageSize + pageSize) 次 | **3 次**（批量查回复 + 批量查点赞） |
| DownloadService | 每条下载记录查歌曲 | pageSize 次 | **2 次**（findAllById 批量） |
| PlaylistService | 每个歌单查关联表+歌曲算时长 | 2×N 次 | **3 次**（一次查关联 + 一次查歌曲） |
| MusicService | 每首歌查播放量 + 查点赞 | 2×N 次 | **3 次**（GROUP BY 批量 + 批量点赞集合） |
| FollowService | 关注/粉丝/话题/活动逐条查 | 2×N 次 | **3 次**（批量 load + 批量互关判断） |

### 3.3 ORDER BY RAND() 优化
`SongRepository.findRandomSongs`、`EventRepository` 6 个随机查询从 `ORDER BY RAND()`（大表全表排序）改为**随机 id 偏移**取数。

## 4. 结论

- 50 万行播放记录下，高频聚合查询毫秒级完成（2-6ms）
- 消除 5 个 Service 的 N+1 查询，评论/下载/歌单/播放/关注列表的数据库查询次数从 N 次降到常数次
- 补充 2 个缺失索引，帖子/搜索历史查询走索引扫描
