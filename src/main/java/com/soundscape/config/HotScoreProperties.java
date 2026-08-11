package com.soundscape.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 热度算法可配置参数。
 *
 * 原实现中权重/衰减参数硬编码在代码里（final int LIKE_WEIGHT 等），
 * 现改为从 application.yml 读取，运营调整热度策略无需改代码重新部署。
 *
 * 算法：hotScore = (点赞*likeWeight + 评论*commentWeight + 分享*shareWeight + 浏览*viewWeight + 推荐加成)
 *                 × 时间衰减
 * 时间衰减 = max(decayFloor, 1 - 发布小时数 / decayHours)
 */
@Component
@ConfigurationProperties(prefix = "hotscore")
public class HotScoreProperties {

    /** 点赞权重 */
    private double likeWeight = 10;

    /** 评论权重 */
    private double commentWeight = 8;

    /** 分享权重 */
    private double shareWeight = 5;

    /** 浏览权重 */
    private double viewWeight = 1;

    /** 推荐加成（固定值） */
    private int recommendBonus = 100;

    /** 时间衰减窗口（小时），默认 168h = 7 天 */
    private double decayHours = 168;

    /** 衰减下限，防止时间过久导致分数归零 */
    private double decayFloor = 0.1;

    /** 自动推荐阈值：热度超过该值自动标记推荐 */
    private int recommendThreshold = 300;

    public double getLikeWeight() { return likeWeight; }
    public void setLikeWeight(double likeWeight) { this.likeWeight = likeWeight; }

    public double getCommentWeight() { return commentWeight; }
    public void setCommentWeight(double commentWeight) { this.commentWeight = commentWeight; }

    public double getShareWeight() { return shareWeight; }
    public void setShareWeight(double shareWeight) { this.shareWeight = shareWeight; }

    public double getViewWeight() { return viewWeight; }
    public void setViewWeight(double viewWeight) { this.viewWeight = viewWeight; }

    public int getRecommendBonus() { return recommendBonus; }
    public void setRecommendBonus(int recommendBonus) { this.recommendBonus = recommendBonus; }

    public double getDecayHours() { return decayHours; }
    public void setDecayHours(double decayHours) { this.decayHours = decayHours; }

    public double getDecayFloor() { return decayFloor; }
    public void setDecayFloor(double decayFloor) { this.decayFloor = decayFloor; }

    public int getRecommendThreshold() { return recommendThreshold; }
    public void setRecommendThreshold(int recommendThreshold) { this.recommendThreshold = recommendThreshold; }
}
