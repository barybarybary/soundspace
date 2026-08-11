package com.itheima.soundscape1.repository;

import com.itheima.soundscape1.entry.Topic;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Repository
public interface TopicRepository extends JpaRepository<Topic, Long>, JpaSpecificationExecutor<Topic> {

    // 查找正常状态的话题
    List<Topic> findByStatus(Integer status);
    Page<Topic> findByStatus(Integer status, Pageable pageable);

    // 查找热门话题
    List<Topic> findByStatusAndIsHot(Integer status, Boolean isHot);
    Page<Topic> findByStatusAndIsHot(Integer status, Boolean isHot, Pageable pageable);

    // 查找最新话题
    List<Topic> findByStatusAndIsNew(Integer status, Boolean isNew);
    Page<Topic> findByStatusAndIsNew(Integer status, Boolean isNew, Pageable pageable);

    // 根据标题搜索
    List<Topic> findByTitleContainingAndStatus(String title, Integer status);
    Page<Topic> findByTitleContainingAndStatus(String title, Integer status, Pageable pageable);

    // 根据标签搜索
    @Query("SELECT t FROM Topic t WHERE t.status = :status AND t.tags LIKE %:tag%")
    List<Topic> findByTagAndStatus(@Param("tag") String tag, @Param("status") Integer status);

    @Query("SELECT t FROM Topic t WHERE t.status = :status AND t.tags LIKE %:tag%")
    Page<Topic> findByTagAndStatus(@Param("tag") String tag, @Param("status") Integer status, Pageable pageable);

    // 更新浏览数
    @Modifying
    @Transactional
    @Query("UPDATE Topic t SET t.viewCount = t.viewCount + 1 WHERE t.id = :topicId")
    void incrementViewCount(@Param("topicId") Long topicId);

    // 更新讨论数
    @Modifying
    @Transactional
    @Query("UPDATE Topic t SET t.discussionCount = t.discussionCount + 1 WHERE t.id = :topicId")
    void incrementDiscussionCount(@Param("topicId") Long topicId);

    // 根据创建时间倒序排列
    Page<Topic> findByStatusOrderByCreatedTimeDesc(Integer status, Pageable pageable);
}