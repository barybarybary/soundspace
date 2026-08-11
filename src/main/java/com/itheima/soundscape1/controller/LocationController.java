package com.itheima.soundscape1.controller;

import com.itheima.soundscape1.service.LocationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/location")
public class LocationController {

    @Autowired
    private LocationService locationService;

    @GetMapping("/current")
    public Map<String, Object> getCurrentLocation() {
        Map<String, Object> result = new HashMap<>();
        try {
            Map<String, String> location = locationService.getCurrentLocation();
            result.put("success", true);
            result.put("province", location.get("province"));
            result.put("city", location.get("city"));
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", e.getMessage());
        }
        return result;
    }
}