package com.itheima.soundscape1.service;

import com.itheima.soundscape1.entry.Song;
import com.itheima.soundscape1.entry.SearchHistory;
import com.itheima.soundscape1.repository.SongRepository;
import com.itheima.soundscape1.repository.SearchHistoryRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

@Service
public class SearchService {

    @Autowired
    private SongRepository songRepository;

    @Autowired
    private SearchHistoryRepository searchHistoryRepository;

    /**
     * 综合搜索（从songs表中提取歌曲、歌手、专辑信息）
     */
    public Map<String, Object> comprehensiveSearch(String keyword, int limit) {
        Map<String, Object> result = new HashMap<>();

        // 搜索歌曲
        Pageable songPageable = PageRequest.of(0, limit);
        List<Song> songs = songRepository.searchSongs(keyword, songPageable);
        result.put("songs", convertSongsToDTO(songs));

        // 从歌曲中提取歌手信息
        List<Map<String, Object>> artists = extractArtistsFromSongs(keyword, limit);
        result.put("artists", artists);

        // 从歌曲中提取专辑信息
        List<Map<String, Object>> albums = extractAlbumsFromSongs(keyword, limit);
        result.put("albums", albums);

        // 计算总数
        int total = songs.size() + artists.size() + albums.size();
        result.put("total", total);

        return result;
    }

    /**
     * 获取搜索建议
     */
    public List<String> getSearchSuggestions(String keyword, int limit) {
        List<String> suggestions = new ArrayList<>();

        // 歌曲建议
        Pageable pageable = PageRequest.of(0, limit);
        List<Song> songs = songRepository.searchSongs(keyword, pageable);

        // 添加歌曲建议
        suggestions.addAll(songs.stream()
                .map(song -> song.getSongName() + " - " + song.getArtist())
                .collect(Collectors.toList()));

        // 如果建议不足，添加热门歌曲
        if (suggestions.size() < limit) {
            List<Song> hotSongs = (List<Song>) songRepository.findByIsActiveTrueOrderByTotalPlayCountDesc(
                    PageRequest.of(0, limit - suggestions.size())
            );
            suggestions.addAll(hotSongs.stream()
                    .map(song -> song.getSongName() + " - " + song.getArtist())
                    .filter(s -> !suggestions.contains(s))
                    .collect(Collectors.toList()));
        }

        return suggestions.stream().limit(limit).collect(Collectors.toList());
    }

    /**
     * 获取热门搜索（基于播放量）
     */
    public List<Map<String, Object>> getHotSearches(int limit) {
        List<Map<String, Object>> hotSearches = new ArrayList<>();

        // 获取热门歌曲（按播放量排序）
        Pageable pageable = PageRequest.of(0, limit);
        List<Song> hotSongs = (List<Song>) songRepository.findByIsActiveTrueOrderByTotalPlayCountDesc(pageable);

        for (Song song : hotSongs) {
            Map<String, Object> item = new HashMap<>();
            item.put("name", song.getSongName());
            item.put("type", "歌曲");
            item.put("artist", song.getArtist());
            item.put("playCount", song.getTotalPlayCount());
            hotSearches.add(item);
        }

        // 如果数量不足，添加一些默认的
        if (hotSearches.size() < limit) {
            String[] defaultSearches = {
                    "周杰伦", "林俊杰", "陈奕迅", "Taylor Swift", "The Chainsmokers"
            };

            for (String search : defaultSearches) {
                if (hotSearches.size() >= limit) break;

                boolean exists = hotSearches.stream()
                        .anyMatch(item -> item.get("name").equals(search));

                if (!exists) {
                    Map<String, Object> item = new HashMap<>();
                    item.put("name", search);
                    item.put("type", "歌手");
                    item.put("playCount", 0);
                    hotSearches.add(item);
                }
            }
        }

        return hotSearches;
    }

    /**
     * 从歌曲中提取歌手信息
     */
    private List<Map<String, Object>> extractArtistsFromSongs(String keyword, int limit) {
        List<Map<String, Object>> artists = new ArrayList<>();

        // 搜索包含关键词的歌曲
        Pageable pageable = PageRequest.of(0, 50); // 获取更多歌曲来提取歌手
        List<Song> songs = songRepository.searchSongs(keyword, pageable);

        // 提取不同的歌手
        Map<String, List<Song>> artistMap = new HashMap<>();
        for (Song song : songs) {
            if (song.getArtist() != null && !song.getArtist().isEmpty()) {
                artistMap.computeIfAbsent(song.getArtist(), k -> new ArrayList<>()).add(song);
            }
        }

        // 转换为艺术家信息
        int index = 1;
        for (Map.Entry<String, List<Song>> entry : artistMap.entrySet()) {
            if (index > limit) break;

            String artistName = entry.getKey();
            List<Song> artistSongs = entry.getValue();

            Map<String, Object> artistInfo = new HashMap<>();
            artistInfo.put("id", (long) index);
            artistInfo.put("name", artistName);

            // 计算粉丝数（模拟：歌曲数 * 1000）
            long fansCount = artistSongs.size() * 1000L;
            artistInfo.put("fans", formatFansCount(fansCount));

            // 计算歌曲数
            artistInfo.put("songCount", artistSongs.size());

            // 获取头像（使用第一首歌的封面）
            if (!artistSongs.isEmpty() && artistSongs.get(0).getCoverUrl() != null) {
                artistInfo.put("avatar", artistSongs.get(0).getCoverUrl());
            } else {
                // 使用默认头像
                int randomId = Math.abs(artistName.hashCode()) % 100;
                artistInfo.put("avatar", "https://picsum.photos/100/100?random=artist" + randomId);
            }

            artists.add(artistInfo);
            index++;
        }

        return artists;
    }

    /**
     * 从歌曲中提取专辑信息
     */
    private List<Map<String, Object>> extractAlbumsFromSongs(String keyword, int limit) {
        List<Map<String, Object>> albums = new ArrayList<>();

        // 搜索包含关键词的歌曲
        Pageable pageable = PageRequest.of(0, 50);
        List<Song> songs = songRepository.searchSongs(keyword, pageable);

        // 提取不同的专辑
        Map<String, List<Song>> albumMap = new HashMap<>();
        for (Song song : songs) {
            // 如果没有专辑名，使用"单曲"或基于歌手生成
            String albumName = song.getAlbum();
            if (albumName == null || albumName.isEmpty()) {
                albumName = song.getArtist() + "的单曲";
            }

            // 使用专辑名+歌手作为key，避免不同歌手的同名专辑冲突
            String albumKey = albumName + "|" + song.getArtist();
            albumMap.computeIfAbsent(albumKey, k -> new ArrayList<>()).add(song);
        }

        // 转换为专辑信息
        int index = 1;
        for (Map.Entry<String, List<Song>> entry : albumMap.entrySet()) {
            if (index > limit) break;

            String albumKey = entry.getKey();
            List<Song> albumSongs = entry.getValue();

            if (!albumSongs.isEmpty()) {
                Song firstSong = albumSongs.get(0);

                Map<String, Object> albumInfo = new HashMap<>();
                albumInfo.put("id", (long) index);

                // 提取专辑名和歌手
                String[] parts = albumKey.split("\\|");
                albumInfo.put("name", parts[0]);
                albumInfo.put("artist", firstSong.getArtist());

                // 计算歌曲数
                albumInfo.put("songCount", albumSongs.size());

                // 获取封面
                if (firstSong.getCoverUrl() != null) {
                    albumInfo.put("cover", firstSong.getCoverUrl());
                } else {
                    int randomId = Math.abs(albumKey.hashCode()) % 100;
                    albumInfo.put("cover", "https://picsum.photos/150/150?random=album" + randomId);
                }

                // 获取年份（从上传时间提取）
                if (firstSong.getUploadTime() != null) {
                    Calendar cal = Calendar.getInstance();
                    cal.setTime(firstSong.getUploadTime());
                    albumInfo.put("year", String.valueOf(cal.get(Calendar.YEAR)));
                } else {
                    albumInfo.put("year", "2023");
                }

                albums.add(albumInfo);
                index++;
            }
        }

        return albums;
    }

    /**
     * 转换歌曲为DTO
     */
    private List<Map<String, Object>> convertSongsToDTO(List<Song> songs) {
        List<Map<String, Object>> result = new ArrayList<>();

        for (int i = 0; i < songs.size(); i++) {
            Song song = songs.get(i);
            Map<String, Object> songDTO = new HashMap<>();

            songDTO.put("id", song.getId());
            songDTO.put("name", song.getSongName());
            songDTO.put("artist", song.getArtist());
            songDTO.put("cover", song.getCoverUrl() != null ? song.getCoverUrl() :
                    "https://picsum.photos/60/60?random=song" + song.getId());
            songDTO.put("duration", formatDuration(song.getDuration()));
            songDTO.put("durationSeconds", song.getDuration());
            songDTO.put("playCount", song.getTotalPlayCount() != null ? song.getTotalPlayCount() : 0);
            songDTO.put("likeCount", song.getTotalLikeCount() != null ? song.getTotalLikeCount() : 0);
            songDTO.put("audioUrl", song.getAudioUrl());
            songDTO.put("rank", i + 1); // 搜索结果中的排名

            result.add(songDTO);
        }

        return result;
    }

    /**
     * 格式化时长
     */
    private String formatDuration(Integer seconds) {
        if (seconds == null) return "3:30";
        int minutes = seconds / 60;
        int secs = seconds % 60;
        return String.format("%d:%02d", minutes, secs);
    }

    /**
     * 格式化粉丝数
     */
    private String formatFansCount(long fans) {
        if (fans >= 100000000) {
            return String.format("%.1f亿", fans / 100000000.0);
        } else if (fans >= 10000) {
            return String.format("%.1f万", fans / 10000.0);
        } else {
            return String.valueOf(fans);
        }
    }

    /**
     * 记录搜索历史
     */
    @Transactional
    public void recordSearchHistory(Long userId, String keyword) {
        try {
            if (userId == null || keyword == null || keyword.trim().isEmpty()) {
                return;
            }

            String trimmedKeyword = keyword.trim();

            // 检查是否已有相同的关键词记录
            SearchHistory existing = searchHistoryRepository.findByUserIdAndKeyword(userId, trimmedKeyword);

            if (existing != null) {
                // 更新搜索时间
                existing.setSearchTime(new Date());
                searchHistoryRepository.save(existing);
            } else {
                // 创建新的搜索记录
                SearchHistory history = new SearchHistory();
                history.setUserId(userId);
                history.setKeyword(trimmedKeyword);
                history.setSearchTime(new Date());
                searchHistoryRepository.save(history);

                // 限制每个用户的搜索历史数量（最多20条）
                this.limitSearchHistorySize(userId, 20);
            }

            System.out.println("记录搜索历史成功 - 用户ID: " + userId + ", 关键词: " + trimmedKeyword);
        } catch (Exception e) {
            System.err.println("记录搜索历史失败: " + e.getMessage());
        }
    }

    /**
     * 限制搜索历史数量
     */
    private void limitSearchHistorySize(Long userId, int maxSize) {
        try {
            List<SearchHistory> histories = searchHistoryRepository.findByUserIdOrderBySearchTimeDesc(userId);
            if (histories.size() > maxSize) {
                List<SearchHistory> toDelete = histories.subList(maxSize, histories.size());
                searchHistoryRepository.deleteAll(toDelete);
            }
        } catch (Exception e) {
            System.err.println("限制搜索历史数量失败: " + e.getMessage());
        }
    }

    /**
     * 获取用户搜索历史
     */
    public List<String> getSearchHistory(Long userId) {
        try {
            if (userId == null) {
                return new ArrayList<>();
            }

            List<SearchHistory> histories = searchHistoryRepository.findByUserIdOrderBySearchTimeDesc(userId);
            return histories.stream()
                    .map(SearchHistory::getKeyword)
                    .collect(Collectors.toList());
        } catch (Exception e) {
            System.err.println("获取搜索历史失败: " + e.getMessage());
            return new ArrayList<>();
        }
    }

    /**
     * 清空用户搜索历史
     */
    @Transactional
    public void clearSearchHistory(Long userId) {
        try {
            if (userId == null) {
                return;
            }

            searchHistoryRepository.deleteByUserId(userId);
            System.out.println("清空搜索历史成功 - 用户ID: " + userId);
        } catch (Exception e) {
            System.err.println("清空搜索历史失败: " + e.getMessage());
            throw new RuntimeException("清空搜索历史失败");
        }
    }

    /**
     * 删除过期的搜索历史（30天前）
     */
    @Transactional
    public void deleteExpiredSearchHistory() {
        try {
            Calendar calendar = Calendar.getInstance();
            calendar.add(Calendar.DAY_OF_YEAR, -30); // 30天前
            Date thirtyDaysAgo = calendar.getTime();

            int deletedCount = searchHistoryRepository.deleteBySearchTimeBefore(thirtyDaysAgo);
            System.out.println("删除过期搜索历史记录: " + deletedCount + " 条");
        } catch (Exception e) {
            System.err.println("删除过期搜索历史失败: " + e.getMessage());
        }
    }
}