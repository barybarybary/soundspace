package com.itheima.soundscape1.controller;

import com.itheima.soundscape1.entry.Musician;
import com.itheima.soundscape1.entry.Song;
import com.itheima.soundscape1.service.MusicianService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/musician")
@RequiredArgsConstructor
public class MusicianController {

    private final MusicianService musicianService;

    @GetMapping("/list")
    public ResponseEntity<?> getMusicianList(
            @RequestParam(required = false, defaultValue = "popular") String sortBy,
            @RequestParam(required = false, defaultValue = "1") Integer page,
            @RequestParam(required = false, defaultValue = "12") Integer size,
            HttpServletRequest request) {

        Long userId = getUserIdFromRequest(request);
        if (userId != null) {
            musicianService.ensureMusicianForUser(userId);
        }
        Page<Musician> musicianPage = musicianService.getMusicianList(sortBy, page, size, userId);

        Map<String, Object> response = new HashMap<>();
        response.put("content", musicianPage.getContent());
        response.put("totalPages", musicianPage.getTotalPages());
        response.put("totalElements", musicianPage.getTotalElements());
        response.put("currentPage", page);

        return ResponseEntity.ok(response);
    }

    @GetMapping("/detail/{id}")
    public ResponseEntity<?> getMusicianDetail(@PathVariable Long id, HttpServletRequest request) {
        Long userId = getUserIdFromRequest(request);
        if (userId != null) {
            musicianService.ensureMusicianForUser(userId);
        }
        Musician musician = musicianService.getMusicianById(id, userId);
        if (musician == null) {
            return ResponseEntity.notFound().build();
        }

        List<Song> songs = musicianService.getMusicianSongs(id);
        List<Song> topSongs = musicianService.getTopSongs(id, 5);
        List<Musician> similar = musicianService.getSimilarMusicians(id, userId);

        Map<String, Object> result = new HashMap<>();
        result.put("musician", musician);
        result.put("songs", songs);
        result.put("topSongs", topSongs);
        result.put("similarMusicians", similar);

        return ResponseEntity.ok(result);
    }

    @GetMapping("/{id}/similar")
    public ResponseEntity<?> getSimilarMusicians(@PathVariable Long id, HttpServletRequest request) {
        Long userId = getUserIdFromRequest(request);
        List<Musician> similar = musicianService.getSimilarMusicians(id, userId);
        return ResponseEntity.ok(similar);
    }

    @PostMapping("/{id}/follow")
    public ResponseEntity<?> followMusician(@PathVariable Long id, HttpServletRequest request) {
        Long userId = getUserIdFromRequest(request);

        if (userId == null) {
            return ResponseEntity.status(401).body("需要登录");
        }

        boolean success = musicianService.toggleFollowMusician(id, userId);
        Map<String, Object> response = new HashMap<>();
        response.put("success", success);
        response.put("following", success);

        return ResponseEntity.ok(response);
    }

    @GetMapping("/{id}/follow")
    public ResponseEntity<?> checkFollow(@PathVariable Long id, HttpServletRequest request) {
        Long userId = getUserIdFromRequest(request);

        if (userId == null) {
            return ResponseEntity.ok(false);
        }

        boolean following = musicianService.isFollowing(id, userId);
        return ResponseEntity.ok(following);
    }

    @GetMapping("/{id}/songs")
    public ResponseEntity<?> getMusicianSongs(@PathVariable Long id) {
        List<Song> songs = musicianService.getMusicianSongs(id);
        return ResponseEntity.ok(songs);
    }

    @GetMapping("/{id}/top-songs")
    public ResponseEntity<?> getTopSongs(@PathVariable Long id) {
        List<Song> topSongs = musicianService.getTopSongs(id, 10);
        return ResponseEntity.ok(topSongs);
    }

    @GetMapping("/count")
    public ResponseEntity<?> getMusicianCount() {
        long count = musicianService.getMusicianCount();
        return ResponseEntity.ok(count);
    }

    @GetMapping("/search")
    public ResponseEntity<?> searchMusicians(
            @RequestParam String keyword,
            @RequestParam(required = false, defaultValue = "1") Integer page,
            @RequestParam(required = false, defaultValue = "12") Integer size,
            HttpServletRequest request) {

        Long userId = getUserIdFromRequest(request);
        if (userId != null) {
            musicianService.ensureMusicianForUser(userId);
        }
        Page<Musician> musicianPage = musicianService.searchMusicians(keyword, page, size, userId);

        Map<String, Object> response = new HashMap<>();
        response.put("content", musicianPage.getContent());
        response.put("totalPages", musicianPage.getTotalPages());
        response.put("totalElements", musicianPage.getTotalElements());
        response.put("currentPage", page);

        return ResponseEntity.ok(response);
    }

    @PostMapping("/init")
    public ResponseEntity<?> initMusicians() {
        musicianService.initMusiciansFromSongs();
        return ResponseEntity.ok("音乐人数据初始化完成");
    }

    // ==================== 获取简单音乐人列表 ====================
    @GetMapping("/simple")
    public ResponseEntity<?> getSimpleMusicianList() {
        List<Map<String, Object>> simpleList = musicianService.getSimpleMusicianList();
        Map<String, Object> response = new HashMap<>();
        response.put("success", true);
        response.put("data", simpleList);
        return ResponseEntity.ok(response);
    }

    // ==================== 更新音乐人简介 ====================
    @PutMapping("/{id}/profile")
    public ResponseEntity<?> updateMusicianProfile(
            @PathVariable Long id,
            @RequestBody Map<String, String> updates,
            HttpServletRequest request) {
        Long userId = getUserIdFromRequest(request);
        if (userId == null) {
            return ResponseEntity.status(401).body("未登录");
        }
        String bio = updates.get("bio");
        Musician updated = musicianService.updateMusicianProfile(id, userId, bio);
        if (updated == null) {
            return ResponseEntity.status(403).body("无权修改或音乐人不存在");
        }
        return ResponseEntity.ok(updated);
    }

    // ==================== 根据用户ID获取音乐人信息 ====================
    @GetMapping("/by-user/{userId}")
    public ResponseEntity<?> getMusicianByUserId(@PathVariable Long userId) {
        Optional<Musician> musicianOpt = musicianService.findByUserId(userId);
        if (musicianOpt.isPresent()) {
            return ResponseEntity.ok(musicianOpt.get());
        } else {
            return ResponseEntity.notFound().build();
        }
    }

    // ==================== 新增：根据用户ID直接获取歌曲列表 ====================
    @GetMapping("/songs/by-user/{userId}")
    public ResponseEntity<?> getMusicianSongsByUserId(@PathVariable Long userId) {
        // 1. 根据用户ID查找音乐人记录
        Optional<Musician> musicianOpt = musicianService.findByUserId(userId);
        if (musicianOpt.isEmpty()) {
            // 该用户不是音乐人，返回空列表
            return ResponseEntity.ok(Collections.emptyList());
        }
        // 2. 获取该音乐人的所有歌曲
        List<Song> songs = musicianService.getMusicianSongs(musicianOpt.get().getId());
        return ResponseEntity.ok(songs);
    }

    // ==================== 辅助方法 ====================
    private Long getUserIdFromRequest(HttpServletRequest request) {
        String userIdStr = request.getHeader("userid");
        if (userIdStr != null) {
            try {
                return Long.parseLong(userIdStr);
            } catch (NumberFormatException e) {
                return null;
            }
        }
        return null;
    }
}