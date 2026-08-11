// UploadRepository.java
package com.itheima.soundscape1.repository;

import com.itheima.soundscape1.entry.Upload;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface UploadRepository extends JpaRepository<Upload, Integer> {

    // 根据状态查询
    Page<Upload> findByStatus(String status, Pageable pageable);

    // 根据用户ID查询
    List<Upload> findByUseridOrderByUploadtimeDesc(Integer userid);

    // 统计不同状态的记录数
    @Query("SELECT u.status, COUNT(u) FROM Upload u GROUP BY u.status")
    List<Object[]> countByStatus();

    // 查询用户的上传记录
    Page<Upload> findByUseridAndStatus(Integer userid, String status, Pageable pageable);

    // 根据用户类型查询
    List<Upload> findByUsertypeAndStatus(String usertype, String status);

    // 统计指定状态的记录数 ✅ 新增方法
    long countByStatus(String status);
}