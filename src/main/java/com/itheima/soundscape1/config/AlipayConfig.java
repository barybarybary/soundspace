package com.itheima.soundscape1.config;

import lombok.Data;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.util.StringUtils;

@Data
@Configuration
public class AlipayConfig {

    @Value("${alipay.appId}")
    private String appId;

    @Value("${alipay.privateKey}")
    private String privateKey;

    @Value("${alipay.alipayPublicKey}")
    private String alipayPublicKey;

    @Value("${alipay.gateway}")
    private String gateway;

    @Value("${alipay.notifyUrl}")
    private String notifyUrl;

    @Value("${alipay.returnUrl}")
    private String returnUrl;  // 后端同步回调（不再使用，但保留）

    @Value("${alipay.front-return-url}")
    private String frontReturnUrl;  // 新增：前端支付成功跳转页面

    public String getFormattedPrivateKey() {
        if (StringUtils.hasText(privateKey)) {
            return privateKey.replace("\\n", "\n");
        }
        return privateKey;
    }

    public String getFormattedAlipayPublicKey() {
        if (StringUtils.hasText(alipayPublicKey)) {
            return alipayPublicKey.replace("\\n", "\n");
        }
        return alipayPublicKey;
    }
}