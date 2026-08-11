# P1-a 基础质量加固 · 实现计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 补齐项目的基础工程质量缺口——统一异常处理、Bean Validation 参数校验、真实感数据、SQL 性能优化，为简历量化指标做准备。

**Architecture:** 在 `com.soundscape` 现有分层上做增量加固，不改业务逻辑。异常处理用 `@RestControllerAdvice` 收口；校验用 `spring-boot-starter-validation` + DTO 注解 + `@Valid`；数据用 SQL 脚本灌量；SQL 优化聚焦已定位的 N+1 与全表扫描点。

**Tech Stack:** Java 17 / Spring Boot 3.4.4 / JPA / MySQL 8 / Redis

**Spec:** `docs/superpowers/specs/2026-08-11-soundscape-resume-optimization-design.md`

## Global Constraints

- 每个任务结束 `mvn -q compile` 通过；涉及行为的任务跑一次上下文测试
- 不改变现有接口 URL 与请求参数名（前端依赖）
- 错误响应统一为 `ApiResponse` 的 `{success, message, data}` 结构
- 不重构全部 Controller 内部 catch（量太大），只统一"未捕获异常"与校验失败
- 密钥不入库；`application-local.yml` 保持 gitignore
- 所有改动在 `main` 分支，提交信息清晰

---

### Task A: 统一异常处理

**Files:**
- Create: `src/main/java/com/soundscape/exception/BusinessException.java`
- Create: `src/main/java/com/soundscape/exception/GlobalExceptionHandler.java`

**Interfaces:**
- Consumes: `dto/ApiResponse.java`（已存在）
- Produces: `BusinessException`（业务异常，可携带 message）；`GlobalExceptionHandler` 统一处理未捕获异常 → HTTP 4xx/5xx + `ApiResponse` JSON

- [ ] **Step 1: 创建 BusinessException**

```java
// src/main/java/com/soundscape/exception/BusinessException.java
package com.soundscape.exception;

/**
 * 业务异常：携带面向用户的中文提示信息
 */
public class BusinessException extends RuntimeException {
    public BusinessException(String message) {
        super(message);
    }
    public BusinessException(String message, Throwable cause) {
        super(message, cause);
    }
}
```

- [ ] **Step 2: 创建 GlobalExceptionHandler**

```java
// src/main/java/com/soundscape/exception/GlobalExceptionHandler.java
package com.soundscape.exception;

import com.soundscape.dto.ApiResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.stream.Collectors;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    /** 业务异常 → 400 */
    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<ApiResponse<Void>> handleBusiness(BusinessException e) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(ApiResponse.error(e.getMessage()));
    }

    /** 参数非法 → 400（兼容现存手写校验抛出的异常） */
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ApiResponse<Void>> handleIllegalArgument(IllegalArgumentException e) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(ApiResponse.error(e.getMessage()));
    }

    /** Bean Validation 校验失败 → 400，聚合所有字段错误 */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiResponse<String>> handleValidation(MethodArgumentNotValidException e) {
        String msg = e.getBindingResult().getFieldErrors().stream()
                .map(f -> f.getField() + ": " + f.getDefaultMessage())
                .collect(Collectors.joining("; "));
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(ApiResponse.error(msg));
    }

    /** 兜底异常 → 500，不泄露内部细节 */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponse<Void>> handleOther(Exception e) {
        log.error("未捕获异常", e);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(ApiResponse.error("服务器内部错误，请稍后再试"));
    }
}
```

- [ ] **Step 3: 编译验证**

```bash
mvn -q compile
```
Expected: exit 0。

- [ ] **Step 4: 启动验证错误格式**

```bash
mvn spring-boot:run   # 后台启动
curl -s -X POST http://localhost:8081/api/xxx-不存在的接口  # 观察 404/400 返回格式
```

Expected: 未捕获的异常以 `{"success":false,"message":...,"data":null}` 返回（不再出现 Spring 默认白页/裸字符串）。启动后 kill 进程。

- [ ] **Step 5: Commit**

```bash
git add src/main/java/com/soundscape/exception/
git commit -m "feat: 统一异常处理 BusinessException + GlobalExceptionHandler"
```

---

### Task B: Bean Validation 参数校验

**Files:**
- Modify: `pom.xml`（加 `spring-boot-starter-validation`）
- Modify（关键 DTO 加注解）：`dto/LoginRequestDTO.java`、`dto/AccountRequestDTO.java`、`dto/AdminLoginRequestDTO.java`、`dto/AdminRegisterRequestDTO.java`、`dto/CaptchaRequestDTO.java`、`dto/VerificationRequestDTO.java`、`dto/ResetPasswordWithCodeRequestDTO.java`、`dto/BindPhoneRequestDTO.java`、`dto/PhoneBindCodeRequestDTO.java`、`dto/CreatePlaylistRequest.java`、`dto/UpdatePlaylistRequest.java`、`dto/PostDTO.java(CreateRequest)`、`dto/CommentDTO.java`、`dto/ReportDTO.java`、`dto/SendNotificationRequestDTO.java`
- Modify（Controller 加 @Valid）：`controller/UserController.java`、`controller/AuthController(如有)`、`controller/PlaylistController.java`、`controller/PostController.java`、`controller/CommentController.java`、`controller/ReportController.java`、`controller/AdminUserController.java`

**Interfaces:**
- Consumes: Task A 的 GlobalExceptionHandler（处理 `MethodArgumentNotValidException`）
- Produces: DTO 声明式校验；Controller 参数加 `@Valid`；非法输入返回统一 400

- [ ] **Step 1: 加依赖**

`pom.xml` 依赖区加入：
```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-validation</artifactId>
</dependency>
```

- [ ] **Step 2: 给高频 DTO 加注解**

以 `LoginRequestDTO` 为例：
```java
package com.soundscape.dto;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class LoginRequestDTO {
    @NotBlank(message = "用户名不能为空")
    private String username;
    @NotBlank(message = "密码不能为空")
    private String password;
}
```

其余 DTO 按字段语义加 `@NotBlank/@NotNull/@Size/@Email`，message 用中文。典型规则：
- 登录/注册：username/password `@NotBlank`；注册邮箱 `@Email` + `@NotBlank`
- 验证码：`@NotBlank` code/type
- 创建歌单：title `@NotBlank` + `@Size(max=50)`
- 发帖：content `@NotBlank`；评论：content `@NotBlank`
- 举报：reason/type `@NotBlank`

- [ ] **Step 3: Controller 加 @Valid**

对应 Controller 方法签名 `@RequestBody XxxDTO dto` → `@RequestBody @Valid XxxDTO dto`。逐文件修改。

- [ ] **Step 4: 编译 + 测试**

```bash
mvn -q compile && mvn test
```
Expected: 两者 exit 0（校验失败测试可选，见 Task A Step 2 处理器已覆盖）。

- [ ] **Step 5: Commit**

```bash
git add pom.xml src/main/java/com/soundscape/dto src/main/java/com/soundscape/controller
git commit -m "feat: 引入 Bean Validation，DTO 注解校验 + Controller @Valid"
```

---

### Task C: 造真实感数据

**Files:**
- Create: `src/main/resources/sql/seed-data.sql`（可重复执行，带幂等）
- Create: `docs/performance-baseline.md`（记录造数前后基线，供简历量化）

**Interfaces:**
- Consumes: 现有 schema（JPA `ddl-auto:update`）
- Produces: 放大数据量：播放记录、帖子、评论、点赞、关注；供 Task D 量化前后对比

- [ ] **Step 1: 生成批量数据 SQL**

用存储过程/循环 INSERT 生成：
- `play_records`：**50 万条**（userId 1-21、songId 1-42 随机，时间近 90 天）
- `community_posts`：**1 万条**（userId 随机，内容/话题随机）
- `comments`（community_posts 中 type='comment'）：**2 万条**
- `likes` / `post_likes` / `follow`：各数千条
- 幂等：用 `DELETE` 已有测试数据 or 仅 INSERT 增量（推荐独立用户段，如 userId 1000+，避免污染真实数据）

示例（播放记录）：
```sql
INSERT INTO play_records (user_id, song_id, play_time, created_at)
SELECT 1000 + FLOOR(RAND()*20),
       1 + FLOOR(RAND()*42),
       NOW() - INTERVAL FLOOR(RAND()*90) DAY - INTERVAL FLOOR(RAND()*24) HOUR,
       NOW()
FROM information_schema.tables, information_schema.columns
LIMIT 500000;
```

- [ ] **Step 2: 执行造数**

```bash
mysql -uroot -p123456 soundscape < src/main/resources/sql/seed-data.sql
```

- [ ] **Step 3: 记录基线**

```sql
SELECT COUNT(*) FROM play_records;  -- 预期 ~50万
SELECT COUNT(*) FROM community_posts;
```
写入 `docs/performance-baseline.md`。

- [ ] **Step 4: Commit**

```bash
git add src/main/resources/sql docs/performance-baseline.md
git commit -m "chore: 造数据脚本 + 性能基线记录"
```

---

### Task D: SQL 性能优化（N+1 + 索引）

**Files:**
- Modify: `service/CommentService.java`（回复 N+1、点赞 N+1）
- Modify: `service/DownloadService.java`（逐条查 Song N+1）
- Modify: `service/PlaylistService.java`（歌单时长 N+1）
- Modify: `service/MusicService.java`（播放计数、点赞 N+1）
- Modify: `service/FollowService.java`（三处循环查 N+1）
- Modify: `repository/SongRepository.java`（`ORDER BY RAND()` 改优化策略）
- Create: `src/main/resources/sql/indexes.sql`（补充外键/查询索引）
- Modify: `docs/performance-baseline.md`（记录优化前后耗时对比）

**Interfaces:**
- Consumes: Task C 造好的大数据量
- Produces: 高频接口查询耗时下降；索引补齐；简历量化素材

- [ ] **Step 1: 补索引**

创建 `src/main/resources/sql/indexes.sql`：
```sql
-- play_records：按用户/歌曲/时间查询
CREATE INDEX idx_play_user ON play_records(user_id, created_at);
CREATE INDEX idx_play_song ON play_records(song_id);
-- community_posts：帖子列表/评论查询
CREATE INDEX idx_post_user ON community_posts(user_id, created_at);
CREATE INDEX idx_post_parent ON community_posts(parent_id);
CREATE INDEX idx_post_type ON community_posts(type, created_at);
-- likes/follow/download 外键
CREATE INDEX idx_likes_user ON likes(user_id);
CREATE INDEX idx_follow_follower ON follow(userid);
CREATE INDEX idx_download_user ON download(user_id);
CREATE INDEX idx_search_history_user ON search_history(user_id, created_at);
```
执行后用 `EXPLAIN` 验证关键查询走索引。

- [ ] **Step 2: 修 N+1 —— CommentService**

`getCommentList`：外层循环查回复 + 每评论查点赞 → 改为批量查询（`findRepliesByParentIdIn` + 批量 `hasLiked` 或按 commentId IN 查询），用 `Map<Long, ...>` 组装。

- [ ] **Step 3: 修 N+1 —— DownloadService / PlaylistService / MusicService / FollowService**

- `DownloadService.getUserDownloads`：`songIds` 收集后 `songRepository.findAllById(songIds)` 一次查，Map 组装
- `PlaylistService.getMyPlaylists`：时长统计改为批量聚合（或列表页去掉逐条时长计算）
- `MusicService.getRecentPlayData` / `convertToRecentSongs`：`countBySongIdIn` / `existsByUserIdAndSongIdIn` 批量
- `FollowService`：三处 for 循环改批量 `findAllById` + Map

- [ ] **Step 4: ORDER BY RAND() 优化**

`SongRepository.findRandomSongs` / `EventRepository.findRandom*`：改为"查 id 区间随机取 N 个 id 再查"或缓存固定随机集（Redis），避免大表全表排序。

- [ ] **Step 5: 量化验证**

对改造前后同一查询计时（应用日志/`EXPLAIN ANALYZE`），把结果写入 `docs/performance-baseline.md`，格式：
```
| 接口 | 优化前 | 优化后 | 手段 |
```

- [ ] **Step 6: 编译 + 测试 + Commit**

```bash
mvn -q compile && mvn test && git add -A && git commit -m "perf: 修复 N+1 查询与 ORDER BY RAND，补充索引"
```

---

## Self-Review 记录

- **Spec 覆盖**：设计文档 P1-a 四项全部映射（异常/校验→A/B，造数→C，SQL→D）
- **Placeholder 扫描**：无 TODO；DTO 注解规则以实例给出，具体字段执行时按语义补充
- **类型一致性**：统一使用 `ApiResponse` + `BusinessException`；`MethodArgumentNotValidException` 与 Task B 的 @Valid 闭环
