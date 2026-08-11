package com.itheima.soundscape1.controller;

import com.itheima.soundscape1.entry.Contract;
import com.itheima.soundscape1.service.ContractService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/contract")
public class ContractController {

    @Autowired
    private ContractService contractService;

    /**
     * 获取签约列表（分页）
     */
    @GetMapping("/list")
    public ResponseEntity<?> getContractList(
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer size) {
        try {
            Page<Map<String, Object>> contractPage = contractService.getContractList(status, page, size);

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "获取签约列表成功");
            response.put("data", contractPage.getContent());
            response.put("total", contractPage.getTotalElements());
            response.put("currentPage", page);
            response.put("pageSize", size);
            return new ResponseEntity<>(response, HttpStatus.OK);
        } catch (Exception e) {
            return createErrorResponse("获取签约列表失败: " + e.getMessage());
        }
    }

    /**
     * 新增：根据音乐人ID获取合同信息
     */
    @GetMapping("/musician/{musicianId}")
    public ResponseEntity<?> getContractsByMusician(@PathVariable Long musicianId) {
        try {
            List<Map<String, Object>> contracts = contractService.getContractsByMusician(musicianId);
            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("data", contracts);
            return new ResponseEntity<>(response, HttpStatus.OK);
        } catch (Exception e) {
            return createErrorResponse("获取音乐人版权信息失败: " + e.getMessage());
        }
    }

    /**
     * 添加签约
     */
    @PostMapping("/add")
    public ResponseEntity<?> addContract(@RequestBody Contract contract) {
        try {
            Contract saved = contractService.addContract(contract);
            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "添加签约成功");
            response.put("data", saved);
            return new ResponseEntity<>(response, HttpStatus.OK);
        } catch (Exception e) {
            return createErrorResponse("添加签约失败: " + e.getMessage());
        }
    }

    /**
     * 更新签约
     */
    @PutMapping("/update")
    public ResponseEntity<?> updateContract(@RequestBody Contract contract) {
        try {
            Contract updated = contractService.updateContract(contract);
            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "更新签约成功");
            response.put("data", updated);
            return new ResponseEntity<>(response, HttpStatus.OK);
        } catch (Exception e) {
            return createErrorResponse("更新签约失败: " + e.getMessage());
        }
    }

    /**
     * 删除签约
     */
    @DeleteMapping("/delete/{id}")
    public ResponseEntity<?> deleteContract(@PathVariable Long id) {
        try {
            contractService.deleteContract(id);
            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "删除签约成功");
            return new ResponseEntity<>(response, HttpStatus.OK);
        } catch (Exception e) {
            return createErrorResponse("删除签约失败: " + e.getMessage());
        }
    }

    private ResponseEntity<?> createErrorResponse(String message) {
        Map<String, Object> response = new HashMap<>();
        response.put("success", false);
        response.put("message", message);
        return new ResponseEntity<>(response, HttpStatus.INTERNAL_SERVER_ERROR);
    }
}