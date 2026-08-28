package com.soundscape.repository;

import com.soundscape.entry.Contract;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ContractRepository extends JpaRepository<Contract, Long> {

    Page<Contract> findByStatus(String status, Pageable pageable);

    // 新增：根据音乐人ID查询所有合同，按创建时间降序排列
    List<Contract> findByMusicianIdOrderByCreatedTimeDesc(Long musicianId);
}