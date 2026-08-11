package com.itheima.soundscape1.service;

import com.itheima.soundscape1.dto.ReportDTO;
import com.itheima.soundscape1.entry.CommunityPost;
import com.itheima.soundscape1.entry.Report;
import com.itheima.soundscape1.entry.User;
import com.itheima.soundscape1.repository.CommunityPostRepository;
import com.itheima.soundscape1.repository.ReportRepository;
import com.itheima.soundscape1.repository.UserRepository;
import jakarta.transaction.Transactional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class ReportService {

    private static final Logger logger = LoggerFactory.getLogger(ReportService.class);

    @Autowired
    private ReportRepository reportRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private CommunityPostRepository communityPostRepository;

    @Autowired
    private NotificationService notificationService;

    @Autowired
    private UserService userService;  // 注入UserService用于封禁用户

    // 每天最多举报次数
    private static final int MAX_REPORTS_PER_DAY = 20;

    /**
     * 创建举报
     */
    @Transactional
    public ReportDTO.ReportResponse createReport(ReportDTO.CreateRequest request, Long userId) {
        System.out.println("\n🔄 [创建举报] 开始创建举报");
        System.out.println("   用户ID: " + userId);
        System.out.println("   目标类型: " + request.getTargetType());
        System.out.println("   目标ID: " + request.getTargetId());
        System.out.println("   举报类型: " + request.getCategory());
        System.out.println("   举报理由: " + request.getReason());

        // 1. 验证参数
        validateReportRequest(request, userId);

        // 2. 检查举报限制
        checkReportLimits(userId);

        // 3. 检查是否已举报过
        if (reportRepository.existsByUserAndTarget(userId, request.getTargetType(), request.getTargetId())) {
            System.out.println("❌ 用户已经举报过此内容");
            throw new IllegalArgumentException("您已经举报过此内容");
        }

        // 4. 创建举报记录
        Report report = new Report();
        report.setUserId(userId);
        report.setTargetType(request.getTargetType());
        report.setTargetId(request.getTargetId());
        report.setCategory(request.getCategory());

        // 处理理由逻辑
        if ("other".equals(request.getCategory())) {
            report.setReason(request.getReason() != null ? request.getReason().trim() : "");
        } else {
            // 对于预定义类型，如果用户填写了补充理由就保存，否则保存类型描述
            if (request.getReason() != null && !request.getReason().trim().isEmpty()) {
                report.setReason(request.getReason().trim());
            } else {
                report.setReason(ReportDTO.getCategoryDescription(request.getCategory()));
            }
        }

        report.setStatus("pending");

        Report savedReport = reportRepository.save(report);

        System.out.println("✅ [创建举报] 举报创建成功");
        System.out.println("   举报ID: " + savedReport.getId());
        System.out.println("   举报状态: " + savedReport.getStatus());
        System.out.println("   创建时间: " + savedReport.getCreatedAt());

        // 发送系统通知给被举报内容的作者
        try {
            Long targetUserId = getTargetUserIdForNotification(savedReport);
            if (targetUserId != null && !targetUserId.equals(userId)) {
                String title;
                String content;
                String relatedPath;

                switch (savedReport.getTargetType()) {
                    case "user":
                        title = "账号被举报";
                        content = String.format("您的账号因“%s”被举报，我们将尽快核实处理。",
                                ReportDTO.getCategoryDescription(savedReport.getCategory()));
                        relatedPath = "/users/" + savedReport.getTargetId();
                        break;
                    case "post":
                        title = "帖子被举报";
                        content = String.format("您的帖子因“%s”被举报，请遵守社区规范。",
                                ReportDTO.getCategoryDescription(savedReport.getCategory()));
                        relatedPath = "/posts/" + savedReport.getTargetId();
                        break;
                    case "comment":
                        title = "评论被举报";
                        content = String.format("您的评论因“%s”被举报，请遵守社区规范。",
                                ReportDTO.getCategoryDescription(savedReport.getCategory()));
                        relatedPath = "/comments/" + savedReport.getTargetId();
                        break;
                    default:
                        title = "内容被举报";
                        content = String.format("您的内容因“%s”被举报，我们将尽快处理。",
                                ReportDTO.getCategoryDescription(savedReport.getCategory()));
                        relatedPath = null;
                }

                notificationService.createNotification(targetUserId, title, content, "system", relatedPath);
                System.out.println("✅ 已向用户 " + targetUserId + " 发送举报通知");
            }
        } catch (Exception e) {
            logger.error("发送举报通知失败", e);
        }

        // 5. 转换为DTO返回
        return convertToDTO(savedReport);
    }

    /**
     * 验证举报请求
     */
    private void validateReportRequest(ReportDTO.CreateRequest request, Long userId) {
        System.out.println("🔍 [验证举报请求] 开始验证");

        if (userId == null || userId <= 0) {
            System.out.println("❌ 用户ID无效");
            throw new IllegalArgumentException("用户ID无效");
        }

        if (request.getTargetType() == null || request.getTargetType().trim().isEmpty()) {
            System.out.println("❌ 举报目标类型不能为空");
            throw new IllegalArgumentException("举报目标类型不能为空");
        }

        // 验证目标类型
        if (!request.getTargetType().equals("post") &&
                !request.getTargetType().equals("comment") &&
                !request.getTargetType().equals("user")) {
            System.out.println("❌ 举报目标类型必须是 post, comment 或 user");
            throw new IllegalArgumentException("举报目标类型必须是 post, comment 或 user");
        }

        if (request.getTargetId() == null || request.getTargetId() <= 0) {
            System.out.println("❌ 举报目标ID无效");
            throw new IllegalArgumentException("举报目标ID无效");
        }

        // 验证举报类型
        if (request.getCategory() == null || request.getCategory().trim().isEmpty()) {
            System.out.println("❌ 请选择举报原因");
            throw new IllegalArgumentException("请选择举报原因");
        }

        // 验证举报类型是否有效
        Set<String> validCategories = Set.of("spam", "violence", "pornography", "harassment", "illegal", "other");
        if (!validCategories.contains(request.getCategory())) {
            System.out.println("❌ 无效的举报类型: " + request.getCategory());
            throw new IllegalArgumentException("无效的举报类型");
        }

        // 只有当类型为"other"时才强制验证理由
        if ("other".equals(request.getCategory())) {
            if (request.getReason() == null || request.getReason().trim().isEmpty()) {
                System.out.println("❌ 选择'其他原因'时，请填写详细理由");
                throw new IllegalArgumentException("选择'其他原因'时，请填写详细理由");
            }

            if (request.getReason().trim().length() < 5) {
                System.out.println("❌ 详细理由至少需要5个字");
                throw new IllegalArgumentException("详细理由至少需要5个字");
            }

            if (request.getReason().trim().length() > 500) {
                System.out.println("❌ 详细理由最多500个字");
                throw new IllegalArgumentException("详细理由最多500个字");
            }
        } else {
            // 非"other"类型，如果有填写补充理由，验证长度
            if (request.getReason() != null && request.getReason().trim().length() > 500) {
                System.out.println("❌ 补充说明最多500个字");
                throw new IllegalArgumentException("补充说明最多500个字");
            }
        }

        // 不能举报自己
        if (request.getTargetType().equals("user") && request.getTargetId().equals(userId)) {
            System.out.println("❌ 不能举报自己");
            throw new IllegalArgumentException("不能举报自己");
        }

        // 验证目标是否存在
        validateTargetExists(request.getTargetType(), request.getTargetId());

        System.out.println("✅ [验证举报请求] 验证通过");
    }

    /**
     * 验证目标是否存在
     */
    private void validateTargetExists(String targetType, Long targetId) {
        System.out.println("🔍 验证目标是否存在 - 类型: " + targetType + ", ID: " + targetId);

        switch (targetType) {
            case "post":
                CommunityPost post = communityPostRepository.findById(targetId).orElse(null);
                if (post == null || Boolean.TRUE.equals(post.getIsDeleted())) {
                    throw new IllegalArgumentException("帖子不存在或已被删除");
                }
                break;
            case "comment":
                // 假设有 Comment 实体和对应的 Repository，并含有 isDeleted 字段
                // 此处暂不实现，根据实际项目补充
                break;
            case "user":
                User user = userRepository.findById(targetId).orElse(null);
                if (user == null) {
                    throw new IllegalArgumentException("用户不存在");
                }
                // 可选：如果用户已被封禁或注销，也可以禁止重复举报
                if (Boolean.TRUE.equals(user.getIsBanned())) {
                    throw new IllegalArgumentException("该用户已被封禁，无需再次举报");
                }
                break;
            default:
                throw new IllegalArgumentException("无效的目标类型");
        }
        System.out.println("✅ 目标验证通过");
    }

    /**
     * 检查举报限制
     */
    private void checkReportLimits(Long userId) {
        System.out.println("📊 检查用户举报限制，用户ID: " + userId);

        long todayCount = reportRepository.countTodayReportsByUserId(userId);
        System.out.println("   今日举报次数: " + todayCount + "/" + MAX_REPORTS_PER_DAY);

        if (todayCount >= MAX_REPORTS_PER_DAY) {
            System.out.println("❌ 今日举报次数已达上限");
            throw new IllegalArgumentException("今日举报次数已达上限，请明天再试");
        }

        System.out.println("✅ 举报次数检查通过");
    }

    /**
     * 获取被举报内容的作者ID
     */
    private Long getTargetUserIdForNotification(Report report) {
        if ("user".equals(report.getTargetType())) {
            return report.getTargetId();
        } else if ("post".equals(report.getTargetType()) || "comment".equals(report.getTargetType())) {
            return communityPostRepository.findById(report.getTargetId())
                    .map(CommunityPost::getUserId)
                    .orElse(null);
        }
        return null;
    }

    /**
     * 获取举报详情
     */
    public ReportDTO.ReportResponse getReportDetail(Long reportId) {
        System.out.println("🔍 获取举报详情，ID: " + reportId);

        Report report = reportRepository.findById(reportId).orElse(null);
        if (report == null) {
            System.out.println("❌ 举报不存在");
            return null;
        }

        System.out.println("✅ 找到举报记录");
        System.out.println("   举报人ID: " + report.getUserId());
        System.out.println("   目标类型: " + report.getTargetType());
        System.out.println("   目标ID: " + report.getTargetId());
        System.out.println("   状态: " + report.getStatus());

        return convertToDTO(report);
    }

    /**
     * 处理举报
     */
    @Transactional
    public boolean resolveReport(Long reportId, String action, String remark, Long adminId, Integer banDays) {
        System.out.println("\n🔄 [处理举报] 开始处理举报");
        System.out.println("   举报ID: " + reportId);
        System.out.println("   处理人ID: " + adminId);
        System.out.println("   处理动作: " + action);
        System.out.println("   处理备注: " + remark);
        System.out.println("   封禁天数: " + (banDays != null ? banDays : "永久"));

        Report report = reportRepository.findById(reportId).orElse(null);
        if (report == null) {
            System.out.println("❌ 举报不存在");
            return false;
        }

        // 输出举报详情
        System.out.println("📄 举报详情:");
        System.out.println("   举报人ID: " + report.getUserId());
        System.out.println("   目标类型: " + report.getTargetType());
        System.out.println("   目标ID: " + report.getTargetId());
        System.out.println("   举报类型: " + report.getCategory());
        System.out.println("   举报理由: " + report.getReason());
        System.out.println("   当前状态: " + report.getStatus());
        System.out.println("   创建时间: " + report.getCreatedAt());

        try {
            // 根据处理动作执行相应操作，传入 banDays
            executeHandleAction(report, action, adminId, banDays);

            // 更新举报记录
            String status = "ignore".equals(action) ? "ignored" : "resolved";
            System.out.println("📝 更新举报状态为: " + status);

            reportRepository.updateHandleStatus(
                    reportId,
                    status,
                    action,
                    adminId,
                    remark,
                    LocalDateTime.now()
            );

            // 输出处理结果
            printResolveResult(report, action, adminId, remark);

            return true;

        } catch (Exception e) {
            System.out.println("❌ 处理举报失败: " + e.getMessage());
            e.printStackTrace();
            return false;
        }
    }

    /**
     * 执行处理动作
     */
    private void executeHandleAction(Report report, String action, Long adminId, Integer banDays) {
        System.out.println("🎯 执行处理动作: " + action);

        switch (action) {
            case "delete_post":
                if ("post".equals(report.getTargetType())) {
                    // 软删除帖子
                    communityPostRepository.updatePostStatus(report.getTargetId(), true);
                    System.out.println("🚫 删除帖子，ID: " + report.getTargetId());
                } else if ("comment".equals(report.getTargetType())) {
                    // 软删除评论（需根据实际实现）
                    // communityPostRepository.updateCommentStatus(report.getTargetId(), true);
                    System.out.println("🚫 删除评论，ID: " + report.getTargetId());
                }
                break;

            case "warn_user":
                Long targetUserIdForWarn = getTargetUserId(report);
                if (targetUserIdForWarn != null) {
                    System.out.println("⚠️ 警告用户，用户ID: " + targetUserIdForWarn);
                    System.out.println("   举报原因: " + report.getCategory());

                    // 向被警告用户发送通知
                    try {
                        notificationService.createNotification(targetUserIdForWarn,
                                "账号警告",
                                "您的账号因违规内容被警告，请遵守社区规则。多次违规可能导致账号受限。",
                                "system",
                                null);
                        System.out.println("✅ 已向用户 " + targetUserIdForWarn + " 发送警告通知");
                    } catch (Exception e) {
                        logger.error("发送警告通知失败", e);
                    }
                } else {
                    System.out.println("⚠️ 警告用户 - 未找到目标用户");
                }
                break;

            case "ban_user":
                Long targetUserIdForBan = getTargetUserId(report);
                if (targetUserIdForBan != null) {
                    System.out.println("🚫 封禁用户，用户ID: " + targetUserIdForBan);
                    String reason = report.getReason() != null ? report.getReason() : "违规内容";
                    userService.banUser(targetUserIdForBan, adminId, reason, banDays);
                } else {
                    System.out.println("⚠️ 封禁用户 - 未找到目标用户");
                }
                break;

            case "ignore":
                // 忽略举报，不做任何处理
                System.out.println("⏭️ 忽略举报，举报ID: " + report.getId());
                break;

            default:
                System.out.println("❌ 不支持的处理动作: " + action);
                throw new IllegalArgumentException("不支持的处理动作: " + action);
        }

        System.out.println("✅ 处理动作执行完成");
    }

    /**
     * 获取目标用户ID
     */
    private Long getTargetUserId(Report report) {
        System.out.println("👤 获取目标用户ID");

        Long targetUserId = null;

        try {
            if ("user".equals(report.getTargetType())) {
                targetUserId = report.getTargetId();
                System.out.println("   目标为用户，用户ID: " + targetUserId);
            } else if ("post".equals(report.getTargetType())) {
                CommunityPost post = communityPostRepository.findById(report.getTargetId()).orElse(null);
                if (post != null) {
                    targetUserId = post.getUserId();
                    System.out.println("   目标为帖子，发帖用户ID: " + targetUserId);
                } else {
                    System.out.println("⚠️ 帖子不存在，ID: " + report.getTargetId());
                }
            } else if ("comment".equals(report.getTargetType())) {
                CommunityPost comment = communityPostRepository.findById(report.getTargetId()).orElse(null);
                if (comment != null) {
                    targetUserId = comment.getUserId();
                    System.out.println("   目标为评论，评论用户ID: " + targetUserId);
                } else {
                    System.out.println("⚠️ 评论不存在，ID: " + report.getTargetId());
                }
            }

            if (targetUserId == null) {
                System.out.println("⚠️ 未找到目标用户");
            }

        } catch (Exception e) {
            System.out.println("❌ 获取目标用户ID失败: " + e.getMessage());
        }

        return targetUserId;
    }

    /**
     * 打印处理结果
     */
    private void printResolveResult(Report report, String action, Long adminId, String remark) {
        System.out.println("\n✅ [处理举报] 举报处理完成");
        System.out.println("   ----------------------------------------");
        System.out.println("   举报ID: " + report.getId());
        System.out.println("   举报人ID: " + report.getUserId());
        System.out.println("   目标类型: " + report.getTargetType());
        System.out.println("   目标ID: " + report.getTargetId());
        System.out.println("   举报类型: " + report.getCategory());
        System.out.println("   举报理由: " + (report.getReason() != null ? report.getReason() : "无"));
        System.out.println("   处理动作: " + action);
        System.out.println("   处理备注: " + (remark != null ? remark : "无"));
        System.out.println("   处理人ID: " + adminId);
        System.out.println("   处理时间: " + LocalDateTime.now());
        System.out.println("   最终状态: " + ("ignore".equals(action) ? "已忽略" : "已处理"));
        System.out.println("   ----------------------------------------\n");
    }

    /**
     * 获取待处理的举报列表（分页）
     */
    public Page<ReportDTO.ReportResponse> getPendingReports(Pageable pageable) {
        System.out.println("📋 获取待处理举报列表");
        System.out.println("   页码: " + pageable.getPageNumber() + ", 页大小: " + pageable.getPageSize());

        Page<Report> reportPage = reportRepository.findByStatus("pending", pageable);

        System.out.println("✅ 查询完成，共 " + reportPage.getTotalElements() + " 条待处理举报");

        return reportPage.map(this::convertToDTO);
    }

    /**
     * 获取用户的举报记录
     */
    public List<ReportDTO.ReportResponse> getUserReports(Long userId) {
        System.out.println("👤 获取用户举报记录，用户ID: " + userId);

        List<Report> reports = reportRepository.findByUserIdOrderByCreatedAtDesc(userId);

        System.out.println("✅ 查询完成，用户共有 " + reports.size() + " 条举报记录");

        return convertToDTOList(reports);
    }

    /**
     * 根据筛选条件获取举报列表（包含category筛选）
     */
    public Page<ReportDTO.ReportResponse> getReportsByFilter(String status, String targetType, String category,
                                                             LocalDate startDate, LocalDate endDate, Pageable pageable) {
        System.out.println("🔍 根据筛选条件获取举报列表");
        System.out.println("   状态: " + (status != null ? status : "全部"));
        System.out.println("   目标类型: " + (targetType != null ? targetType : "全部"));
        System.out.println("   举报类型: " + (category != null ? category : "全部"));
        System.out.println("   开始时间: " + (startDate != null ? startDate : "不限"));
        System.out.println("   结束时间: " + (endDate != null ? endDate : "不限"));
        System.out.println("   页码: " + pageable.getPageNumber() + ", 页大小: " + pageable.getPageSize());

        Specification<Report> spec = Specification.where(null);

        if (status != null && !status.isEmpty()) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("status"), status));
            System.out.println("   ✅ 添加状态筛选: " + status);
        }

        if (targetType != null && !targetType.isEmpty()) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("targetType"), targetType));
            System.out.println("   ✅ 添加目标类型筛选: " + targetType);
        }

        if (category != null && !category.isEmpty()) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("category"), category));
            System.out.println("   ✅ 添加举报类型筛选: " + category);
        }

        if (startDate != null) {
            LocalDateTime startDateTime = startDate.atStartOfDay();
            spec = spec.and((root, query, cb) -> cb.greaterThanOrEqualTo(root.get("createdAt"), startDateTime));
            System.out.println("   ✅ 添加开始时间筛选: " + startDate);
        }

        if (endDate != null) {
            LocalDateTime endDateTime = endDate.atTime(23, 59, 59);
            spec = spec.and((root, query, cb) -> cb.lessThanOrEqualTo(root.get("createdAt"), endDateTime));
            System.out.println("   ✅ 添加结束时间筛选: " + endDate);
        }

        Page<Report> reportPage = reportRepository.findAll(spec, pageable);

        System.out.println("✅ 查询完成，共 " + reportPage.getTotalElements() + " 条记录");

        return reportPage.map(this::convertToDTO);
    }

    /**
     * 获取举报统计
     */
    public Map<String, Object> getReportStats() {
        System.out.println("📊 获取举报统计");

        Map<String, Object> stats = new HashMap<>();

        // 总举报数
        long totalReports = reportRepository.count();
        stats.put("total", totalReports);
        System.out.println("   📈 总举报数: " + totalReports);

        // 待处理举报数
        long pendingCount = reportRepository.findByStatusOrderByCreatedAtDesc("pending").size();
        stats.put("pending", pendingCount);
        System.out.println("   📈 待处理举报数: " + pendingCount);

        // 已处理举报数
        long resolvedCount = reportRepository.findByStatusOrderByCreatedAtDesc("resolved").size();
        stats.put("resolved", resolvedCount);
        System.out.println("   📈 已处理举报数: " + resolvedCount);

        // 忽略举报数
        long ignoredCount = reportRepository.findByStatusOrderByCreatedAtDesc("ignored").size();
        stats.put("ignored", ignoredCount);
        System.out.println("   📈 忽略举报数: " + ignoredCount);

        // 今日举报数
        long todayCount = reportRepository.countTodayReports();
        stats.put("today", todayCount);
        System.out.println("   📈 今日举报数: " + todayCount);

        // 最近24小时举报数
        LocalDateTime yesterday = LocalDateTime.now().minusHours(24);
        List<Report> recentReports = reportRepository.findByCreatedAtAfterOrderByCreatedAtDesc(yesterday);
        stats.put("last24h", (long) recentReports.size());
        System.out.println("   📈 最近24小时举报数: " + recentReports.size());

        // 按举报类型统计
        Map<String, Long> byCategory = convertCountResultsToMap(reportRepository.countByCategory());
        stats.put("byCategory", byCategory);
        System.out.println("   📈 按举报类型统计: " + byCategory);

        // 按目标类型统计
        Map<String, Long> byTargetType = convertCountResultsToMap(reportRepository.countByTargetType());
        stats.put("byTargetType", byTargetType);
        System.out.println("   📈 按目标类型统计: " + byTargetType);

        System.out.println("✅ 举报统计获取完成");
        logger.info("举报统计：总数={}, 待处理={}, 已处理={}, 忽略={}, 今日={}, 24h内={}",
                totalReports, pendingCount, resolvedCount, ignoredCount, todayCount, recentReports.size());

        return stats;
    }

    /**
     * 转换统计结果为Map
     */
    private Map<String, Long> convertCountResultsToMap(List<Object[]> results) {
        Map<String, Long> map = new HashMap<>();
        for (Object[] result : results) {
            map.put((String) result[0], ((Number) result[1]).longValue());
        }
        return map;
    }

    /**
     * 检查目标是否被举报
     */
    public boolean isTargetReported(String targetType, Long targetId) {
        System.out.println("🔎 检查目标是否被举报");
        System.out.println("   目标类型: " + targetType + ", 目标ID: " + targetId);

        long count = reportRepository.countByTarget(targetType, targetId);
        boolean reported = count > 0;

        System.out.println("✅ 检查结果: " + (reported ? "已被举报" : "未被举报") + " (举报次数: " + count + ")");

        return reported;
    }

    /**
     * 获取目标被举报次数
     */
    public long getTargetReportCount(String targetType, Long targetId) {
        System.out.println("🔢 获取目标被举报次数");
        System.out.println("   目标类型: " + targetType + ", 目标ID: " + targetId);

        long count = reportRepository.countByTarget(targetType, targetId);

        System.out.println("✅ 举报次数: " + count);

        return count;
    }

    /**
     * 检查用户是否举报过该目标
     */
    public boolean isTargetReportedByUser(Long userId, String targetType, Long targetId) {
        System.out.println("👤 检查用户是否举报过该目标");
        System.out.println("   用户ID: " + userId);
        System.out.println("   目标类型: " + targetType + ", 目标ID: " + targetId);

        boolean reported = reportRepository.existsByUserAndTarget(userId, targetType, targetId);

        System.out.println("✅ 检查结果: " + (reported ? "用户已举报过" : "用户未举报过"));

        return reported;
    }

    /**
     * 获取按类型统计的举报数据
     */
    public Map<String, Object> getStatsByCategory() {
        System.out.println("📊 获取按类型统计的举报数据");

        Map<String, Object> stats = new HashMap<>();

        // 按举报类型统计
        List<Object[]> categoryResults = reportRepository.countByCategory();
        Map<String, Long> categoryStats = new HashMap<>();
        for (Object[] result : categoryResults) {
            categoryStats.put((String) result[0], ((Number) result[1]).longValue());
        }
        stats.put("categoryStats", categoryStats);
        System.out.println("   📈 举报类型统计: " + categoryStats);

        // 按目标类型统计
        List<Object[]> targetTypeResults = reportRepository.countByTargetType();
        Map<String, Long> targetTypeStats = new HashMap<>();
        for (Object[] result : targetTypeResults) {
            targetTypeStats.put((String) result[0], ((Number) result[1]).longValue());
        }
        stats.put("targetTypeStats", targetTypeStats);
        System.out.println("   📈 目标类型统计: " + targetTypeStats);

        // 按状态统计
        long pendingCount = reportRepository.findByStatusOrderByCreatedAtDesc("pending").size();
        long resolvedCount = reportRepository.findByStatusOrderByCreatedAtDesc("resolved").size();
        long ignoredCount = reportRepository.findByStatusOrderByCreatedAtDesc("ignored").size();

        stats.put("pendingCount", pendingCount);
        stats.put("resolvedCount", resolvedCount);
        stats.put("ignoredCount", ignoredCount);

        System.out.println("   📈 状态统计:");
        System.out.println("      待处理: " + pendingCount);
        System.out.println("      已处理: " + resolvedCount);
        System.out.println("      已忽略: " + ignoredCount);

        System.out.println("✅ 按类型统计获取完成");

        return stats;
    }

    /**
     * 获取举报趋势数据
     */
    public Map<String, Object> getReportTrend(int days) {
        System.out.println("📈 获取举报趋势数据，天数: " + days);

        Map<String, Object> trendData = new HashMap<>();

        LocalDate endDate = LocalDate.now();
        LocalDate startDate = endDate.minusDays(days - 1);

        System.out.println("   时间范围: " + startDate + " 至 " + endDate);

        // 计算每天的举报数量
        List<Map<String, Object>> dailyStats = new ArrayList<>();

        for (int i = 0; i < days; i++) {
            LocalDate date = startDate.plusDays(i);
            LocalDateTime startDateTime = date.atStartOfDay();
            LocalDateTime endDateTime = date.atTime(23, 59, 59);

            // 查询当天的总举报数
            Specification<Report> spec = Specification.where(
                    (root, query, cb) -> cb.between(root.get("createdAt"), startDateTime, endDateTime)
            );
            long dailyTotal = reportRepository.count(spec);

            // 查询当天按类别的举报数
            List<Object[]> categoryResults = reportRepository.countByCategoryAndDateRange(startDateTime, endDateTime);
            Map<String, Long> dailyCategoryStats = new HashMap<>();
            for (Object[] result : categoryResults) {
                dailyCategoryStats.put((String) result[0], ((Number) result[1]).longValue());
            }

            Map<String, Object> dayData = new HashMap<>();
            dayData.put("date", date.toString());
            dayData.put("total", dailyTotal);
            dayData.put("categories", dailyCategoryStats);

            dailyStats.add(dayData);

            System.out.println("   📅 " + date + ": " + dailyTotal + " 条举报");
        }

        trendData.put("days", days);
        trendData.put("startDate", startDate.toString());
        trendData.put("endDate", endDate.toString());
        trendData.put("dailyStats", dailyStats);

        System.out.println("✅ 举报趋势数据获取完成");

        return trendData;
    }

    /**
     * 转换实体为DTO
     */
    private ReportDTO.ReportResponse convertToDTO(Report report) {
        ReportDTO.ReportResponse dto = new ReportDTO.ReportResponse();
        dto.setId(report.getId());
        dto.setUserId(report.getUserId());
        dto.setTargetType(report.getTargetType());
        dto.setTargetId(report.getTargetId());
        dto.setCategory(report.getCategory());
        dto.setReason(report.getReason());
        dto.setStatus(report.getStatus());
        dto.setHandleAction(report.getHandleAction());
        dto.setAdminId(report.getAdminId());
        dto.setHandleRemark(report.getHandleRemark());
        dto.setCreatedAt(report.getCreatedAt());
        dto.setUpdatedAt(report.getUpdatedAt());
        dto.setHandledAt(report.getHandledAt());

        // 获取举报人信息
        User user = userRepository.findById(report.getUserId()).orElse(null);
        if (user != null) {
            dto.setUserName(user.getUsername());
            dto.setUserAvatar(user.getAvatarUrl() != null ? user.getAvatarUrl() : getDefaultAvatarUrl(user.getUsername()));
        } else {
            dto.setUserName("未知用户");
            dto.setUserAvatar(getDefaultAvatarUrl(null));
        }

        // 获取处理管理员信息
        if (report.getAdminId() != null) {
            User admin = userRepository.findById(report.getAdminId()).orElse(null);
            if (admin != null) {
                dto.setAdminName(admin.getUsername());
            }
        }

        // 获取目标内容（如果是帖子）
        if ("post".equals(report.getTargetType())) {
            CommunityPost post = communityPostRepository.findById(report.getTargetId()).orElse(null);
            if (post != null) {
                dto.setTargetContent(post.getContent());
            }
        }
        // 如果是用户，可以设置目标内容为用户名称
        if ("user".equals(report.getTargetType())) {
            User targetUser = userRepository.findById(report.getTargetId()).orElse(null);
            if (targetUser != null) {
                dto.setTargetContent("用户：" + targetUser.getUsername());
            }
        }

        return dto;
    }

    /**
     * 批量转换实体为DTO
     */
    private List<ReportDTO.ReportResponse> convertToDTOList(List<Report> reports) {
        return reports.stream()
                .map(this::convertToDTO)
                .collect(Collectors.toList());
    }

    /**
     * 获取默认头像URL
     */
    private String getDefaultAvatarUrl(String username) {
        if (username == null || username.isEmpty()) {
            return "https://picsum.photos/200/200?random=default";
        }

        int hash = Math.abs(username.hashCode());
        int randomId = hash % 100 + 1;
        return "https://picsum.photos/200/200?random=" + randomId;
    }
}