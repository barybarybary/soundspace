package com.itheima.soundscape1.service;

import com.itheima.soundscape1.entry.Contract;
import com.itheima.soundscape1.entry.Musician;
import com.itheima.soundscape1.repository.ContractRepository;
import com.itheima.soundscape1.repository.MusicianRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ContractService {

    private final ContractRepository contractRepository;
    private final MusicianRepository musicianRepository;

    /**
     * 分页查询合同列表，并填充音乐人名称
     */
    public Page<Map<String, Object>> getContractList(String status, Integer page, Integer size) {
        Pageable pageable = PageRequest.of(page - 1, size, Sort.by(Sort.Direction.DESC, "createdTime"));
        Page<Contract> contractPage;
        if (status != null && !status.isEmpty()) {
            contractPage = contractRepository.findByStatus(status, pageable);
        } else {
            contractPage = contractRepository.findAll(pageable);
        }

        return contractPage.map(contract -> {
            Map<String, Object> map = new HashMap<>();
            map.put("id", contract.getId());
            map.put("musicianId", contract.getMusicianId());
            // 获取音乐人名称
            Optional<Musician> musicianOpt = musicianRepository.findById(contract.getMusicianId());
            map.put("musicianName", musicianOpt.map(Musician::getName).orElse("未知音乐人"));
            map.put("partner", contract.getPartner());
            map.put("startDate", contract.getStartDate().toString());
            map.put("endDate", contract.getEndDate().toString());
            map.put("fee", contract.getFee());
            map.put("status", contract.getStatus());
            return map;
        });
    }

    /**
     * 新增：根据音乐人ID查询合同信息
     */
    public List<Map<String, Object>> getContractsByMusician(Long musicianId) {
        List<Contract> contracts = contractRepository.findByMusicianIdOrderByCreatedTimeDesc(musicianId);
        return contracts.stream().map(contract -> {
            Map<String, Object> map = new HashMap<>();
            map.put("id", contract.getId());
            map.put("partner", contract.getPartner());
            map.put("startDate", contract.getStartDate().toString());
            map.put("endDate", contract.getEndDate().toString());
            map.put("fee", contract.getFee());
            map.put("status", contract.getStatus());
            return map;
        }).collect(Collectors.toList());
    }

    /**
     * 根据ID查询合同（供内部使用）
     */
    public Contract getContractById(Long id) {
        return contractRepository.findById(id).orElse(null);
    }

    /**
     * 添加合同
     */
    @Transactional
    public Contract addContract(Contract contract) {
        // 业务校验：音乐人是否存在、日期合法性等
        if (!musicianRepository.existsById(contract.getMusicianId())) {
            throw new RuntimeException("关联的音乐人不存在");
        }
        if (contract.getEndDate().isBefore(contract.getStartDate())) {
            throw new RuntimeException("结束日期不能早于开始日期");
        }
        return contractRepository.save(contract);
    }

    /**
     * 更新合同
     */
    @Transactional
    public Contract updateContract(Contract contract) {
        // 1. 先查询数据库中的现有合同
        Contract existingContract = contractRepository.findById(contract.getId())
                .orElseThrow(() -> new RuntimeException("合同不存在"));

        // 2. 仅复制允许修改的字段（忽略审计字段，如 createdTime、createdBy 等）
        existingContract.setMusicianId(contract.getMusicianId());
        existingContract.setPartner(contract.getPartner());
        existingContract.setStartDate(contract.getStartDate());
        existingContract.setEndDate(contract.getEndDate());
        existingContract.setFee(contract.getFee());
        existingContract.setStatus(contract.getStatus());

        // 3. 保存更新后的实体（审计字段 updatedTime 会在保存时自动更新）
        return contractRepository.save(existingContract);
    }

    /**
     * 删除合同
     */
    @Transactional
    public void deleteContract(Long id) {
        contractRepository.deleteById(id);
    }
}