package com.itheima.soundscape1.interceptor;

import com.itheima.soundscape1.entry.User;
import com.itheima.soundscape1.repository.UserRepository;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.time.LocalDateTime;
import java.util.Optional;

@Component
public class UserStatusInterceptor implements HandlerInterceptor {

    @Autowired
    private UserRepository userRepository;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        // 从请求头获取用户ID（根据你的项目约定，可能是 "userid"）
        String userIdHeader = request.getHeader("userid");
        if (userIdHeader != null) {
            try {
                Long userId = Long.parseLong(userIdHeader);
                Optional<User> userOpt = userRepository.findById(userId);
                if (userOpt.isPresent()) {
                    User user = userOpt.get();
                    // 检查是否被封禁
                    if (Boolean.TRUE.equals(user.getIsBanned())) {
                        LocalDateTime now = LocalDateTime.now();
                        LocalDateTime until = user.getBannedUntil();
                        if (until == null || now.isBefore(until)) {
                            // 被封禁且未解封
                            response.setStatus(HttpStatus.FORBIDDEN.value());
                            response.setContentType("application/json;charset=UTF-8");
                            response.getWriter().write("{\"success\":false,\"code\":403,\"message\":\"账号已被封禁，无法操作\"}");
                            return false;
                        }
                    }
                }
            } catch (NumberFormatException e) {
                // userId 格式错误，忽略或返回错误
            }
        }
        return true;
    }
}