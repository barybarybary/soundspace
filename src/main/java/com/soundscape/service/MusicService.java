package com.soundscape.service;

import com.soundscape.dto.*;
import com.soundscape.entry.Song;
import com.soundscape.entry.PlayRecord;
import com.soundscape.entry.Like;
import com.soundscape.entry.User;
import com.soundscape.repository.SongRepository;
import com.soundscape.repository.PlayRecordRepository;
import com.soundscape.repository.LikeRepository;
import com.soundscape.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

@Service
public class MusicService {

    @Autowired
    private SongRepository songRepository;

    @Autowired
    private PlayRecordRepository playRecordRepository;

    @Autowired
    private LikeRepository likeRepository;

    @Autowired
    private UserRepository userRepository;

    // ===================== 原有方法 =====================

    /**
     * 获取最近播放数据 - 修复版
     */
    public RecentPageDTO getRecentPlayData(Long userId) {
        RecentPageDTO result = new RecentPageDTO();

        try {
            List<PlayRecord> records = playRecordRepository.findRecentSongsByUserId(userId);
            if (records == null || records.isEmpty()) {
                result.setRecentSongs(new ArrayList<>());
                result.setTotalPlayCount(0L);
                result.setTotalSongs(0);
                result.setFavoriteArtist("暂无");
                result.setMostPlayedSong("暂无");
                return result;
            }

            Map<Long, Date> songLatestPlayTime = new HashMap<>();
            Map<Long, Integer> songPlayCountMap = new HashMap<>();

            List<Long> songIds = new ArrayList<>();
            for (PlayRecord record : records) {
                Long songId = record.getSongId();
                if (songId != null) {
                    songIds.add(songId);
                    songLatestPlayTime.put(songId, record.getPlayTime());
                }
            }

            List<Song> songs = songRepository.findAllById(songIds);

            // 批量统计播放次数（一次 GROUP BY 查询替代逐歌曲 N 次查询）
            List<Object[]> counts = playRecordRepository.countBySongIdIn(songIds);
            for (Object[] row : counts) {
                songPlayCountMap.put((Long) row[0], ((Number) row[1]).intValue());
            }

            Map<Long, Date> finalSongLatestPlayTime = songLatestPlayTime;
            songs.sort((s1, s2) -> {
                Date time1 = finalSongLatestPlayTime.get(s1.getId());
                Date time2 = finalSongLatestPlayTime.get(s2.getId());
                if (time1 == null && time2 == null) return 0;
                if (time1 == null) return 1;
                if (time2 == null) return -1;
                return time2.compareTo(time1);
            });

            List<RecentSongDTO> recentSongDTOs = convertToRecentSongs(songs, songLatestPlayTime, songPlayCountMap, userId);
            result.setRecentSongs(recentSongDTOs);

            Long totalPlayCount = playRecordRepository.countByUserId(userId);
            result.setTotalPlayCount(totalPlayCount != null ? totalPlayCount : 0L);

            Long distinctSongCount = playRecordRepository.countDistinctSongsByUserId(userId);
            result.setTotalSongs(distinctSongCount != null ? distinctSongCount.intValue() : recentSongDTOs.size());

            if (!recentSongDTOs.isEmpty()) {
                String favoriteArtist = calculateFavoriteArtistFromRecords(userId);
                String mostPlayedSong = calculateMostPlayedSongFromRecords(userId);
                result.setFavoriteArtist(favoriteArtist != null ? favoriteArtist : "暂无");
                result.setMostPlayedSong(mostPlayedSong != null ? mostPlayedSong : "暂无");
            } else {
                result.setFavoriteArtist("暂无");
                result.setMostPlayedSong("暂无");
            }

        } catch (Exception e) {
            e.printStackTrace();
            result.setRecentSongs(new ArrayList<>());
            result.setTotalPlayCount(0L);
            result.setTotalSongs(0);
            result.setFavoriteArtist("暂无");
            result.setMostPlayedSong("暂无");
        }
        return result;
    }

    private List<RecentSongDTO> convertToRecentSongs(List<Song> songs,
                                                     Map<Long, Date> songLatestPlayTime,
                                                     Map<Long, Integer> songPlayCountMap,
                                                     Long userId) {
        // 批量查询用户已点赞的歌曲（一次查询替代逐歌曲 N 次查询）
        Set<Long> likedSongIds = new HashSet<>();
        if (userId != null && songs != null && !songs.isEmpty()) {
            List<Long> songIdList = songs.stream()
                    .filter(Objects::nonNull)
                    .map(Song::getId)
                    .filter(Objects::nonNull)
                    .collect(Collectors.toList());
            if (!songIdList.isEmpty()) {
                likedSongIds.addAll(likeRepository.findLikedSongIdsByUserId(userId, songIdList));
            }
        }

        List<RecentSongDTO> result = new ArrayList<>();
        for (Song song : songs) {
            if (song == null) continue;
            RecentSongDTO dto = new RecentSongDTO();
            dto.setId(song.getId());
            dto.setName(song.getSongName() != null ? song.getSongName() : "未知歌曲");
            dto.setArtist(song.getArtist() != null ? song.getArtist() : "未知歌手");
            dto.setAlbum(song.getAlbum() != null ? song.getAlbum() :
                    (song.getArtist() != null ? song.getArtist() + "的专辑" : "未知专辑"));
            dto.setCoverUrl(song.getCoverUrl() != null ? song.getCoverUrl() : getDefaultCoverUrl(song.getArtist()));
            dto.setAudioUrl(song.getAudioUrl());

            Integer durationSeconds = validateAndFixDuration(song.getDuration());
            dto.setDuration(durationSeconds);
            dto.setFormattedDuration(formatDuration(durationSeconds));

            Date latestPlayTime = songLatestPlayTime.get(song.getId());
            dto.setPlayTime(latestPlayTime != null ? latestPlayTime : new Date());

            Integer playCount = songPlayCountMap.get(song.getId());
            dto.setPlayCount(playCount != null ? playCount.longValue() : 1L);

            dto.setLiked(likedSongIds.contains(song.getId()));
            result.add(dto);
        }
        return result;
    }

    private String calculateFavoriteArtistFromRecords(Long userId) {
        try {
            List<PlayRecord> allRecords = playRecordRepository.findByUserIdOrderByPlayTimeDesc(userId);
            if (allRecords == null || allRecords.isEmpty()) return null;
            List<Long> songIds = allRecords.stream().map(PlayRecord::getSongId).distinct().collect(Collectors.toList());
            if (songIds.isEmpty()) return null;
            List<Song> songs = songRepository.findAllById(songIds);
            Map<String, Long> artistPlayCount = new HashMap<>();
            Map<Long, Integer> songPlayCount = getSongPlayCountMap(allRecords);
            for (Song song : songs) {
                if (song == null) continue;
                String artist = song.getArtist();
                if (artist != null && !artist.isEmpty()) {
                    Integer count = songPlayCount.get(song.getId());
                    if (count != null) {
                        artistPlayCount.put(artist, artistPlayCount.getOrDefault(artist, 0L) + count);
                    }
                }
            }
            if (!artistPlayCount.isEmpty()) {
                return artistPlayCount.entrySet().stream()
                        .max(Map.Entry.comparingByValue())
                        .map(Map.Entry::getKey)
                        .orElse(null);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return null;
    }

    private String calculateMostPlayedSongFromRecords(Long userId) {
        try {
            List<Object[]> topSongs = playRecordRepository.findTopSongsWithCountByUserId(userId);
            if (topSongs != null && !topSongs.isEmpty()) {
                Object[] topSong = topSongs.get(0);
                if (topSong.length >= 2) {
                    Long songId = ((Number) topSong[0]).longValue();
                    Song song = songRepository.findById(songId).orElse(null);
                    if (song != null) return song.getSongName();
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return null;
    }

    private Map<Long, Integer> getSongPlayCountMap(List<PlayRecord> records) {
        Map<Long, Integer> map = new HashMap<>();
        for (PlayRecord record : records) {
            Long songId = record.getSongId();
            if (songId != null) {
                map.put(songId, map.getOrDefault(songId, 0) + 1);
            }
        }
        return map;
    }

    private String getDefaultCoverUrl(String artist) {
        if (artist == null || artist.isEmpty()) {
            return "https://picsum.photos/60/60?random=default";
        }
        int hash = Math.abs(artist.hashCode());
        int randomId = hash % 100 + 11;
        return "https://picsum.photos/60/60?random=" + randomId;
    }

    private String formatDuration(Integer seconds) {
        if (seconds == null) return "0:00";
        seconds = validateAndFixDuration(seconds);
        int minutes = seconds / 60;
        int secs = seconds % 60;
        return String.format("%d:%02d", minutes, secs);
    }

    private Integer validateAndFixDuration(Integer duration) {
        if (duration == null) return 180;
        if (duration <= 0) return 180;
        if (duration > 1800) {
            if (duration > 100000) {
                int fixed = duration / 1000;
                return Math.min(fixed, 1800);
            }
            return Math.min(duration, 1800);
        }
        return duration;
    }

    public Integer validateAndFixDurationEnhanced(Integer duration) {
        if (duration == null) return 180;
        if (duration < 0) return 180;
        if (duration == 0) return 180;
        if (duration > 100000) {
            int fixed = duration / 1000;
            return Math.min(fixed, 1800);
        }
        if (duration > 1800) return 1800;
        return duration;
    }

    @Transactional
    public void recordPlay(Long userId, Long songId) {
        Song song = songRepository.findById(songId).orElse(null);
        if (song != null) {
            song.setTotalPlayCount(song.getTotalPlayCount() + 1);
            songRepository.save(song);
        }
        PlayRecord record = new PlayRecord();
        record.setUserId(userId);
        record.setSongId(songId);
        record.setPlayTime(new Date());
        playRecordRepository.save(record);
    }

    @Transactional
    public boolean toggleLike(Long userId, Long songId) {
        boolean alreadyLiked = likeRepository.existsByUserIdAndSongId(userId, songId);
        if (alreadyLiked) {
            likeRepository.deleteByUserIdAndSongId(userId, songId);
            Song song = songRepository.findById(songId).orElse(null);
            if (song != null && song.getTotalLikeCount() > 0) {
                song.setTotalLikeCount(song.getTotalLikeCount() - 1);
                songRepository.save(song);
            }
            return false;
        } else {
            Like like = new Like();
            like.setUserId(userId);
            like.setSongId(songId);
            likeRepository.save(like);
            Song song = songRepository.findById(songId).orElse(null);
            if (song != null) {
                song.setTotalLikeCount(song.getTotalLikeCount() + 1);
                songRepository.save(song);
            }
            return true;
        }
    }

    public List<Song> searchSongs(String keyword, int limit) {
        Pageable pageable = PageRequest.of(0, limit);
        return songRepository.searchSongs(keyword, pageable);
    }

    public Song getSongDetail(Long songId) {
        return songRepository.findById(songId).orElse(null);
    }

    public List<Song> getUserLikedSongs(Long userId) {
        List<Like> likes = likeRepository.findByUserId(userId);
        List<Long> songIds = likes.stream().map(Like::getSongId).collect(Collectors.toList());
        return songRepository.findAllById(songIds);
    }

    public Map<String, Object> getUserStats(Long userId) {
        Map<String, Object> stats = new HashMap<>();
        Long likedCount = likeRepository.countByUserId(userId);
        stats.put("likedCount", likedCount != null ? likedCount : 0);
        Long totalPlayCount = playRecordRepository.countByUserId(userId);
        stats.put("totalPlayCount", totalPlayCount != null ? totalPlayCount : 0);
        stats.put("playlistCount", 0);
        stats.put("followers", 0);
        return stats;
    }

    public RecommendPageDTO getRecommendPageData(Long userId, Integer limit, Integer offset, Boolean random) {
        RecommendPageDTO result = new RecommendPageDTO();
        int songLimit = (limit != null && limit > 0) ? limit : 10;
        int songOffset = (offset != null && offset >= 0) ? offset : 0;
        boolean isRandom = (random != null) ? random : true;

        if (isRandom) {
            Pageable largePage = PageRequest.of(0, 50, Sort.by(Sort.Direction.DESC, "totalPlayCount"));
            Page<Song> songPage = songRepository.findByIsActiveTrueOrderByTotalPlayCountDesc(largePage);
            List<Song> allSongs = songPage.getContent();
            List<Song> selectedSongs = getRandomSongsWithOffset(allSongs, songLimit, songOffset);
            result.setHotSongs(convertToRecommendSongs(selectedSongs, userId));
        } else {
            Pageable pageable = PageRequest.of(0, songLimit, Sort.by(Sort.Direction.DESC, "totalPlayCount"));
            Page<Song> songPage = songRepository.findByIsActiveTrueOrderByTotalPlayCountDesc(pageable);
            List<Song> hotSongs = songPage.getContent();
            result.setHotSongs(convertToRecommendSongs(hotSongs, userId));
        }

        Pageable newSongsPage = PageRequest.of(0, 6, Sort.by(Sort.Direction.DESC, "uploadTime"));
        Page<Song> songPage = songRepository.findByIsActiveTrueOrderByUploadTimeDesc(newSongsPage);
        List<Song> newSongs = songPage.getContent();
        result.setNewReleases(convertToNewReleases(newSongs));

        result.setFeaturedPlaylists(getFeaturedPlaylists());
        result.setRecommendedUsers(getRecommendedUsers(userId));
        result.setCommunityPosts(getCommunityPosts());
        return result;
    }

    public RecommendPageDTO getRecommendPageData(Long userId) {
        return getRecommendPageData(userId, 10, 0, true);
    }

    private List<Song> getRandomSongsWithOffset(List<Song> songs, int limit, int offset) {
        if (songs.isEmpty()) return songs;
        long seed = System.currentTimeMillis() / (1000 * 60) + offset;
        Random random = new Random(seed);
        List<Song> shuffled = new ArrayList<>(songs);
        Collections.shuffle(shuffled, random);
        int endIndex = Math.min(limit, shuffled.size());
        return shuffled.subList(0, endIndex);
    }

    private List<RecommendSongDTO> convertToRecommendSongs(List<Song> songs, Long userId) {
        List<RecommendSongDTO> result = new ArrayList<>();
        for (Song song : songs) {
            if (song == null) continue;
            RecommendSongDTO dto = new RecommendSongDTO();
            dto.setId(song.getId());
            dto.setName(song.getSongName());
            dto.setArtist(song.getArtist());
            dto.setCoverUrl(song.getCoverUrl() != null ? song.getCoverUrl() : getDefaultCoverUrl(song.getArtist()));
            dto.setAudioUrl(song.getAudioUrl());
            Integer durationSeconds = validateAndFixDurationEnhanced(song.getDuration());
            dto.setDuration(durationSeconds);
            dto.setPlayCount(song.getTotalPlayCount());
            dto.setLikeCount(song.getTotalLikeCount());
            if (userId != null) {
                dto.setLiked(likeRepository.existsByUserIdAndSongId(userId, song.getId()));
            } else {
                dto.setLiked(false);
            }
            result.add(dto);
        }
        return result;
    }

    private List<NewReleaseDTO> convertToNewReleases(List<Song> songs) {
        List<NewReleaseDTO> result = new ArrayList<>();
        for (Song song : songs) {
            if (song == null) continue;
            NewReleaseDTO dto = new NewReleaseDTO();
            dto.setId(song.getId());
            dto.setName(song.getSongName());
            dto.setCategory("专辑");
            dto.setPrice(0.0);
            dto.setImage(song.getCoverUrl() != null ? song.getCoverUrl() : getDefaultCoverUrl(song.getArtist()));
            dto.setAudioUrl(song.getAudioUrl());
            dto.setBadge("new");
            Integer durationSeconds = validateAndFixDurationEnhanced(song.getDuration());
            dto.setDuration(durationSeconds);
            dto.setDurationFormatted(formatDuration(durationSeconds));
            result.add(dto);
        }
        return result;
    }

    private List<PlaylistDTO> getFeaturedPlaylists() {
        return new ArrayList<>();
    }

    private List<UserDTO> getRecommendedUsers(Long currentUserId) {
        List<UserDTO> users = new ArrayList<>();
        Pageable pageable = PageRequest.of(0, 6);
        List<User> userList = userRepository.findAll(pageable).getContent();
        for (User user : userList) {
            if (user == null) continue;
            UserDTO dto = new UserDTO();
            dto.setId(user.getId());
            dto.setName(user.getUsername());
            dto.setFollowers(1000L);
            dto.setLikes(500L);
            dto.setFollowed(false);
            users.add(dto);
        }
        return users;
    }

    private List<CommunityPostDTO> getCommunityPosts() {
        return new ArrayList<>();
    }

    public RankPageDTO getRankData(String category, int limit) {
        return getRankData(category, limit, null);
    }

    public RankPageDTO getRankData(String category, int limit, Long userId) {
        try {
            RankPageDTO result = new RankPageDTO();
            result.setCategory(category);
            Pageable pageable = PageRequest.of(0, limit);
            List<Song> songs;
            if ("hot".equals(category)) {
                songs = songRepository.findHotSongs(pageable);
            } else if ("new".equals(category)) {
                Page<Song> songPage = songRepository.findByIsActiveTrueOrderByUploadTimeDesc(pageable);
                songs = songPage.getContent();
            } else if ("rising".equals(category)) {
                songs = getRisingSongs(pageable);
            } else {
                songs = Collections.emptyList();
            }
            if (userId != null) {
                result.setSongs(convertToRankSongs(songs, userId));
            } else {
                result.setSongs(convertToRankSongs(songs));
            }
            result.setTotal(songs.size());
            return result;
        } catch (Exception e) {
            e.printStackTrace();
            RankPageDTO result = new RankPageDTO();
            result.setCategory(category);
            result.setSongs(Collections.emptyList());
            result.setTotal(0);
            return result;
        }
    }

    private List<Song> getRisingSongs(Pageable pageable) {
        try {
            Calendar calendar = Calendar.getInstance();
            calendar.add(Calendar.DAY_OF_YEAR, -7);
            Date weekAgo = calendar.getTime();
            List<Song> recentSongs = songRepository.findByUploadTimeAfterAndIsActiveTrue(weekAgo);
            recentSongs.sort((s1, s2) -> {
                double score1 = s1.getTotalPlayCount() * 0.6 + s1.getTotalLikeCount() * 0.4;
                double score2 = s2.getTotalPlayCount() * 0.6 + s2.getTotalLikeCount() * 0.4;
                return Double.compare(score2, score1);
            });
            int limit = pageable.getPageSize();
            if (recentSongs.size() > limit) return recentSongs.subList(0, limit);
            return recentSongs;
        } catch (Exception e) {
            e.printStackTrace();
            return Collections.emptyList();
        }
    }

    private List<RankSongDTO> convertToRankSongs(List<Song> songs) {
        List<RankSongDTO> result = new ArrayList<>();
        for (int i = 0; i < songs.size(); i++) {
            Song song = songs.get(i);
            if (song == null) continue;
            RankSongDTO dto = new RankSongDTO();
            dto.setId(song.getId());
            dto.setName(song.getSongName());
            dto.setArtist(song.getArtist());
            dto.setCoverUrl(song.getCoverUrl() != null ? song.getCoverUrl() : getDefaultCoverUrl(song.getArtist()));
            dto.setAudioUrl(song.getAudioUrl());
            Integer durationSeconds = validateAndFixDurationEnhanced(song.getDuration());
            dto.setDuration(durationSeconds);
            dto.setDurationSeconds(durationSeconds);
            dto.setRank(i + 1);
            dto.setPlayCount(song.getTotalPlayCount() != null ? song.getTotalPlayCount() : 0L);
            dto.setLikeCount(song.getTotalLikeCount() != null ? song.getTotalLikeCount() : 0L);
            long playCount = dto.getPlayCount();
            long likeCount = dto.getLikeCount();
            double playScore = Math.min(100, (playCount / 100.0));
            double likeScore = Math.min(100, (likeCount / 10.0));
            double hotValue = (playScore * 0.7) + (likeScore * 0.3);
            hotValue = Math.max(60, Math.min(100, hotValue));
            dto.setHotValue((int) Math.round(hotValue));
            dto.setLiked(null);
            result.add(dto);
        }
        return result;
    }

    private List<RankSongDTO> convertToRankSongs(List<Song> songs, Long userId) {
        List<RankSongDTO> result = convertToRankSongs(songs);
        if (userId != null) {
            try {
                List<Long> likedSongIds = likeRepository.findByUserId(userId).stream()
                        .map(Like::getSongId)
                        .collect(Collectors.toList());
                for (RankSongDTO dto : result) {
                    if (dto != null) {
                        dto.setLiked(likedSongIds.contains(dto.getId()));
                    }
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        return result;
    }

    public List<PlayRecord> getUserPlayHistory(Long userId, int limit) {
        Pageable pageable = PageRequest.of(0, limit, Sort.by(Sort.Direction.DESC, "playTime"));
        return playRecordRepository.findByUserIdOrderByPlayTimeDesc(userId).stream()
                .limit(limit)
                .collect(Collectors.toList());
    }

    public Long getUserLikeCount(Long userId) {
        return likeRepository.countByUserId(userId);
    }

    public boolean isSongLikedByUser(Long userId, Long songId) {
        return likeRepository.existsByUserIdAndSongId(userId, songId);
    }

    public List<Song> getSimilarSongs(Long songId, int limit) {
        Song targetSong = songRepository.findById(songId).orElse(null);
        if (targetSong == null || targetSong.getArtist() == null) {
            return Collections.emptyList();
        }
        try {
            Pageable pageable = PageRequest.of(0, limit);
            return songRepository.findByArtistContainingAndIsActiveTrue(targetSong.getArtist(), pageable)
                    .stream()
                    .filter(song -> song != null && !song.getId().equals(songId))
                    .collect(Collectors.toList());
        } catch (Exception e) {
            e.printStackTrace();
            return Collections.emptyList();
        }
    }

    @Transactional
    public void batchImportSongs(List<Song> songs) {
        for (Song song : songs) {
            if (song == null) continue;
            Song existingSong = songRepository.findByOssKey(song.getOssKey());
            if (existingSong == null) {
                songRepository.save(song);
            }
        }
    }

    public Map<String, Object> getSongStats() {
        Map<String, Object> stats = new HashMap<>();
        try {
            long totalSongs = songRepository.count();
            stats.put("totalSongs", totalSongs);
            long activeSongs = songRepository.findAll().stream()
                    .filter(song -> song != null && song.getIsActive() != null && song.getIsActive())
                    .count();
            stats.put("activeSongs", activeSongs);
            Long totalPlayCount = songRepository.findAll().stream()
                    .filter(Objects::nonNull)
                    .mapToLong(song -> song.getTotalPlayCount() != null ? song.getTotalPlayCount() : 0)
                    .sum();
            stats.put("totalPlayCount", totalPlayCount);
            Long totalLikeCount = songRepository.findAll().stream()
                    .filter(Objects::nonNull)
                    .mapToLong(song -> song.getTotalLikeCount() != null ? song.getTotalLikeCount() : 0)
                    .sum();
            stats.put("totalLikeCount", totalLikeCount);
            double avgPlayCount = totalSongs > 0 ? (double) totalPlayCount / totalSongs : 0;
            stats.put("avgPlayCount", String.format("%.2f", avgPlayCount));
            double avgLikeCount = totalSongs > 0 ? (double) totalLikeCount / totalSongs : 0;
            stats.put("avgLikeCount", String.format("%.2f", avgLikeCount));
        } catch (Exception e) {
            e.printStackTrace();
            stats.put("totalSongs", 0);
            stats.put("activeSongs", 0);
            stats.put("totalPlayCount", 0);
            stats.put("totalLikeCount", 0);
            stats.put("avgPlayCount", "0.00");
            stats.put("avgLikeCount", "0.00");
        }
        return stats;
    }

    @Transactional
    public boolean updateSongInfo(Long songId, String songName, String artist, String coverUrl) {
        Song song = songRepository.findById(songId).orElse(null);
        if (song == null) return false;
        boolean updated = false;
        if (songName != null && !songName.isEmpty() && !songName.equals(song.getSongName())) {
            song.setSongName(songName);
            updated = true;
        }
        if (artist != null && !artist.isEmpty() && !artist.equals(song.getArtist())) {
            song.setArtist(artist);
            updated = true;
        }
        if (coverUrl != null && !coverUrl.isEmpty() && !coverUrl.equals(song.getCoverUrl())) {
            song.setCoverUrl(coverUrl);
            updated = true;
        }
        if (updated) {
            songRepository.save(song);
        }
        return updated;
    }

    public List<Map<String, Object>> getTopArtists(int limit) {
        List<Map<String, Object>> result = new ArrayList<>();
        try {
            Pageable pageable = PageRequest.of(0, 1000);
            Page<Song> songPage = songRepository.findAll(pageable);
            List<Song> songs = songPage.getContent();
            Map<String, Long> artistStats = new HashMap<>();
            songs.forEach(song -> {
                if (song != null && song.getArtist() != null && song.getTotalPlayCount() != null) {
                    artistStats.put(song.getArtist(),
                            artistStats.getOrDefault(song.getArtist(), 0L) + song.getTotalPlayCount());
                }
            });
            result = artistStats.entrySet().stream()
                    .sorted((e1, e2) -> Long.compare(e2.getValue(), e1.getValue()))
                    .limit(limit)
                    .map(entry -> {
                        Map<String, Object> artistInfo = new HashMap<>();
                        artistInfo.put("name", entry.getKey());
                        artistInfo.put("playCount", entry.getValue());
                        long songCount = songs.stream()
                                .filter(song -> song != null && entry.getKey().equals(song.getArtist()))
                                .count();
                        artistInfo.put("songCount", songCount);
                        return artistInfo;
                    })
                    .collect(Collectors.toList());
        } catch (Exception e) {
            e.printStackTrace();
        }
        return result;
    }

    @Transactional
    public void incrementPlayCount(Long songId) {
        Song song = songRepository.findById(songId).orElse(null);
        if (song != null) {
            song.setTotalPlayCount(song.getTotalPlayCount() + 1);
            songRepository.save(song);
        }
    }

    @Transactional
    public void resetAllStats() {
        try {
            List<Song> allSongs = songRepository.findAll();
            for (Song song : allSongs) {
                if (song != null) {
                    song.setTotalPlayCount(0L);
                    song.setTotalLikeCount(0L);
                    songRepository.save(song);
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public List<Song> getRandomSongs(int limit) {
        try {
            return songRepository.findRandomSongs(limit);
        } catch (Exception e) {
            e.printStackTrace();
            Pageable pageable = PageRequest.of(0, limit, Sort.by(Sort.Direction.DESC, "uploadTime"));
            Page<Song> songPage = songRepository.findByIsActiveTrueOrderByUploadTimeDesc(pageable);
            return songPage.getContent();
        }
    }

    public List<Song> getAllActiveSongs(int page, int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "uploadTime"));
        Page<Song> songPage = songRepository.findByIsActiveTrueOrderByUploadTimeDesc(pageable);
        return songPage.getContent();
    }

    public List<Map<String, Object>> getRandomSongsWithLikeStatus(Long userId, int limit) {
        List<Song> randomSongs = getRandomSongs(limit);
        List<Long> likedSongIds;
        if (userId != null) {
            likedSongIds = likeRepository.findByUserId(userId).stream()
                    .map(Like::getSongId)
                    .collect(Collectors.toList());
        } else {
            likedSongIds = new ArrayList<>();
        }
        return randomSongs.stream().map(song -> {
            Map<String, Object> songMap = new HashMap<>();
            songMap.put("id", song.getId());
            songMap.put("songName", song.getSongName());
            songMap.put("name", song.getSongName());
            songMap.put("artist", song.getArtist());
            songMap.put("album", song.getAlbum());
            songMap.put("coverUrl", song.getCoverUrl());
            songMap.put("cover", song.getCoverUrl());
            songMap.put("duration", validateAndFixDurationEnhanced(song.getDuration()));
            songMap.put("audioUrl", song.getAudioUrl());
            songMap.put("totalPlayCount", song.getTotalPlayCount());
            songMap.put("totalLikeCount", song.getTotalLikeCount());
            songMap.put("isLiked", userId != null && likedSongIds.contains(song.getId()));
            return songMap;
        }).collect(Collectors.toList());
    }

    public List<Song> getAllActiveSongs() {
        return songRepository.findAllActiveSongs();
    }

    // ===================== 新增管理方法（仅上架/下架） =====================

    /**
     * 分页获取歌曲（管理端，支持关键词和状态筛选）
     */
    public Page<Song> getSongsForAdmin(String keyword, Boolean isActive, int page, int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        return songRepository.searchAdmin(keyword, isActive, pageable);
    }

    /**
     * 更新歌曲状态（上架/下架）
     */
    @Transactional
    public boolean updateSongStatus(Long songId, Boolean isActive) {
        Song song = songRepository.findById(songId).orElse(null);
        if (song == null) return false;
        song.setIsActive(isActive);
        songRepository.save(song);
        return true;
    }
}