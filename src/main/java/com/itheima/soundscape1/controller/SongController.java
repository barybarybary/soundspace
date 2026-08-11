package com.itheima.soundscape1.controller;

import com.itheima.soundscape1.entry.Song;
import com.itheima.soundscape1.repository.SongRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/songs")
public class SongController {

    @Autowired
    private SongRepository songRepository;

    /**
     * 分页搜索歌曲（按歌名、艺术家、专辑）
     * @param keyword 搜索关键词
     * @param page 页码（从0开始）
     * @param size 每页条数
     * @return 分页结果
     */
    @GetMapping("/search")
    public ResponseEntity<?> searchSongs(
            @RequestParam String keyword,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {

        Pageable pageable = PageRequest.of(page, size);
        Page<Song> songPage = songRepository.searchSongsPaged(keyword, pageable);

        Map<String, Object> response = new HashMap<>();
        response.put("success", true);
        response.put("data", songPage.getContent());
        response.put("total", songPage.getTotalElements());
        response.put("page", page);
        response.put("size", size);

        return ResponseEntity.ok(response);
    }
}