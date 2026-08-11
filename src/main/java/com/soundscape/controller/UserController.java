package com.soundscape.controller;
import jakarta.validation.Valid;

import com.soundscape.dto.*;
import com.soundscape.entry.User;
import com.soundscape.service.UserService;
import com.google.code.kaptcha.impl.DefaultKaptcha;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.util.*;

@RestController
@RequestMapping("/api/users")
public class UserController {
    private static final Logger logger = LoggerFactory.getLogger(UserController.class);

    @Autowired
    private UserService userService;

    @Autowired
    private DefaultKaptcha kaptchaProducer;

    // ========== 发现用户 ==========
    @GetMapping("/discover")
    public ResponseEntity<?> discoverUsers(
            @RequestParam(required = false) Long excludeUserId,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String searchKeyword,
            @RequestParam(required = false) String userType) {

        if (excludeUserId == null) {
            excludeUserId = 0L;
        }

        Pageable pageable = PageRequest.of(page - 1, size, Sort.by(Sort.Direction.DESC, "id"));
        Page<User> userPage = userService.discoverUsers(searchKeyword, userType, excludeUserId, pageable);

        userPage.getContent().forEach(user -> {
            maskUserSensitiveInfo(user);
            userService.ensureUserHasAvatar(user);
        });

        return ResponseEntity.ok(PageResult.of(userPage));
    }

    // ========== 头像管理 ==========
    @PostMapping("/upload-avatar")
    public ResponseEntity<?> uploadUserAvatar(
            @RequestParam("userId") Long userId,
            @RequestParam("avatar") MultipartFile avatarFile) {
        Map<String, Object> result = userService.uploadUserAvatar(userId, avatarFile);
        if (result.containsKey("success") && (Boolean) result.get("success")) {
            return ResponseEntity.ok(result);
        } else {
            return ResponseEntity.badRequest().body(result);
        }
    }

    @GetMapping("/{userId}/avatar/info")
    public ResponseEntity<?> getUserAvatarInfo(@PathVariable Long userId) {
        Map<String, Object> info = userService.getUserAvatarInfo(userId);
        return ResponseEntity.ok(info);
    }

    @DeleteMapping("/{userId}/avatar")
    public ResponseEntity<?> deleteUserAvatar(@PathVariable Long userId) {
        Map<String, Object> result = userService.deleteUserAvatar(userId);
        if (result.containsKey("success") && (Boolean) result.get("success")) {
            return ResponseEntity.ok(result);
        } else {
            return ResponseEntity.badRequest().body(result);
        }
    }

    @GetMapping("/{userId}/avatar/url")
    public ResponseEntity<?> getUserAvatarUrl(@PathVariable Long userId) {
        Optional<User> userOpt = userService.findUserById(userId);
        if (userOpt.isEmpty()) {
            return ResponseEntity.notFound().build();
        }
        User user = userOpt.get();
        String avatarUrl = user.getAvatarUrl() != null ? user.getAvatarUrl() : userService.getDefaultAvatarUrl(user.getUsername());
        Map<String, String> result = new HashMap<>();
        result.put("avatarUrl", avatarUrl);
        return ResponseEntity.ok(result);
    }

    // ========== 图形验证码 ==========
    @GetMapping("/captcha")
    public ResponseEntity<?> getCaptcha() {
        Map<String, String> captchaData = userService.generateCaptcha();
        return ResponseEntity.ok(captchaData);
    }

    @GetMapping("/captcha/image")
    public void getCaptchaImage(HttpServletRequest request, HttpServletResponse response) {
        String captchaKey = request.getParameter("key");
        if (captchaKey == null || captchaKey.isEmpty()) {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            return;
        }
        String captchaText = userService.generateCaptchaText();
        userService.storeCaptcha(captchaKey, captchaText);
        BufferedImage image = userService.generateCaptchaImage(captchaText);
        response.setContentType("image/png");
        try (ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            ImageIO.write(image, "png", baos);
            response.getOutputStream().write(baos.toByteArray());
        } catch (Exception e) {
            logger.error("Failed to write captcha image", e);
        }
    }

    @PostMapping("/verify-captcha")
    public ResponseEntity<?> verifyCaptcha(@RequestBody @Valid CaptchaRequestDTO request) {
        boolean valid = userService.validateCaptcha(request.getCaptcha(), request.getCaptchaKey());
        Map<String, Boolean> result = new HashMap<>();
        result.put("success", valid);
        return ResponseEntity.ok(result);
    }

    // ========== 注册/登录/邮件 ==========
    @PostMapping("/register")
    public ResponseEntity<?> register(@RequestBody @Valid User user) {
        User registered = userService.registerUser(user);
        if (registered != null) {
            maskUserSensitiveInfo(registered);
            return ResponseEntity.status(HttpStatus.CREATED).body(registered);
        } else {
            return ResponseEntity.badRequest().body("注册失败，可能用户名或邮箱已存在");
        }
    }

    @PostMapping("/registerAdmin")
    public ResponseEntity<?> registerAdmin(@RequestBody @Valid AdminRegisterRequestDTO request) {
        User user = new User();
        user.setUsername(request.getUsername());
        user.setEmail(request.getEmail());
        user.setPassword(request.getPassword());
        User registered = userService.registerAdmin(user);
        if (registered != null) {
            maskUserSensitiveInfo(registered);
            return ResponseEntity.status(HttpStatus.CREATED).body(registered);
        } else {
            return ResponseEntity.badRequest().body("管理员注册失败");
        }
    }

    @PostMapping("/send-notification")
    public ResponseEntity<?> sendNotification(@RequestBody @Valid SendNotificationRequestDTO request) {
        boolean sent = userService.sendNotificationEmail(request.getEmail(), request.getSubject(), request.getContent());
        Map<String, Boolean> result = new HashMap<>();
        result.put("success", sent);
        return ResponseEntity.ok(result);
    }

    @PostMapping("/verify")
    public ResponseEntity<?> verify(@RequestBody @Valid VerificationRequestDTO request) {
        boolean verified = userService.verifyUser(request.getAccount(), request.getVerificationCode());
        Map<String, Boolean> result = new HashMap<>();
        result.put("success", verified);
        return ResponseEntity.ok(result);
    }

    @PostMapping("/sendVerificationCode")
    public ResponseEntity<?> sendVerificationCode(@RequestBody @Valid AccountRequestDTO request) {
        boolean sent = userService.sendVerificationCode(request.getAccount());
        Map<String, Boolean> result = new HashMap<>();
        result.put("success", sent);
        return ResponseEntity.ok(result);
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody @Valid LoginRequestDTO loginRequest) {
        logger.info("Login attempt with account: {}", loginRequest.getAccount());
        Optional<User> userOpt = userService.loginUser(loginRequest.getAccount(), loginRequest.getPassword());
        Map<String, Object> response = new HashMap<>();
        if (userOpt.isPresent()) {
            User user = userOpt.get();
            maskUserSensitiveInfo(user);
            ensureApplyStatus(user);
            userService.ensureUserHasAvatar(user);
            response.put("success", true);
            response.put("user", user);
            logger.info("Login successful for user: {}", user.getUsername());
            return ResponseEntity.ok(response);
        } else {
            response.put("success", false);
            response.put("message", "账号或密码错误");
            logger.warn("Login failed for account: {}", loginRequest.getAccount());
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response);
        }
    }

    @PostMapping("/admin/login")
    public ResponseEntity<?> adminLogin(@RequestBody @Valid AdminLoginRequestDTO loginRequest) {
        Optional<User> adminOpt = userService.adminLogin(loginRequest.getEmail(), loginRequest.getPassword());
        Map<String, Object> response = new HashMap<>();
        if (adminOpt.isPresent()) {
            User admin = adminOpt.get();
            maskUserSensitiveInfo(admin);
            ensureApplyStatus(admin);
            userService.ensureUserHasAvatar(admin);
            response.put("success", true);
            response.put("user", admin);
            return ResponseEntity.ok(response);
        } else {
            response.put("success", false);
            response.put("message", "管理员账号或密码错误");
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response);
        }
    }

    // ========== 用户类型申请/审核 ==========
    @PostMapping("/applyUserType")
    public ResponseEntity<?> applyUserType(@RequestBody @Valid UserTypeApplyRequestDTO request) {
        boolean applied = userService.applyUserType(request.getUserId(), request.getTargetUserType());
        Map<String, Boolean> result = new HashMap<>();
        result.put("success", applied);
        return ResponseEntity.ok(result);
    }

    @PostMapping("/updateProfile")
    public ResponseEntity<?> updateProfile(@RequestBody @Valid UserUpdateRequestDTO request) {
        boolean updated = userService.updateUserProfile(
                request.getUserId(),
                request.getPhoneNumber(),
                request.getUsername(),
                request.getUserType(),
                request.getEmail(),
                request.getPassword()
        );
        Map<String, Boolean> result = new HashMap<>();
        result.put("success", updated);
        return ResponseEntity.ok(result);
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> getUserById(@PathVariable Long id) {
        Optional<User> userOpt = userService.findUserById(id);
        if (userOpt.isPresent()) {
            User user = userOpt.get();
            maskUserSensitiveInfo(user);
            ensureApplyStatus(user);
            userService.ensureUserHasAvatar(user);
            return ResponseEntity.ok(user);
        } else {
            return ResponseEntity.notFound().build();
        }
    }

    @GetMapping("/list")
    public ResponseEntity<?> getAllNonAdminUsers() {
        List<User> users = userService.getAllNonAdminUsers();
        users.forEach(user -> {
            maskUserSensitiveInfo(user);
            ensureApplyStatus(user);
            userService.ensureUserHasAvatar(user);
        });
        return new ResponseEntity<>(users, HttpStatus.OK);
    }

    // ========== 分页接口 ==========
    @GetMapping("/page")
    public ResponseEntity<PageResult<User>> getUsersByPage(
            @PageableDefault(size = 10, sort = "id") Pageable pageable,
            @RequestParam(required = false) String searchKeyword) {

        Page<User> userPage = userService.getNonAdminUsersPage(searchKeyword, pageable);

        userPage.getContent().forEach(user -> {
            maskUserSensitiveInfo(user);
            ensureApplyStatus(user);
            userService.ensureUserHasAvatar(user);
        });

        return ResponseEntity.ok(PageResult.of(userPage));
    }

    @GetMapping("/type/{userType}")
    public ResponseEntity<?> getUsersByType(@PathVariable String userType) {
        if (!isValidUserType(userType)) {
            return ResponseEntity.badRequest().body("无效的用户类型");
        }
        List<User> users = userService.getUsersByType(userType);
        users.forEach(user -> {
            maskUserSensitiveInfo(user);
            ensureApplyStatus(user);
            userService.ensureUserHasAvatar(user);
        });
        return new ResponseEntity<>(users, HttpStatus.OK);
    }

    @GetMapping("/admins")
    public ResponseEntity<?> getAllAdmins() {
        List<User> admins = userService.getAllAdmins();
        admins.forEach(admin -> {
            maskUserSensitiveInfo(admin);
            ensureApplyStatus(admin);
            userService.ensureUserHasAvatar(admin);
        });
        return new ResponseEntity<>(admins, HttpStatus.OK);
    }

    @GetMapping("/admins/page")
    public ResponseEntity<PageResult<User>> getAdminsByPage(
            @PageableDefault(size = 10, sort = "id") Pageable pageable,
            @RequestParam(required = false) String searchKeyword) {

        Page<User> adminPage = userService.getAdminsPage(searchKeyword, pageable);

        adminPage.getContent().forEach(admin -> {
            maskUserSensitiveInfo(admin);
            ensureApplyStatus(admin);
            userService.ensureUserHasAvatar(admin);
        });

        return ResponseEntity.ok(PageResult.of(adminPage));
    }

    @PostMapping("/approve")
    public ResponseEntity<?> approveUser(@RequestBody @Valid ApproveRequestDTO request) {
        boolean approved = userService.approveUserApplication(request.getUserId(), request.getTypeApplyStatus(), request.getComment());
        Map<String, Boolean> result = new HashMap<>();
        result.put("success", approved);
        return ResponseEntity.ok(result);
    }

    @PostMapping("/setUserType")
    public ResponseEntity<?> setUserType(@RequestBody @Valid SetUserTypeRequestDTO request) {
        if (!isValidUserType(request.getUserType())) {
            return ResponseEntity.badRequest().body("无效的用户类型");
        }
        boolean set = userService.setUserType(request.getUserId(), request.getUserType());
        Map<String, Boolean> result = new HashMap<>();
        result.put("success", set);
        return ResponseEntity.ok(result);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteUser(@PathVariable Long id) {
        try {
            userService.deleteUser(id);
            return ResponseEntity.ok(Collections.singletonMap("success", true));
        } catch (Exception e) {
            logger.error("删除用户失败", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(Collections.singletonMap("success", false));
        }
    }

    // ========== 忘记密码 ==========
    @PostMapping("/send-reset-password-code")
    public ResponseEntity<?> sendResetPasswordCode(@RequestBody @Valid SendResetPasswordCodeWithCaptchaRequestDTO request) {
        boolean sent = userService.sendResetPasswordCode(request.getEmail(), request.getCaptcha(), request.getCaptchaKey());
        Map<String, Boolean> result = new HashMap<>();
        result.put("success", sent);
        return ResponseEntity.ok(result);
    }

    @PostMapping("/verify-reset-password-code")
    public ResponseEntity<?> verifyResetPasswordCode(@RequestBody @Valid VerificationRequestDTO request) {
        boolean verified = userService.verifyResetPasswordCode(request.getAccount(), request.getVerificationCode());
        Map<String, Boolean> result = new HashMap<>();
        result.put("success", verified);
        return ResponseEntity.ok(result);
    }

    @PostMapping("/reset-password")
    public ResponseEntity<?> resetPassword(@RequestBody @Valid ResetPasswordWithCodeRequestDTO request) {
        boolean reset = userService.resetPassword(request.getEmail(), request.getVerificationCode(), request.getNewPassword());
        Map<String, Boolean> result = new HashMap<>();
        result.put("success", reset);
        return ResponseEntity.ok(result);
    }

    @PostMapping("/reset-password-with-token")
    public ResponseEntity<?> resetPasswordWithToken(@RequestBody @Valid ResetPasswordWithTokenRequestDTO request) {
        boolean reset = userService.resetPasswordWithToken(request.getToken(), request.getNewPassword());
        Map<String, Boolean> result = new HashMap<>();
        result.put("success", reset);
        return ResponseEntity.ok(result);
    }

    @PostMapping("/check-email-securely")
    public ResponseEntity<?> checkEmailSecurely(@RequestBody @Valid AccountRequestDTO request) {
        boolean exists = userService.checkEmailExistsSecurely(request.getAccount());
        Map<String, Boolean> result = new HashMap<>();
        result.put("exists", exists);
        return ResponseEntity.ok(result);
    }

    // ========== 手机绑定 ==========
    @PostMapping("/send-phone-bind-code")
    public ResponseEntity<?> sendPhoneBindVerificationCode(@RequestBody @Valid PhoneBindCodeRequestDTO request) {
        boolean sent = userService.sendPhoneBindVerificationCode(request.getUserId(), request.getPhoneNumber());
        Map<String, Boolean> result = new HashMap<>();
        result.put("success", sent);
        return ResponseEntity.ok(result);
    }

    @PostMapping("/verify-phone-bind-code")
    public ResponseEntity<?> verifyPhoneBindCode(@RequestBody @Valid VerifyPhoneBindCodeRequestDTO request) {
        boolean verified = userService.verifyPhoneBindCode(request.getUserId(), request.getPhoneNumber(), request.getVerificationCode());
        Map<String, Boolean> result = new HashMap<>();
        result.put("success", verified);
        return ResponseEntity.ok(result);
    }

    @PostMapping("/bind-phone")
    public ResponseEntity<?> bindPhone(@RequestBody @Valid BindPhoneRequestDTO request) {
        boolean bound = userService.bindPhoneNumber(request.getUserId(), request.getPhoneNumber(), request.getVerificationCode());
        Map<String, Boolean> result = new HashMap<>();
        result.put("success", bound);
        return ResponseEntity.ok(result);
    }

    // ========== 管理员重置密码 ==========
    @PostMapping("/admin/reset-password")
    public ResponseEntity<?> adminResetPassword(@RequestBody @Valid AdminResetPasswordRequestDTO request) {
        // 实际项目中应验证当前操作者是否为管理员（例如从请求头 userId 中获取并校验）
        boolean reset = userService.adminResetPassword(request.getUserId(), request.getNewPassword());
        Map<String, Boolean> result = new HashMap<>();
        result.put("success", reset);
        return ResponseEntity.ok(result);
    }

    // ========== 新增：用户类型申请管理接口 ==========

    /**
     * 分页获取所有用户类型申请记录（管理员用）
     */
    @GetMapping("/applications")
    public ResponseEntity<PageResult<User>> getApplications(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String status,
            @PageableDefault(size = 10, sort = "typeApplyTime", direction = Sort.Direction.DESC) Pageable pageable) {
        Page<User> page = userService.getUserApplications(keyword, status, pageable);
        // 脱敏处理
        page.getContent().forEach(this::maskUserSensitiveInfo);
        return ResponseEntity.ok(PageResult.of(page));
    }

    /**
     * 查询某个用户的申请详情
     */
    @GetMapping("/{userId}/application")
    public ResponseEntity<?> getUserApplication(@PathVariable Long userId) {
        Map<String, Object> detail = userService.getUserApplicationDetail(userId);
        if (detail.containsKey("error")) {
            return ResponseEntity.badRequest().body(detail);
        }
        return ResponseEntity.ok(detail);
    }

    // ========== 辅助方法 ==========
    /**
     * 脱敏处理：密码有值则显示"******"，否则为null；验证码永远清空
     */
    private void maskUserSensitiveInfo(User user) {
        if (user == null) return;
        if (user.getPassword() != null && !user.getPassword().isEmpty()) {
            user.setPassword("******");
        } else {
            user.setPassword(null);
        }
        user.setVerificationCode(null);
    }

    private boolean isValidUserType(String userType) {
        return "user".equals(userType) ||
                "musician".equals(userType) ||
                "merchant".equals(userType) ||
                "admin".equals(userType) ||
                "official_merchant".equals(userType);
    }

    private User ensureApplyStatus(User user) {
        if (user == null) return user;
        String userType = user.getUserType();
        String applyStatus = user.getTypeApplyStatus();
        if (("user".equals(userType) || "admin".equals(userType))
                && (applyStatus == null || applyStatus.trim().isEmpty())) {
            user.setTypeApplyStatus("not_needed");
        }
        return user;
    }
}