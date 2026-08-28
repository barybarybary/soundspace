package com.soundscape.controller;
import jakarta.validation.Valid;

import com.soundscape.dto.ReportDTO;
import com.soundscape.service.ReportService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/reports")
public class ReportController {

    @Autowired
    private ReportService reportService;

    /**
     * 创建举报
     */
    @PostMapping
    public ResponseEntity<?> createReport(
            @RequestBody @Valid ReportDTO.CreateRequest request,
            @RequestHeader(value = "userid", required = false) Long userId) {

        System.out.println("📥 [用户举报] 收到举报请求");
        System.out.println("   用户ID: " + userId);
        System.out.println("   目标类型: " + request.getTargetType());
        System.out.println("   目标ID: " + request.getTargetId());
        System.out.println("   举报类型: " + request.getCategory());
        System.out.println("   举报理由: " + request.getReason());

        try {
            if (userId == null || userId <= 0) {
                System.out.println("❌ 用户未登录");
                return createErrorResponse(401, "用户未登录");
            }

            ReportDTO.ReportResponse report = reportService.createReport(request, userId);

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("code", 200);
            response.put("message", "举报已提交，我们会尽快处理");
            response.put("data", report);

            System.out.println("✅ [用户举报] 举报创建成功");
            System.out.println("   举报ID: " + report.getId());
            System.out.println("----------------------------------------\n");

            return ResponseEntity.ok(response);
        } catch (IllegalArgumentException e) {
            System.out.println("❌ 举报参数错误: " + e.getMessage());
            return createErrorResponse(400, e.getMessage());
        } catch (Exception e) {
            System.out.println("❌ 举报失败: " + e.getMessage());
            e.printStackTrace();
            return createErrorResponse(500, "举报失败: " + e.getMessage());
        }
    }

    /**
     * 处理举报（管理员接口）  // ====== 修改：接收 banDays ======
     */
    @PostMapping("/{reportId}/resolve")
    public ResponseEntity<?> resolveReport(
            @PathVariable Long reportId,
            @RequestBody @Valid ReportDTO.ResolveRequest resolveRequest,
            @RequestHeader(value = "userid", required = false) Long adminId) {

        System.out.println("\n📥 [管理员接口] 收到处理举报请求");
        System.out.println("   举报ID: " + reportId);
        System.out.println("   管理员ID: " + adminId);
        System.out.println("   处理动作: " + resolveRequest.getAction());
        System.out.println("   处理备注: " + resolveRequest.getRemark());
        System.out.println("   封禁天数: " + resolveRequest.getBanDays()); // 新增

        try {
            if (adminId == null || adminId <= 0) {
                System.out.println("❌ 管理员未登录");
                return createErrorResponse(401, "管理员未登录");
            }

            // 验证处理动作（增加 ban_user）
            String action = resolveRequest.getAction();
            if (!"delete_post".equals(action) && !"warn_user".equals(action) &&
                    !"ignore".equals(action) && !"ban_user".equals(action)) {
                System.out.println("❌ 无效的处理动作: " + action);
                return createErrorResponse(400, "无效的处理动作");
            }

            // 调用服务层，传入 banDays
            boolean success = reportService.resolveReport(reportId, action,
                    resolveRequest.getRemark(), adminId, resolveRequest.getBanDays());

            if (success) {
                System.out.println("✅ [接口返回] 处理成功");
                Map<String, Object> response = new HashMap<>();
                response.put("success", true);
                response.put("code", 200);
                response.put("message", "处理成功");
                return ResponseEntity.ok(response);
            } else {
                System.out.println("❌ [接口返回] 举报不存在");
                return createErrorResponse(404, "举报不存在");
            }
        } catch (Exception e) {
            System.out.println("❌ [接口错误] 处理举报失败: " + e.getMessage());
            e.printStackTrace();
            return createErrorResponse(500, "处理举报失败");
        }
    }

    /**
     * 获取举报详情
     */
    @GetMapping("/{reportId}")
    public ResponseEntity<?> getReportDetail(@PathVariable Long reportId) {
        System.out.println("🔍 获取举报详情，ID: " + reportId);

        try {
            ReportDTO.ReportResponse report = reportService.getReportDetail(reportId);
            if (report != null) {
                System.out.println("✅ 获取举报详情成功");

                Map<String, Object> response = new HashMap<>();
                response.put("success", true);
                response.put("code", 200);
                response.put("message", "获取成功");
                response.put("data", report);
                return ResponseEntity.ok(response);
            } else {
                System.out.println("❌ 举报不存在");
                return createErrorResponse(404, "举报不存在");
            }
        } catch (Exception e) {
            System.out.println("❌ 获取举报详情失败: " + e.getMessage());
            return createErrorResponse(500, "获取举报详情失败");
        }
    }

    /**
     * 获取待处理的举报列表（管理员接口）
     */
    @GetMapping("/pending")
    public ResponseEntity<?> getPendingReports(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestHeader(value = "userid", required = false) Long adminId) {

        System.out.println("📋 获取待处理举报列表");
        System.out.println("   页码: " + page + ", 页大小: " + size);

        try {
            Pageable pageable = PageRequest.of(page, size);
            Page<ReportDTO.ReportResponse> reportPage = reportService.getPendingReports(pageable);

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("code", 200);
            response.put("message", "获取成功");
            response.put("data", reportPage.getContent());
            response.put("total", reportPage.getTotalElements());
            response.put("page", page);
            response.put("size", size);

            System.out.println("✅ 获取成功，共 " + reportPage.getTotalElements() + " 条记录");

            return ResponseEntity.ok(response);
        } catch (Exception e) {
            System.out.println("❌ 获取待处理举报失败: " + e.getMessage());
            return createErrorResponse(500, "获取举报列表失败");
        }
    }

    /**
     * 获取举报列表（支持筛选和分页）
     */
    @GetMapping("/list")
    public ResponseEntity<?> getReportList(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String targetType,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {

        System.out.println("📋 获取举报列表（筛选）");
        System.out.println("   页码: " + page + ", 页大小: " + size);
        System.out.println("   状态: " + (status != null ? status : "全部"));
        System.out.println("   目标类型: " + (targetType != null ? targetType : "全部"));
        System.out.println("   举报类型: " + (category != null ? category : "全部"));
        System.out.println("   时间范围: " + (startDate != null ? startDate.toString() : "") + " 至 " + (endDate != null ? endDate.toString() : ""));

        try {
            Pageable pageable = PageRequest.of(page, size);
            Page<ReportDTO.ReportResponse> reportPage = reportService.getReportsByFilter(status, targetType, category, startDate, endDate, pageable);

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("code", 200);
            response.put("message", "获取成功");
            response.put("data", reportPage.getContent());
            response.put("total", reportPage.getTotalElements());
            response.put("page", page);
            response.put("size", size);

            System.out.println("✅ 获取成功，共 " + reportPage.getTotalElements() + " 条记录");

            return ResponseEntity.ok(response);
        } catch (Exception e) {
            System.out.println("❌ 获取举报列表失败: " + e.getMessage());
            return createErrorResponse(500, "获取举报列表失败");
        }
    }

    /**
     * 获取用户的举报记录
     */
    @GetMapping("/my")
    public ResponseEntity<?> getMyReports(
            @RequestHeader(value = "userid", required = false) Long userId) {

        System.out.println("👤 获取用户举报记录，用户ID: " + userId);

        try {
            if (userId == null || userId <= 0) {
                System.out.println("❌ 用户未登录");
                return createErrorResponse(401, "用户未登录");
            }

            var reports = reportService.getUserReports(userId);

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("code", 200);
            response.put("message", "获取成功");
            response.put("data", reports);
            response.put("total", reports.size());

            System.out.println("✅ 获取成功，共 " + reports.size() + " 条记录");

            return ResponseEntity.ok(response);
        } catch (Exception e) {
            System.out.println("❌ 获取用户举报记录失败: " + e.getMessage());
            return createErrorResponse(500, "获取举报记录失败");
        }
    }

    /**
     * 获取举报统计
     */
    @GetMapping("/stats")
    public ResponseEntity<?> getReportStats(
            @RequestHeader(value = "userid", required = false) Long userId) {

        System.out.println("📊 获取举报统计");

        try {
            Map<String, Object> stats = reportService.getReportStats();

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("code", 200);
            response.put("message", "获取成功");
            response.put("data", stats);

            System.out.println("✅ 获取举报统计成功");

            return ResponseEntity.ok(response);
        } catch (Exception e) {
            System.out.println("❌ 获取举报统计失败: " + e.getMessage());
            return createErrorResponse(500, "获取举报统计失败");
        }
    }

    /**
     * 检查是否已举报
     */
    @GetMapping("/check")
    public ResponseEntity<?> checkReported(
            @RequestParam String targetType,
            @RequestParam Long targetId,
            @RequestHeader(value = "userid", required = false) Long userId) {

        System.out.println("🔎 检查举报状态");
        System.out.println("   目标类型: " + targetType + ", 目标ID: " + targetId);
        System.out.println("   用户ID: " + userId);

        try {
            if (userId == null || userId <= 0) {
                System.out.println("❌ 用户未登录");
                return createErrorResponse(401, "用户未登录");
            }

            boolean reported = reportService.isTargetReported(targetType, targetId);
            boolean userReported = reportService.isTargetReportedByUser(userId, targetType, targetId);
            long reportCount = reportService.getTargetReportCount(targetType, targetId);

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("code", 200);
            response.put("message", "检查成功");
            response.put("data", Map.of(
                    "targetType", targetType,
                    "targetId", targetId,
                    "reported", reported,
                    "userReported", userReported,
                    "reportCount", reportCount
            ));

            System.out.println("✅ 检查结果:");
            System.out.println("   是否被举报过: " + reported);
            System.out.println("   当前用户是否举报过: " + userReported);
            System.out.println("   总举报次数: " + reportCount);

            return ResponseEntity.ok(response);
        } catch (Exception e) {
            System.out.println("❌ 检查举报状态失败: " + e.getMessage());
            return createErrorResponse(500, "检查失败");
        }
    }

    /**
     * 获取举报类型选项
     */
    @GetMapping("/categories")
    public ResponseEntity<?> getReportCategories() {
        System.out.println("📝 获取举报类型选项");

        try {
            var categories = ReportDTO.getCategoryOptions();

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("code", 200);
            response.put("message", "获取成功");
            response.put("data", categories);

            System.out.println("✅ 获取举报类型选项成功");

            return ResponseEntity.ok(response);
        } catch (Exception e) {
            System.out.println("❌ 获取举报类型选项失败: " + e.getMessage());
            return createErrorResponse(500, "获取举报类型选项失败");
        }
    }

    /**
     * 获取按类型统计的举报数据
     */
    @GetMapping("/stats/by-category")
    public ResponseEntity<?> getStatsByCategory() {
        System.out.println("📊 获取按类型统计的举报数据");

        try {
            Map<String, Object> stats = reportService.getStatsByCategory();

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("code", 200);
            response.put("message", "获取成功");
            response.put("data", stats);

            System.out.println("✅ 获取按类型统计成功");

            return ResponseEntity.ok(response);
        } catch (Exception e) {
            System.out.println("❌ 获取按类型统计失败: " + e.getMessage());
            return createErrorResponse(500, "获取统计失败");
        }
    }

    /**
     * 获取举报趋势数据（最近7天）
     */
    @GetMapping("/stats/trend")
    public ResponseEntity<?> getReportTrend(
            @RequestParam(defaultValue = "7") int days) {

        System.out.println("📈 获取举报趋势数据，天数: " + days);

        try {
            if (days <= 0 || days > 365) {
                System.out.println("❌ 天数超出范围: " + days);
                return createErrorResponse(400, "天数必须在1-365之间");
            }

            Map<String, Object> trendData = reportService.getReportTrend(days);

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("code", 200);
            response.put("message", "获取成功");
            response.put("data", trendData);

            System.out.println("✅ 获取举报趋势数据成功");

            return ResponseEntity.ok(response);
        } catch (Exception e) {
            System.out.println("❌ 获取举报趋势失败: " + e.getMessage());
            return createErrorResponse(500, "获取趋势数据失败");
        }
    }

    private ResponseEntity<?> createErrorResponse(int code, String message) {
        System.out.println("❌ 返回错误响应: " + code + " - " + message);

        Map<String, Object> errorResponse = new HashMap<>();
        errorResponse.put("success", false);
        errorResponse.put("code", code);
        errorResponse.put("message", message);
        errorResponse.put("data", null);

        if (code == 401) {
            return ResponseEntity.status(401).body(errorResponse);
        } else if (code == 404) {
            return ResponseEntity.status(404).body(errorResponse);
        } else if (code == 400) {
            return ResponseEntity.badRequest().body(errorResponse);
        } else {
            return ResponseEntity.internalServerError().body(errorResponse);
        }
    }
}