package com.itheima.soundscape1.service;

import com.itheima.soundscape1.entry.CommentLike;
import com.itheima.soundscape1.entry.PostLike;
import com.itheima.soundscape1.repository.CommentLikeRepository;
import com.itheima.soundscape1.repository.PostLikeRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class LikeService {

    @Autowired
    private CommentLikeRepository commentLikeRepository;

    @Autowired
    private PostLikeRepository postLikeRepository;

    /**
     * 检查用户是否点赞了评论
     */
    public boolean hasLikedComment(Long commentId, Long userId) {
        return commentLikeRepository.existsByCommentIdAndUserId(commentId, userId);
    }

    /**
     * 保存评论点赞关系
     */
    public void saveCommentLike(Long commentId, Long userId) {
        // 检查是否已存在
        if (!hasLikedComment(commentId, userId)) {
            CommentLike like = new CommentLike();
            like.setCommentId(commentId);
            like.setUserId(userId);
            commentLikeRepository.save(like);
        }
    }

    /**
     * 删除评论点赞关系
     */
    public void deleteCommentLike(Long commentId, Long userId) {
        commentLikeRepository.deleteByCommentIdAndUserId(commentId, userId);
    }

    /**
     * 检查用户是否点赞了帖子
     */
    public boolean hasLikedPost(Long postId, Long userId) {
        return postLikeRepository.existsByPostIdAndUserId(postId, userId);
    }

    /**
     * 保存帖子点赞关系
     */
    public void savePostLike(Long postId, Long userId) {
        // 检查是否已存在
        if (!hasLikedPost(postId, userId)) {
            PostLike like = new PostLike();
            like.setPostId(postId);
            like.setUserId(userId);
            postLikeRepository.save(like);
        }
    }

    /**
     * 删除帖子点赞关系
     */
    public void deletePostLike(Long postId, Long userId) {
        postLikeRepository.deleteByPostIdAndUserId(postId, userId);
    }

    /**
     * 获取评论的点赞数量
     */
    public Long getCommentLikeCount(Long commentId) {
        return (long) commentLikeRepository.countByCommentId(commentId);
    }

    /**
     * 获取帖子的点赞数量
     */
    public Long getPostLikeCount(Long postId) {
        return postLikeRepository.countByPostId(postId);
    }

    /**
     * 获取用户点赞的评论列表
     */
    public java.util.List<Long> getLikedCommentIdsByUser(Long userId) {
        return commentLikeRepository.findCommentIdsByUserId(userId);
    }

    /**
     * 获取用户点赞的帖子列表
     */
    public java.util.List<Long> getLikedPostIdsByUser(Long userId) {
        return postLikeRepository.findPostIdsByUserId(userId);
    }
}