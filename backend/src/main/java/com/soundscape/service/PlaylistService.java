package com.soundscape.service;

import com.soundscape.dto.*;
import com.soundscape.entry.*;
import com.soundscape.repository.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.text.SimpleDateFormat;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class PlaylistService {

    @Autowired
    private PlaylistRepository playlistRepository;

    @Autowired
    private PlaylistSongRepository playlistSongRepository;

    @Autowired
    private SongRepository songRepository;

    @Autowired
    private LikeRepository likeRepository;

    @Autowired
    private UserRepository userRepository;

    // 新增收藏相关 Repository
    @Autowired
    private UserFavoritePlaylistRepository favoriteRepository;

    private SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");

    /**
     * 创建歌单
     */
    @Transactional
    public PlaylistDTO createPlaylist(Long userId, CreatePlaylistRequest request) {
        Playlist playlist = new Playlist();
        playlist.setUserId(userId);
        playlist.setTitle(request.getTitle());
        playlist.setDescription(request.getDescription());
        playlist.setCoverUrl(request.getCoverUrl() != null ? request.getCoverUrl() : getDefaultCoverUrl());
        playlist.setTheme(request.getTheme() != null ? request.getTheme() : "default");
        playlist.setIsPublic(request.getIsPublic() != null ? request.getIsPublic() : true);
        playlist.setSongCount(0);
        playlist.setPlayCount(0);
        playlist.setLikeCount(0);
        playlist.setCreatedAt(new Date());
        playlist.setUpdatedAt(new Date());

        Playlist savedPlaylist = playlistRepository.save(playlist);
        return convertToBasicPlaylistDTO(savedPlaylist, userId);
    }

    /**
     * 获取歌单详情
     */
    public PlaylistDetailDTO getPlaylistDetail(Long playlistId, Long userId) {
        Playlist playlist = playlistRepository.findById(playlistId)
                .orElseThrow(() -> new RuntimeException("歌单不存在"));

        if (!playlist.getIsPublic() && !playlist.getUserId().equals(userId)) {
            throw new RuntimeException("无权访问此歌单");
        }

        List<PlaylistSong> playlistSongs = playlistSongRepository.findByPlaylistIdOrderByOrderNumAsc(playlistId);
        List<Long> songIds = playlistSongs.stream()
                .map(PlaylistSong::getSongId)
                .collect(Collectors.toList());

        List<Song> songs = songRepository.findAllById(songIds);
        Map<Long, Song> songMap = songs.stream()
                .collect(Collectors.toMap(Song::getId, song -> song));

        List<PlaylistSongDTO> songDTOs = playlistSongs.stream()
                .map(ps -> convertToPlaylistSongDTO(ps, songMap.get(ps.getSongId()), userId))
                .filter(Objects::nonNull)
                .collect(Collectors.toList());

        String totalDuration = calculateTotalDuration(songs);

        PlaylistDetailDTO detailDTO = convertToPlaylistDetailDTO(playlist, userId, totalDuration);
        detailDTO.setSongs(songDTOs);
        return detailDTO;
    }

    /**
     * 获取我的歌单列表
     */
    public List<PlaylistDTO> getMyPlaylists(Long userId) {
        List<Playlist> playlists = playlistRepository.findByUserId(userId);
        return enrichWithDuration(playlists, userId);
    }

    /**
     * 获取公开歌单列表
     */
    public List<PlaylistDTO> getPublicPlaylists(Long userId, int limit) {
        Pageable pageable = PageRequest.of(0, limit, Sort.by(Sort.Direction.DESC, "playCount"));
        Page<Playlist> playlists = playlistRepository.findByIsPublicTrueOrderByPlayCountDesc(pageable);
        return enrichWithDuration(playlists.getContent(), userId);
    }

    /**
     * 获取推荐歌单（热门）
     */
    public List<PlaylistDTO> getRecommendedPlaylists(Long userId, int limit) {
        return getPublicPlaylists(userId, limit);
    }

    /**
     * 获取最新歌单
     */
    public List<PlaylistDTO> getNewPlaylists(Long userId, int limit) {
        Pageable pageable = PageRequest.of(0, limit, Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<Playlist> playlists = playlistRepository.findByIsPublicTrueOrderByCreatedAtDesc(pageable);

        return playlists.stream()
                .map(playlist -> {
                    PlaylistDTO dto = convertToBasicPlaylistDTO(playlist, userId);
                    String duration = calculatePlaylistDuration(playlist.getId());
                    dto.setDuration(duration);
                    return dto;
                })
                .collect(Collectors.toList());
    }

    /**
     * 搜索歌单
     */
    public PlaylistSearchResultDTO searchPlaylists(String keyword, Long userId, int page, int size) {
        Pageable pageable = PageRequest.of(page, size);
        Page<Playlist> playlistPage = playlistRepository.searchPlaylists(keyword, pageable);

        List<PlaylistDTO> playlistDTOs = playlistPage.getContent().stream()
                .map(playlist -> {
                    PlaylistDTO dto = convertToBasicPlaylistDTO(playlist, userId);
                    String duration = calculatePlaylistDuration(playlist.getId());
                    dto.setDuration(duration);
                    return dto;
                })
                .collect(Collectors.toList());

        PlaylistSearchResultDTO result = new PlaylistSearchResultDTO();
        result.setPlaylists(playlistDTOs);
        result.setTotal((int) playlistPage.getTotalElements());
        result.setPage(page);
        result.setSize(size);
        return result;
    }

    /**
     * 向歌单添加歌曲
     */
    @Transactional
    public void addSongToPlaylist(Long playlistId, Long songId, Long userId) {
        Playlist playlist = playlistRepository.findById(playlistId)
                .orElseThrow(() -> new RuntimeException("歌单不存在"));

        if (!playlist.getUserId().equals(userId)) {
            throw new RuntimeException("无权修改此歌单");
        }

        if (playlistSongRepository.existsByPlaylistIdAndSongId(playlistId, songId)) {
            throw new RuntimeException("歌曲已在歌单中");
        }

        Song song = songRepository.findById(songId)
                .orElseThrow(() -> new RuntimeException("歌曲不存在"));

        Integer maxOrderNum = playlistSongRepository.findMaxOrderNumByPlaylistId(playlistId);
        if (maxOrderNum == null) maxOrderNum = -1;

        PlaylistSong playlistSong = new PlaylistSong(playlistId, songId);
        playlistSong.setOrderNum(maxOrderNum + 1);

        playlistSongRepository.save(playlistSong);

        long songCount = playlistSongRepository.countByPlaylistId(playlistId);
        playlist.setSongCount((int) songCount);
        playlist.setUpdatedAt(new Date());
        playlistRepository.save(playlist);
    }

    /**
     * 从歌单移除歌曲
     */
    @Transactional
    public void removeSongFromPlaylist(Long playlistId, Long songId, Long userId) {
        Playlist playlist = playlistRepository.findById(playlistId)
                .orElseThrow(() -> new RuntimeException("歌单不存在"));

        if (!playlist.getUserId().equals(userId)) {
            throw new RuntimeException("无权修改此歌单");
        }

        if (!playlistSongRepository.existsByPlaylistIdAndSongId(playlistId, songId)) {
            throw new RuntimeException("歌曲不在歌单中");
        }

        playlistSongRepository.deleteByPlaylistIdAndSongId(playlistId, songId);

        long songCount = playlistSongRepository.countByPlaylistId(playlistId);
        playlist.setSongCount((int) songCount);
        playlist.setUpdatedAt(new Date());
        playlistRepository.save(playlist);
    }

    /**
     * 批量添加歌曲到歌单
     */
    @Transactional
    public void addSongsToPlaylist(Long playlistId, List<Long> songIds, Long userId) {
        Playlist playlist = playlistRepository.findById(playlistId)
                .orElseThrow(() -> new RuntimeException("歌单不存在"));

        if (!playlist.getUserId().equals(userId)) {
            throw new RuntimeException("无权修改此歌单");
        }

        Integer maxOrderNum = playlistSongRepository.findMaxOrderNumByPlaylistId(playlistId);
        if (maxOrderNum == null) maxOrderNum = -1;

        List<PlaylistSong> playlistSongs = new ArrayList<>();
        Date now = new Date();
        int currentOrder = maxOrderNum + 1;

        for (Long songId : songIds) {
            if (!playlistSongRepository.existsByPlaylistIdAndSongId(playlistId, songId)) {
                PlaylistSong playlistSong = new PlaylistSong(playlistId, songId);
                playlistSong.setOrderNum(currentOrder++);
                playlistSong.setAddedTime(now);
                playlistSongs.add(playlistSong);
            }
        }

        if (!playlistSongs.isEmpty()) {
            playlistSongRepository.saveAll(playlistSongs);
            long songCount = playlistSongRepository.countByPlaylistId(playlistId);
            playlist.setSongCount((int) songCount);
            playlist.setUpdatedAt(now);
            playlistRepository.save(playlist);
        }
    }

    /**
     * 更新歌单信息
     */
    @Transactional
    public PlaylistDTO updatePlaylist(Long playlistId, UpdatePlaylistRequest request, Long userId) {
        Playlist playlist = playlistRepository.findById(playlistId)
                .orElseThrow(() -> new RuntimeException("歌单不存在"));

        if (!playlist.getUserId().equals(userId)) {
            throw new RuntimeException("无权修改此歌单");
        }

        if (request.getTitle() != null) playlist.setTitle(request.getTitle());
        if (request.getDescription() != null) playlist.setDescription(request.getDescription());
        if (request.getCoverUrl() != null) playlist.setCoverUrl(request.getCoverUrl());
        if (request.getTheme() != null) playlist.setTheme(request.getTheme());
        if (request.getIsPublic() != null) playlist.setIsPublic(request.getIsPublic());

        playlist.setUpdatedAt(new Date());
        playlistRepository.save(playlist);

        PlaylistDTO dto = convertToBasicPlaylistDTO(playlist, userId);
        String duration = calculatePlaylistDuration(playlistId);
        dto.setDuration(duration);
        return dto;
    }

    /**
     * 删除歌单
     */
    @Transactional
    public void deletePlaylist(Long playlistId, Long userId) {
        Playlist playlist = playlistRepository.findById(playlistId)
                .orElseThrow(() -> new RuntimeException("歌单不存在"));

        if (!playlist.getUserId().equals(userId)) {
            throw new RuntimeException("无权删除此歌单");
        }

        List<PlaylistSong> playlistSongs = playlistSongRepository.findByPlaylistIdOrderByOrderNumAsc(playlistId);
        List<Long> songIds = playlistSongs.stream()
                .map(PlaylistSong::getSongId)
                .collect(Collectors.toList());

        if (!songIds.isEmpty()) {
            playlistSongRepository.deleteByPlaylistIdAndSongIds(playlistId, songIds);
        }

        playlistRepository.delete(playlist);
    }

    /**
     * 记录歌单播放次数
     */
    @Transactional
    public void recordPlaylistPlay(Long playlistId) {
        playlistRepository.findById(playlistId).ifPresent(playlist -> {
            playlist.setPlayCount(playlist.getPlayCount() + 1);
            playlistRepository.save(playlist);
        });
    }

    /**
     * 重新排序歌单歌曲
     */
    @Transactional
    public void reorderSongs(Long playlistId, Map<Long, Integer> songOrders, Long userId) {
        Playlist playlist = playlistRepository.findById(playlistId)
                .orElseThrow(() -> new RuntimeException("歌单不存在"));

        if (!playlist.getUserId().equals(userId)) {
            throw new RuntimeException("无权修改此歌单");
        }

        for (Map.Entry<Long, Integer> entry : songOrders.entrySet()) {
            Long songId = entry.getKey();
            Integer orderNum = entry.getValue();

            PlaylistSong playlistSong = playlistSongRepository.findByPlaylistIdAndSongId(playlistId, songId)
                    .orElseThrow(() -> new RuntimeException("歌曲不在歌单中: " + songId));

            playlistSong.setOrderNum(orderNum);
            playlistSongRepository.save(playlistSong);
        }

        playlist.setUpdatedAt(new Date());
        playlistRepository.save(playlist);
    }

    // ================== 新增歌单收藏相关方法 ==================

    /**
     * 切换歌单收藏状态
     * @return true 表示已收藏，false 表示取消收藏
     */
    @Transactional
    public boolean toggleLike(Long userId, Long playlistId) {
        Playlist playlist = playlistRepository.findById(playlistId)
                .orElseThrow(() -> new RuntimeException("歌单不存在"));

        boolean exists = favoriteRepository.existsByUserIdAndPlaylistId(userId, playlistId);
        if (exists) {
            // 取消收藏
            favoriteRepository.deleteByUserIdAndPlaylistId(userId, playlistId);
            playlist.setLikeCount(playlist.getLikeCount() - 1);
            playlistRepository.save(playlist);
            return false;
        } else {
            // 收藏
            UserFavoritePlaylist favorite = new UserFavoritePlaylist();
            favorite.setUserId(userId);
            favorite.setPlaylistId(playlistId);
            favoriteRepository.save(favorite);
            playlist.setLikeCount(playlist.getLikeCount() + 1);
            playlistRepository.save(playlist);
            return true;
        }
    }

    /**
     * 获取用户收藏的歌单列表
     */
    public List<PlaylistDTO> getUserFavorites(Long userId) {
        List<Long> playlistIds = favoriteRepository.findPlaylistIdsByUserId(userId);
        if (playlistIds.isEmpty()) {
            return Collections.emptyList();
        }
        List<Playlist> playlists = playlistRepository.findAllById(playlistIds);
        return playlists.stream()
                .map(playlist -> convertToBasicPlaylistDTO(playlist, userId))
                .collect(Collectors.toList());
    }

    // ================== 原有私有方法 ==================

    /**
     * 批量计算歌单时长（一次查关联 + 一次查歌曲，替代逐歌单 N 次查询）
     */
    private List<PlaylistDTO> enrichWithDuration(List<Playlist> playlists, Long userId) {
        if (playlists == null || playlists.isEmpty()) {
            return new ArrayList<>();
        }
        List<Long> playlistIds = playlists.stream().map(Playlist::getId).collect(Collectors.toList());

        // 批量查歌单-歌曲关联
        List<PlaylistSong> allPlaylistSongs = playlistSongRepository.findByPlaylistIdInOrderByOrderNumAsc(playlistIds);
        Map<Long, List<PlaylistSong>> songsByPlaylist = allPlaylistSongs.stream()
                .collect(Collectors.groupingBy(PlaylistSong::getPlaylistId));

        // 批量查歌曲
        List<Long> songIds = allPlaylistSongs.stream()
                .map(PlaylistSong::getSongId)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
        Map<Long, Song> songMap = songIds.isEmpty() ? new HashMap<>()
                : songRepository.findAllById(songIds).stream()
                        .collect(Collectors.toMap(Song::getId, s -> s));

        // 计算每个歌单时长
        Map<Long, String> durationMap = new HashMap<>();
        songsByPlaylist.forEach((pid, psList) -> {
            List<Song> songs = psList.stream()
                    .map(ps -> songMap.get(ps.getSongId()))
                    .filter(Objects::nonNull)
                    .collect(Collectors.toList());
            durationMap.put(pid, calculateTotalDuration(songs));
        });

        return playlists.stream().map(playlist -> {
            PlaylistDTO dto = convertToBasicPlaylistDTO(playlist, userId);
            dto.setDuration(durationMap.getOrDefault(playlist.getId(), "0:00"));
            return dto;
        }).collect(Collectors.toList());
    }

    private String calculatePlaylistDuration(Long playlistId) {
        List<PlaylistSong> playlistSongs = playlistSongRepository.findByPlaylistIdOrderByOrderNumAsc(playlistId);
        if (playlistSongs.isEmpty()) return "0:00";
        List<Long> songIds = playlistSongs.stream()
                .map(PlaylistSong::getSongId)
                .collect(Collectors.toList());
        List<Song> songs = songRepository.findAllById(songIds);
        return calculateTotalDuration(songs);
    }

    private String calculateTotalDuration(List<Song> songs) {
        if (songs == null || songs.isEmpty()) return "0:00";
        int totalSeconds = songs.stream()
                .filter(song -> song.getDuration() != null)
                .mapToInt(Song::getDuration)
                .sum();
        int hours = totalSeconds / 3600;
        int minutes = (totalSeconds % 3600) / 60;
        int seconds = totalSeconds % 60;
        if (hours > 0) {
            return String.format("%d:%02d:%02d", hours, minutes, seconds);
        } else {
            return String.format("%d:%02d", minutes, seconds);
        }
    }

    /**
     * 转换Playlist为基本PlaylistDTO，包含liked状态
     */
    private PlaylistDTO convertToBasicPlaylistDTO(Playlist playlist, Long currentUserId) {
        PlaylistDTO dto = new PlaylistDTO();
        dto.setId(playlist.getId());
        dto.setTitle(playlist.getTitle());
        dto.setDescription(playlist.getDescription());
        dto.setCoverUrl(playlist.getCoverUrl());
        dto.setTheme(playlist.getTheme());
        dto.setSongCount(playlist.getSongCount());
        dto.setPlayCount(playlist.getPlayCount());

        // 判断当前用户是否已收藏该歌单
        boolean liked = currentUserId != null &&
                favoriteRepository.existsByUserIdAndPlaylistId(currentUserId, playlist.getId());
        dto.setLiked(liked);

        return dto;
    }

    private PlaylistDetailDTO convertToPlaylistDetailDTO(Playlist playlist, Long currentUserId, String totalDuration) {
        PlaylistDetailDTO dto = new PlaylistDetailDTO();
        dto.setId(playlist.getId());
        dto.setTitle(playlist.getTitle());
        dto.setDescription(playlist.getDescription());
        dto.setCoverUrl(playlist.getCoverUrl());
        dto.setTheme(playlist.getTheme());
        dto.setSongCount(playlist.getSongCount());
        dto.setPlayCount(playlist.getPlayCount());
        dto.setLiked(currentUserId != null &&
                favoriteRepository.existsByUserIdAndPlaylistId(currentUserId, playlist.getId()));
        dto.setDuration(totalDuration);

        dto.setUserId(playlist.getUserId());
        dto.setIsPublic(playlist.getIsPublic());
        dto.setLikeCount(playlist.getLikeCount());
        dto.setCreatedAt(dateFormat.format(playlist.getCreatedAt()));

        if (playlist.getUserId() != null) {
            userRepository.findById(playlist.getUserId()).ifPresent(user -> {
                dto.setCreatorName(user.getUsername());
            });
        }
        return dto;
    }

    private PlaylistSongDTO convertToPlaylistSongDTO(PlaylistSong playlistSong, Song song, Long currentUserId) {
        if (song == null) return null;
        PlaylistSongDTO dto = new PlaylistSongDTO();
        dto.setId(playlistSong.getId());
        dto.setSongId(song.getId());
        dto.setSongName(song.getSongName());
        dto.setArtist(song.getArtist());
        dto.setAlbum(song.getAlbum());
        dto.setCoverUrl(song.getCoverUrl());
        dto.setAudioUrl(song.getAudioUrl());
        dto.setDuration(song.getDuration());
        dto.setFormattedDuration(formatDuration(song.getDuration()));
        dto.setOrderNum(playlistSong.getOrderNum());

        if (currentUserId != null) {
            boolean liked = likeRepository.existsByUserIdAndSongId(currentUserId, song.getId());
            dto.setIsLiked(liked);
        } else {
            dto.setIsLiked(false);
        }
        return dto;
    }

    private String getDefaultCoverUrl() {
        int randomId = (int) (Math.random() * 100) + 11;
        return "https://picsum.photos/400/400?random=" + randomId;
    }

    private String formatDuration(Integer seconds) {
        if (seconds == null) return "3:30";
        int minutes = seconds / 60;
        int secs = seconds % 60;
        return String.format("%d:%02d", minutes, secs);
    }

    /**
     * 获取用户的歌单统计
     */
    public Map<String, Object> getUserPlaylistStats(Long userId) {
        Map<String, Object> stats = new HashMap<>();
        long totalPlaylists = playlistRepository.countByUserId(userId);
        stats.put("totalPlaylists", totalPlaylists);
        List<Playlist> publicPlaylists = playlistRepository.findByUserIdAndIsPublic(userId, true);
        stats.put("publicPlaylists", publicPlaylists.size());
        List<Playlist> privatePlaylists = playlistRepository.findByUserIdAndIsPublic(userId, false);
        stats.put("privatePlaylists", privatePlaylists.size());

        List<Playlist> allPlaylists = playlistRepository.findByUserId(userId);
        int totalSongs = allPlaylists.stream()
                .mapToInt(Playlist::getSongCount)
                .sum();
        stats.put("totalSongs", totalSongs);
        return stats;
    }
}