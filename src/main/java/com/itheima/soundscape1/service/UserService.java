package com.itheima.soundscape1.service;

import com.aliyun.oss.OSS;
import com.itheima.soundscape1.dto.ChartDataDTO;
import com.itheima.soundscape1.entry.Musician;
import com.itheima.soundscape1.entry.User;
import com.itheima.soundscape1.repository.MusicianRepository;
import com.itheima.soundscape1.repository.UserRepository;
import com.google.code.kaptcha.impl.DefaultKaptcha;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.TimeUnit;

@Service
public class UserService {
    private static final Logger logger = LoggerFactory.getLogger(UserService.class);

    @Autowired
    private JavaMailSender mailSender;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private MusicianRepository musicianRepository;

    @Autowired
    private RedisTemplate<String, String> redisTemplate;

    @Autowired
    private DefaultKaptcha kaptchaProducer;

    @Autowired
    private OSS ossClient;

    @Autowired
    private NotificationService notificationService;

    @Autowired
    private OnlineUserService onlineUserService;

    @Value("${aliyun.oss.bucket-name}")
    private String bucketName;

    @Value("${aliyun.oss.domain}")
    private String domain;

    @Value("${spring.mail.from}")
    private String mailFrom;

    @Value("${app.admin-login-url:http://localhost:8080/admin/login}")
    private String adminLoginUrl;

    // 常量定义
    private static final long VERIFICATION_CODE_EXPIRATION = 60;
    private static final long RESET_PASSWORD_CODE_EXPIRATION = 300;
    private static final String RESET_PASSWORD_CODE_PREFIX = "reset_password_code:";
    private static final String RESET_PASSWORD_TOKEN_PREFIX = "reset_password_token:";
    private static final String CAPTCHA_PREFIX = "captcha:";
    private static final String PHONE_BIND_CODE_PREFIX = "phone_bind_code:";

    private static final String USER_TYPE_USER = "user";
    private static final String USER_TYPE_MUSICIAN = "musician";
    private static final String USER_TYPE_MERCHANT = "merchant";
    private static final String USER_TYPE_ADMIN = "admin";
    private static final String USER_TYPE_OFFICIAL_MERCHANT = "official_merchant";

    private static final String APPLY_STATUS_PENDING = "pending";
    private static final String APPLY_STATUS_APPROVED = "approved";
    private static final String APPLY_STATUS_REJECTED = "rejected";
    private static final String APPLY_STATUS_NOT_NEEDED = "not_needed";

    private static final String AVATAR_FOLDER = "avatars/";
    private static final long MAX_AVATAR_SIZE = 5 * 1024 * 1024;
    private static final List<String> ALLOWED_AVATAR_TYPES = Arrays.asList(
            "image/jpeg", "image/jpg", "image/png", "image/gif", "image/bmp", "image/webp"
    );

    // ========== 判断是否为官方商家 ==========
    public boolean isPlatformMerchant(Long merchantId) {
        if (merchantId == null) return false;
        return userRepository.findById(merchantId)
                .map(user -> USER_TYPE_OFFICIAL_MERCHANT.equals(user.getUserType()))
                .orElse(false);
    }

    // ========== 分页查询 ==========
    public Page<User> getNonAdminUsersPage(String searchKeyword, Pageable pageable) {
        if (searchKeyword != null && !searchKeyword.trim().isEmpty()) {
            return userRepository.searchNonAdminUsers(searchKeyword.trim(), pageable);
        }
        return userRepository.findAllByUserTypeNot("admin", pageable);
    }

    public Page<User> getAdminsPage(String searchKeyword, Pageable pageable) {
        if (searchKeyword != null && !searchKeyword.trim().isEmpty()) {
            return userRepository.searchAdmins(searchKeyword.trim(), pageable);
        }
        return userRepository.findAllByUserType("admin", pageable);
    }

    // ========== 全量查询 ==========
    public List<User> getAllNonAdminUsers() {
        return userRepository.findAllNonAdminUsers();
    }

    public List<User> getAllAdmins() {
        return userRepository.findAllByUserType(USER_TYPE_ADMIN);
    }

    // ========== 头像相关 ==========
    @Transactional
    public Map<String, Object> uploadUserAvatar(Long userId, MultipartFile avatarFile) {
        Map<String, Object> result = new HashMap<>();
        if (avatarFile.isEmpty()) {
            result.put("success", false);
            result.put("message", "文件不能为空");
            return result;
        }
        if (avatarFile.getSize() > MAX_AVATAR_SIZE) {
            result.put("success", false);
            result.put("message", "文件大小不能超过5MB");
            return result;
        }
        String contentType = avatarFile.getContentType();
        if (!ALLOWED_AVATAR_TYPES.contains(contentType)) {
            result.put("success", false);
            result.put("message", "不支持的图片格式");
            return result;
        }

        Optional<User> userOpt = userRepository.findById(userId);
        if (userOpt.isEmpty()) {
            result.put("success", false);
            result.put("message", "用户不存在");
            return result;
        }
        User user = userOpt.get();

        try {
            // 生成文件名：avatars/用户ID_时间戳.扩展名
            String originalFilename = avatarFile.getOriginalFilename();
            String extension = "";
            if (originalFilename != null && originalFilename.contains(".")) {
                extension = originalFilename.substring(originalFilename.lastIndexOf("."));
            }
            // 如果没有扩展名，默认用 .jpg
            if (extension.isEmpty()) {
                extension = ".jpg";
            }
            String fileName = AVATAR_FOLDER + userId + "_" + System.currentTimeMillis() + extension;

            // 上传到 OSS
            ossClient.putObject(bucketName, fileName, avatarFile.getInputStream());

            // 构建可访问的 URL
            String fileUrl = domain + "/" + fileName;

            // 如果用户之前有旧头像，删除旧文件
            String oldAvatarKey = user.getAvatarKey();
            if (oldAvatarKey != null && !oldAvatarKey.isEmpty()) {
                try {
                    ossClient.deleteObject(bucketName, oldAvatarKey);
                } catch (Exception e) {
                    logger.warn("删除旧头像失败，key: {}", oldAvatarKey, e);
                }
            }

            // 更新用户信息
            user.setAvatarUrl(fileUrl);
            user.setAvatarKey(fileName);
            user.setAvatarUpdatedTime(LocalDateTime.now());
            userRepository.save(user);

            // 如果该用户是音乐人（即有关联的 Musician 记录），同步更新音乐人头像
            musicianRepository.findByUserId(userId).ifPresent(musician -> {
                musician.setAvatar(fileUrl);
                musicianRepository.save(musician);
                logger.info("同步更新音乐人头像，userId: {}, musicianId: {}", userId, musician.getId());
            });

            result.put("success", true);
            result.put("avatarUrl", fileUrl);
            return result;
        } catch (Exception e) {
            logger.error("头像上传失败", e);
            result.put("success", false);
            result.put("message", "头像上传失败：" + e.getMessage());
            return result;
        }
    }

    private String uploadAvatarToOSS(MultipartFile file, String folder, String fileName) throws IOException {
        return domain + "/" + folder + fileName;
    }

    private void deleteFileFromOSS(String fileUrl) {
        // 从OSS删除文件，如果需要的话
    }

    public Map<String, Object> getUserAvatarInfo(Long userId) {
        Map<String, Object> info = new HashMap<>();
        userRepository.findById(userId).ifPresent(user -> {
            info.put("avatarUrl", user.getAvatarUrl());
            info.put("avatarKey", user.getAvatarKey());
            info.put("avatarUpdatedTime", user.getAvatarUpdatedTime());
        });
        info.put("success", true);
        return info;
    }

    @Transactional
    public Map<String, Object> deleteUserAvatar(Long userId) {
        Map<String, Object> result = new HashMap<>();
        userRepository.findById(userId).ifPresent(user -> {
            if (user.getAvatarKey() != null) {
                deleteFileFromOSS(user.getAvatarKey());
                user.setAvatarUrl(null);
                user.setAvatarKey(null);
                user.setAvatarUpdatedTime(null);
                userRepository.save(user);
                result.put("success", true);
                result.put("message", "头像删除成功");
            } else {
                result.put("success", false);
                result.put("message", "用户没有头像");
            }
        });
        result.putIfAbsent("success", false);
        result.putIfAbsent("message", "用户不存在");
        return result;
    }

    public String getDefaultAvatarUrl(String username) {
        return "https://www.gravatar.com/avatar/" + UUID.randomUUID().toString().replace("-", "") + "?d=identicon";
    }

    public User ensureUserHasAvatar(User user) {
        if (user.getAvatarUrl() == null || user.getAvatarUrl().isEmpty()) {
            user.setAvatarUrl(getDefaultAvatarUrl(user.getUsername()));
        }
        return user;
    }

    // ========== 用户注册/登录/验证 ==========
    public boolean isUsernameExists(String username) {
        return userRepository.findByUsername(username).isPresent();
    }

    public boolean verifyUser(String account, String verificationCode) {
        String key = "verify_code:" + account;
        String storedCode = redisTemplate.opsForValue().get(key);
        if (storedCode != null && storedCode.equals(verificationCode)) {
            redisTemplate.delete(key);
            return true;
        }
        return false;
    }

    public boolean sendVerificationCode(String account) {
        if (!isEmail(account)) {
            logger.warn("发送验证码失败，账号不是邮箱: {}", account);
            return false;
        }
        String code = String.format("%06d", new Random().nextInt(999999));
        String key = "verify_code:" + account;
        redisTemplate.opsForValue().set(key, code, VERIFICATION_CODE_EXPIRATION, TimeUnit.SECONDS);

        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(mailFrom);
        message.setTo(account);
        message.setSubject("SoundSpace 注册验证码");
        message.setText("您的注册验证码是：" + code + "，有效期为60秒。");
        try {
            mailSender.send(message);
            logger.info("验证码发送成功至: {}", account);
            return true;
        } catch (Exception e) {
            logger.error("发送验证码邮件失败: {}", e.getMessage());
            return false;
        }
    }

    private void sendAdminAccountNotification(String email, String username, String password) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(mailFrom);
        message.setTo(email);
        message.setSubject("SoundSpace 管理员账号创建");
        message.setText("您好，您的管理员账号已创建。\n用户名：" + username + "\n密码：" + password + "\n请及时登录并修改密码。");
        mailSender.send(message);
    }

    @Transactional
    public User registerUser(User user) {
        if (userRepository.findByUsername(user.getUsername()).isPresent()) {
            logger.warn("注册失败，用户名已存在: {}", user.getUsername());
            return null;
        }
        if (userRepository.findByEmailIgnoreCase(user.getEmail()).isPresent()) {
            logger.warn("注册失败，邮箱已存在: {}", user.getEmail());
            return null;
        }
        user.setPassword(user.getPassword());
        user.setUserType(USER_TYPE_USER);
        user.setTypeApplyStatus(APPLY_STATUS_NOT_NEEDED);
        user.setTypeApplyTime(LocalDateTime.now());
        return userRepository.save(user);
    }

    @Transactional
    public User registerAdmin(User user) {
        if (userRepository.findByEmailIgnoreCase(user.getEmail()).isPresent()) {
            logger.warn("管理员注册失败，邮箱已存在: {}", user.getEmail());
            return null;
        }
        String rawPassword = user.getPassword();
        user.setPassword(rawPassword);
        user.setUserType(USER_TYPE_ADMIN);
        user.setTypeApplyStatus(APPLY_STATUS_NOT_NEEDED);
        User saved = userRepository.save(user);
        sendAdminAccountNotification(user.getEmail(), user.getUsername(), rawPassword);
        return saved;
    }

    public boolean sendNotificationEmail(String toEmail, String subject, String content) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(mailFrom);
        message.setTo(toEmail);
        message.setSubject(subject);
        message.setText(content);
        try {
            mailSender.send(message);
            return true;
        } catch (Exception e) {
            logger.error("发送通知邮件失败: {}", e.getMessage());
            return false;
        }
    }

    public Optional<User> loginUser(String account, String password) {
        Optional<User> userOpt;
        if (isEmail(account)) {
            userOpt = userRepository.findByEmailIgnoreCase(account);
        } else if (isPhoneNumber(account)) {
            String cleanPhone = account.replaceAll("\\D", "");
            userOpt = userRepository.findByPhoneNumber(cleanPhone);
        } else {
            return Optional.empty();
        }
        return userOpt.filter(user ->
                user.getPassword().equals(password) &&
                        !USER_TYPE_ADMIN.equals(user.getUserType()) &&
                        !isUserBanned(user)
        );
    }

    private boolean isPhoneNumber(String account) {
        String cleaned = account.replaceAll("\\D", "");
        return cleaned.length() >= 10 && cleaned.length() <= 15;
    }

    public Optional<User> adminLogin(String email, String password) {
        Optional<User> adminOpt = userRepository.findByEmailIgnoreCase(email);
        return adminOpt.filter(user ->
                USER_TYPE_ADMIN.equals(user.getUserType()) &&
                        user.getPassword().equals(password) &&
                        !isUserBanned(user)
        );
    }

    private boolean isUserBanned(User user) {
        if (Boolean.TRUE.equals(user.getIsBanned())) {
            LocalDateTime until = user.getBannedUntil();
            if (until == null || LocalDateTime.now().isBefore(until)) {
                return true;
            }
        }
        return false;
    }

    @Transactional
    public boolean applyUserType(Long userId, String targetUserType) {
        Optional<User> userOpt = userRepository.findById(userId);
        if (userOpt.isEmpty()) return false;
        User user = userOpt.get();
        if (!USER_TYPE_USER.equals(user.getUserType()) &&
                !USER_TYPE_MUSICIAN.equals(user.getUserType()) &&
                !USER_TYPE_MERCHANT.equals(user.getUserType())) {
            return false;
        }
        if (USER_TYPE_ADMIN.equals(targetUserType)) return false;
        user.setUserType(targetUserType);
        user.setTypeApplyStatus(APPLY_STATUS_PENDING);
        user.setTypeApplyTime(LocalDateTime.now());
        userRepository.save(user);
        return true;
    }

    @Transactional
    public boolean updateUserProfile(Long userId, String phoneNumber, String username,
                                     String userType, String email, String password) {
        Optional<User> userOpt = userRepository.findById(userId);
        if (userOpt.isEmpty()) return false;
        User user = userOpt.get();

        boolean needSyncMusician = false;
        String oldUserType = user.getUserType();

        if (phoneNumber != null && !phoneNumber.trim().isEmpty()) {
            if (userRepository.findByPhoneNumber(phoneNumber).isPresent() &&
                    !phoneNumber.equals(user.getPhoneNumber())) {
                return false;
            }
            user.setPhoneNumber(phoneNumber);
        }
        if (username != null && !username.trim().isEmpty()) {
            if (userRepository.findByUsername(username).isPresent() &&
                    !username.equals(user.getUsername())) {
                return false;
            }
            user.setUsername(username);
            needSyncMusician = true; // 用户名变更可能需要同步音乐人名
        }
        if (userType != null && isValidUserType(userType) && !USER_TYPE_ADMIN.equals(userType)) {
            user.setUserType(userType);
        }
        if (email != null && !email.trim().isEmpty()) {
            if (userRepository.findByEmailIgnoreCase(email).isPresent() &&
                    !email.equalsIgnoreCase(user.getEmail())) {
                return false;
            }
            user.setEmail(email);
        }
        if (password != null && !password.trim().isEmpty()) {
            user.setPassword(password);
        }

        userRepository.save(user);

        // 同步更新关联的音乐人信息（如果存在且用户名变更）
        if (needSyncMusician) {
            musicianRepository.findByUserId(userId).ifPresent(musician -> {
                musician.setName(user.getUsername()); // 同步用户名作为音乐人名
                musicianRepository.save(musician);
            });
        }

        // 如果用户类型变为 musician 且之前不是，则创建/合并音乐人记录
        if (USER_TYPE_MUSICIAN.equals(user.getUserType()) && !USER_TYPE_MUSICIAN.equals(oldUserType)) {
            createOrUpdateMusicianForUser(user);
        }

        return true;
    }

    private boolean isEmail(String account) {
        return account != null && account.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");
    }

    private boolean isValidUserType(String userType) {
        return USER_TYPE_USER.equals(userType) ||
                USER_TYPE_MUSICIAN.equals(userType) ||
                USER_TYPE_MERCHANT.equals(userType) ||
                USER_TYPE_ADMIN.equals(userType) ||
                USER_TYPE_OFFICIAL_MERCHANT.equals(userType);
    }

    public boolean isAdmin(Long userId) {
        Optional<User> userOptional = userRepository.findById(userId);
        return userOptional.filter(user -> USER_TYPE_ADMIN.equals(user.getUserType())).isPresent();
    }

    public List<User> getUsersByType(String userType) {
        if (USER_TYPE_ADMIN.equals(userType)) {
            return getAllAdmins();
        }
        return userRepository.findAllByUserType(userType);
    }

    public Optional<User> findUserById(Long id) {
        return userRepository.findById(id);
    }

    @Transactional
    public void deleteUser(Long id) {
        userRepository.deleteById(id);
    }

    // ========== 私有方法：为音乐人用户创建或合并音乐人记录 ==========
    private void createOrUpdateMusicianForUser(User user) {
        if (user == null || !USER_TYPE_MUSICIAN.equals(user.getUserType())) return;

        try {
            // 1. 先查找是否已存在关联的音乐人（通过 userId）
            Optional<Musician> existingByUserId = musicianRepository.findByUserId(user.getId());

            if (existingByUserId.isPresent()) {
                // 已有直接关联，仅同步信息
                Musician musician = existingByUserId.get();
                musician.setName(user.getUsername());
                musician.setAvatar(user.getAvatarUrl());
                musicianRepository.save(musician);
                logger.info("更新现有音乐人记录，userId: {}, musicianId: {}", user.getId(), musician.getId());
            } else {
                // 2. 尝试查找同名且 userId=0 的平台自动生成音乐人，并合并
                Optional<Musician> platformMusician = musicianRepository.findByNameAndUserId(user.getUsername(), 0L);
                if (platformMusician.isPresent()) {
                    // 合并：将平台音乐人的 userId 更新为当前用户
                    Musician musician = platformMusician.get();
                    musician.setUserId(user.getId());
                    musician.setAvatar(user.getAvatarUrl()); // 同步头像
                    musicianRepository.save(musician);
                    logger.info("合并平台音乐人，userId: {}, musicianId: {}", user.getId(), musician.getId());
                } else {
                    // 3. 否则创建全新音乐人记录
                    Musician musician = new Musician();
                    musician.setUserId(user.getId());
                    musician.setName(user.getUsername());
                    musician.setAvatar(user.getAvatarUrl());
                    musicianRepository.save(musician);
                    logger.info("创建新音乐人记录，userId: {}, musicianId: {}", user.getId(), musician.getId());
                }
            }
        } catch (Exception e) {
            logger.error("创建/更新音乐人记录失败，userId: {}", user.getId(), e);
            // 不抛出异常，避免影响主事务
        }
    }

    // ========== 修改后的审核方法：合并同名音乐人记录 ==========
    @Transactional
    public boolean approveUserApplication(Long userId, String applyStatus, String comment) {
        Optional<User> userOpt = userRepository.findById(userId);
        if (userOpt.isEmpty()) return false;
        User user = userOpt.get();

        if (APPLY_STATUS_APPROVED.equals(applyStatus)) {
            user.setTypeApplyStatus(APPLY_STATUS_APPROVED);
            user.setTypeApproveTime(LocalDateTime.now());

            // 只有当目标类型为 musician 时才处理音乐人记录
            if (USER_TYPE_MUSICIAN.equals(user.getUserType())) {
                createOrUpdateMusicianForUser(user);
            }
        } else if (APPLY_STATUS_REJECTED.equals(applyStatus)) {
            user.setTypeApplyStatus(APPLY_STATUS_REJECTED);
            user.setTypeApproveTime(LocalDateTime.now());
        } else {
            return false;
        }
        userRepository.save(user);
        return true;
    }

    // ========== 修改后的 setUserType 方法：同样处理合并 ==========
    @Transactional
    public boolean setUserType(Long userId, String userType) {
        Optional<User> userOpt = userRepository.findById(userId);
        if (userOpt.isEmpty() || !isValidUserType(userType)) return false;
        User user = userOpt.get();

        String oldUserType = user.getUserType();
        user.setUserType(userType);
        userRepository.save(user);

        // 如果新类型是 musician，且之前不是 musician，则处理音乐人关联
        if (USER_TYPE_MUSICIAN.equals(userType) && !USER_TYPE_MUSICIAN.equals(oldUserType)) {
            createOrUpdateMusicianForUser(user);
        }

        return true;
    }

    // ========== 忘记密码 ==========
    public boolean sendResetPasswordCode(String email, String captcha, String captchaKey) {
        if (!validateCaptcha(captcha, captchaKey)) {
            logger.warn("图形验证码验证失败，email: {}", email);
            return false;
        }
        // 使用忽略大小写查询
        Optional<User> userOpt = userRepository.findByEmailIgnoreCase(email);
        if (userOpt.isEmpty()) {
            logger.warn("重置密码邮箱不存在: {}", email);
            return false;
        }
        String code = String.format("%06d", new Random().nextInt(999999));
        // Redis key 统一转为小写
        String key = RESET_PASSWORD_CODE_PREFIX + email.toLowerCase();
        redisTemplate.opsForValue().set(key, code, RESET_PASSWORD_CODE_EXPIRATION, TimeUnit.SECONDS);
        logger.info("存储重置密码验证码，key: {}, code: {}", key, code);

        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(mailFrom);
        message.setTo(email);
        message.setSubject("SoundSpace 密码重置验证码");
        message.setText("您的密码重置验证码是：" + code + "，有效期为5分钟。");
        try {
            mailSender.send(message);
            logger.info("密码重置验证码发送成功至: {}", email);
            return true;
        } catch (Exception e) {
            logger.error("发送密码重置验证码邮件失败: {}", e.getMessage());
            return false;
        }
    }

    public boolean verifyResetPasswordCode(String email, String verificationCode) {
        String key = RESET_PASSWORD_CODE_PREFIX + email.toLowerCase();
        String storedCode = redisTemplate.opsForValue().get(key);
        logger.info("验证重置码，email: {}, key: {}, stored: {}, input: {}", email, key, storedCode, verificationCode);
        return storedCode != null && storedCode.equals(verificationCode);
    }

    @Transactional
    public Map<String, Object> resetPasswordWithDetail(String email, String verificationCode, String newPassword) {
        Map<String, Object> result = new HashMap<>();
        logger.info("尝试重置密码，email: {}", email);

        if (!verifyResetPasswordCode(email, verificationCode)) {
            logger.warn("验证码无效或过期，email: {}", email);
            result.put("success", false);
            result.put("message", "验证码错误或已过期");
            return result;
        }

        Optional<User> userOpt = userRepository.findByEmailIgnoreCase(email);
        if (userOpt.isEmpty()) {
            logger.warn("用户不存在，email: {}", email);
            result.put("success", false);
            result.put("message", "该邮箱未注册");
            return result;
        }

        User user = userOpt.get();
        user.setPassword(newPassword); // 注意：若后续引入加密，需加密存储
        try {
            userRepository.save(user);
            redisTemplate.delete(RESET_PASSWORD_CODE_PREFIX + email.toLowerCase());
            sendPasswordChangedNotification(email);
            logger.info("密码重置成功，email: {}", email);
            result.put("success", true);
        } catch (Exception e) {
            logger.error("保存新密码失败，email: {}", email, e);
            result.put("success", false);
            result.put("message", "密码更新失败，请稍后重试");
        }
        return result;
    }

    // 为了兼容原接口，保留原有的 resetPassword 方法
    public boolean resetPassword(String email, String verificationCode, String newPassword) {
        return (boolean) resetPasswordWithDetail(email, verificationCode, newPassword).get("success");
    }

    /**
     * 通过 token 重置密码（用于邮件链接中的重置）
     * @param token 重置令牌
     * @param newPassword 新密码
     * @return 是否成功
     */
    @Transactional
    public boolean resetPasswordWithToken(String token, String newPassword) {
        // 从 Redis 中获取与 token 关联的邮箱
        String email = redisTemplate.opsForValue().get(RESET_PASSWORD_TOKEN_PREFIX + token);
        if (email == null) {
            logger.warn("重置密码 token 无效或已过期: {}", token);
            return false;
        }

        // 使用忽略大小写查询用户
        Optional<User> userOpt = userRepository.findByEmailIgnoreCase(email);
        if (userOpt.isEmpty()) {
            logger.warn("重置密码失败，邮箱对应的用户不存在: {}", email);
            return false;
        }

        User user = userOpt.get();
        user.setPassword(newPassword); // 注意：若后续引入加密，需加密存储
        userRepository.save(user);

        // 删除已使用的 token
        redisTemplate.delete(RESET_PASSWORD_TOKEN_PREFIX + token);

        // 发送密码修改通知
        sendPasswordChangedNotification(email);

        logger.info("通过 token 重置密码成功，email: {}", email);
        return true;
    }

    public boolean checkEmailExistsSecurely(String email) {
        return userRepository.findByEmailIgnoreCase(email).isPresent();
    }

    private void sendPasswordChangedNotification(String email) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(mailFrom);
        message.setTo(email);
        message.setSubject("SoundSpace 密码修改通知");
        message.setText("您的密码已成功修改，如果这不是您本人操作，请及时联系客服。");
        try {
            mailSender.send(message);
        } catch (Exception e) {
            logger.error("发送密码修改通知失败: {}", e.getMessage());
        }
    }

    private String generateResetToken(String email) {
        String token = UUID.randomUUID().toString();
        redisTemplate.opsForValue().set(RESET_PASSWORD_TOKEN_PREFIX + token, email, 1, TimeUnit.HOURS);
        return token;
    }

    // ========== 图形验证码 ==========
    public String generateCaptchaText() {
        return kaptchaProducer.createText();
    }

    public BufferedImage generateCaptchaImage(String captchaText) {
        return kaptchaProducer.createImage(captchaText);
    }

    public void storeCaptcha(String captchaKey, String captchaText) {
        String redisKey = CAPTCHA_PREFIX + captchaKey;
        redisTemplate.opsForValue().set(redisKey, captchaText, 300, TimeUnit.SECONDS);
    }

    public Map<String, String> generateCaptcha() {
        String captchaKey = UUID.randomUUID().toString();
        String captchaText = generateCaptchaText();
        storeCaptcha(captchaKey, captchaText);
        BufferedImage image = generateCaptchaImage(captchaText);
        String base64Image = "";
        try (ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            ImageIO.write(image, "png", baos);
            byte[] bytes = baos.toByteArray();
            base64Image = "data:image/png;base64," + Base64.getEncoder().encodeToString(bytes);
        } catch (IOException e) {
            logger.error("生成验证码图片失败", e);
        }
        Map<String, String> result = new HashMap<>();
        result.put("key", captchaKey);
        result.put("image", base64Image);
        return result;
    }

    public boolean validateCaptcha(String captcha, String captchaKey) {
        String redisKey = CAPTCHA_PREFIX + captchaKey;
        String stored = redisTemplate.opsForValue().get(redisKey);
        if (stored != null && stored.equalsIgnoreCase(captcha)) {
            redisTemplate.delete(redisKey);
            return true;
        }
        return false;
    }

    @Scheduled(fixedRate = 3600000)
    public void cleanupExpiredCaptchas() {
        // Redis 自动过期，无需处理
    }

    // ========== 手机绑定 ==========
    public boolean sendPhoneBindVerificationCode(Long userId, String phoneNumber) {
        Optional<User> userByPhone = userRepository.findByPhoneNumber(phoneNumber);
        if (userByPhone.isPresent() && !userByPhone.get().getId().equals(userId)) {
            return false;
        }
        String code = String.format("%06d", new Random().nextInt(999999));
        String key = PHONE_BIND_CODE_PREFIX + userId + ":" + phoneNumber;
        redisTemplate.opsForValue().set(key, code, VERIFICATION_CODE_EXPIRATION, TimeUnit.SECONDS);
        logger.info("手机绑定验证码 {} 发送至手机号: {}", code, phoneNumber);
        return true;
    }

    public boolean verifyPhoneBindCode(Long userId, String phoneNumber, String verificationCode) {
        String key = PHONE_BIND_CODE_PREFIX + userId + ":" + phoneNumber;
        String stored = redisTemplate.opsForValue().get(key);
        return stored != null && stored.equals(verificationCode);
    }

    @Transactional
    public boolean bindPhoneNumber(Long userId, String phoneNumber, String verificationCode) {
        if (!verifyPhoneBindCode(userId, phoneNumber, verificationCode)) {
            return false;
        }
        Optional<User> userOpt = userRepository.findById(userId);
        if (userOpt.isEmpty()) return false;
        User user = userOpt.get();
        Optional<User> existing = userRepository.findByPhoneNumber(phoneNumber);
        if (existing.isPresent() && !existing.get().getId().equals(userId)) {
            return false;
        }
        user.setPhoneNumber(phoneNumber);
        userRepository.save(user);
        redisTemplate.delete(PHONE_BIND_CODE_PREFIX + userId + ":" + phoneNumber);
        return true;
    }

    private Map<String, Object> createErrorResponse(String message) {
        Map<String, Object> result = new HashMap<>();
        result.put("success", false);
        result.put("message", message);
        return result;
    }

    // ========== 发现用户 ==========
    public Page<User> discoverUsers(String searchKeyword, String userType,
                                    Long excludeUserId, Pageable pageable) {
        if (userType != null && !userType.trim().isEmpty()) {
            if (USER_TYPE_ADMIN.equals(userType)) {
                return Page.empty();
            }
            if (searchKeyword != null && !searchKeyword.trim().isEmpty()) {
                return userRepository.findByUserTypeAndIdNotAndSearch(
                        userType, excludeUserId, searchKeyword.trim(), pageable);
            } else {
                return userRepository.findByUserTypeAndIdNotAndSearch(
                        userType, excludeUserId, "", pageable);
            }
        }
        if (searchKeyword != null && !searchKeyword.trim().isEmpty()) {
            return userRepository.searchNonAdminUsersExcludingId(searchKeyword.trim(), excludeUserId, pageable);
        }
        return userRepository.findAllNonAdminUsersExcludingId(excludeUserId, pageable);
    }

    // ========== 封禁用户 ==========
    @Transactional
    public boolean banUser(Long userId, Long adminId, String reason, Integer days) {
        Optional<User> userOpt = userRepository.findById(userId);
        if (userOpt.isEmpty()) return false;

        User user = userOpt.get();
        user.setIsBanned(true);
        user.setBanReason(reason);
        user.setBannedBy(adminId);
        user.setBannedAt(LocalDateTime.now());

        if (days != null && days > 0) {
            user.setBannedUntil(LocalDateTime.now().plusDays(days));
        } else {
            user.setBannedUntil(null); // 永久封禁
        }

        userRepository.save(user);

        try {
            String title = "账号封禁通知";
            String content;
            if (days != null && days > 0) {
                content = String.format("您的账号因违规已被封禁 %d 天。封禁原因：%s", days, reason);
            } else {
                content = String.format("您的账号因违规已被永久封禁。封禁原因：%s", reason);
            }
            notificationService.createNotification(userId, title, content, "system", null);
        } catch (Exception e) {
            logger.error("发送封禁通知失败", e);
        }

        return true;
    }

    @Transactional
    public boolean unbanUser(Long userId, Long adminId, String reason) {
        Optional<User> userOpt = userRepository.findById(userId);
        if (userOpt.isEmpty()) {
            return false;
        }
        User user = userOpt.get();

        if (Boolean.FALSE.equals(user.getIsBanned())) {
            return true;
        }

        user.setIsBanned(false);
        user.setBanReason(null);
        user.setBannedBy(null);
        user.setBannedAt(null);
        user.setBannedUntil(null);
        userRepository.save(user);

        try {
            String title = "账号解封通知";
            String content = "您的账号已被管理员解封。原因：" + reason;
            notificationService.createNotification(userId, title, content, "system", null);
        } catch (Exception e) {
            logger.error("发送解封通知失败", e);
        }

        return true;
    }

    // ========== Dashboard统计方法（仅保留非管理员数量统计） ==========
    public long getNonAdminUsersCount() {
        return userRepository.countNonAdminUsers();
    }

    // ========== 用户增长趋势（每日新增非管理员用户数） ==========
    public List<ChartDataDTO> getUserGrowthTrend(LocalDateTime start, LocalDateTime end) {
        List<Object[]> results = userRepository.countNewUsersByDate(start, end);
        List<ChartDataDTO> trend = new ArrayList<>();
        for (Object[] row : results) {
            // row[0] 是日期（java.sql.Date 或字符串），row[1] 是数量（Long）
            String date = row[0].toString();
            Long count = ((Number) row[1]).longValue();
            trend.add(new ChartDataDTO(date, count));
        }
        return trend;
    }

    // ========== 批量获取用户信息（用于聊天） ==========
    public List<Map<String, Object>> getUsersInfo(List<Long> userIds) {
        List<User> users = userRepository.findAllById(userIds);
        List<Map<String, Object>> result = new ArrayList<>();
        for (User user : users) {
            Map<String, Object> info = new HashMap<>();
            info.put("id", user.getId());
            info.put("username", user.getUsername());
            info.put("name", user.getUsername()); // 可根据需要调整，例如使用nickname字段
            info.put("avatar", user.getAvatarUrl() != null ? user.getAvatarUrl() : getDefaultAvatarUrl(user.getUsername()));
            info.put("isOnline", onlineUserService.isUserOnline(user.getId()));
            info.put("lastOnlineTime", onlineUserService.getLastOnlineTime(user.getId()));
            info.put("onlineStatus", onlineUserService.isUserOnline(user.getId()) ? "online" : "offline");
            result.add(info);
        }
        return result;
    }

    // ========== 管理员重置密码 ==========
    @Transactional
    public boolean adminResetPassword(Long userId, String newPassword) {
        Optional<User> userOpt = userRepository.findById(userId);
        if (userOpt.isEmpty()) {
            logger.warn("重置密码失败，用户不存在，userId: {}", userId);
            return false;
        }
        User user = userOpt.get();
        String finalPassword = (newPassword == null || newPassword.trim().isEmpty()) ? "123456" : newPassword;
        user.setPassword(finalPassword);
        userRepository.save(user);
        // 可选：发送通知邮件
        sendPasswordResetNotification(user.getEmail(), finalPassword);
        logger.info("管理员重置用户密码成功，userId: {}, email: {}", userId, user.getEmail());
        return true;
    }

    private void sendPasswordResetNotification(String email, String newPassword) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(mailFrom);
        message.setTo(email);
        message.setSubject("SoundSpace 密码已被管理员重置");
        message.setText("您的密码已被管理员重置，新密码为：" + newPassword + "，请及时登录并修改密码。");
        try {
            mailSender.send(message);
        } catch (Exception e) {
            logger.error("发送密码重置通知失败: {}", e.getMessage());
        }
    }

    // ==================== 新增：用户类型申请管理 ====================

    /**
     * 分页获取所有用户类型申请记录（管理员用）
     * @param keyword 搜索关键词（用户名/邮箱）
     * @param status  申请状态（pending/approved/rejected）
     * @param pageable 分页参数
     * @return 分页的用户列表
     */
    public Page<User> getUserApplications(String keyword, String status, Pageable pageable) {
        return userRepository.findAllApplications(keyword, status, pageable);
    }

    /**
     * 获取某个用户的申请详情
     * @param userId 用户ID
     * @return 包含申请详情的Map
     */
    public Map<String, Object> getUserApplicationDetail(Long userId) {
        Optional<User> userOpt = userRepository.findById(userId);
        if (userOpt.isEmpty()) {
            return Collections.singletonMap("error", "用户不存在");
        }
        User user = userOpt.get();
        Map<String, Object> detail = new HashMap<>();
        detail.put("userId", user.getId());
        detail.put("username", user.getUsername());
        detail.put("email", user.getEmail());
        detail.put("targetUserType", user.getUserType());
        detail.put("applyStatus", user.getTypeApplyStatus());
        detail.put("applyTime", user.getTypeApplyTime());
        detail.put("approveTime", user.getTypeApproveTime());
        return detail;
    }
}