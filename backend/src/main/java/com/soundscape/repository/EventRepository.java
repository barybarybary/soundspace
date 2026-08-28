package com.soundscape.repository;

import com.soundscape.entry.Event;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface EventRepository extends JpaRepository<Event, Long>, JpaSpecificationExecutor<Event> {

    // 根据类型查找
    List<Event> findByTypeAndStatus(String type, String status);
    Page<Event> findByTypeAndStatus(String type, String status, Pageable pageable);

    // 根据城市查找
    List<Event> findByCityAndStatus(String city, String status);
    Page<Event> findByCityAndStatus(String city, String status, Pageable pageable);

    // 根据状态查找
    Page<Event> findByStatus(String status, Pageable pageable);

    // 查找热门活动（感兴趣人数多）
    @Query("SELECT e FROM Event e WHERE e.status = 'selling' ORDER BY e.interestedCount DESC")
    List<Event> findHotEvents();

    @Query("SELECT e FROM Event e WHERE e.status = 'selling' ORDER BY e.interestedCount DESC")
    Page<Event> findHotEvents(Pageable pageable);

    // 查找即将开始的活动
    @Query("SELECT e FROM Event e WHERE e.status = 'selling' AND e.date >= :startDate ORDER BY e.date ASC")
    List<Event> findUpcomingEvents(@Param("startDate") LocalDateTime startDate);

    @Query("SELECT e FROM Event e WHERE e.status = 'selling' AND e.date >= :startDate ORDER BY e.date ASC")
    Page<Event> findUpcomingEvents(@Param("startDate") LocalDateTime startDate, Pageable pageable);

    // 根据标题或艺人搜索
    @Query("SELECT e FROM Event e WHERE e.status = 'selling' AND (e.title LIKE %:keyword% OR e.artist LIKE %:keyword%)")
    List<Event> searchEvents(@Param("keyword") String keyword);

    @Query("SELECT e FROM Event e WHERE e.status = 'selling' AND (e.title LIKE %:keyword% OR e.artist LIKE %:keyword%)")
    Page<Event> searchEvents(@Param("keyword") String keyword, Pageable pageable);

    // 更新感兴趣人数
    @Modifying
    @Transactional
    @Query("UPDATE Event e SET e.interestedCount = e.interestedCount + :increment WHERE e.id = :eventId")
    void updateInterestedCount(@Param("eventId") Long eventId, @Param("increment") int increment);

    // 根据日期范围查找
    @Query("SELECT e FROM Event e WHERE e.status = 'selling' AND e.date BETWEEN :startDate AND :endDate")
    Page<Event> findByDateRange(@Param("startDate") LocalDateTime startDate,
                                @Param("endDate") LocalDateTime endDate,
                                Pageable pageable);

    // ============= 新增的随机查询方法 =============
    // 统一用"随机 id 偏移"替代 ORDER BY RAND()，避免大表全表排序

    // 随机查询指定数量的活动
    @Query(value = "SELECT * FROM event WHERE status = 'selling' AND id >= " +
            "(SELECT FLOOR(RAND() * (SELECT MAX(id) FROM event))) ORDER BY id LIMIT :limit", nativeQuery = true)
    List<Event> findRandomEvents(@Param("limit") int limit);

    // 随机查询指定数量的活动（带分页）
    @Query(value = "SELECT * FROM event WHERE status = 'selling' AND id >= " +
            "(SELECT FLOOR(RAND() * (SELECT MAX(id) FROM event))) ORDER BY id", nativeQuery = true)
    Page<Event> findRandomEvents(Pageable pageable);

    // 随机查询指定类型和数量的活动
    @Query(value = "SELECT * FROM event WHERE status = 'selling' AND type = :type AND id >= " +
            "(SELECT FLOOR(RAND() * (SELECT MAX(id) FROM event))) ORDER BY id LIMIT :limit", nativeQuery = true)
    List<Event> findRandomEventsByType(@Param("type") String type, @Param("limit") int limit);

    // 随机查询指定城市和数量的活动
    @Query(value = "SELECT * FROM event WHERE status = 'selling' AND city = :city AND id >= " +
            "(SELECT FLOOR(RAND() * (SELECT MAX(id) FROM event))) ORDER BY id LIMIT :limit", nativeQuery = true)
    List<Event> findRandomEventsByCity(@Param("city") String city, @Param("limit") int limit);

    // 随机查询排除特定ID的活动
    @Query(value = "SELECT * FROM event WHERE status = 'selling' AND id NOT IN :excludeIds AND id >= " +
            "(SELECT FLOOR(RAND() * (SELECT MAX(id) FROM event))) ORDER BY id LIMIT :limit", nativeQuery = true)
    List<Event> findRandomEventsExcluding(@Param("limit") int limit, @Param("excludeIds") List<Long> excludeIds);

    // 查找所有活动的随机子集（用于统计随机抽样）
    @Query(value = "SELECT * FROM event WHERE id >= " +
            "(SELECT FLOOR(RAND() * (SELECT MAX(id) FROM event))) ORDER BY id LIMIT :limit", nativeQuery = true)
    List<Event> findAllRandom(@Param("limit") int limit);
}