package com.itheima.soundscape1.controller;

import com.itheima.soundscape1.dto.*;
import com.itheima.soundscape1.service.MerchantStatisticsService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/merchant/statistics")
@CrossOrigin
public class MerchantStatisticsController {

    @Autowired
    private MerchantStatisticsService merchantStatisticsService;

    /**
     * 商家数据概览（总收入、总订单数、商品统计）
     */
    @GetMapping("/summary")
    public ResponseEntity<MerchantOrderSummaryDTO> getSummary(@RequestParam Long merchantId) {
        return ResponseEntity.ok(merchantStatisticsService.getMerchantOrderSummary(merchantId));
    }

    /**
     * 收入/订单趋势
     * @param merchantId 商家ID
     * @param type income 或 order
     * @param days 7/30/90
     */
    @GetMapping("/trend")
    public ResponseEntity<OrderTrendDTO> getTrend(@RequestParam Long merchantId,
                                                  @RequestParam String type,
                                                  @RequestParam Integer days) {
        return ResponseEntity.ok(merchantStatisticsService.getOrderTrend(merchantId, type, days));
    }

    /**
     * 热门商品排行
     * @param period week / month
     * @param limit 返回数量，默认5
     */
    @GetMapping("/top-products")
    public ResponseEntity<List<ProductSalesRankDTO>> getTopProducts(
            @RequestParam Long merchantId,
            @RequestParam(defaultValue = "week") String period,
            @RequestParam(defaultValue = "5") int limit) {
        return ResponseEntity.ok(merchantStatisticsService.getTopProducts(merchantId, period, limit));
    }

    /**
     * 商品类别分布
     * @param by count: 按商品数量；amount: 按销售额
     */
    @GetMapping("/category-distribution")
    public ResponseEntity<List<CategoryStatDTO>> getCategoryDistribution(
            @RequestParam Long merchantId,
            @RequestParam(defaultValue = "count") String by) {
        return ResponseEntity.ok(merchantStatisticsService.getCategoryDistribution(merchantId, by));
    }
}