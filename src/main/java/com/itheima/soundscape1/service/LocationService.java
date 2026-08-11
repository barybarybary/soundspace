package com.itheima.soundscape1.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.HashMap;
import java.util.Map;

@Service
public class LocationService {

    @Autowired
    private RestTemplate restTemplate;

    private static final String IP_API_URL = "https://app.ipdatacloud.com/v2/free_query";

    /**
     * 获取当前 IP 所在的地理位置（省、市）
     * @return 包含 province 和 city 的 Map
     * @throws RuntimeException 当定位失败时抛出
     */
    public Map<String, String> getCurrentLocation() {
        Map<String, String> result = new HashMap<>();
        try {
            Map<String, Object> response = restTemplate.getForObject(IP_API_URL, Map.class);

            if (response != null && response.containsKey("code") && (Integer) response.get("code") == 200) {
                Map<String, Object> data = (Map<String, Object>) response.get("data");
                String province = (String) data.get("province");
                String city = (String) data.get("city");

                result.put("province", province);
                result.put("city", city);
            } else {
                throw new RuntimeException("定位服务返回异常");
            }
        } catch (Exception e) {
            throw new RuntimeException("获取地理位置失败: " + e.getMessage(), e);
        }
        return result;
    }
}