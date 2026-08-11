package com.itheima.soundscape1.service;

import com.itheima.soundscape1.entry.Event;
import com.itheima.soundscape1.repository.EventRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;

import jakarta.persistence.criteria.Predicate;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class EventService {

    @Autowired
    private EventRepository eventRepository;

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final DateTimeFormatter DATE_ONLY_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final Random RANDOM = new Random();

    /**
     * 获取所有活动（支持分页和筛选，新增random排序）
     */
    public Map<String, Object> getAllEvents(int page, int pageSize, String type, String city,
                                            String startDate, String endDate, String sortBy,
                                            String keyword) {
        Map<String, Object> result = new HashMap<>();

        try {
            Pageable pageable;
            Page<Event> eventPage;

            // 特殊处理随机排序
            if ("random".equals(sortBy)) {
                // 使用原生SQL的随机排序
                pageable = PageRequest.of(page - 1, pageSize);
                eventPage = eventRepository.findRandomEvents(pageable);
            } else {
                // 正常构建分页和排序
                pageable = buildPageable(page, pageSize, sortBy);

                // 构建查询条件
                Specification<Event> spec = buildEventSpecification(type, city, startDate, endDate, keyword);

                if (spec != null) {
                    eventPage = eventRepository.findAll(spec, pageable);
                } else {
                    // 默认只查询售卖中的活动
                    eventPage = eventRepository.findByStatus("selling", pageable);
                }
            }

            result.put("success", true);
            result.put("events", eventPage.getContent());
            result.put("total", eventPage.getTotalElements());
            result.put("totalPages", eventPage.getTotalPages());
            result.put("currentPage", page);
            result.put("pageSize", pageSize);
            result.put("sortBy", sortBy);

        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "获取活动列表失败: " + e.getMessage());
        }

        return result;
    }

    /**
     * 构建分页和排序（新增random支持）
     */
    private Pageable buildPageable(int page, int pageSize, String sortBy) {
        Sort sort = Sort.unsorted();

        if ("soonest".equals(sortBy)) {
            sort = Sort.by("date").ascending();
        } else if ("popular".equals(sortBy)) {
            sort = Sort.by("interestedCount").descending();
        } else if ("random".equals(sortBy)) {
            // 随机排序的特殊处理
            // 注意：JPA的Sort不支持RAND()，这里我们用其他字段模拟
            // 实际查询时会在Repository层使用原生SQL的RAND()
            sort = Sort.by("id"); // 临时排序，实际查询会被覆盖
        } else {
            sort = Sort.by("createdTime").descending(); // 默认按最新发布
        }

        return PageRequest.of(page - 1, pageSize, sort);
    }

    /**
     * 构建查询条件
     */
    private Specification<Event> buildEventSpecification(String type, String city,
                                                         String startDate, String endDate,
                                                         String keyword) {
        return (root, query, criteriaBuilder) -> {
            List<Predicate> predicates = new ArrayList<>();

            // 默认只查询售卖中的活动
            predicates.add(criteriaBuilder.equal(root.get("status"), "selling"));

            if (type != null && !type.isEmpty()) {
                predicates.add(criteriaBuilder.equal(root.get("type"), type));
            }

            if (city != null && !city.isEmpty()) {
                predicates.add(criteriaBuilder.equal(root.get("city"), city));
            }

            if (keyword != null && !keyword.isEmpty()) {
                Predicate titlePredicate = criteriaBuilder.like(root.get("title"), "%" + keyword + "%");
                Predicate artistPredicate = criteriaBuilder.like(root.get("artist"), "%" + keyword + "%");
                predicates.add(criteriaBuilder.or(titlePredicate, artistPredicate));
            }

            if (startDate != null && !startDate.isEmpty()) {
                try {
                    LocalDateTime start = LocalDateTime.parse(startDate + "T00:00:00");
                    predicates.add(criteriaBuilder.greaterThanOrEqualTo(root.get("date"), start));
                } catch (Exception e) {
                    // 忽略日期解析错误
                }
            }

            if (endDate != null && !endDate.isEmpty()) {
                try {
                    LocalDateTime end = LocalDateTime.parse(endDate + "T23:59:59");
                    predicates.add(criteriaBuilder.lessThanOrEqualTo(root.get("date"), end));
                } catch (Exception e) {
                    // 忽略日期解析错误
                }
            }

            return criteriaBuilder.and(predicates.toArray(new Predicate[0]));
        };
    }

    /**
     * 获取热门活动
     */
    public Map<String, Object> getHotEvents() {
        Map<String, Object> result = new HashMap<>();

        try {
            List<Event> events = eventRepository.findHotEvents();
            result.put("success", true);
            result.put("events", events);
            result.put("total", events.size());
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "获取热门活动失败: " + e.getMessage());
        }

        return result;
    }

    /**
     * 获取即将开始的活动
     */
    public Map<String, Object> getUpcomingEvents() {
        Map<String, Object> result = new HashMap<>();

        try {
            LocalDateTime now = LocalDateTime.now();
            List<Event> events = eventRepository.findUpcomingEvents(now);
            result.put("success", true);
            result.put("events", events);
            result.put("total", events.size());
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "获取即将开始活动失败: " + e.getMessage());
        }

        return result;
    }

    /**
     * 获取活动详情
     */
    public Map<String, Object> getEventById(Long eventId) {
        Map<String, Object> result = new HashMap<>();

        try {
            return eventRepository.findById(eventId)
                    .map(event -> {
                        result.put("success", true);
                        result.put("event", event);
                        return result;
                    })
                    .orElseGet(() -> {
                        result.put("success", false);
                        result.put("message", "活动不存在");
                        return result;
                    });
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "获取活动详情失败: " + e.getMessage());
            return result;
        }
    }

    /**
     * 搜索活动（支持分页）
     */
    public Map<String, Object> searchEvents(String keyword, int page, int pageSize,
                                            String type, String city, String startDate,
                                            String endDate, String sortBy) {
        Map<String, Object> result = new HashMap<>();

        try {
            // 构建分页和排序
            Pageable pageable = buildPageable(page, pageSize, sortBy);

            // 如果有其他筛选条件，使用Specification
            Specification<Event> spec = buildEventSpecification(type, city, startDate, endDate, keyword);

            Page<Event> eventPage;
            if (spec != null) {
                eventPage = eventRepository.findAll(spec, pageable);
            } else {
                // 仅使用关键词搜索
                eventPage = eventRepository.searchEvents(keyword, pageable);
            }

            result.put("success", true);
            result.put("events", eventPage.getContent());
            result.put("total", eventPage.getTotalElements());
            result.put("totalPages", eventPage.getTotalPages());
            result.put("currentPage", page);
            result.put("pageSize", pageSize);
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "搜索活动失败: " + e.getMessage());
        }

        return result;
    }

    /**
     * 根据类型查找活动（支持分页）
     */
    public Map<String, Object> getEventsByType(String type, int page, int pageSize) {
        Map<String, Object> result = new HashMap<>();

        try {
            Pageable pageable = PageRequest.of(page - 1, pageSize);
            Page<Event> events = eventRepository.findByTypeAndStatus(type, "selling", pageable);

            result.put("success", true);
            result.put("events", events.getContent());
            result.put("total", events.getTotalElements());
            result.put("totalPages", events.getTotalPages());
            result.put("currentPage", page);
            result.put("pageSize", pageSize);
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "获取类型活动失败: " + e.getMessage());
        }

        return result;
    }

    /**
     * 根据城市查找活动（支持分页）
     */
    public Map<String, Object> getEventsByCity(String city, int page, int pageSize) {
        Map<String, Object> result = new HashMap<>();

        try {
            Pageable pageable = PageRequest.of(page - 1, pageSize);
            Page<Event> events = eventRepository.findByCityAndStatus(city, "selling", pageable);

            result.put("success", true);
            result.put("events", events.getContent());
            result.put("total", events.getTotalElements());
            result.put("totalPages", events.getTotalPages());
            result.put("currentPage", page);
            result.put("pageSize", pageSize);
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "获取城市活动失败: " + e.getMessage());
        }

        return result;
    }

    /**
     * 创建活动
     */
    public Map<String, Object> createEvent(Map<String, Object> eventData) {
        Map<String, Object> result = new HashMap<>();

        try {
            // 验证必填字段
            if (eventData.get("title") == null || ((String) eventData.get("title")).trim().isEmpty()) {
                result.put("success", false);
                result.put("message", "活动标题不能为空");
                return result;
            }

            if (eventData.get("artist") == null || ((String) eventData.get("artist")).trim().isEmpty()) {
                result.put("success", false);
                result.put("message", "艺人名称不能为空");
                return result;
            }

            if (eventData.get("type") == null || ((String) eventData.get("type")).trim().isEmpty()) {
                result.put("success", false);
                result.put("message", "活动类型不能为空");
                return result;
            }

            if (eventData.get("date") == null || ((String) eventData.get("date")).trim().isEmpty()) {
                result.put("success", false);
                result.put("message", "活动时间不能为空");
                return result;
            }

            if (eventData.get("venue") == null || ((String) eventData.get("venue")).trim().isEmpty()) {
                result.put("success", false);
                result.put("message", "活动场地不能为空");
                return result;
            }

            if (eventData.get("city") == null || ((String) eventData.get("city")).trim().isEmpty()) {
                result.put("success", false);
                result.put("message", "所在城市不能为空");
                return result;
            }

            if (eventData.get("description") == null || ((String) eventData.get("description")).trim().isEmpty()) {
                result.put("success", false);
                result.put("message", "活动描述不能为空");
                return result;
            }

            Event event = new Event();

            // 设置基本信息
            event.setTitle(((String) eventData.get("title")).trim());
            event.setArtist(((String) eventData.get("artist")).trim());
            event.setType(((String) eventData.get("type")).trim());
            event.setVenue(((String) eventData.get("venue")).trim());
            event.setCity(((String) eventData.get("city")).trim());
            event.setDescription(((String) eventData.get("description")).trim());

            // 设置详细地址
            if (eventData.get("address") != null && !((String) eventData.get("address")).trim().isEmpty()) {
                event.setAddress(((String) eventData.get("address")).trim());
            } else {
                event.setAddress("");
            }

            // 设置艺人介绍
            if (eventData.get("artistDescription") != null && !((String) eventData.get("artistDescription")).trim().isEmpty()) {
                event.setArtistDescription(((String) eventData.get("artistDescription")).trim());
            } else {
                event.setArtistDescription("");
            }

            // 解析日期时间
            try {
                String dateStr = (String) eventData.get("date");
                LocalDateTime dateTime = LocalDateTime.parse(dateStr, DATE_FORMATTER);
                event.setDate(dateTime);
            } catch (DateTimeParseException e) {
                // 尝试其他格式
                try {
                    String dateStr = (String) eventData.get("date");
                    LocalDateTime dateTime = LocalDateTime.parse(dateStr);
                    event.setDate(dateTime);
                } catch (Exception ex) {
                    result.put("success", false);
                    result.put("message", "活动时间格式错误，请使用 yyyy-MM-dd HH:mm:ss 格式");
                    return result;
                }
            }

            // 设置封面图片
            if (eventData.get("coverImage") != null && !((String) eventData.get("coverImage")).trim().isEmpty()) {
                event.setCoverImage(((String) eventData.get("coverImage")).trim());
            } else {
                // 设置默认封面
                event.setCoverImage("https://picsum.photos/400/300?random=" + System.currentTimeMillis());
            }

            // 设置费用信息
            if (eventData.get("isFree") != null) {
                event.setIsFree((Boolean) eventData.get("isFree"));
            } else {
                event.setIsFree(false);
            }

            if (!event.getIsFree()) {
                if (eventData.get("minPrice") != null) {
                    try {
                        BigDecimal minPrice = new BigDecimal(eventData.get("minPrice").toString());
                        event.setMinPrice(minPrice);
                    } catch (NumberFormatException e) {
                        event.setMinPrice(BigDecimal.ZERO);
                    }
                } else {
                    event.setMinPrice(BigDecimal.ZERO);
                }

                if (eventData.get("maxPrice") != null) {
                    try {
                        BigDecimal maxPrice = new BigDecimal(eventData.get("maxPrice").toString());
                        event.setMaxPrice(maxPrice);
                    } catch (NumberFormatException e) {
                        event.setMaxPrice(BigDecimal.ZERO);
                    }
                } else {
                    event.setMaxPrice(BigDecimal.ZERO);
                }

                // 如果最大票价小于最小票价，交换它们
                if (event.getMaxPrice().compareTo(event.getMinPrice()) < 0) {
                    BigDecimal temp = event.getMinPrice();
                    event.setMinPrice(event.getMaxPrice());
                    event.setMaxPrice(temp);
                }
            } else {
                event.setMinPrice(BigDecimal.ZERO);
                event.setMaxPrice(BigDecimal.ZERO);
            }

            // 设置状态和统计
            event.setStatus("selling");
            event.setInterestedCount(0);
            event.setCommentCount(0);

            // 设置创建人
            if (eventData.get("createdBy") != null) {
                try {
                    event.setCreatedBy(Long.parseLong(eventData.get("createdBy").toString()));
                } catch (NumberFormatException e) {
                    event.setCreatedBy(1L); // 默认管理员
                }
            } else {
                event.setCreatedBy(1L); // 默认管理员
            }

            Event savedEvent = eventRepository.save(event);

            // 记录操作日志
            System.out.println("创建活动成功: ID=" + savedEvent.getId() + ", 标题=" + savedEvent.getTitle());

            result.put("success", true);
            result.put("event", savedEvent);
            result.put("message", "活动创建成功");

        } catch (Exception e) {
            System.err.println("创建活动失败: " + e.getMessage());
            e.printStackTrace();
            result.put("success", false);
            result.put("message", "创建活动失败: " + e.getMessage());
        }

        return result;
    }

    /**
     * 更新活动
     */
    public Map<String, Object> updateEvent(Long eventId, Map<String, Object> eventData) {
        Map<String, Object> result = new HashMap<>();

        try {
            return eventRepository.findById(eventId)
                    .map(event -> {
                        // 更新基本信息
                        if (eventData.get("title") != null && !((String) eventData.get("title")).trim().isEmpty()) {
                            event.setTitle(((String) eventData.get("title")).trim());
                        }

                        if (eventData.get("artist") != null && !((String) eventData.get("artist")).trim().isEmpty()) {
                            event.setArtist(((String) eventData.get("artist")).trim());
                        }

                        if (eventData.get("type") != null && !((String) eventData.get("type")).trim().isEmpty()) {
                            event.setType(((String) eventData.get("type")).trim());
                        }

                        if (eventData.get("venue") != null && !((String) eventData.get("venue")).trim().isEmpty()) {
                            event.setVenue(((String) eventData.get("venue")).trim());
                        }

                        if (eventData.get("city") != null && !((String) eventData.get("city")).trim().isEmpty()) {
                            event.setCity(((String) eventData.get("city")).trim());
                        }

                        if (eventData.get("description") != null && !((String) eventData.get("description")).trim().isEmpty()) {
                            event.setDescription(((String) eventData.get("description")).trim());
                        }

                        if (eventData.get("address") != null) {
                            event.setAddress(((String) eventData.get("address")).trim());
                        }

                        if (eventData.get("artistDescription") != null) {
                            event.setArtistDescription(((String) eventData.get("artistDescription")).trim());
                        }

                        // 更新日期时间
                        if (eventData.get("date") != null && !((String) eventData.get("date")).trim().isEmpty()) {
                            try {
                                String dateStr = (String) eventData.get("date");
                                LocalDateTime dateTime = LocalDateTime.parse(dateStr, DATE_FORMATTER);
                                event.setDate(dateTime);
                            } catch (DateTimeParseException e) {
                                // 尝试其他格式
                                try {
                                    String dateStr = (String) eventData.get("date");
                                    LocalDateTime dateTime = LocalDateTime.parse(dateStr);
                                    event.setDate(dateTime);
                                } catch (Exception ex) {
                                    // 保持原日期
                                }
                            }
                        }

                        // 更新封面图片
                        if (eventData.get("coverImage") != null) {
                            event.setCoverImage((String) eventData.get("coverImage"));
                        }

                        // 更新费用信息
                        if (eventData.get("isFree") != null) {
                            event.setIsFree((Boolean) eventData.get("isFree"));
                        }

                        if (eventData.get("minPrice") != null) {
                            try {
                                BigDecimal minPrice = new BigDecimal(eventData.get("minPrice").toString());
                                event.setMinPrice(minPrice);
                            } catch (NumberFormatException e) {
                                // 忽略错误
                            }
                        }

                        if (eventData.get("maxPrice") != null) {
                            try {
                                BigDecimal maxPrice = new BigDecimal(eventData.get("maxPrice").toString());
                                event.setMaxPrice(maxPrice);
                            } catch (NumberFormatException e) {
                                // 忽略错误
                            }
                        }

                        // 如果最大票价小于最小票价，交换它们
                        if (event.getMaxPrice().compareTo(event.getMinPrice()) < 0) {
                            BigDecimal temp = event.getMinPrice();
                            event.setMinPrice(event.getMaxPrice());
                            event.setMaxPrice(temp);
                        }

                        // 更新状态
                        if (eventData.get("status") != null && !((String) eventData.get("status")).trim().isEmpty()) {
                            event.setStatus(((String) eventData.get("status")).trim());
                        }

                        // 更新统计数字
                        if (eventData.get("interestedCount") != null) {
                            try {
                                Integer interestedCount = Integer.parseInt(eventData.get("interestedCount").toString());
                                event.setInterestedCount(interestedCount);
                            } catch (NumberFormatException e) {
                                // 忽略错误
                            }
                        }

                        if (eventData.get("commentCount") != null) {
                            try {
                                Integer commentCount = Integer.parseInt(eventData.get("commentCount").toString());
                                event.setCommentCount(commentCount);
                            } catch (NumberFormatException e) {
                                // 忽略错误
                            }
                        }

                        event.setUpdatedTime(LocalDateTime.now());

                        Event updatedEvent = eventRepository.save(event);

                        System.out.println("更新活动成功: ID=" + updatedEvent.getId() + ", 标题=" + updatedEvent.getTitle());

                        result.put("success", true);
                        result.put("event", updatedEvent);
                        result.put("message", "活动更新成功");
                        return result;
                    })
                    .orElseGet(() -> {
                        result.put("success", false);
                        result.put("message", "活动不存在");
                        return result;
                    });
        } catch (Exception e) {
            System.err.println("更新活动失败: " + e.getMessage());
            e.printStackTrace();
            result.put("success", false);
            result.put("message", "更新活动失败: " + e.getMessage());
            return result;
        }
    }

    /**
     * 删除活动（标记为取消）
     */
    public Map<String, Object> deleteEvent(Long eventId) {
        Map<String, Object> result = new HashMap<>();

        try {
            return eventRepository.findById(eventId)
                    .map(event -> {
                        // 标记为已取消
                        event.setStatus("cancelled");
                        event.setUpdatedTime(LocalDateTime.now());
                        eventRepository.save(event);

                        System.out.println("删除活动成功: ID=" + eventId + ", 标题=" + event.getTitle());

                        result.put("success", true);
                        result.put("message", "活动删除成功");
                        return result;
                    })
                    .orElseGet(() -> {
                        result.put("success", false);
                        result.put("message", "活动不存在");
                        return result;
                    });
        } catch (Exception e) {
            System.err.println("删除活动失败: " + e.getMessage());
            e.printStackTrace();
            result.put("success", false);
            result.put("message", "删除活动失败: " + e.getMessage());
            return result;
        }
    }

    /**
     * 批量操作活动
     */
    public Map<String, Object> batchOperateEvents(List<Long> eventIds, String operation, Map<String, Object> params) {
        Map<String, Object> result = new HashMap<>();

        try {
            int successCount = 0;
            List<String> failedIds = new ArrayList<>();

            for (Long eventId : eventIds) {
                try {
                    Event event = eventRepository.findById(eventId).orElse(null);
                    if (event == null) {
                        failedIds.add(eventId.toString());
                        continue;
                    }

                    switch (operation) {
                        case "setSelling":
                            event.setStatus("selling");
                            break;
                        case "setSoldout":
                            event.setStatus("soldout");
                            break;
                        case "setCancelled":
                            event.setStatus("cancelled");
                            break;
                        case "delete":
                            event.setStatus("cancelled");
                            break;
                        case "restore":
                            event.setStatus("selling");
                            break;
                        default:
                            break;
                    }

                    event.setUpdatedTime(LocalDateTime.now());
                    eventRepository.save(event);
                    successCount++;

                } catch (Exception e) {
                    failedIds.add(eventId.toString());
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
     * 获取活动统计信息
     */
    public Map<String, Object> getEventStats() {
        Map<String, Object> result = new HashMap<>();

        try {
            List<Event> allEvents = eventRepository.findAll();

            // 统计总数
            long totalCount = allEvents.size();
            long sellingCount = allEvents.stream().filter(e -> "selling".equals(e.getStatus())).count();
            long soldoutCount = allEvents.stream().filter(e -> "soldout".equals(e.getStatus())).count();
            long cancelledCount = allEvents.stream().filter(e -> "cancelled".equals(e.getStatus())).count();

            // 按类型统计
            Map<String, Long> typeStats = new HashMap<>();
            for (Event event : allEvents) {
                String type = event.getType();
                typeStats.put(type, typeStats.getOrDefault(type, 0L) + 1);
            }

            // 按城市统计
            Map<String, Long> cityStats = new HashMap<>();
            for (Event event : allEvents) {
                String city = event.getCity();
                cityStats.put(city, cityStats.getOrDefault(city, 0L) + 1);
            }

            // 计算平均数据
            double avgInterest = allEvents.stream()
                    .filter(e -> e.getInterestedCount() != null)
                    .mapToInt(Event::getInterestedCount)
                    .average()
                    .orElse(0);

            double avgComments = allEvents.stream()
                    .filter(e -> e.getCommentCount() != null)
                    .mapToInt(Event::getCommentCount)
                    .average()
                    .orElse(0);

            // 计算即将开始的活动
            LocalDateTime now = LocalDateTime.now();
            LocalDateTime nextWeek = now.plusDays(7);
            long upcomingCount = allEvents.stream()
                    .filter(e -> e.getDate() != null &&
                            e.getDate().isAfter(now) &&
                            e.getDate().isBefore(nextWeek))
                    .count();

            result.put("success", true);
            result.put("stats", Map.of(
                    "totalCount", totalCount,
                    "sellingCount", sellingCount,
                    "soldoutCount", soldoutCount,
                    "cancelledCount", cancelledCount,
                    "upcomingCount", upcomingCount,
                    "typeStats", typeStats,
                    "cityStats", cityStats,
                    "avgInterest", Math.round(avgInterest * 100.0) / 100.0,
                    "avgComments", Math.round(avgComments * 100.0) / 100.0
            ));

        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "获取统计信息失败: " + e.getMessage());
        }

        return result;
    }

    /**
     * 更新感兴趣人数
     */
    public Map<String, Object> updateInterestedCount(Long eventId, int increment) {
        Map<String, Object> result = new HashMap<>();

        try {
            Event event = eventRepository.findById(eventId).orElse(null);
            if (event == null) {
                result.put("success", false);
                result.put("message", "活动不存在");
                return result;
            }

            int newCount = (event.getInterestedCount() != null ? event.getInterestedCount() : 0) + increment;
            if (newCount < 0) newCount = 0;

            event.setInterestedCount(newCount);
            event.setUpdatedTime(LocalDateTime.now());
            eventRepository.save(event);

            result.put("success", true);
            result.put("interestedCount", newCount);
            result.put("message", "更新成功");

        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "更新失败: " + e.getMessage());
        }

        return result;
    }

    /**
     * 更新评论数
     */
    public Map<String, Object> updateCommentCount(Long eventId, int increment) {
        Map<String, Object> result = new HashMap<>();

        try {
            Event event = eventRepository.findById(eventId).orElse(null);
            if (event == null) {
                result.put("success", false);
                result.put("message", "活动不存在");
                return result;
            }

            int newCount = (event.getCommentCount() != null ? event.getCommentCount() : 0) + increment;
            if (newCount < 0) newCount = 0;

            event.setCommentCount(newCount);
            event.setUpdatedTime(LocalDateTime.now());
            eventRepository.save(event);

            result.put("success", true);
            result.put("commentCount", newCount);
            result.put("message", "更新成功");

        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "更新失败: " + e.getMessage());
        }

        return result;
    }

    /**
     * 根据状态获取活动（支持分页）
     */
    public Map<String, Object> getEventsByStatus(String status, int page, int pageSize) {
        Map<String, Object> result = new HashMap<>();

        try {
            Pageable pageable = PageRequest.of(page - 1, pageSize);
            Page<Event> eventPage = eventRepository.findByStatus(status, pageable);

            result.put("success", true);
            result.put("events", eventPage.getContent());
            result.put("total", eventPage.getTotalElements());
            result.put("totalPages", eventPage.getTotalPages());
            result.put("currentPage", page);
            result.put("pageSize", pageSize);
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "根据状态获取活动失败: " + e.getMessage());
        }

        return result;
    }

    /**
     * 根据日期范围获取活动（支持分页）
     */
    public Map<String, Object> getEventsByDateRange(String startDate, String endDate, int page, int pageSize) {
        Map<String, Object> result = new HashMap<>();

        try {
            // 解析日期
            LocalDateTime start = LocalDateTime.parse(startDate + "T00:00:00");
            LocalDateTime end = LocalDateTime.parse(endDate + "T23:59:59");

            Pageable pageable = PageRequest.of(page - 1, pageSize);
            Page<Event> eventPage = eventRepository.findByDateRange(start, end, pageable);

            result.put("success", true);
            result.put("events", eventPage.getContent());
            result.put("total", eventPage.getTotalElements());
            result.put("totalPages", eventPage.getTotalPages());
            result.put("currentPage", page);
            result.put("pageSize", pageSize);
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "根据日期范围获取活动失败: " + e.getMessage());
        }

        return result;
    }

    /**
     * ============= 简化的随机功能方法 =============
     */

    /**
     * 简化版刷新活动（只需要数量和类型参数）
     */
    public Map<String, Object> refreshEvents(int count, String refreshType) {
        Map<String, Object> result = new HashMap<>();

        try {
            List<Event> events;

            if ("smart".equals(refreshType)) {
                // 智能刷新：混合随机和热门
                events = new ArrayList<>();

                // 随机部分 (60%)
                int randomCount = (int) (count * 0.6);
                if (randomCount > 0) {
                    List<Event> randomEvents = eventRepository.findRandomEvents(randomCount);
                    events.addAll(randomEvents);
                }

                // 热门部分 (40%)
                int hotCount = count - events.size();
                if (hotCount > 0) {
                    List<Event> hotEvents = eventRepository.findHotEvents(
                            PageRequest.of(0, hotCount)).getContent();
                    events.addAll(hotEvents);
                }
            } else {
                // 普通随机刷新
                events = eventRepository.findRandomEvents(count);
            }

            result.put("success", true);
            result.put("events", events);
            result.put("total", events.size());
            result.put("refreshType", refreshType);
            result.put("timestamp", System.currentTimeMillis());

        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "刷新活动失败: " + e.getMessage());
        }

        return result;
    }
}