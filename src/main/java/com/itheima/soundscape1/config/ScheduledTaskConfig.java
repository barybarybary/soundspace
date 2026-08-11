package com.itheima.soundscape1.config;

import com.itheima.soundscape1.service.ProductService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;

@Configuration
@EnableScheduling
public class ScheduledTaskConfig {

    @Autowired
    private ProductService productService;

    /**
     * 每天凌晨3点清理过期折扣
     */
    @Scheduled(cron = "0 0 3 * * ?")
    public void clearExpiredDiscounts() {
        System.out.println("开始清理过期折扣...");
        productService.clearExpiredDiscounts();
        System.out.println("清理过期折扣完成");
    }
}