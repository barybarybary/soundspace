package com.itheima.soundscape1.service;

import com.itheima.soundscape1.entry.Musician;
import com.itheima.soundscape1.entry.Follow;
import com.itheima.soundscape1.entry.Song;
import com.itheima.soundscape1.entry.User;
import com.itheima.soundscape1.repository.MusicianRepository;
import com.itheima.soundscape1.repository.FollowRepository;
import com.itheima.soundscape1.repository.SongRepository;
import com.itheima.soundscape1.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class MusicianService {
    private static final Logger logger = LoggerFactory.getLogger(MusicianService.class);

    private final MusicianRepository musicianRepository;
    private final FollowRepository followRepository;
    private final SongRepository songRepository;
    private final UserRepository userRepository;

    // ========== 兜底创建音乐人记录 ==========
    @Transactional
    public void ensureMusicianForUser(Long userId) {
        if (userId == null) return;
        User user = userRepository.findById(userId).orElse(null);
        if (user == null || !"musician".equals(user.getUserType())) return;

        if (musicianRepository.findByUserId(userId).isPresent()) return;

        try {
            Optional<Musician> platformMusician = musicianRepository.findByNameAndUserId(user.getUsername(), 0L);
            if (platformMusician.isPresent()) {
                Musician musician = platformMusician.get();
                musician.setUserId(userId);
                musician.setAvatar(user.getAvatarUrl());
                musicianRepository.save(musician);
                logger.info("兜底机制：合并平台音乐人，userId: {}", userId);
            } else {
                Musician musician = new Musician();
                musician.setUserId(userId);
                musician.setName(user.getUsername());
                musician.setAvatar(user.getAvatarUrl());
                musicianRepository.save(musician);
                logger.info("兜底机制：创建新音乐人，userId: {}", userId);
            }
        } catch (Exception e) {
            logger.error("兜底创建音乐人失败，userId: {}", userId, e);
        }
    }

    public Page<Musician> getMusicianList(String sortBy, Integer page, Integer size, Long userId) {
        Pageable pageable;
        if ("newest".equals(sortBy)) {
            pageable = PageRequest.of(page - 1, size, Sort.by(Sort.Direction.DESC, "created"));
        } else if ("alphabetical".equals(sortBy)) {
            pageable = PageRequest.of(page - 1, size, Sort.by(Sort.Direction.ASC, "name"));
        } else {
            pageable = PageRequest.of(page - 1, size, Sort.by(Sort.Direction.DESC, "fans"));
        }

        Page<Musician> musicianPage;
        if ("newest".equals(sortBy)) {
            musicianPage = musicianRepository.findAllOrderByCreatedDesc(pageable);
        } else if ("alphabetical".equals(sortBy)) {
            musicianPage = musicianRepository.findAllOrderByNameAsc(pageable);
        } else {
            musicianPage = musicianRepository.findAllOrderByFansDesc(pageable);
        }

        return musicianPage.map(musician -> processMusician(musician, userId));
    }

    public Musician getMusicianById(Long id, Long userId) {
        Optional<Musician> musicianOpt = musicianRepository.findById(id);
        if (musicianOpt.isPresent()) {
            return processMusician(musicianOpt.get(), userId);
        }
        return null;
    }

    public Musician getMusicianByName(String name, Long userId) {
        Musician musician = musicianRepository.findByName(name);
        if (musician != null) {
            return processMusician(musician, userId);
        }
        return null;
    }

    public List<Musician> getSimilarMusicians(Long musicianId, Long userId) {
        Musician currentMusician = getMusicianById(musicianId, userId);
        if (currentMusician == null) {
            return new ArrayList<>();
        }

        Page<Musician> allMusicians = musicianRepository.findAllOrderByFansDesc(PageRequest.of(0, 50));
        return allMusicians.stream()
                .filter(m -> !m.getId().equals(musicianId))
                .limit(6)
                .map(m -> processMusician(m, userId))
                .toList();
    }

    @Transactional
    public boolean toggleFollowMusician(Long musicianId, Long userId) {
        if (userId == null) return false;

        Follow existingFollow = followRepository.findByFollowerIdAndTargetIdAndTargetType(
                userId, musicianId, "musician");

        if (existingFollow != null) {
            followRepository.delete(existingFollow);
            updateMusicianFans(musicianId);
            return false;
        } else {
            Follow follow = new Follow();
            follow.setFollowerId(userId);
            follow.setTargetId(musicianId);
            follow.setTargetType("musician");
            followRepository.save(follow);
            updateMusicianFans(musicianId);
            return true;
        }
    }

    public boolean isFollowing(Long musicianId, Long userId) {
        if (userId == null) return false;
        return followRepository.existsByFollowerIdAndTargetIdAndTargetType(
                userId, musicianId, "musician");
    }

    public List<Song> getMusicianSongs(Long musicianId) {
        Musician musician = musicianRepository.findById(musicianId).orElse(null);
        if (musician != null) {
            return songRepository.findByArtist(musician.getName());
        }
        return new ArrayList<>();
    }

    public List<Song> getMusicianSongs(String musicianName) {
        return songRepository.findByArtist(musicianName);
    }

    public List<Song> getTopSongs(Long musicianId, int limit) {
        Musician musician = musicianRepository.findById(musicianId).orElse(null);
        if (musician != null) {
            List<Song> songs = songRepository.findByArtistOrderByPlayCount(musician.getName());
            return songs.stream().limit(limit).toList();
        }
        return new ArrayList<>();
    }

    public long getMusicianCount() {
        return musicianRepository.count();
    }

    public Page<Musician> searchMusicians(String keyword, Integer page, Integer size, Long userId) {
        Pageable pageable = PageRequest.of(page - 1, size);
        Page<Musician> musicianPage = musicianRepository.findByNameContaining(keyword, pageable);
        return musicianPage.map(musician -> processMusician(musician, userId));
    }

    @Transactional
    public void initMusiciansFromSongs() {
        List<String> artists = songRepository.findAllArtists();
        for (String artistName : artists) {
            if (artistName == null || artistName.trim().isEmpty()) continue;
            Musician existingMusician = musicianRepository.findByName(artistName);
            if (existingMusician == null) {
                Musician musician = new Musician();
                musician.setName(artistName);
                musician.setAvatar("https://source.unsplash.com/random/200x200/?portrait,singer");
                musician.setBio(artistName + "的音乐空间");
                musician.setUserId(0L);
                long songCount = songRepository.countByArtistAndIsActiveTrue(artistName);
                musician.setSongs((int) songCount);
                musicianRepository.save(musician);
            }
        }
    }

    // ==================== 简单音乐人列表 ====================
    public List<Map<String, Object>> getSimpleMusicianList() {
        List<Musician> musicians = musicianRepository.findAll();
        return musicians.stream()
                .map(m -> {
                    Map<String, Object> map = new HashMap<>();
                    map.put("id", m.getId());
                    map.put("name", m.getName());
                    return map;
                })
                .collect(Collectors.toList());
    }

    // ==================== 更新音乐人简介 ====================
    @Transactional
    public Musician updateMusicianProfile(Long musicianId, Long userId, String bio) {
        Musician musician = musicianRepository.findById(musicianId).orElse(null);
        if (musician == null || !musician.getUserId().equals(userId)) {
            return null;
        }
        musician.setBio(bio);
        musician.setUpdated(LocalDateTime.now());
        return musicianRepository.save(musician);
    }

    // ==================== 根据用户ID查找音乐人 ====================
    public Optional<Musician> findByUserId(Long userId) {
        return musicianRepository.findByUserId(userId);
    }

    // ==================== 辅助方法 ====================
    private Musician processMusician(Musician musician, Long userId) {
        Long followerCount = followRepository.countByTargetIdAndTargetType(
                musician.getId(), "musician");
        musician.setFans(followerCount);

        List<Song> songs = songRepository.findByArtist(musician.getName());
        musician.setSongs(songs.size());

        if ((musician.getAvatar() == null || musician.getAvatar().isEmpty())
                && musician.getUserId() != null && musician.getUserId() > 0) {
            userRepository.findById(musician.getUserId()).ifPresent(user -> {
                musician.setAvatar(user.getAvatarUrl());
            });
        }

        if (userId != null) {
            boolean isFollowing = followRepository.existsByFollowerIdAndTargetIdAndTargetType(
                    userId, musician.getId(), "musician");
            musician.setFollowing(isFollowing);
        }

        return musician;
    }

    private void updateMusicianFans(Long musicianId) {
        Musician musician = musicianRepository.findById(musicianId).orElse(null);
        if (musician != null) {
            Long followerCount = followRepository.countByTargetIdAndTargetType(
                    musicianId, "musician");
            musician.setFans(followerCount);
            musicianRepository.save(musician);
        }
    }
}