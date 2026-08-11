package com.itheima.soundscape1.config;

import com.google.code.kaptcha.impl.DefaultKaptcha;
import com.google.code.kaptcha.util.Config;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.Properties;

@Configuration
public class KaptchaConfig {

    @Bean(name = "kaptchaProducer")
    public DefaultKaptcha getKaptchaBean() {
        DefaultKaptcha defaultKaptcha = new DefaultKaptcha();
        Properties properties = new Properties();

        // 设置边框
        properties.setProperty("kaptcha.border", "yes");
        properties.setProperty("kaptcha.border.color", "105,179,90");

        // 设置字体颜色
        properties.setProperty("kaptcha.textproducer.font.color", "blue");

        // 设置图片宽度和高度
        properties.setProperty("kaptcha.image.width", "120");
        properties.setProperty("kaptcha.image.height", "40");

        // 设置字体大小
        properties.setProperty("kaptcha.textproducer.font.size", "30");

        // 设置验证码长度
        properties.setProperty("kaptcha.textproducer.char.length", "4");

        // 设置字体
        properties.setProperty("kaptcha.textproducer.font.names", "宋体,楷体,微软雅黑");

        // 设置干扰线颜色
        properties.setProperty("kaptcha.noise.color", "black");

        // 设置背景色渐变
        properties.setProperty("kaptcha.background.clear.from", "white");
        properties.setProperty("kaptcha.background.clear.to", "white");

        // 设置文字间隔
        properties.setProperty("kaptcha.textproducer.char.space", "3");

        Config config = new Config(properties);
        defaultKaptcha.setConfig(config);

        return defaultKaptcha;
    }
}