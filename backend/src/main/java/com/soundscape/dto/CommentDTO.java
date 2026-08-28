// CommentDTO.java
package com.soundscape.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CommentDTO {
    private Long id;
    private Long userId;
    private String userName;
    private String userAvatar;
    private String userType;
    private String content;
    private Long songId;
    private Long postId;
    private String targetType; // song 或 post
    private Long targetId;     // 对应songId或postId
    private Long parentId;
    private Integer likeCount;
    private Integer commentCount;
    private Integer shareCount;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private Boolean isLiked;
    private List<CommentDTO> replies;

    // 创建请求
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CreateRequest {
        @NotBlank(message = "评论内容不能为空")
        private String content;

        @NotBlank(message = "评论目标类型不能为空")
        private String targetType; // song 或 post

        @NotNull(message = "评论目标ID不能为空")
        private Long targetId;     // 对应songId或postId

        private Long parentId;     // 父评论ID，可为null

        @Override
        public String toString() {
            return "CreateRequest{" +
                    "content='" + (content != null ? content.substring(0, Math.min(content.length(), 50)) : "") + '\'' +
                    ", targetType='" + targetType + '\'' +
                    ", targetId=" + targetId +
                    ", parentId=" + parentId +
                    '}';
        }
    }

    // 评论列表响应
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CommentListResponse {
        private Boolean success;
        private String message;
        private List<CommentDTO> data;
        private Long total;
        private Integer page;
        private Integer size;

        public static CommentListResponse success(List<CommentDTO> data, Long total, Integer page, Integer size) {
            CommentListResponse response = new CommentListResponse();
            response.setSuccess(true);
            response.setMessage("获取成功");
            response.setData(data);
            response.setTotal(total);
            response.setPage(page);
            response.setSize(size);
            return response;
        }

        public static CommentListResponse error(String message) {
            CommentListResponse response = new CommentListResponse();
            response.setSuccess(false);
            response.setMessage(message);
            response.setData(null);
            response.setTotal(0L);
            response.setPage(0);
            response.setSize(0);
            return response;
        }
    }
}