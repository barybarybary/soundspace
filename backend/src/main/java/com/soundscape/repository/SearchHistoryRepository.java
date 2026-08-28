package com.soundscape.repository;

import com.soundscape.entry.SearchHistory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Date;
import java.util.List;

@Repository
public interface SearchHistoryRepository extends JpaRepository<SearchHistory, Long> {
    List<SearchHistory> findByUserIdOrderBySearchTimeDesc(Long userId);
    SearchHistory findByUserIdAndKeyword(Long userId, String keyword);
    void deleteByUserId(Long userId);
    int deleteBySearchTimeBefore(Date date);
}