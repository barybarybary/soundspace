package com.itheima.soundscape1.service;

import com.itheima.soundscape1.entry.Topic;
import com.itheima.soundscape1.entry.CommunityPost;
import com.itheima.soundscape1.entry.User;
import com.itheima.soundscape1.repository.TopicRepository;
import com.itheima.soundscape1.repository.CommunityPostRepository;
import com.itheima.soundscape1.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class TopicService {

    @Autowired
    private TopicRepository topicRepository;

    @Autowired
    private CommunityPostRepository communityPostRepository;

    @Autowired
    private UserRepository userRepository;

    // 获取所有正常状态的话题（支持分页、筛选和搜索）
    public Map<String, Object> getAllTopics(int page, int pageSize, String filter, String keyword) {
        Map<String, Object> result = new HashMap<>();

        try {
            // 分页计算
            Pageable pageable = PageRequest.of(page - 1, pageSize); // page从0开始

            // 根据过滤条件和关键词构建查询
            Page<Topic> topicPage;

            if (keyword != null && !keyword.trim().isEmpty()) {
                // 有搜索关键词
                topicPage = topicRepository.findByTitleContainingAndStatus(keyword.trim(), 1, pageable);
            } else {
                // 根据filter类型排序
                if ("new".equals(filter)) {
                    topicPage = topicRepository.findByStatusOrderByCreatedTimeDesc(1, pageable);
                } else if ("trending".equals(filter)) {
                    // 趋势话题：讨论数/浏览数比例高的
                    // 由于JPA不支持复杂计算排序，我们获取所有数据后手动计算
                    List<Topic> allTopics = topicRepository.findByStatus(1);

                    // 计算趋势值并排序
                    allTopics.sort((a, b) -> {
                        double ratioA = (a.getDiscussionCount() == 0 || a.getViewCount() == 0) ? 0 :
                                (double) a.getDiscussionCount() / a.getViewCount();
                        double ratioB = (b.getDiscussionCount() == 0 || b.getViewCount() == 0) ? 0 :
                                (double) b.getDiscussionCount() / b.getViewCount();
                        return Double.compare(ratioB, ratioA);
                    });

                    // 手动分页
                    int start = (page - 1) * pageSize;
                    int end = Math.min(start + pageSize, allTopics.size());
                    List<Topic> paginatedTopics = new ArrayList<>();
                    if (start < allTopics.size()) {
                        paginatedTopics = allTopics.subList(start, end);
                    }

                    result.put("success", true);
                    result.put("topics", paginatedTopics);
                    result.put("total", allTopics.size());
                    result.put("totalPages", (int) Math.ceil((double) allTopics.size() / pageSize));
                    result.put("currentPage", page);
                    result.put("pageSize", pageSize);
                    return result;
                } else {
                    // 默认：热门话题
                    topicPage = topicRepository.findByStatusAndIsHot(1, true, pageable);
                }
            }

            result.put("success", true);
            result.put("topics", topicPage.getContent());
            result.put("total", topicPage.getTotalElements());
            result.put("totalPages", topicPage.getTotalPages());
            result.put("currentPage", page);
            result.put("pageSize", pageSize);
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "获取话题列表失败: " + e.getMessage());
        }

        return result;
    }

    // 获取热门话题
    public Map<String, Object> getHotTopics() {
        Map<String, Object> result = new HashMap<>();

        try {
            List<Topic> topics = topicRepository.findByStatusAndIsHot(1, true);
            result.put("success", true);
            result.put("topics", topics);
            result.put("total", topics.size());
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "获取热门话题失败: " + e.getMessage());
        }

        return result;
    }

    // 获取话题详情
    @Transactional
    public Map<String, Object> getTopicById(Long topicId) {
        Map<String, Object> result = new HashMap<>();

        try {
            Topic topic = topicRepository.findById(topicId).orElse(null);
            if (topic != null) {
                // 增加浏览数
                topic.setViewCount(topic.getViewCount() + 1);
                topicRepository.save(topic);

                result.put("success", true);
                result.put("topic", topic);
            } else {
                result.put("success", false);
                result.put("message", "话题不存在");
            }
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "获取话题详情失败: " + e.getMessage());
        }

        return result;
    }

    /**
     * 获取话题相关帖子
     */
    public Map<String, Object> getTopicPosts(Long topicId, int page, int pageSize) {
        Map<String, Object> result = new HashMap<>();

        try {
            // 1. 获取话题信息
            Topic topic = topicRepository.findById(topicId).orElse(null);
            if (topic == null || topic.getStatus() != 1) {
                result.put("success", false);
                result.put("message", "话题不存在或已被禁用");
                return result;
            }

            String topicTitle = topic.getTitle();

            // 2. 构建查询条件：支持话题标签格式和普通格式
            String topicHashtag = "#" + topicTitle; // 话题标签格式

            // 3. 分页查询 - 使用原生SQL查询
            // 注意：这里使用JPQL的LIKE查询topics字段和content字段
            // 由于topics字段可能包含多个话题，用逗号分隔，所以需要查询包含特定话题的帖子

            // 先获取所有未删除的帖子，然后在内存中过滤
            Pageable pageable = PageRequest.of(page - 1, pageSize, Sort.by(Sort.Direction.DESC, "isPinned", "createdAt"));
            Page<CommunityPost> postPage = communityPostRepository.findByTypeAndIsDeletedFalse("post", pageable);

            // 4. 过滤包含该话题的帖子
            List<CommunityPost> filteredPosts = new ArrayList<>();
            for (CommunityPost post : postPage.getContent()) {
                // 检查帖子是否包含该话题
                boolean containsTopic = false;

                // 检查topics字段（用逗号分隔的话题列表）
                if (post.getTopics() != null && !post.getTopics().isEmpty()) {
                    String[] topics = post.getTopics().split(",");
                    for (String t : topics) {
                        if (t.trim().equals(topicTitle) || t.trim().equals(topicHashtag)) {
                            containsTopic = true;
                            break;
                        }
                    }
                }

                // 检查content字段是否包含话题标题或话题标签
                if (!containsTopic && post.getContent() != null) {
                    containsTopic = post.getContent().contains(topicTitle) ||
                            post.getContent().contains(topicHashtag);
                }

                if (containsTopic) {
                    filteredPosts.add(post);
                }
            }

            // 5. 转换数据格式
            List<Map<String, Object>> posts = convertPostsToMap(filteredPosts);

            // 6. 手动计算分页信息
            int totalPosts = filteredPosts.size();
            int totalPages = (int) Math.ceil((double) totalPosts / pageSize);

            // 获取当前页的数据
            int startIndex = (page - 1) * pageSize;
            int endIndex = Math.min(startIndex + pageSize, totalPosts);
            List<Map<String, Object>> currentPagePosts = new ArrayList<>();

            if (startIndex < totalPosts) {
                currentPagePosts = posts.subList(startIndex, endIndex);
            }

            result.put("success", true);
            result.put("posts", currentPagePosts);
            result.put("data", currentPagePosts); // 统一 data 字段
            result.put("total", totalPosts);
            result.put("totalPages", totalPages);
            result.put("currentPage", page);
            result.put("pageSize", pageSize);
            result.put("hasMore", page < totalPages);

        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "获取话题相关帖子失败: " + e.getMessage());
            e.printStackTrace();
        }

        return result;
    }

    /**
     * 转换帖子列表为前端需要的格式
     */
    private List<Map<String, Object>> convertPostsToMap(List<CommunityPost> postList) {
        List<Map<String, Object>> posts = new ArrayList<>();

        if (postList == null || postList.isEmpty()) {
            return posts;
        }

        // 收集用户ID，批量查询用户信息
        Set<Long> userIds = new HashSet<>();
        for (CommunityPost post : postList) {
            userIds.add(post.getUserId());
        }

        // 批量查询用户信息
        Map<Long, User> userMap = new HashMap<>();
        if (!userIds.isEmpty()) {
            List<User> users = userRepository.findAllById(userIds);
            for (User user : users) {
                userMap.put(user.getId(), user);
            }
        }

        // 转换每个帖子
        for (CommunityPost post : postList) {
            Map<String, Object> postData = convertPostToMap(post, userMap);
            posts.add(postData);
        }

        return posts;
    }

    /**
     * 转换单个帖子为前端需要的格式
     */
    private Map<String, Object> convertPostToMap(CommunityPost post, Map<Long, User> userMap) {
        Map<String, Object> postData = new HashMap<>();

        // 基本帖子信息
        postData.put("id", post.getId());
        postData.put("content", post.getContent());
        postData.put("likes", post.getLikeCount() != null ? post.getLikeCount() : 0);
        postData.put("comments", post.getCommentCount() != null ? post.getCommentCount() : 0);
        postData.put("shares", post.getShareCount() != null ? post.getShareCount() : 0);
        postData.put("views", post.getViewCount() != null ? post.getViewCount() : 0);

        // 时间信息（转换为时间戳毫秒数）
        if (post.getCreatedAt() != null) {
            // LocalDateTime转时间戳（毫秒）
            long timestamp = post.getCreatedAt().toEpochSecond(java.time.ZoneOffset.UTC) * 1000;
            postData.put("createdAt", timestamp);
        } else if (post.getCreatedTime() != null) {
            long timestamp = post.getCreatedTime().toEpochSecond(java.time.ZoneOffset.UTC) * 1000;
            postData.put("createdAt", timestamp);
        } else {
            postData.put("createdAt", System.currentTimeMillis());
        }

        // 用户信息
        User user = userMap.get(post.getUserId());
        Map<String, Object> userInfo = new HashMap<>();
        if (user != null) {
            userInfo.put("id", user.getId());
            userInfo.put("name", user.getUsername() != null ? user.getUsername() : "用户" + user.getId());
            // 头像URL处理
            String avatarUrl = user.getAvatarUrl();
            if (avatarUrl != null && !avatarUrl.trim().isEmpty()) {
                userInfo.put("avatar", avatarUrl);
            } else {
                // 使用默认头像
                int hash = Math.abs(Objects.hashCode(user.getUsername()));
                int randomId = hash % 100 + 1;
                userInfo.put("avatar", "https://picsum.photos/40/40?random=" + randomId);
            }
        } else {
            userInfo.put("id", post.getUserId());
            userInfo.put("name", "用户" + post.getUserId());
            userInfo.put("avatar", "https://picsum.photos/40/40?random=" + post.getUserId());
        }
        postData.put("user", userInfo);

        // 话题信息（如果有的话）
        if (post.getTopics() != null && !post.getTopics().isEmpty()) {
            postData.put("topics", Arrays.asList(post.getTopics().split(",")));
        }

        // 图片信息（如果有的话）
        if (post.getImages() != null && !post.getImages().isEmpty()) {
            postData.put("images", Arrays.asList(post.getImages().split(",")));
        }

        // 其他信息
        postData.put("type", post.getType());
        postData.put("isPinned", Boolean.TRUE.equals(post.getIsPinned()));
        postData.put("isRecommended", Boolean.TRUE.equals(post.getIsRecommended()));
        postData.put("hotScore", post.getHotScore() != null ? post.getHotScore() : 0);

        return postData;
    }

    /**
     * 在话题下创建动态（讨论）
     */
    @Transactional
    public Map<String, Object> createTopicPost(Long topicId, Map<String, Object> postData, Long userId) {
        Map<String, Object> result = new HashMap<>();

        try {
            // 1. 验证话题是否存在
            Topic topic = topicRepository.findById(topicId).orElse(null);
            if (topic == null || topic.getStatus() != 1) {
                result.put("success", false);
                result.put("message", "话题不存在或已被禁用");
                return result;
            }

            // 2. 验证用户
            User user = userRepository.findById(userId).orElse(null);
            if (user == null) {
                result.put("success", false);
                result.put("message", "用户不存在");
                return result;
            }

            // 3. 验证内容
            String content = (String) postData.get("content");
            if (content == null || content.trim().isEmpty()) {
                result.put("success", false);
                result.put("message", "内容不能为空");
                return result;
            }

            // 4. 创建社区动态
            CommunityPost post = new CommunityPost();
            post.setUserId(userId);
            post.setContent(content.trim());
            post.setType("post"); // 类型为动态，不是评论

            // 5. 设置话题关联（在topics字段中存储话题标题）
            String topicTitle = topic.getTitle();
            post.setTopics(topicTitle);

            // 6. 设置其他默认值
            post.setLikeCount(0);
            post.setCommentCount(0);
            post.setShareCount(0);
            post.setViewCount(0);
            post.setHotScore(0);
            post.setIsPinned(false);
            post.setIsDeleted(false);
            post.setIsRecommended(false);

            // 7. 保存动态
            CommunityPost savedPost = communityPostRepository.save(post);

            // 8. 更新话题统计
            int currentDiscussionCount = topic.getDiscussionCount() != null ? topic.getDiscussionCount() : 0;
            topic.setDiscussionCount(currentDiscussionCount + 1);

            // 9. 更新参与者数（简化：每个新动态都算新参与者）
            int currentParticipantCount = topic.getParticipantCount() != null ? topic.getParticipantCount() : 0;
            topic.setParticipantCount(currentParticipantCount + 1);

            // 10. 如果话题是新的，标记为不再新
            if (Boolean.TRUE.equals(topic.getIsNew())) {
                // 话题创建超过7天，标记为不再新
                if (topic.getCreatedTime() != null) {
                    LocalDateTime sevenDaysAgo = LocalDateTime.now().minusDays(7);
                    if (topic.getCreatedTime().isBefore(sevenDaysAgo)) {
                        topic.setIsNew(false);
                    }
                }
            }

            topicRepository.save(topic);

            // 11. 返回结果
            Map<Long, User> userMap = new HashMap<>();
            userMap.put(userId, user);
            Map<String, Object> postMap = convertPostToMap(savedPost, userMap);

            result.put("success", true);
            result.put("message", "动态发布成功");
            result.put("post", postMap);
            result.put("data", postMap); // 统一 data 字段
            result.put("topic", Map.of(
                    "id", topic.getId(),
                    "title", topic.getTitle(),
                    "discussionCount", topic.getDiscussionCount(),
                    "participantCount", topic.getParticipantCount()
            ));

            return result;

        } catch (Exception e) {
            System.err.println("在话题下创建动态失败: " + e.getMessage());
            e.printStackTrace();
            result.put("success", false);
            result.put("message", "发布失败: " + e.getMessage());
            return result;
        }
    }

    // 搜索话题（支持分页）
    public Map<String, Object> searchTopics(String keyword, int page, int pageSize) {
        Map<String, Object> result = new HashMap<>();

        try {
            Pageable pageable = PageRequest.of(page - 1, pageSize);
            Page<Topic> topicPage = topicRepository.findByTitleContainingAndStatus(keyword, 1, pageable);

            result.put("success", true);
            result.put("topics", topicPage.getContent());
            result.put("total", topicPage.getTotalElements());
            result.put("totalPages", topicPage.getTotalPages());
            result.put("currentPage", page);
            result.put("pageSize", pageSize);
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "搜索话题失败: " + e.getMessage());
        }

        return result;
    }

    /**
     * 创建话题
     */
    public Map<String, Object> createTopic(Map<String, Object> topicData) {
        Map<String, Object> result = new HashMap<>();

        try {
            // 验证必填字段
            if (topicData.get("title") == null || ((String) topicData.get("title")).trim().isEmpty()) {
                result.put("success", false);
                result.put("message", "话题标题不能为空");
                return result;
            }

            if (topicData.get("description") == null || ((String) topicData.get("description")).trim().isEmpty()) {
                result.put("success", false);
                result.put("message", "话题描述不能为空");
                return result;
            }

            Topic topic = new Topic();
            topic.setTitle(((String) topicData.get("title")).trim());
            topic.setDescription(((String) topicData.get("description")).trim());

            // 处理标签
            if (topicData.get("tags") != null) {
                if (topicData.get("tags") instanceof List) {
                    List<?> tagList = (List<?>) topicData.get("tags");
                    StringBuilder tagBuilder = new StringBuilder();
                    for (Object tag : tagList) {
                        if (tagBuilder.length() > 0) {
                            tagBuilder.append(",");
                        }
                        tagBuilder.append(tag.toString());
                    }
                    topic.setTags(tagBuilder.toString());
                } else if (topicData.get("tags") instanceof String) {
                    topic.setTags((String) topicData.get("tags"));
                }
            } else {
                topic.setTags("");
            }

            // 设置封面图片
            if (topicData.get("coverImage") != null && !((String) topicData.get("coverImage")).trim().isEmpty()) {
                topic.setCoverImage(((String) topicData.get("coverImage")).trim());
            } else {
                // 设置默认封面
                topic.setCoverImage("https://via.placeholder.com/400x300?text=Topic");
            }

            // 设置热门和新建状态
            topic.setIsHot(topicData.get("isHot") != null ? (Boolean) topicData.get("isHot") : false);
            topic.setIsNew(topicData.get("isNew") != null ? (Boolean) topicData.get("isNew") : true);

            // 设置状态和数据
            topic.setStatus(1); // 正常状态
            topic.setViewCount(0);
            topic.setDiscussionCount(0);
            topic.setParticipantCount(0);

            // 设置创建人
            if (topicData.get("createdBy") != null) {
                try {
                    topic.setCreatedBy(Long.parseLong(topicData.get("createdBy").toString()));
                } catch (NumberFormatException e) {
                    topic.setCreatedBy(1L); // 默认管理员
                }
            } else {
                topic.setCreatedBy(1L); // 默认管理员
            }

            Topic savedTopic = topicRepository.save(topic);

            // 记录操作日志
            System.out.println("创建话题成功: ID=" + savedTopic.getId() + ", 标题=" + savedTopic.getTitle());

            result.put("success", true);
            result.put("topic", savedTopic);
            result.put("message", "话题创建成功");

        } catch (Exception e) {
            System.err.println("创建话题失败: " + e.getMessage());
            e.printStackTrace();
            result.put("success", false);
            result.put("message", "创建话题失败: " + e.getMessage());
        }

        return result;
    }

    /**
     * 更新话题
     */
    public Map<String, Object> updateTopic(Long topicId, Map<String, Object> topicData) {
        Map<String, Object> result = new HashMap<>();

        try {
            Topic topic = topicRepository.findById(topicId).orElse(null);
            if (topic == null) {
                result.put("success", false);
                result.put("message", "话题不存在");
                return result;
            }

            // 更新标题
            if (topicData.get("title") != null && !((String) topicData.get("title")).trim().isEmpty()) {
                topic.setTitle(((String) topicData.get("title")).trim());
            }

            // 更新描述
            if (topicData.get("description") != null && !((String) topicData.get("description")).trim().isEmpty()) {
                topic.setDescription(((String) topicData.get("description")).trim());
            }

            // 更新标签
            if (topicData.get("tags") != null) {
                if (topicData.get("tags") instanceof List) {
                    List<?> tagList = (List<?>) topicData.get("tags");
                    StringBuilder tagBuilder = new StringBuilder();
                    for (Object tag : tagList) {
                        if (tagBuilder.length() > 0) {
                            tagBuilder.append(",");
                        }
                        tagBuilder.append(tag.toString());
                    }
                    topic.setTags(tagBuilder.toString());
                } else if (topicData.get("tags") instanceof String) {
                    topic.setTags((String) topicData.get("tags"));
                }
            }

            // 更新封面图片
            if (topicData.get("coverImage") != null) {
                topic.setCoverImage((String) topicData.get("coverImage"));
            }

            // 更新热门状态
            if (topicData.get("isHot") != null) {
                topic.setIsHot((Boolean) topicData.get("isHot"));
            }

            // 更新新建状态
            if (topicData.get("isNew") != null) {
                topic.setIsNew((Boolean) topicData.get("isNew"));
            }

            // 更新状态
            if (topicData.get("status") != null) {
                try {
                    Integer status = Integer.parseInt(topicData.get("status").toString());
                    topic.setStatus(status);
                } catch (NumberFormatException e) {
                    // 保持原状态
                }
            }

            // 更新统计数字
            if (topicData.get("viewCount") != null) {
                try {
                    Integer viewCount = Integer.parseInt(topicData.get("viewCount").toString());
                    topic.setViewCount(viewCount);
                } catch (NumberFormatException e) {
                    // 忽略错误
                }
            }

            if (topicData.get("discussionCount") != null) {
                try {
                    Integer discussionCount = Integer.parseInt(topicData.get("discussionCount").toString());
                    topic.setDiscussionCount(discussionCount);
                } catch (NumberFormatException e) {
                    // 忽略错误
                }
            }

            if (topicData.get("participantCount") != null) {
                try {
                    Integer participantCount = Integer.parseInt(topicData.get("participantCount").toString());
                    topic.setParticipantCount(participantCount);
                } catch (NumberFormatException e) {
                    // 忽略错误
                }
            }

            Topic updatedTopic = topicRepository.save(topic);

            System.out.println("更新话题成功: ID=" + updatedTopic.getId() + ", 标题=" + updatedTopic.getTitle());

            result.put("success", true);
            result.put("topic", updatedTopic);
            result.put("message", "话题更新成功");
            return result;

        } catch (Exception e) {
            System.err.println("更新话题失败: " + e.getMessage());
            e.printStackTrace();
            result.put("success", false);
            result.put("message", "更新话题失败: " + e.getMessage());
            return result;
        }
    }

    /**
     * 删除话题（软删除）
     */
    public Map<String, Object> deleteTopic(Long topicId) {
        Map<String, Object> result = new HashMap<>();

        try {
            Topic topic = topicRepository.findById(topicId).orElse(null);
            if (topic == null) {
                result.put("success", false);
                result.put("message", "话题不存在");
                return result;
            }

            // 软删除：标记状态为0
            topic.setStatus(0);
            Topic updatedTopic = topicRepository.save(topic);

            System.out.println("删除话题成功: ID=" + topicId + ", 标题=" + updatedTopic.getTitle());

            result.put("success", true);
            result.put("message", "话题删除成功");
            return result;

        } catch (Exception e) {
            System.err.println("删除话题失败: " + e.getMessage());
            e.printStackTrace();
            result.put("success", false);
            result.put("message", "删除话题失败: " + e.getMessage());
            return result;
        }
    }

    /**
     * 批量操作话题
     */
    public Map<String, Object> batchOperateTopics(List<Long> topicIds, String operation, Map<String, Object> params) {
        Map<String, Object> result = new HashMap<>();

        try {
            int successCount = 0;
            List<String> failedIds = new ArrayList<>();

            for (Long topicId : topicIds) {
                try {
                    Topic topic = topicRepository.findById(topicId).orElse(null);
                    if (topic == null) {
                        failedIds.add(topicId.toString());
                        continue;
                    }

                    switch (operation) {
                        case "setHot":
                            topic.setIsHot(true);
                            break;
                        case "unsetHot":
                            topic.setIsHot(false);
                            break;
                        case "setNew":
                            topic.setIsNew(true);
                            break;
                        case "unsetNew":
                            topic.setIsNew(false);
                            break;
                        case "delete":
                            topic.setStatus(0);
                            break;
                        case "restore":
                            topic.setStatus(1);
                            break;
                        default:
                            break;
                    }

                    topicRepository.save(topic);
                    successCount++;

                } catch (Exception e) {
                    failedIds.add(topicId.toString());
                }
            }

            result.put("success", true);
            result.put("successCount", successCount);
            result.put("failedCount", failedIds.size());
            result.put("failedIds", failedIds);
            result.put("message", "批量操作完成，成功" + successCount + "个，失败" + failedIds.size() + "个");

        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "批量操作失败: " + e.getMessage());
        }

        return result;
    }

    /**
     * 获取话题统计信息
     */
    public Map<String, Object> getTopicStats() {
        Map<String, Object> result = new HashMap<>();

        try {
            List<Topic> allTopics = topicRepository.findAll();

            // 统计总数
            long totalCount = allTopics.size();
            long activeCount = allTopics.stream().filter(t -> t.getStatus() == 1).count();
            long hotCount = allTopics.stream().filter(t -> Boolean.TRUE.equals(t.getIsHot())).count();
            long newCount = allTopics.stream().filter(t -> Boolean.TRUE.equals(t.getIsNew())).count();

            // 计算平均数据
            double avgViews = allTopics.stream()
                    .filter(t -> t.getViewCount() != null)
                    .mapToInt(Topic::getViewCount)
                    .average()
                    .orElse(0);

            double avgDiscussions = allTopics.stream()
                    .filter(t -> t.getDiscussionCount() != null)
                    .mapToInt(Topic::getDiscussionCount)
                    .average()
                    .orElse(0);

            double avgParticipants = allTopics.stream()
                    .filter(t -> t.getParticipantCount() != null)
                    .mapToInt(Topic::getParticipantCount)
                    .average()
                    .orElse(0);

            result.put("success", true);
            result.put("stats", Map.of(
                    "totalCount", totalCount,
                    "activeCount", activeCount,
                    "hotCount", hotCount,
                    "newCount", newCount,
                    "avgViews", Math.round(avgViews * 100.0) / 100.0,
                    "avgDiscussions", Math.round(avgDiscussions * 100.0) / 100.0,
                    "avgParticipants", Math.round(avgParticipants * 100.0) / 100.0
            ));

        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "获取统计信息失败: " + e.getMessage());
        }

        return result;
    }

    /**
     * 根据标签获取话题（支持分页）
     */
    public Map<String, Object> getTopicsByTag(String tag, int page, int pageSize) {
        Map<String, Object> result = new HashMap<>();

        try {
            Pageable pageable = PageRequest.of(page - 1, pageSize);
            Page<Topic> topicPage = topicRepository.findByTagAndStatus(tag, 1, pageable);

            result.put("success", true);
            result.put("topics", topicPage.getContent());
            result.put("total", topicPage.getTotalElements());
            result.put("totalPages", topicPage.getTotalPages());
            result.put("currentPage", page);
            result.put("pageSize", pageSize);
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "根据标签获取话题失败: " + e.getMessage());
        }

        return result;
    }

    /**
     * 根据状态获取话题（支持分页）
     */
    public Map<String, Object> getTopicsByStatus(Integer status, int page, int pageSize) {
        Map<String, Object> result = new HashMap<>();

        try {
            Pageable pageable = PageRequest.of(page - 1, pageSize);
            Page<Topic> topicPage = topicRepository.findByStatus(status, pageable);

            result.put("success", true);
            result.put("topics", topicPage.getContent());
            result.put("total", topicPage.getTotalElements());
            result.put("totalPages", topicPage.getTotalPages());
            result.put("currentPage", page);
            result.put("pageSize", pageSize);
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "根据状态获取话题失败: " + e.getMessage());
        }

        return result;
    }

    /**
     * 获取随机话题 - 用于话题页面随机刷新
     */
    public Map<String, Object> getRandomTopics(int count) {
        Map<String, Object> result = new HashMap<>();

        try {
            // 获取所有正常状态的话题
            List<Topic> allTopics = topicRepository.findByStatus(1);

            if (allTopics == null || allTopics.isEmpty()) {
                result.put("success", true);
                result.put("topics", new ArrayList<>());
                result.put("total", 0);
                result.put("message", "暂无话题");
                return result;
            }

            // 限制请求数量不超过总话题数
            int realCount = Math.min(count, allTopics.size());

            // 随机打乱话题顺序
            List<Topic> shuffledTopics = new ArrayList<>(allTopics);
            Collections.shuffle(shuffledTopics);

            // 取前count个话题
            List<Topic> randomTopics = shuffledTopics.subList(0, realCount);

            // 计算热门度得分（前端可用于排序）
            List<Map<String, Object>> topicsWithScore = new ArrayList<>();
            for (Topic topic : randomTopics) {
                Map<String, Object> topicWithScore = new HashMap<>();
                topicWithScore.put("topic", topic);
                topicWithScore.put("hotScore", calculateHotScore(topic));
                topicsWithScore.add(topicWithScore);
            }

            // 按热门度得分排序
            topicsWithScore.sort((a, b) -> {
                double scoreA = (double) a.get("hotScore");
                double scoreB = (double) b.get("hotScore");
                return Double.compare(scoreB, scoreA);
            });

            // 提取排序后的话题
            List<Topic> sortedTopics = topicsWithScore.stream()
                    .map(item -> (Topic) item.get("topic"))
                    .collect(Collectors.toList());

            result.put("success", true);
            result.put("topics", sortedTopics);
            result.put("total", sortedTopics.size());
            result.put("count", realCount);
            result.put("refreshTime", System.currentTimeMillis());

        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "获取随机话题失败: " + e.getMessage());
        }

        return result;
    }

    /**
     * 获取相关推荐话题 - 基于当前话题推荐相似话题
     */
    public Map<String, Object> getRecommendedTopics(Long topicId, int count) {
        Map<String, Object> result = new HashMap<>();

        try {
            // 如果提供了当前话题ID，获取相关话题
            if (topicId != null && topicId > 0) {
                Topic currentTopic = topicRepository.findById(topicId).orElse(null);
                if (currentTopic != null) {
                    // 基于标签推荐相似话题
                    Map<String, Object> similarResult = getTopicsBySimilarTags(currentTopic, count);
                    if (Boolean.TRUE.equals(similarResult.get("success")) &&
                            ((List<?>) similarResult.get("topics")).size() >= count) {
                        return similarResult;
                    }
                }
            }

            // 如果没有当前话题或相似话题不足，返回热门话题
            List<Topic> hotTopics = topicRepository.findByStatusAndIsHot(1, true);

            if (hotTopics == null || hotTopics.isEmpty()) {
                // 如果还没有热门话题，返回最新话题
                Pageable pageable = PageRequest.of(0, count);
                Page<Topic> topicPage = topicRepository.findByStatusOrderByCreatedTimeDesc(1, pageable);
                hotTopics = topicPage.getContent();
            }

            // 随机选择
            Collections.shuffle(hotTopics);
            int realCount = Math.min(count, hotTopics.size());
            List<Topic> recommendedTopics = hotTopics.subList(0, realCount);

            result.put("success", true);
            result.put("topics", recommendedTopics);
            result.put("total", recommendedTopics.size());
            result.put("count", realCount);

        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "获取推荐话题失败: " + e.getMessage());
        }

        return result;
    }

    /**
     * 基于相似标签获取话题
     */
    private Map<String, Object> getTopicsBySimilarTags(Topic currentTopic, int count) {
        Map<String, Object> result = new HashMap<>();

        try {
            String tags = currentTopic.getTags();
            if (tags == null || tags.trim().isEmpty()) {
                result.put("success", false);
                result.put("message", "当前话题没有标签");
                return result;
            }

            String[] tagArray = tags.split(",");
            List<String> tagList = Arrays.stream(tagArray)
                    .map(String::trim)
                    .filter(tag -> !tag.isEmpty())
                    .collect(Collectors.toList());

            // 获取所有正常状态的话题
            List<Topic> allTopics = topicRepository.findByStatus(1);
            List<Map<String, Object>> topicsWithSimilarity = new ArrayList<>();

            // 筛选有相似标签的话题（排除当前话题）
            for (Topic topic : allTopics) {
                if (topic.getId().equals(currentTopic.getId())) {
                    continue; // 跳过当前话题
                }

                if (topic.getTags() != null && !topic.getTags().trim().isEmpty()) {
                    String[] topicTags = topic.getTags().split(",");
                    List<String> topicTagList = Arrays.stream(topicTags)
                            .map(String::trim)
                            .filter(tag -> !tag.isEmpty())
                            .collect(Collectors.toList());

                    // 计算标签匹配度
                    long matchedTags = topicTagList.stream()
                            .filter(tagList::contains)
                            .count();

                    if (matchedTags > 0) {
                        // 计算相似度得分
                        Map<String, Object> topicWithScore = new HashMap<>();
                        topicWithScore.put("topic", topic);
                        double similarity = (double) matchedTags / Math.max(tagList.size(), topicTagList.size());
                        topicWithScore.put("similarity", similarity);
                        topicWithScore.put("matchedTags", matchedTags);
                        topicWithScore.put("hotScore", calculateHotScore(topic));

                        topicsWithSimilarity.add(topicWithScore);
                    }
                }
            }

            // 按综合得分排序（相似度+热门度）
            topicsWithSimilarity.sort((a, b) -> {
                double scoreA = (double) a.get("similarity") * 0.7 + (double) a.get("hotScore") * 0.3;
                double scoreB = (double) b.get("similarity") * 0.7 + (double) b.get("hotScore") * 0.3;
                return Double.compare(scoreB, scoreA);
            });

            // 取前count个
            int realCount = Math.min(count, topicsWithSimilarity.size());
            List<Topic> selectedTopics = topicsWithSimilarity.subList(0, realCount)
                    .stream()
                    .map(item -> (Topic) item.get("topic"))
                    .collect(Collectors.toList());

            result.put("success", true);
            result.put("topics", selectedTopics);
            result.put("total", selectedTopics.size());
            result.put("currentTopic", Map.of(
                    "id", currentTopic.getId(),
                    "title", currentTopic.getTitle(),
                    "tags", tagList
            ));

        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "获取相似标签话题失败: " + e.getMessage());
        }

        return result;
    }

    /**
     * 计算话题的热门度得分
     */
    private double calculateHotScore(Topic topic) {
        double score = 0.0;

        try {
            // 1. 基础互动得分
            if (topic.getDiscussionCount() != null) {
                score += topic.getDiscussionCount() * 2.0;
            }

            if (topic.getViewCount() != null) {
                score += topic.getViewCount() * 0.1;
            }

            if (topic.getParticipantCount() != null) {
                score += topic.getParticipantCount() * 1.5;
            }

            // 2. 时间衰减（新话题加分）
            if (topic.getCreatedTime() != null) {
                long daysSinceCreation = java.time.Duration.between(
                        topic.getCreatedTime(),
                        LocalDateTime.now()
                ).toDays();

                double timeDecay = Math.exp(-daysSinceCreation / 30.0); // 30天衰减周期
                score *= timeDecay;

                // 如果是7天内的新话题，额外加分
                if (daysSinceCreation <= 7) {
                    score *= 1.5;
                }
            }

            // 3. 官方标记加分
            if (Boolean.TRUE.equals(topic.getIsHot())) {
                score *= 2.0;
            }

            // 4. 新建状态加分
            if (Boolean.TRUE.equals(topic.getIsNew())) {
                score *= 1.2;
            }

        } catch (Exception e) {
            e.printStackTrace();
        }

        return Math.round(score * 100.0) / 100.0; // 保留两位小数
    }
}