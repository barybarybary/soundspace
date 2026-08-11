package com.itheima.soundscape1.service;

import com.itheima.soundscape1.dto.*;
import com.itheima.soundscape1.repository.OrderItemRepository;
import com.itheima.soundscape1.repository.OrderRepository;
import com.itheima.soundscape1.repository.ShopInfoRepository;
import com.itheima.soundscape1.entry.ShopInfo;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class MerchantStatisticsService {

    private static final Logger log = LoggerFactory.getLogger(MerchantStatisticsService.class);

    @Autowired
    private OrderRepository orderRepository;
    @Autowired
    private OrderItemRepository orderItemRepository;
    @Autowired
    private ShopInfoRepository shopInfoRepository;
    @Autowired
    private ProductService productService;  // 用于获取商品统计数据

    // ==================== 公共类型转换工具（防御性编程） ====================
    private Long toLong(Object obj) {
        if (obj == null) return 0L;
        if (obj instanceof Number) return ((Number) obj).longValue();
        if (obj instanceof String) {
            try {
                return Long.parseLong((String) obj);
            } catch (NumberFormatException e) {
                return 0L;
            }
        }
        return 0L;
    }

    private BigDecimal toBigDecimal(Object obj) {
        if (obj == null) return BigDecimal.ZERO;
        if (obj instanceof BigDecimal) return (BigDecimal) obj;
        if (obj instanceof Number) return BigDecimal.valueOf(((Number) obj).doubleValue());
        if (obj instanceof String) {
            try {
                return new BigDecimal((String) obj);
            } catch (NumberFormatException e) {
                return BigDecimal.ZERO;
            }
        }
        return BigDecimal.ZERO;
    }

    // ----------------- 1. 概览数据（总收入、总订单、商品统计）-----------------
    public MerchantOrderSummaryDTO getMerchantOrderSummary(Long merchantId) {
        // 获取店铺ID，如果为null表示未开通店铺，直接返回空DTO
        Long shopId = getShopIdByMerchantId(merchantId);
        if (shopId == null) {
            log.warn("商家[{}]未开通店铺，返回空统计", merchantId);
            MerchantOrderSummaryDTO emptyDto = new MerchantOrderSummaryDTO();
            emptyDto.setTotalIncome(BigDecimal.ZERO);
            emptyDto.setIncomeGrowth(0.0);
            emptyDto.setTotalOrders(0L);
            emptyDto.setOrdersGrowth(0.0);
            emptyDto.setTotalProducts(0L);
            emptyDto.setActiveProducts(0L);
            return emptyDto;
        }

        // 1. 总订单数、总收入（所有有效订单）—— 使用 List<Object[]> 安全获取
        List<Object[]> totalStatsList = orderRepository.getTotalStatsByShopId(shopId);
        Long totalOrders = 0L;
        BigDecimal totalIncome = BigDecimal.ZERO;
        if (!totalStatsList.isEmpty()) {
            Object[] row = totalStatsList.get(0);
            totalOrders = toLong(row[0]);
            totalIncome = toBigDecimal(row[1]);
        }

        // 2. 昨日数据（用于计算环比）
        LocalDateTime todayStart = LocalDateTime.now().withHour(0).withMinute(0).withSecond(0).withNano(0);
        LocalDateTime yesterdayStart = todayStart.minusDays(1);
        LocalDateTime yesterdayEnd = todayStart.minusNanos(1);

        List<Object[]> yesterdayStatsList = orderRepository.getStatsByShopIdAndDateRange(shopId, yesterdayStart, yesterdayEnd);
        Long yesterdayOrders = 0L;
        BigDecimal yesterdayIncome = BigDecimal.ZERO;
        if (!yesterdayStatsList.isEmpty()) {
            Object[] row = yesterdayStatsList.get(0);
            yesterdayOrders = toLong(row[0]);
            yesterdayIncome = toBigDecimal(row[1]);
        }

        // 3. 计算增长率（百分比）
        Double incomeGrowth = calculateGrowthPercentage(totalIncome, yesterdayIncome);
        Double ordersGrowth = calculateGrowthPercentage(totalOrders, yesterdayOrders);

        // 4. 获取商品统计（使用 toLong 安全转换）
        Map<String, Object> productStats = productService.getMerchantProductStats(merchantId);
        Long totalProducts = toLong(productStats.get("totalProducts"));
        Long publishedProducts = toLong(productStats.get("publishedProducts"));

        // 5. 组装 DTO
        MerchantOrderSummaryDTO dto = new MerchantOrderSummaryDTO();
        dto.setTotalIncome(totalIncome);
        dto.setIncomeGrowth(incomeGrowth);
        dto.setTotalOrders(totalOrders);
        dto.setOrdersGrowth(ordersGrowth);
        dto.setTotalProducts(totalProducts);
        dto.setActiveProducts(publishedProducts);
        return dto;
    }

    // ----------------- 2. 收入/订单趋势 -----------------
    public OrderTrendDTO getOrderTrend(Long merchantId, String type, Integer days) {
        Long shopId = getShopIdByMerchantId(merchantId);
        if (shopId == null) {
            log.warn("商家[{}]未开通店铺，返回空趋势", merchantId);
            OrderTrendDTO emptyDto = new OrderTrendDTO();
            emptyDto.setDates(new ArrayList<>());
            if ("income".equalsIgnoreCase(type)) {
                emptyDto.setIncomeValues(new ArrayList<>());
            } else {
                emptyDto.setOrderValues(new ArrayList<>());
            }
            return emptyDto;
        }

        LocalDateTime startDate = LocalDateTime.now().minusDays(days - 1).withHour(0).withMinute(0).withSecond(0).withNano(0);

        List<Object[]> trendData = orderRepository.getDailyTrend(shopId, startDate);

        List<String> dates = new ArrayList<>();
        List<BigDecimal> incomes = new ArrayList<>();
        List<Long> orders = new ArrayList<>();

        DateTimeFormatter outputFormatter = DateTimeFormatter.ofPattern("MM-dd");

        for (Object[] row : trendData) {
            java.sql.Date sqlDate = (java.sql.Date) row[0];
            LocalDateTime dateTime = sqlDate.toLocalDate().atStartOfDay();
            dates.add(dateTime.format(outputFormatter));

            orders.add(toLong(row[1]));
            incomes.add(toBigDecimal(row[2]));
        }

        OrderTrendDTO dto = new OrderTrendDTO();
        dto.setDates(dates);
        if ("income".equalsIgnoreCase(type)) {
            dto.setIncomeValues(incomes);
        } else {
            dto.setOrderValues(orders);
        }
        return dto;
    }

    // ----------------- 3. 热门商品排行 -----------------
    public List<ProductSalesRankDTO> getTopProducts(Long merchantId, String period, int limit) {
        Long shopId = getShopIdByMerchantId(merchantId);
        if (shopId == null) {
            log.warn("商家[{}]未开通店铺，返回空商品排行", merchantId);
            return new ArrayList<>();
        }

        LocalDateTime startDate = calculatePeriodStart(period);
        PageRequest pageRequest = PageRequest.of(0, limit);
        List<Object[]> topList = orderItemRepository.findTopProductsByShopIdAndDate(shopId, startDate, pageRequest);

        return topList.stream().map(row -> {
            ProductSalesRankDTO dto = new ProductSalesRankDTO();
            dto.setProductId(toLong(row[0]));
            dto.setProductName((String) row[1]);
            dto.setCover((String) row[2]);
            dto.setSalesCount(toLong(row[3]));
            dto.setSalesAmount(toBigDecimal(row[4]));
            return dto;
        }).collect(Collectors.toList());
    }

    // ----------------- 4. 商品类别分布 -----------------
    public List<CategoryStatDTO> getCategoryDistribution(Long merchantId, String by) {
        Long shopId = getShopIdByMerchantId(merchantId);
        if (shopId == null) {
            log.warn("商家[{}]未开通店铺，返回空类别分布", merchantId);
            return new ArrayList<>();
        }

        List<Object[]> stats;
        if ("amount".equalsIgnoreCase(by)) {
            stats = orderItemRepository.getCategorySalesStatsByShopId(shopId);
        } else {
            stats = orderItemRepository.getCategoryCountStatsByShopId(shopId);
        }

        Function<Object, BigDecimal> toBigDecimal = this::toBigDecimal;

        BigDecimal total = stats.stream()
                .map(row -> toBigDecimal.apply(row[1]))
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        if (total.compareTo(BigDecimal.ZERO) == 0) {
            total = BigDecimal.ONE;
        }

        BigDecimal finalTotal = total;
        return stats.stream().map(row -> {
            CategoryStatDTO dto = new CategoryStatDTO();
            dto.setCategoryName((String) row[0]);
            BigDecimal value = toBigDecimal.apply(row[1]);
            dto.setValue(value.longValue());
            double percentage = value.divide(finalTotal, 4, RoundingMode.HALF_UP).doubleValue() * 100;
            dto.setPercentage(percentage);
            return dto;
        }).collect(Collectors.toList());
    }

    // ----------------- 私有辅助方法 -----------------
    private Long getShopIdByMerchantId(Long merchantId) {
        return shopInfoRepository.findByUserId(merchantId)
                .map(ShopInfo::getId)
                .orElse(null);  // 修改点：不再抛出异常，返回null表示无店铺
    }

    private LocalDateTime calculatePeriodStart(String period) {
        LocalDateTime now = LocalDateTime.now();
        if ("month".equalsIgnoreCase(period)) {
            return now.minusMonths(1);
        } else {
            return now.minusWeeks(1); // 默认周榜
        }
    }

    private Double calculateGrowthPercentage(BigDecimal current, BigDecimal previous) {
        if (previous == null || previous.compareTo(BigDecimal.ZERO) == 0) {
            return current.compareTo(BigDecimal.ZERO) == 0 ? 0.0 : 100.0;
        }
        return current.subtract(previous)
                .divide(previous, 4, RoundingMode.HALF_UP)
                .doubleValue() * 100;
    }

    private Double calculateGrowthPercentage(Long current, Long previous) {
        if (previous == null || previous == 0) {
            return current == 0 ? 0.0 : 100.0;
        }
        return (current - previous) * 100.0 / previous;
    }
}