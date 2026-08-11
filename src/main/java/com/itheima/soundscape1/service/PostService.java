package com.itheima.soundscape1.service;

import com.itheima.soundscape1.dto.PostDTO;
import com.itheima.soundscape1.entry.CommunityPost;
import com.itheima.soundscape1.entry.Product;
import com.itheima.soundscape1.entry.Song;
import com.itheima.soundscape1.entry.User;
import com.itheima.soundscape1.repository.CommunityPostRepository;
import com.itheima.soundscape1.repository.ProductRepository;
import com.itheima.soundscape1.repository.SongRepository;
import com.itheima.soundscape1.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class PostService {

    private static final Logger logger = LoggerFactory.getLogger(PostService.class);

    @Autowired
    private CommunityPostRepository postRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private CommentService commentService;

    @Autowired
    private LikeService likeService;

    @Autowired
    @Lazy
    private HotScoreService hotScoreService;

    @Autowired
    private SongRepository songRepository;

    @Autowired
    private ProductRepository productRepository;

    // ========== 核心帖子业务方法 ==========

    @Transactional
    public PostDTO createPost(PostDTO.CreateRequest request, Long userId) {
        logger.info("创建帖子，用户ID: {}, 内容长度: {}, 关联歌曲ID: {}, 关联商品ID: {}",
                userId,
                request.getContent() != null ? request.getContent().length() : 0,
                request.getSongId(),
                request.getSharedProductId());

        if (request.getContent() == null || request.getContent().trim().isEmpty()) {
            throw new IllegalArgumentException("帖子内容不能为空");
        }

        CommunityPost post = new CommunityPost();
        post.setUserId(userId);
        post.setContent(request.getContent().trim());

        // ===== 修改点：根据关联资源设置type =====
        if (request.getSongId() != null) {
            post.setType("audio");          // 关联歌曲的动态
        } else if (request.getSharedProductId() != null) {
            post.setType("product");        // 关联商品的动态
        } else {
            post.setType("post");            // 普通动态
        }

        if (request.getTopics() != null && !request.getTopics().isEmpty()) {
            post.setTopics(String.join(",", request.getTopics()));
        }
        if (request.getLocation() != null && !request.getLocation().trim().isEmpty()) {
            post.setLocation(request.getLocation().trim());
        }
        if (request.getSharedProductId() != null) {
            post.setSharedProductId(request.getSharedProductId());
        }
        // ========== 新增：设置关联歌曲 ==========
        if (request.getSongId() != null) {
            post.setSongId(request.getSongId());
        }
        if (request.getImages() != null && !request.getImages().isEmpty()) {
            post.setImages(String.join(",", request.getImages()));
        }

        post.setLikeCount(0);
        post.setCommentCount(0);
        post.setShareCount(0);
        post.setViewCount(0);
        post.setHotScore(0);
        post.setIsRecommended(false);
        post.setIsPinned(false);
        post.setIsDeleted(false);

        CommunityPost savedPost = postRepository.save(post);
        logger.info("帖子创建成功，ID: {}, 类型: {}", savedPost.getId(), savedPost.getType());

        return convertToDTO(savedPost, userId);
    }

    public PostDTO getPostDetail(Long postId, Long userId) {
        logger.info("获取帖子详情，帖子ID: {}, 当前用户ID: {}", postId, userId);

        CommunityPost post = postRepository.findPostById(postId);
        if (post == null) {
            logger.warn("帖子不存在，ID: {}", postId);
            return null;
        }

        if (userId != null && !userId.equals(post.getUserId())) {
            postRepository.incrementViewCount(postId);
        }

        return convertToDTO(post, userId);
    }

    /**
     * 获取帖子列表（分页）- 包含所有非评论类型的帖子（post, audio, video等）
     */
    public List<PostDTO> getPosts(Integer page, Integer size, Long userId) {
        logger.info("获取帖子列表，页码: {}, 每页大小: {}, 当前用户ID: {}", page, size, userId);

        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "isPinned", "createdAt"));
        Page<CommunityPost> postPage = postRepository.findNonCommentPosts(pageable);

        logger.info("查询结果 - 总数: {}, 当前页记录数: {}",
                postPage.getTotalElements(), postPage.getContent().size());

        return postPage.getContent().stream()
                .map(post -> convertToDTO(post, userId))
                .collect(Collectors.toList());
    }

    // ===== 新增：按类型查询帖子列表 =====
    public List<PostDTO> getPostsByType(String type, Integer page, Integer size, Long userId) {
        logger.info("获取帖子列表，类型: {}, 页码: {}, 每页大小: {}, 当前用户ID: {}", type, page, size, userId);
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "isPinned", "createdAt"));
        Page<CommunityPost> postPage = postRepository.findByTypeAndIsDeletedFalse(type, pageable);
        logger.info("查询结果 - 总数: {}, 当前页记录数: {}", postPage.getTotalElements(), postPage.getContent().size());
        return postPage.getContent().stream()
                .map(post -> convertToDTO(post, userId))
                .collect(Collectors.toList());
    }

    public List<PostDTO> getHotPosts(Integer page, Integer size, Long userId) {
        logger.info("获取热门帖子列表，页码: {}, 每页大小: {}, 当前用户ID: {}", page, size, userId);

        Page<PostDTO> postPage = hotScoreService.getHotPosts(page, size, userId);
        logger.info("热门帖子查询结果 - 总数: {}, 当前页记录数: {}",
                postPage.getTotalElements(), postPage.getContent().size());

        return postPage.getContent();
    }

    public List<PostDTO> getUserPosts(Long userId, Integer page, Integer size) {
        logger.info("获取用户帖子，用户ID: {}, 页码: {}, 每页大小: {}", userId, page, size);

        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<CommunityPost> postPage = postRepository.findByTypeAndUserIdAndIsDeletedFalse("post", userId, pageable);

        logger.info("查询结果 - 用户ID: {}, 帖子总数: {}, 当前页记录数: {}",
                userId, postPage.getTotalElements(), postPage.getContent().size());

        return postPage.getContent().stream()
                .map(post -> convertToDTO(post, userId))
                .collect(Collectors.toList());
    }

    // ========== 新增：搜索帖子 ==========
    public Page<PostDTO> searchPosts(String keyword, Integer page, Integer size, Long userId) {
        logger.info("搜索帖子，关键词: {}, 页码: {}, 每页大小: {}, 当前用户ID: {}", keyword, page, size, userId);
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<CommunityPost> postPage = postRepository.searchPosts(keyword, pageable);
        logger.info("搜索结果 - 总数: {}, 当前页记录数: {}", postPage.getTotalElements(), postPage.getContent().size());
        return postPage.map(post -> convertToDTO(post, userId));
    }

    @Transactional
    public boolean likePost(Long postId, Long userId) {
        logger.info("点赞帖子，帖子ID: {}, 用户ID: {}", postId, userId);

        CommunityPost post = postRepository.findPostById(postId);
        if (post == null) {
            logger.warn("点赞失败，帖子不存在，ID: {}", postId);
            return false;
        }

        if (likeService.hasLikedPost(postId, userId)) {
            logger.warn("点赞失败，用户已点赞过该帖子，帖子ID: {}, 用户ID: {}", postId, userId);
            return false;
        }

        post.setLikeCount(post.getLikeCount() + 1);
        int newHotScore = (post.getHotScore() != null ? post.getHotScore() : 0) + 10;
        post.setHotScore(newHotScore);
        post.setHotUpdatedAt(LocalDateTime.now());

        postRepository.save(post);
        logger.info("点赞成功，帖子ID: {}, 新点赞数: {}, 新热度值: {}", postId, post.getLikeCount(), newHotScore);

        likeService.savePostLike(postId, userId);
        return true;
    }

    @Transactional
    public boolean unlikePost(Long postId, Long userId) {
        logger.info("取消点赞帖子，帖子ID: {}, 用户ID: {}", postId, userId);

        CommunityPost post = postRepository.findPostById(postId);
        if (post == null) {
            logger.warn("取消点赞失败，帖子不存在，ID: {}", postId);
            return false;
        }

        if (!likeService.hasLikedPost(postId, userId)) {
            logger.warn("取消点赞失败，用户未点赞过该帖子，帖子ID: {}, 用户ID: {}", postId, userId);
            return false;
        }

        post.setLikeCount(post.getLikeCount() - 1);
        int newHotScore = Math.max(0, (post.getHotScore() != null ? post.getHotScore() : 0) - 10);
        post.setHotScore(newHotScore);
        post.setHotUpdatedAt(LocalDateTime.now());

        postRepository.save(post);
        logger.info("取消点赞成功，帖子ID: {}, 新点赞数: {}, 新热度值: {}", postId, post.getLikeCount(), newHotScore);

        likeService.deletePostLike(postId, userId);
        return true;
    }

    @Transactional
    public boolean deletePost(Long postId, Long userId) {
        logger.info("删除帖子，帖子ID: {}, 操作用户ID: {}", postId, userId);

        CommunityPost post = postRepository.findPostById(postId);
        if (post == null) {
            logger.warn("删除失败，帖子不存在，ID: {}", postId);
            return false;
        }

        if (!post.getUserId().equals(userId)) {
            logger.warn("删除失败，权限不足，帖子所有者ID: {}, 操作用户ID: {}", post.getUserId(), userId);
            return false;
        }

        post.setIsDeleted(true);
        postRepository.save(post);
        logger.info("帖子删除成功，ID: {}", postId);
        return true;
    }

    public PostDTO convertToDTO(CommunityPost post, Long currentUserId) {
        PostDTO dto = new PostDTO();
        dto.setId(post.getId());
        dto.setUserId(post.getUserId());
        dto.setType(post.getType());   // ===== 设置type =====
        dto.setContent(post.getContent());
        dto.setLikeCount(post.getLikeCount());
        dto.setCommentCount(post.getCommentCount());
        dto.setShareCount(post.getShareCount());

        dto.setViewCount(post.getViewCount() != null ? post.getViewCount() : 0);
        dto.setHotScore(post.getHotScore() != null ? post.getHotScore() : 0);
        dto.setIsRecommended(post.getIsRecommended() != null ? post.getIsRecommended() : false);
        dto.setRecommendReason(post.getRecommendReason());

        dto.setCreatedAt(post.getCreatedAt() != null ? post.getCreatedAt() :
                (post.getUpdatedAt() != null ? post.getUpdatedAt() : LocalDateTime.now()));
        dto.setUpdatedAt(post.getUpdatedAt());
        dto.setIsPinned(post.getIsPinned());

        if (post.getTopics() != null && !post.getTopics().isEmpty()) {
            dto.setTopics(Arrays.asList(post.getTopics().split(",")));
        }
        dto.setLocation(post.getLocation());

        // ===== 关键修改：设置 sharedProductId =====
        dto.setSharedProductId(post.getSharedProductId());

        if (post.getImages() != null && !post.getImages().isEmpty()) {
            dto.setImages(Arrays.asList(post.getImages().split(",")));
        }

        // 填充商品详细信息
        if (post.getSharedProductId() != null) {
            productRepository.findById(post.getSharedProductId()).ifPresent(product -> {
                dto.setSharedProductName(product.getName());
                dto.setSharedProductPrice(product.getPrice());
                dto.setSharedProductCover(product.getCover());
            });
        }

        // 填充歌曲信息
        if (post.getSongId() != null) {
            songRepository.findById(post.getSongId()).ifPresent(song -> {
                dto.setSongId(song.getId());
                dto.setSongName(song.getSongName());
                dto.setSongArtist(song.getArtist());
                dto.setSongCover(song.getCoverUrl());
                dto.setSongAudioUrl(song.getAudioUrl());
            });
        }

        // 用户信息
        userRepository.findById(post.getUserId()).ifPresentOrElse(user -> {
            dto.setUserName(user.getUsername());
            dto.setUserAvatar(user.getAvatarUrl() != null ? user.getAvatarUrl() : getDefaultAvatarUrl(user.getUsername()));
            dto.setUserType(user.getUserType());
        }, () -> {
            dto.setUserName("未知用户");
            dto.setUserAvatar(getDefaultAvatarUrl(null));
        });

        dto.setIsLiked(likeService.hasLikedPost(post.getId(), currentUserId));
        dto.setCommentCount(commentService.countPostComments(post.getId()));

        return dto;
    }

    private String getDefaultAvatarUrl(String username) {
        if (username == null || username.isEmpty()) {
            return "https://picsum.photos/200/200?random=default";
        }
        int hash = Math.abs(username.hashCode());
        int randomId = hash % 100 + 1;
        return "https://picsum.photos/200/200?random=" + randomId;
    }

    /**
     * 内部方法：增加帖子分享计数（由统一分享服务调用）
     */
    @Transactional
    public void incrementPostShareCount(Long postId) {
        CommunityPost post = postRepository.findPostById(postId);
        if (post != null) {
            int currentCount = post.getShareCount() != null ? post.getShareCount() : 0;
            post.setShareCount(currentCount + 1);

            int currentHotScore = post.getHotScore() != null ? post.getHotScore() : 0;
            post.setHotScore(currentHotScore + 5);
            post.setHotUpdatedAt(LocalDateTime.now());

            postRepository.save(post);
            logger.debug("帖子分享计数增加，帖子ID：{}，新分享数：{}，新热度：{}",
                    postId, post.getShareCount(), post.getHotScore());
        }
    }
}