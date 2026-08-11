// CommentService.java
package com.soundscape.service;

import com.soundscape.dto.CommentDTO;
import com.soundscape.entry.CommunityPost;
import com.soundscape.entry.User;
import com.soundscape.repository.CommentLikeRepository;
import com.soundscape.repository.CommunityPostRepository;
import com.soundscape.repository.UserRepository;
import jakarta.transaction.Transactional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

@Service
public class CommentService {

    private static final Logger log = LoggerFactory.getLogger(CommentService.class);

    @Autowired
    private CommunityPostRepository commentRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private LikeService likeService;

    @Autowired
    private CommentLikeRepository commentLikeRepository;

    @Autowired
    private NotificationService notificationService;

    /**
     * 创建评论
     */
    @Transactional
    public CommentDTO createComment(CommentDTO.CreateRequest request, Long userId) {
        // 验证用户ID
        if (userId == null || userId <= 0) {
            throw new IllegalArgumentException("用户ID不能为空");
        }

        // 验证内容
        if (request.getContent() == null || request.getContent().trim().isEmpty()) {
            throw new IllegalArgumentException("评论内容不能为空");
        }

        // 验证目标类型
        String targetType = request.getTargetType();
        if (targetType == null || (!targetType.equals("song") && !targetType.equals("post"))) {
            throw new IllegalArgumentException("目标类型必须为'song'或'post'");
        }

        // 验证目标ID
        Long targetId = request.getTargetId();
        if (targetId == null || targetId <= 0) {
            throw new IllegalArgumentException("目标ID不能为空");
        }

        // 创建评论实体
        CommunityPost comment = new CommunityPost();
        comment.setUserId(userId);
        comment.setContent(request.getContent().trim());
        comment.setType("comment");

        // 根据目标类型设置不同的字段
        if ("song".equals(targetType)) {
            comment.setSongId(targetId);
            comment.setPostId(null);
        } else if ("post".equals(targetType)) {
            comment.setPostId(targetId);
            comment.setSongId(null);
        }

        // 设置父评论ID
        comment.setParentId(request.getParentId());

        // 初始化统计字段
        comment.setLikeCount(0);
        comment.setCommentCount(0);
        comment.setShareCount(0);
        comment.setIsPinned(false);
        comment.setIsDeleted(false);

        // 保存评论
        CommunityPost savedComment = commentRepository.save(comment);

        System.out.println("评论创建成功，ID: " + savedComment.getId() + ", 用户ID: " + userId);

        // 如果是回复评论，更新父评论的评论数
        if (request.getParentId() != null) {
            int updated = commentRepository.updateCommentCount(request.getParentId(), 1);
            System.out.println("更新父评论" + request.getParentId() + "的评论数，结果: " + updated);
        }

        // ---------- 互动通知 ----------
        try {
            if ("post".equals(targetType)) {
                // 获取被评论的帖子
                commentRepository.findById(targetId).ifPresent(post -> {
                    if (!post.getUserId().equals(userId)) { // 排除自己评论自己
                        String relatedPath = "/post/" + targetId;
                        // 如果是回复
                        if (request.getParentId() != null) {
                            commentRepository.findById(request.getParentId()).ifPresent(parent -> {
                                if (!parent.getUserId().equals(userId)) {
                                    notificationService.createNotification(
                                            parent.getUserId(),
                                            "回复通知",
                                            "用户 " + getUserName(userId) + " 回复了你的评论",
                                            "interaction",
                                            relatedPath
                                    );
                                }
                            });
                        } else {
                            // 直接评论帖子
                            notificationService.createNotification(
                                    post.getUserId(),
                                    "新评论",
                                    "用户 " + getUserName(userId) + " 评论了你的帖子",
                                    "interaction",
                                    relatedPath
                            );
                        }
                    }
                });
            }
            // 若需支持歌曲评论通知，可在此处补充类似逻辑
        } catch (Exception e) {
            log.error("发送评论通知失败", e);
        }
        // ---------- 通知结束 ----------

        // 转换为DTO并返回
        CommentDTO dto = convertToDTO(savedComment, userId);
        dto.setTargetType(targetType);
        dto.setTargetId(targetId);

        System.out.println("转换后的评论DTO: " + dto);

        return dto;
    }

    /**
     * 获取歌曲评论列表
     */
    public CommentDTO.CommentListResponse getSongComments(Long songId, Long userId, Integer page, Integer size) {
        return getCommentsByTarget(songId, "song", userId, page, size);
    }

    /**
     * 获取帖子评论列表
     */
    public CommentDTO.CommentListResponse getPostComments(Long postId, Long userId, Integer page, Integer size) {
        return getCommentsByTarget(postId, "post", userId, page, size);
    }

    /**
     * 通用评论查询方法
     */
    private CommentDTO.CommentListResponse getCommentsByTarget(Long targetId, String targetType, Long userId, Integer page, Integer size) {
        System.out.println("查询" + targetType + "评论，ID: " + targetId + ", 用户ID: " + userId);

        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "isPinned", "createdAt"));

        Page<CommunityPost> commentPage;
        if ("song".equals(targetType)) {
            commentPage = commentRepository.findBySongId(targetId, pageable);
        } else if ("post".equals(targetType)) {
            commentPage = commentRepository.findByPostId(targetId, pageable);
        } else {
            commentPage = Page.empty(pageable);
        }

        System.out.println("查询到" + commentPage.getTotalElements() + "条评论");

        List<Long> commentIds = new ArrayList<>();
        Set<Long> userIds = new HashSet<>();

        for (CommunityPost comment : commentPage.getContent()) {
            commentIds.add(comment.getId());
            userIds.add(comment.getUserId());
        }

        Map<Long, User> userMap = getUserMap(new ArrayList<>(userIds));

        // 批量查回复（一次查询替代 N 次，修复 N+1）
        List<CommunityPost> allReplies = commentRepository.findRepliesByParentIdIn(commentIds);
        Map<Long, List<CommunityPost>> repliesMap = allReplies.stream()
                .filter(r -> r.getParentId() != null)
                .collect(Collectors.groupingBy(CommunityPost::getParentId));
        for (CommunityPost reply : allReplies) {
            userIds.add(reply.getUserId());
        }

        if (!userIds.isEmpty()) {
            userMap.putAll(getUserMap(new ArrayList<>(userIds)));
        }

        // 批量查当前用户点赞状态（一次查询替代 N 次，修复 N+1）
        List<Long> allCommentIds = new ArrayList<>(commentIds);
        allCommentIds.addAll(allReplies.stream().map(CommunityPost::getId).collect(Collectors.toList()));
        Set<Long> likedIds = new HashSet<>();
        if (userId != null && userId > 0 && !allCommentIds.isEmpty()) {
            likedIds.addAll(commentLikeRepository.findLikedCommentIdsInList(allCommentIds, userId));
        }

        List<CommentDTO> commentDTOs = commentPage.getContent().stream()
                .map(comment -> {
                    CommentDTO dto = convertToDTO(comment, userId, userMap, likedIds);

                    // 设置目标类型和ID
                    if (comment.getSongId() != null) {
                        dto.setTargetType("song");
                        dto.setTargetId(comment.getSongId());
                    } else if (comment.getPostId() != null) {
                        dto.setTargetType("post");
                        dto.setTargetId(comment.getPostId());
                    }

                    List<CommunityPost> replies = repliesMap.getOrDefault(comment.getId(), new ArrayList<>());
                    List<CommentDTO> replyDTOs = replies.stream()
                            .map(reply -> {
                                CommentDTO replyDto = convertToDTO(reply, userId, userMap, likedIds);
                                if (reply.getSongId() != null) {
                                    replyDto.setTargetType("song");
                                    replyDto.setTargetId(reply.getSongId());
                                } else if (reply.getPostId() != null) {
                                    replyDto.setTargetType("post");
                                    replyDto.setTargetId(reply.getPostId());
                                }
                                return replyDto;
                            })
                            .collect(Collectors.toList());
                    dto.setReplies(replyDTOs);
                    return dto;
                })
                .collect(Collectors.toList());

        return CommentDTO.CommentListResponse.success(
                commentDTOs,
                commentPage.getTotalElements(),
                page,
                size
        );
    }

    /**
     * 点赞评论
     */
    @Transactional
    public boolean likeComment(Long commentId, Long userId) {
        if (userId == null || userId <= 0) {
            throw new IllegalArgumentException("用户ID不能为空");
        }

        if (likeService.hasLikedComment(commentId, userId)) {
            return false;
        }

        int updated = commentRepository.updateLikeCount(commentId, 1);
        likeService.saveCommentLike(commentId, userId);

        // ---------- 点赞通知 ----------
        if (updated > 0) {
            try {
                commentRepository.findById(commentId).ifPresent(comment -> {
                    if (!comment.getUserId().equals(userId)) {
                        String relatedPath;
                        if (comment.getPostId() != null) {
                            relatedPath = "/post/" + comment.getPostId();
                        } else if (comment.getSongId() != null) {
                            relatedPath = "/song/" + comment.getSongId();
                        } else {
                            relatedPath = "/";
                        }
                        notificationService.createNotification(
                                comment.getUserId(),
                                "点赞通知",
                                "用户 " + getUserName(userId) + " 点赞了你的评论",
                                "interaction",
                                relatedPath
                        );
                    }
                });
            } catch (Exception e) {
                log.error("发送点赞通知失败", e);
            }
        }
        // ---------- 通知结束 ----------

        return updated > 0;
    }

    /**
     * 取消点赞
     */
    @Transactional
    public boolean unlikeComment(Long commentId, Long userId) {
        if (userId == null || userId <= 0) {
            throw new IllegalArgumentException("用户ID不能为空");
        }

        if (!likeService.hasLikedComment(commentId, userId)) {
            return false;
        }

        int updated = commentRepository.updateLikeCount(commentId, -1);
        likeService.deleteCommentLike(commentId, userId);

        return updated > 0;
    }

    /**
     * 删除评论
     */
    @Transactional
    public boolean deleteComment(Long commentId, Long userId) {
        if (userId == null || userId <= 0) {
            throw new IllegalArgumentException("用户ID不能为空");
        }

        CommunityPost comment = commentRepository.findById(commentId).orElse(null);

        if (comment == null || comment.getIsDeleted()) {
            return false;
        }

        if (!comment.getUserId().equals(userId)) {
            return false;
        }

        comment.setIsDeleted(true);
        commentRepository.save(comment);

        // 如果是回复，减少父评论的评论数
        if (comment.getParentId() != null) {
            commentRepository.updateCommentCount(comment.getParentId(), -1);
        }

        return true;
    }

    /**
     * 获取评论详情
     */
    public CommentDTO getCommentDetail(Long commentId, Long userId) {
        CommunityPost comment = commentRepository.findCommentById(commentId);

        if (comment == null || comment.getIsDeleted()) {
            return null;
        }

        CommentDTO dto = convertToDTO(comment, userId);

        // 设置目标类型和ID
        if (comment.getSongId() != null) {
            dto.setTargetType("song");
            dto.setTargetId(comment.getSongId());
        } else if (comment.getPostId() != null) {
            dto.setTargetType("post");
            dto.setTargetId(comment.getPostId());
        }

        return dto;
    }

    /**
     * 转换实体为DTO
     */
    private CommentDTO convertToDTO(CommunityPost comment, Long currentUserId) {
        User user = userRepository.findById(comment.getUserId()).orElse(null);
        return convertToDTO(comment, currentUserId,
                user != null ? Map.of(comment.getUserId(), user) : new HashMap<>());
    }

    /**
     * 转换实体为DTO（带用户信息缓存）
     */
    private CommentDTO convertToDTO(CommunityPost comment, Long currentUserId, Map<Long, User> userMap) {
        return convertToDTO(comment, currentUserId, userMap, null);
    }

    /**
     * 转换实体为DTO（带用户信息缓存 + 批量点赞状态）
     */
    private CommentDTO convertToDTO(CommunityPost comment, Long currentUserId, Map<Long, User> userMap,
                                    Set<Long> likedCommentIds) {
        CommentDTO dto = new CommentDTO();
        dto.setId(comment.getId());
        dto.setUserId(comment.getUserId());
        dto.setContent(comment.getContent());
        dto.setSongId(comment.getSongId());
        dto.setPostId(comment.getPostId());
        dto.setParentId(comment.getParentId());
        dto.setLikeCount(comment.getLikeCount());
        dto.setCommentCount(comment.getCommentCount());
        dto.setShareCount(comment.getShareCount());
        dto.setCreatedAt(comment.getCreatedAt());
        dto.setUpdatedAt(comment.getUpdatedAt());

        User user = userMap.get(comment.getUserId());
        if (user != null) {
            dto.setUserName(user.getUsername());
            dto.setUserAvatar(user.getAvatarUrl() != null ? user.getAvatarUrl() : getDefaultAvatarUrl(user.getUsername()));
            dto.setUserType(user.getUserType());
        } else {
            dto.setUserName("未知用户");
            dto.setUserAvatar(getDefaultAvatarUrl(null));
        }

        // 检查当前用户是否已点赞（批量场景直接用集合判断，避免逐条查询）
        if (likedCommentIds != null) {
            dto.setIsLiked(likedCommentIds.contains(comment.getId()));
        } else if (currentUserId != null && currentUserId > 0) {
            dto.setIsLiked(likeService.hasLikedComment(comment.getId(), currentUserId));
        } else {
            dto.setIsLiked(false);
        }

        return dto;
    }

    /**
     * 批量获取用户信息
     */
    private Map<Long, User> getUserMap(List<Long> userIds) {
        List<Long> distinctUserIds = userIds.stream()
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());

        if (distinctUserIds.isEmpty()) {
            return new HashMap<>();
        }

        List<User> users = userRepository.findAllById(distinctUserIds);
        return users.stream()
                .collect(Collectors.toMap(User::getId, user -> user));
    }

    /**
     * 获取默认头像URL
     */
    private String getDefaultAvatarUrl(String username) {
        if (username == null || username.isEmpty()) {
            return "https://picsum.photos/40/40?random=default";
        }

        int hash = Math.abs(username.hashCode());
        int randomId = hash % 100 + 1;
        return "https://picsum.photos/40/40?random=" + randomId;
    }

    /**
     * 统计帖子评论数量
     */
    public Integer countPostComments(Long postId) {
        return Math.toIntExact(commentRepository.countByPostIdAndIsDeletedFalse(postId));
    }

    /**
     * 统计歌曲评论数量
     */
    public Long countSongComments(Long songId) {
        return commentRepository.countBySongIdAndIsDeletedFalse(songId);
    }

    /**
     * 获取评论的目标类型
     */
    public String getCommentTargetType(Long commentId) {
        CommunityPost comment = commentRepository.findCommentById(commentId);
        if (comment == null) {
            return null;
        }

        if (comment.getSongId() != null) {
            return "song";
        } else if (comment.getPostId() != null) {
            return "post";
        }

        return null;
    }

    /**
     * 批量获取评论详情
     */
    public List<CommentDTO> getCommentDetails(List<Long> commentIds, Long userId) {
        List<CommunityPost> comments = commentRepository.findAllById(commentIds);
        Map<Long, User> userMap = getUserMap(comments.stream()
                .map(CommunityPost::getUserId)
                .collect(Collectors.toList()));

        return comments.stream()
                .filter(comment -> !comment.getIsDeleted())
                .map(comment -> {
                    CommentDTO dto = convertToDTO(comment, userId, userMap);
                    if (comment.getSongId() != null) {
                        dto.setTargetType("song");
                        dto.setTargetId(comment.getSongId());
                    } else if (comment.getPostId() != null) {
                        dto.setTargetType("post");
                        dto.setTargetId(comment.getPostId());
                    }
                    return dto;
                })
                .collect(Collectors.toList());
    }

    /**
     * 获取用户名（辅助方法）
     */
    private String getUserName(Long userId) {
        return userRepository.findById(userId)
                .map(User::getUsername)
                .orElse("未知用户");
    }
}