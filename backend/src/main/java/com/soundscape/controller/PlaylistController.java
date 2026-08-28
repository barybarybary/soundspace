// PlaylistController.java
package com.soundscape.controller;
import jakarta.validation.Valid;

import com.soundscape.dto.*;
import com.soundscape.service.PlaylistService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/playlists")
public class PlaylistController {

    @Autowired
    private PlaylistService playlistService;

    /**
     * 创建歌单
     */
    @PostMapping
    public ResponseEntity<?> createPlaylist(@RequestBody @Valid CreatePlaylistRequest request,
                                            @RequestParam Long userId) {
        try {
            PlaylistDTO playlist = playlistService.createPlaylist(userId, request);

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "歌单创建成功");
            response.put("data", playlist);

            return new ResponseEntity<>(response, HttpStatus.CREATED);
        } catch (Exception e) {
            return createErrorResponse("创建歌单失败: " + e.getMessage());
        }
    }

    /**
     * 获取歌单详情
     */
    @GetMapping("/{playlistId}")
    public ResponseEntity<?> getPlaylistDetail(@PathVariable Long playlistId,
                                               @RequestParam(required = false) Long userId) {
        try {
            PlaylistDetailDTO playlistDetail = playlistService.getPlaylistDetail(playlistId, userId);

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "获取歌单详情成功");
            response.put("data", playlistDetail);

            return new ResponseEntity<>(response, HttpStatus.OK);
        } catch (Exception e) {
            return createErrorResponse("获取歌单详情失败: " + e.getMessage());
        }
    }

    /**
     * 获取我的歌单
     */
    @GetMapping("/my")
    public ResponseEntity<?> getMyPlaylists(@RequestParam Long userId) {
        try {
            List<PlaylistDTO> playlists = playlistService.getMyPlaylists(userId);

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "获取我的歌单成功");
            response.put("data", playlists);

            return new ResponseEntity<>(response, HttpStatus.OK);
        } catch (Exception e) {
            return createErrorResponse("获取我的歌单失败: " + e.getMessage());
        }
    }
    /**
     * 收藏/取消收藏歌单
     */
    @PostMapping("/like")
    public ResponseEntity<?> toggleLike(@RequestParam Long userId, @RequestParam Long playlistId) {
        try {
            boolean liked = playlistService.toggleLike(userId, playlistId);
            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", liked ? "收藏成功" : "取消收藏成功");
            response.put("liked", liked);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            return createErrorResponse("操作失败: " + e.getMessage());
        }
    }

    /**
     * 获取用户收藏的歌单列表
     */
    @GetMapping("/favorites")
    public ResponseEntity<?> getFavoritePlaylists(@RequestParam Long userId) {
        try {
            List<PlaylistDTO> favorites = playlistService.getUserFavorites(userId);
            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("data", favorites);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            return createErrorResponse("获取收藏歌单失败: " + e.getMessage());
        }
    }


    /**
     * 获取我的公开歌单
     */
    @GetMapping("/my/public")
    public ResponseEntity<?> getMyPublicPlaylists(@RequestParam Long userId,
                                                  @RequestParam(defaultValue = "100") int limit) {
        try {
            List<PlaylistDTO> playlists = playlistService.getPublicPlaylists(userId, limit);

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "获取我的公开歌单成功");
            response.put("data", playlists);

            return new ResponseEntity<>(response, HttpStatus.OK);
        } catch (Exception e) {
            return createErrorResponse("获取我的公开歌单失败: " + e.getMessage());
        }
    }

    /**
     * 获取推荐歌单（热门）
     */
    @GetMapping("/recommended")
    public ResponseEntity<?> getRecommendedPlaylists(@RequestParam(defaultValue = "10") int limit,
                                                     @RequestParam(required = false) Long userId) {
        try {
            List<PlaylistDTO> playlists = playlistService.getRecommendedPlaylists(userId, limit);

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "获取推荐歌单成功");
            response.put("data", playlists);

            return new ResponseEntity<>(response, HttpStatus.OK);
        } catch (Exception e) {
            return createErrorResponse("获取推荐歌单失败: " + e.getMessage());
        }
    }

    /**
     * 获取最新歌单
     */
    @GetMapping("/new")
    public ResponseEntity<?> getNewPlaylists(@RequestParam(defaultValue = "10") int limit,
                                             @RequestParam(required = false) Long userId) {
        try {
            List<PlaylistDTO> playlists = playlistService.getNewPlaylists(userId, limit);

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "获取最新歌单成功");
            response.put("data", playlists);

            return new ResponseEntity<>(response, HttpStatus.OK);
        } catch (Exception e) {
            return createErrorResponse("获取最新歌单失败: " + e.getMessage());
        }
    }

    /**
     * 搜索歌单
     */
    @GetMapping("/search")
    public ResponseEntity<?> searchPlaylists(@RequestParam String keyword,
                                             @RequestParam(required = false) Long userId,
                                             @RequestParam(defaultValue = "0") int page,
                                             @RequestParam(defaultValue = "20") int size) {
        try {
            PlaylistSearchResultDTO result = playlistService.searchPlaylists(keyword, userId, page, size);

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "搜索歌单成功");
            response.put("data", result);

            return new ResponseEntity<>(response, HttpStatus.OK);
        } catch (Exception e) {
            return createErrorResponse("搜索歌单失败: " + e.getMessage());
        }
    }

    /**
     * 向歌单添加歌曲
     */
    @PostMapping("/{playlistId}/songs")
    public ResponseEntity<?> addSongToPlaylist(@PathVariable Long playlistId,
                                               @RequestParam Long songId,
                                               @RequestParam Long userId) {
        try {
            playlistService.addSongToPlaylist(playlistId, songId, userId);

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "添加歌曲成功");

            return new ResponseEntity<>(response, HttpStatus.OK);
        } catch (Exception e) {
            return createErrorResponse("添加歌曲失败: " + e.getMessage());
        }
    }

    /**
     * 批量添加歌曲到歌单
     */
    @PostMapping("/{playlistId}/songs/batch")
    public ResponseEntity<?> addSongsToPlaylist(@PathVariable Long playlistId,
                                                @RequestBody @Valid List<Long> songIds,
                                                @RequestParam Long userId) {
        try {
            playlistService.addSongsToPlaylist(playlistId, songIds, userId);

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "批量添加歌曲成功");
            response.put("count", songIds.size());

            return new ResponseEntity<>(response, HttpStatus.OK);
        } catch (Exception e) {
            return createErrorResponse("批量添加歌曲失败: " + e.getMessage());
        }
    }

    /**
     * 从歌单移除歌曲
     */
    @DeleteMapping("/{playlistId}/songs/{songId}")
    public ResponseEntity<?> removeSongFromPlaylist(@PathVariable Long playlistId,
                                                    @PathVariable Long songId,
                                                    @RequestParam Long userId) {
        try {
            playlistService.removeSongFromPlaylist(playlistId, songId, userId);

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "移除歌曲成功");

            return new ResponseEntity<>(response, HttpStatus.OK);
        } catch (Exception e) {
            return createErrorResponse("移除歌曲失败: " + e.getMessage());
        }
    }

    /**
     * 更新歌单信息
     */
    @PutMapping("/{playlistId}")
    public ResponseEntity<?> updatePlaylist(@PathVariable Long playlistId,
                                            @RequestBody @Valid UpdatePlaylistRequest request,
                                            @RequestParam Long userId) {
        try {
            PlaylistDTO playlist = playlistService.updatePlaylist(playlistId, request, userId);

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "更新歌单成功");
            response.put("data", playlist);

            return new ResponseEntity<>(response, HttpStatus.OK);
        } catch (Exception e) {
            return createErrorResponse("更新歌单失败: " + e.getMessage());
        }
    }

    /**
     * 删除歌单
     */
    @DeleteMapping("/{playlistId}")
    public ResponseEntity<?> deletePlaylist(@PathVariable Long playlistId,
                                            @RequestParam Long userId) {
        try {
            playlistService.deletePlaylist(playlistId, userId);

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "删除歌单成功");

            return new ResponseEntity<>(response, HttpStatus.OK);
        } catch (Exception e) {
            return createErrorResponse("删除歌单失败: " + e.getMessage());
        }
    }

    /**
     * 记录歌单播放
     */
    @PostMapping("/{playlistId}/play")
    public ResponseEntity<?> recordPlaylistPlay(@PathVariable Long playlistId) {
        try {
            playlistService.recordPlaylistPlay(playlistId);

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "记录播放成功");

            return new ResponseEntity<>(response, HttpStatus.OK);
        } catch (Exception e) {
            return createErrorResponse("记录播放失败: " + e.getMessage());
        }
    }

    /**
     * 重新排序歌单歌曲
     */
    @PutMapping("/{playlistId}/reorder")
    public ResponseEntity<?> reorderSongs(@PathVariable Long playlistId,
                                          @RequestBody @Valid Map<Long, Integer> songOrders,
                                          @RequestParam Long userId) {
        try {
            playlistService.reorderSongs(playlistId, songOrders, userId);

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "重新排序成功");

            return new ResponseEntity<>(response, HttpStatus.OK);
        } catch (Exception e) {
            return createErrorResponse("重新排序失败: " + e.getMessage());
        }
    }

    /**
     * 获取用户歌单统计
     */
    @GetMapping("/user/stats")
    public ResponseEntity<?> getUserPlaylistStats(@RequestParam Long userId) {
        try {
            Map<String, Object> stats = playlistService.getUserPlaylistStats(userId);

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "获取用户歌单统计成功");
            response.put("data", stats);

            return new ResponseEntity<>(response, HttpStatus.OK);
        } catch (Exception e) {
            return createErrorResponse("获取用户歌单统计失败: " + e.getMessage());
        }
    }

    private ResponseEntity<?> createErrorResponse(String message) {
        Map<String, Object> response = new HashMap<>();
        response.put("success", false);
        response.put("message", message);
        return new ResponseEntity<>(response, HttpStatus.INTERNAL_SERVER_ERROR);
    }
}