package com.itheima.soundscape1.config;

import com.alipay.api.AlipayClient;
import com.alipay.api.DefaultAlipayClient;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@RequiredArgsConstructor
public class AlipayClientConfig {

    private final AlipayConfig alipayConfig;

    @Bean
    public AlipayClient alipayClient() {
        return new DefaultAlipayClient(
                alipayConfig.getGateway(),
                alipayConfig.getAppId(),
                alipayConfig.getFormattedPrivateKey(),
                "json",
                "UTF-8",
                alipayConfig.getFormattedAlipayPublicKey(),
                "RSA2"
        );
    }
}