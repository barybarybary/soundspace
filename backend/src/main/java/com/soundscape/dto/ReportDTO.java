package com.soundscape.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ReportDTO {

    @Data
    @NoArgsConstructor
    public static class CreateRequest {
        @NotBlank(message = "举报目标类型不能为空")
        private String targetType; // post, comment, user

        @NotNull(message = "举报目标ID不能为空")
        private Long targetId;

        @NotBlank(message = "举报类型不能为空")
        private String category;   // 举报类型：spam, violence, pornography, harassment, illegal, other

        private String reason;     // 当category为"other"时必填

        // 可选字段，用于前端传递额外信息
        private String targetTitle;
        private Long targetUserId;
    }

    @Data
    @NoArgsConstructor
    public static class ReportResponse {
        private Long id;
        private Long userId;
        private String userName;
        private String userAvatar;
        private String targetType;
        private Long targetId;
        private String targetContent; // 目标内容预览

        private String category;      // 举报类型
        private String reason;        // 详细理由

        private String status; // pending, resolved, ignored

        // 处理相关字段
        private String handleAction; // delete_post, warn_user, ban_user, ignore
        private Long adminId;
        private String adminName;
        private String handleRemark;

        @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
        private LocalDateTime createdAt;

        @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
        private LocalDateTime updatedAt;

        @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
        private LocalDateTime handledAt;
    }

    @Data
    @NoArgsConstructor
    public static class ResolveRequest {
        private String action; // delete_post, warn_user, ban_user, ignore
        private String remark;
        // ====== 新增：封禁天数（仅当action为ban_user时使用，null表示永久）======
        private Integer banDays;
    }

    @Data
    @NoArgsConstructor
    public static class CategoryOption {
        private String value;
        private String label;
        private String description;
        private boolean requiresReason;

        public CategoryOption(String value, String label, String description, boolean requiresReason) {
            this.value = value;
            this.label = label;
            this.description = description;
            this.requiresReason = requiresReason;
        }
    }

    @Data
    @NoArgsConstructor
    public static class ListResponse {
        private List<ReportResponse> data;
        private Long total;
        private Integer page;
        private Integer size;
        private Boolean success;
        private String message;

        public static ListResponse success(List<ReportResponse> data, Long total, Integer page, Integer size) {
            ListResponse response = new ListResponse();
            response.setData(data);
            response.setTotal(total);
            response.setPage(page);
            response.setSize(size);
            response.setSuccess(true);
            response.setMessage("获取成功");
            return response;
        }

        public static ListResponse error(String message) {
            ListResponse response = new ListResponse();
            response.setSuccess(false);
            response.setMessage(message);
            return response;
        }
    }

    @Data
    @NoArgsConstructor
    public static class StatsResponse {
        private Long total;
        private Long pending;
        private Long resolved;
        private Long ignored;
        private Long today;
        private Long last24h;

        // 按类型统计
        private Map<String, Long> byCategory;
        private Map<String, Long> byTargetType;

        private Boolean success;
        private String message;

        public static StatsResponse success(Map<String, Object> stats) {
            StatsResponse response = new StatsResponse();
            response.setTotal(((Number) stats.getOrDefault("total", 0L)).longValue());
            response.setPending(((Number) stats.getOrDefault("pending", 0L)).longValue());
            response.setResolved(((Number) stats.getOrDefault("resolved", 0L)).longValue());
            response.setIgnored(((Number) stats.getOrDefault("ignored", 0L)).longValue());
            response.setToday(((Number) stats.getOrDefault("today", 0L)).longValue());
            response.setLast24h(((Number) stats.getOrDefault("last24h", 0L)).longValue());

            if (stats.get("byCategory") instanceof Map) {
                response.setByCategory((Map<String, Long>) stats.get("byCategory"));
            }
            if (stats.get("byTargetType") instanceof Map) {
                response.setByTargetType((Map<String, Long>) stats.get("byTargetType"));
            }

            response.setSuccess(true);
            response.setMessage("获取成功");
            return response;
        }

        public static StatsResponse error(String message) {
            StatsResponse response = new StatsResponse();
            response.setSuccess(false);
            response.setMessage(message);
            return response;
        }
    }

    @Data
    @NoArgsConstructor
    public static class CheckResponse {
        private String targetType;
        private Long targetId;
        private Boolean reported;
        private Boolean userReported;
        private Integer reportCount;
        private Boolean success;
        private String message;

        public static CheckResponse success(String targetType, Long targetId,
                                            Boolean reported, Boolean userReported, Integer reportCount) {
            CheckResponse response = new CheckResponse();
            response.setTargetType(targetType);
            response.setTargetId(targetId);
            response.setReported(reported);
            response.setUserReported(userReported);
            response.setReportCount(reportCount);
            response.setSuccess(true);
            response.setMessage("检查成功");
            return response;
        }

        public static CheckResponse error(String message) {
            CheckResponse response = new CheckResponse();
            response.setSuccess(false);
            response.setMessage(message);
            return response;
        }
    }

    // 举报类型选项
    public static List<CategoryOption> getCategoryOptions() {
        return List.of(
                new CategoryOption("spam", "广告或垃圾信息", "包含广告推广或垃圾信息", false),
                new CategoryOption("violence", "暴力或威胁", "包含暴力、威胁或人身攻击内容", false),
                new CategoryOption("pornography", "色情或低俗内容", "包含色情、低俗或不适宜内容", false),
                new CategoryOption("harassment", "骚扰或歧视", "包含骚扰、歧视或仇恨言论", false),
                new CategoryOption("illegal", "违法违规内容", "包含违法违规或危险内容", false),
                new CategoryOption("other", "其他原因", "其他需要举报的原因", true)
        );
    }

    // 获取举报类型描述
    public static String getCategoryDescription(String category) {
        Map<String, String> descriptions = new HashMap<>();
        descriptions.put("spam", "广告或垃圾信息");
        descriptions.put("violence", "暴力或威胁");
        descriptions.put("pornography", "色情或低俗内容");
        descriptions.put("harassment", "骚扰或歧视");
        descriptions.put("illegal", "违法违规内容");
        descriptions.put("other", "其他原因");

        return descriptions.getOrDefault(category, "未知类型");
    }
}