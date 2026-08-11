package com.itheima.soundscape1.controller;

import com.itheima.soundscape1.dto.*;
import com.itheima.soundscape1.entry.Song;
import com.itheima.soundscape1.service.MusicService;
import com.itheima.soundscape1.service.SongSyncService;
import com.itheima.soundscape1.service.SearchService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/music")
public class MusicController {

    @Autowired
    private MusicService musicService;

    @Autowired
    private SongSyncService songSyncService;

    @Autowired
    private SearchService searchService;

    // ===================== 原有接口 =====================

    @GetMapping("/recommend")
    public ResponseEntity<?> getRecommendData(
            @RequestParam(required = false) Long userId,
            @RequestParam(required = false, defaultValue = "10") Integer limit,
            @RequestParam(required = false, defaultValue = "0") Integer offset,
            @RequestParam(required = false, defaultValue = "true") Boolean random,
            @RequestParam(required = false) String seed) {
        try {
            RecommendPageDTO data;
            if (seed != null && !seed.isEmpty()) {
                int seedHash = Math.abs(seed.hashCode());
                int calculatedOffset = seedHash % 20;
                data = musicService.getRecommendPageData(userId, limit, calculatedOffset, random);
            } else {
                data = musicService.getRecommendPageData(userId, limit, offset, random);
            }
            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "获取推荐数据成功");
            response.put("data", data);
            response.put("params", Map.of(
                    "userId", userId,
                    "limit", limit,
                    "offset", offset,
                    "random", random,
                    "seed", seed
            ));
            return new ResponseEntity<>(response, HttpStatus.OK);
        } catch (Exception e) {
            return createErrorResponse("获取推荐数据失败: " + e.getMessage());
        }
    }

    @GetMapping("/rank")
    public ResponseEntity<?> getRankData(
            @RequestParam(defaultValue = "hot") String category,
            @RequestParam(defaultValue = "10") int limit,
            @RequestParam(required = false) Long userId) {
        try {
            RankPageDTO data = musicService.getRankData(category, limit, userId);
            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "获取排行榜数据成功");
            response.put("data", data);
            return new ResponseEntity<>(response, HttpStatus.OK);
        } catch (Exception e) {
            return createErrorResponse("获取排行榜数据失败: " + e.getMessage());
        }
    }

    @GetMapping("/recent")
    public ResponseEntity<?> getRecentData(@RequestParam Long userId) {
        try {
            RecentPageDTO data = musicService.getRecentPlayData(userId);
            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "获取最近播放数据成功");
            response.put("data", data);
            return new ResponseEntity<>(response, HttpStatus.OK);
        } catch (Exception e) {
            return createErrorResponse("获取最近播放数据失败: " + e.getMessage());
        }
    }

    @PostMapping("/play")
    public ResponseEntity<?> recordPlay(@RequestParam Long userId, @RequestParam Long songId) {
        try {
            musicService.recordPlay(userId, songId);
            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "播放记录成功");
            return new ResponseEntity<>(response, HttpStatus.OK);
        } catch (Exception e) {
            return createErrorResponse("记录播放失败: " + e.getMessage());
        }
    }

    @PostMapping("/like")
    public ResponseEntity<?> toggleLike(@RequestParam Long userId, @RequestParam Long songId) {
        try {
            boolean liked = musicService.toggleLike(userId, songId);
            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", liked ? "点赞成功" : "取消点赞成功");
            response.put("liked", liked);
            return new ResponseEntity<>(response, HttpStatus.OK);
        } catch (Exception e) {
            return createErrorResponse("点赞操作失败: " + e.getMessage());
        }
    }

    @GetMapping("/liked")
    public ResponseEntity<?> getUserLikedSongs(@RequestParam Long userId) {
        try {
            List<Song> likedSongs = musicService.getUserLikedSongs(userId);
            List<Map<String, Object>> songList = new ArrayList<>();
            for (Song song : likedSongs) {
                Map<String, Object> songMap = new HashMap<>();
                songMap.put("id", song.getId());
                songMap.put("songName", song.getSongName());
                songMap.put("name", song.getSongName());
                songMap.put("artist", song.getArtist());
                songMap.put("coverUrl", song.getCoverUrl());
                songMap.put("cover", song.getCoverUrl());
                songMap.put("duration", song.getDuration());
                songMap.put("audioUrl", song.getAudioUrl());
                songMap.put("album", song.getAlbum());
                songMap.put("isLiked", true);
                songList.add(songMap);
            }
            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "获取喜欢歌曲成功");
            response.put("data", songList);
            return new ResponseEntity<>(response, HttpStatus.OK);
        } catch (Exception e) {
            return createErrorResponse("获取喜欢歌曲失败: " + e.getMessage());
        }
    }

    @GetMapping("/user/stats")
    public ResponseEntity<?> getUserStats(@RequestParam Long userId) {
        try {
            Map<String, Object> stats = musicService.getUserStats(userId);
            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "获取用户统计成功");
            response.put("data", stats);
            return new ResponseEntity<>(response, HttpStatus.OK);
        } catch (Exception e) {
            return createErrorResponse("获取用户统计失败: " + e.getMessage());
        }
    }

    @PostMapping("/sync-oss")
    public ResponseEntity<?> syncOssData() {
        try {
            String result = songSyncService.syncSongsFromOss();
            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "同步完成");
            response.put("result", result);
            return new ResponseEntity<>(response, HttpStatus.OK);
        } catch (Exception e) {
            return createErrorResponse("同步失败: " + e.getMessage());
        }
    }

    @GetMapping("/search")
    public ResponseEntity<?> searchSongs(@RequestParam String keyword,
                                         @RequestParam(defaultValue = "20") int limit) {
        try {
            Map<String, Object> searchResult = searchService.comprehensiveSearch(keyword, limit);
            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "搜索成功");
            response.put("data", searchResult);
            response.put("total", searchResult.get("total"));
            return new ResponseEntity<>(response, HttpStatus.OK);
        } catch (Exception e) {
            return createErrorResponse("搜索失败: " + e.getMessage());
        }
    }

    @PostMapping("/search/history")
    public ResponseEntity<?> recordSearchHistory(@RequestParam Long userId, @RequestParam String keyword) {
        try {
            searchService.recordSearchHistory(userId, keyword);
            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "记录搜索历史成功");
            return new ResponseEntity<>(response, HttpStatus.OK);
        } catch (Exception e) {
            return createErrorResponse("记录搜索历史失败: " + e.getMessage());
        }
    }

    @GetMapping("/search/history")
    public ResponseEntity<?> getSearchHistory(@RequestParam Long userId) {
        try {
            List<String> history = searchService.getSearchHistory(userId);
            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "获取搜索历史成功");
            response.put("data", history);
            return new ResponseEntity<>(response, HttpStatus.OK);
        } catch (Exception e) {
            return createErrorResponse("获取搜索历史失败: " + e.getMessage());
        }
    }

    @DeleteMapping("/search/history")
    public ResponseEntity<?> clearSearchHistory(@RequestParam Long userId) {
        try {
            searchService.clearSearchHistory(userId);
            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "清空搜索历史成功");
            return new ResponseEntity<>(response, HttpStatus.OK);
        } catch (Exception e) {
            return createErrorResponse("清空搜索历史失败: " + e.getMessage());
        }
    }

    @GetMapping("/search/suggest")
    public ResponseEntity<?> getSearchSuggestions(@RequestParam String keyword,
                                                  @RequestParam(defaultValue = "5") int limit) {
        try {
            List<String> suggestions = searchService.getSearchSuggestions(keyword, limit);
            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "获取搜索建议成功");
            response.put("data", suggestions);
            return new ResponseEntity<>(response, HttpStatus.OK);
        } catch (Exception e) {
            return createErrorResponse("获取搜索建议失败: " + e.getMessage());
        }
    }

    @GetMapping("/search/hot")
    public ResponseEntity<?> getHotSearches(@RequestParam(defaultValue = "6") int limit) {
        try {
            List<Map<String, Object>> hotSearches = searchService.getHotSearches(limit);
            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "获取热门搜索成功");
            response.put("data", hotSearches);
            return new ResponseEntity<>(response, HttpStatus.OK);
        } catch (Exception e) {
            return createErrorResponse("获取热门搜索失败: " + e.getMessage());
        }
    }

    @GetMapping("/random")
    public ResponseEntity<?> getRandomSongs(
            @RequestParam(defaultValue = "50") int limit,
            @RequestParam(required = false) Long userId) {
        try {
            List<Map<String, Object>> randomSongs = musicService.getRandomSongsWithLikeStatus(userId, limit);
            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "获取随机歌曲成功");
            response.put("data", randomSongs);
            response.put("total", randomSongs.size());
            return new ResponseEntity<>(response, HttpStatus.OK);
        } catch (Exception e) {
            return createErrorResponse("获取随机歌曲失败: " + e.getMessage());
        }
    }

    @GetMapping("/all")
    public ResponseEntity<?> getAllSongs(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size,
            @RequestParam(required = false) Long userId) {
        try {
            List<Song> songs = musicService.getAllActiveSongs(page, size);
            List<Long> likedSongIds = new ArrayList<>();
            if (userId != null) {
                likedSongIds = musicService.getUserLikedSongs(userId).stream()
                        .map(Song::getId)
                        .collect(Collectors.toList());
            }
            List<Map<String, Object>> songList = new ArrayList<>();
            for (Song song : songs) {
                Map<String, Object> songMap = new HashMap<>();
                songMap.put("id", song.getId());
                songMap.put("songName", song.getSongName());
                songMap.put("name", song.getSongName());
                songMap.put("artist", song.getArtist());
                songMap.put("coverUrl", song.getCoverUrl());
                songMap.put("cover", song.getCoverUrl());
                songMap.put("duration", musicService.validateAndFixDurationEnhanced(song.getDuration()));
                songMap.put("audioUrl", song.getAudioUrl());
                songMap.put("album", song.getAlbum());
                songMap.put("totalPlayCount", song.getTotalPlayCount());
                songMap.put("totalLikeCount", song.getTotalLikeCount());
                songMap.put("isLiked", userId != null && likedSongIds.contains(song.getId()));
                songList.add(songMap);
            }
            long totalSongs = musicService.getAllActiveSongs().size();
            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "获取所有歌曲成功");
            response.put("data", songList);
            response.put("total", totalSongs);
            response.put("currentPage", page);
            response.put("pageSize", size);
            return new ResponseEntity<>(response, HttpStatus.OK);
        } catch (Exception e) {
            return createErrorResponse("获取所有歌曲失败: " + e.getMessage());
        }
    }

    // ===================== 新增管理接口（仅上架/下架） =====================

    /**
     * 获取歌曲列表（管理端，支持分页、关键词、状态筛选）
     */
    @GetMapping("/admin/songs")
    public ResponseEntity<?> adminListSongs(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Boolean isActive,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        try {
            Page<Song> pageResult = musicService.getSongsForAdmin(keyword, isActive, page, size);
            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("data", pageResult.getContent());
            response.put("total", pageResult.getTotalElements());
            response.put("page", page);
            response.put("size", size);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            return createErrorResponse("获取歌曲列表失败：" + e.getMessage());
        }
    }

    /**
     * 更新歌曲状态（上架/下架）
     */
    @PutMapping("/admin/songs/{id}/status")
    public ResponseEntity<?> updateSongStatus(@PathVariable Long id, @RequestParam Boolean isActive) {
        try {
            boolean result = musicService.updateSongStatus(id, isActive);
            if (!result) {
                return createErrorResponse("歌曲不存在");
            }
            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "状态更新成功");
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            return createErrorResponse("状态更新失败：" + e.getMessage());
        }
    }

    // ===================== 错误响应辅助方法 =====================

    private ResponseEntity<?> createErrorResponse(String message) {
        Map<String, Object> response = new HashMap<>();
        response.put("success", false);
        response.put("message", message);
        return new ResponseEntity<>(response, HttpStatus.INTERNAL_SERVER_ERROR);
    }
}