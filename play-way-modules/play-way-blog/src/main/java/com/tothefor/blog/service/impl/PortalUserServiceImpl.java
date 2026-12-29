package com.tothefor.blog.service.impl;

import cn.dev33.satoken.secure.BCrypt;
import cn.dev33.satoken.stp.SaLoginModel;
import cn.dev33.satoken.stp.StpUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.tothefor.blog.pojo.bo.EmailCodeBO;
import com.tothefor.blog.pojo.bo.PortalLoginBO;
import com.tothefor.blog.pojo.bo.PortalRegisterBO;
import com.tothefor.blog.pojo.bo.SetPasswordBO;
import com.tothefor.blog.config.PortalProperties;
import com.tothefor.mail.config.MailProperties;
import com.tothefor.blog.constant.PortalConstants;
import com.tothefor.blog.pojo.entity.BlogUser;
import com.tothefor.blog.mapper.BlogUserMapper;
import com.tothefor.blog.service.BlogSettingService;
import com.tothefor.blog.service.EmailCodeService;
import com.tothefor.blog.service.LoginSecurityService;
import com.tothefor.blog.service.PortalUserService;
import com.tothefor.blog.util.ImageFileValidator;
import com.tothefor.blog.util.ImageReencoder;
import com.tothefor.blog.util.NicknameGuard;
import com.tothefor.blog.pojo.vo.PortalConfigVO;
import com.tothefor.blog.pojo.vo.PortalLoginVO;
import com.tothefor.blog.pojo.vo.PortalUserProfileVO;
import com.tothefor.core.BizErrors;
import com.tothefor.core.BizRuntimeException;
import com.tothefor.core.config.SecurityProperties;
import com.tothefor.core.service.RedisService;
import com.tothefor.core.util.AesUtils;
import com.tothefor.core.util.Condition;
import com.tothefor.core.util.IdWorker;
import com.tothefor.core.util.MapstructUtils;
import com.tothefor.core.util.RsaKeyUtils;
import com.tothefor.storage.service.StorageService;
import com.tothefor.satoken.core.domain.LoginUser;
import com.tothefor.satoken.core.enums.UserType;
import com.tothefor.satoken.utils.LoginHelper;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayInputStream;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** 前台读者用户服务实现 */
@Service
@RequiredArgsConstructor
public class PortalUserServiceImpl extends ServiceImpl<BlogUserMapper, BlogUser> implements PortalUserService {

    private static final String CODE_TYPE_CODE = "code";
    private static final String CODE_TYPE_PASSWORD = "password";

    /** 未设置密码的占位标记（验证码首次登录用户），避免依赖数据库允许 NULL 约束 */
    private static final String NO_PASSWORD_MARK = "NO_PASSWORD";

    private final EmailCodeService emailCodeService;
    private final BlogSettingService settingService;
    private final MailProperties mailProperties;
    private final PortalProperties portalProperties;
    private final RedisService redisService;
    private final SecurityProperties securityProperties;
    private final LoginSecurityService loginSecurityService;
    private final NicknameGuard nicknameGuard;
    private final UserGradeResolver userGradeResolver;

    /** 对象存储未配置时 Bean 不存在，允许为 null 并在使用时给出明确提示 */
    @Autowired(required = false)
    private StorageService storageService;

    @Override
    public void sendCode(EmailCodeBO bo) {
        if (!mailProperties.isEnabled()) {
            throw new BizRuntimeException("邮件服务未启用，请联系管理员");
        }
        String email = bo.getEmail().trim().toLowerCase();
        String scene = bo.getScene().trim();
        // 注册场景必须开启注册开关
        if (PortalConstants.SCENE_REGISTER.equals(scene) && !registerEnabled()) {
            throw new BizRuntimeException("注册未开放");
        }
        // 登录场景：邮箱已存在时要求用户存在且启用；不存在时要求注册已开启（首次登录自动注册）
        if (PortalConstants.SCENE_LOGIN.equals(scene)) {
            BlogUser user = findByEmail(email);
            if (user == null && !registerEnabled()) {
                throw new BizRuntimeException("注册未开放，请使用已注册的邮箱登录");
            }
            if (user != null && !Integer.valueOf(1).equals(user.getStatus())) {
                throw new BizRuntimeException("账号已被禁用，请联系管理员");
            }
        }
        emailCodeService.sendCode(email, scene);
    }

    @Override
    public PortalLoginVO login(PortalLoginBO bo, String ip) {
        String email = bo.getEmail().trim().toLowerCase();
        String codeType = bo.getCodeType().trim();
        BlogUser user;

        if (CODE_TYPE_CODE.equals(codeType)) {
            if (!StringUtils.hasText(bo.getCode())) {
                throw new BizRuntimeException("验证码不能为空");
            }
            emailCodeService.verify(email, PortalConstants.SCENE_LOGIN, bo.getCode());
            user = findByEmail(email);
            if (user == null) {
                // 首次登录自动注册（受注册开关约束）
                if (!registerEnabled()) {
                    throw new BizRuntimeException("注册未开放，请使用已注册的邮箱登录");
                }
                // 默认昵称由 ltUuid 后 5 位生成，不暴露邮箱
                user = createPortalUser(email, null, null, ip);
            }
        } else if (CODE_TYPE_PASSWORD.equals(codeType)) {
            if (!StringUtils.hasText(bo.getPassword())) {
                throw new BizRuntimeException("密码不能为空");
            }
            user = findByEmail(email);
            if (user == null) {
                throw new BizRuntimeException("邮箱或密码错误");
            }
            // 密码登录同样受 Redis 锁定状态约束（验证码登录不受限，可作为解锁途径）
            long remain = loginSecurityService.lockRemainingSeconds(user.getLtUuid());
            if (remain > 0) {
                throw new BizRuntimeException("账号已锁定，请 " + (remain + 59) / 60 + " 分钟后再试");
            }
            if (!hasPassword(user) || !BCrypt.checkpw(bo.getPassword(), user.getPasswordHash())) {
                loginSecurityService.recordFailure(user.getLtUuid());
                throw new BizRuntimeException("邮箱或密码错误");
            }
        } else {
            throw new BizRuntimeException("不支持的登录方式");
        }

        assertEnabled(user);
        doLogin(user, ip);
        return toLoginVO(user);
    }

    @Override
    public PortalLoginVO register(PortalRegisterBO bo, String ip) {
        if (!registerEnabled()) {
            throw new BizRuntimeException("注册未开放");
        }
        String email = bo.getEmail().trim().toLowerCase();
        if (findByEmail(email) != null) {
            throw new BizRuntimeException("该邮箱已注册，请直接登录");
        }
        if (!StringUtils.hasText(bo.getPassword())) {
            throw new BizRuntimeException("密码不能为空");
        }
        emailCodeService.verify(email, PortalConstants.SCENE_REGISTER, bo.getCode());
        // 未填昵称时传 null，由后端按 ltUuid 后 5 位生成，默认不暴露邮箱
        String nickname = StringUtils.hasText(bo.getNickname()) ? bo.getNickname().trim() : null;
        BlogUser user = createPortalUser(email, nickname, bo.getPassword(), ip);
        doLogin(user, ip);
        return toLoginVO(user);
    }

    @Override
    public void logout() {
        StpUtil.logout();
    }

    @Override
    public PortalLoginVO currentUser() {
        BlogUser user = currentUserOrNull();
        if (user == null) {
            throw new BizRuntimeException("未登录或登录已过期");
        }
        return toLoginVO(user);
    }

    @Override
    public BlogUser currentUserOrNull() {
        try {
            if (!StpUtil.isLogin()) {
                return null;
            }
            LoginUser loginUser = LoginHelper.getLoginUser();
            if (loginUser == null || !UserType.WEB_USER.getUserType().equals(loginUser.getUserType())) {
                return null;
            }
            Long userId = loginUser.getUserId();
            // LoginUser.userId 存的是雪花业务ID（ltUuid），不是自增主键，必须按 lt_uuid 查
            return userId == null ? null : getOne(Wrappers.<BlogUser>lambdaQuery()
                    .eq(BlogUser::getLtUuid, userId), false);
        } catch (Exception e) {
            return null;
        }
    }

    @Override
    public String currentPublicKey() {
        BlogUser user = currentUserOrNull();
        if (user == null) {
            throw new BizRuntimeException("未登录或登录已过期");
        }
        if (!StringUtils.hasText(user.getPublicKey())) {
            throw new BizRuntimeException(BizErrors.E23000014);
        }
        return user.getPublicKey();
    }

    @Override
    public void setPassword(SetPasswordBO bo) {
        BlogUser user = currentUserOrNull();
        if (user == null) {
            throw new BizRuntimeException("未登录或登录已过期");
        }
        boolean hasPassword = hasPassword(user);
        if (hasPassword) {
            // 已设置过密码：需要邮箱验证码校验身份
            if (!StringUtils.hasText(bo.getCode())) {
                throw new BizRuntimeException("请输入邮箱验证码");
            }
            emailCodeService.verify(user.getUsername(), PortalConstants.SCENE_PASSWORD, bo.getCode());
        }
        update(Wrappers.<BlogUser>lambdaUpdate()
                .eq(BlogUser::getId, user.getId())
                .set(BlogUser::getPasswordHash, BCrypt.hashpw(bo.getNewPassword(), BCrypt.gensalt())));
    }

    @Override
    public void updateNickname(String nickname) {
        BlogUser user = currentUserOrNull();
        if (user == null) {
            throw new BizRuntimeException("未登录或登录已过期");
        }
        String name = nickname == null ? "" : nickname.trim();
        if (!StringUtils.hasText(name)) {
            throw new BizRuntimeException("用户名不能为空");
        }
        if (name.length() > 20) {
            throw new BizRuntimeException("用户名不能超过20个字符");
        }
        String key = PortalConstants.NICKNAME_COOLDOWN_KEY + user.getLtUuid();
        // 冷却期内不允许修改
        if (Boolean.TRUE.equals(redisService.hasKey(key))) {
            throw new BizRuntimeException("用户名修改过于频繁，请 " + nicknameCooldownText(user) + "再试");
        }
        // 昵称校验：违规词（敏感词引擎）+ 唯一性（布隆过滤器，昵称未变则跳过）
        nicknameGuard.validate(name, user.getNickname());
        update(Wrappers.<BlogUser>lambdaUpdate()
                .eq(BlogUser::getId, user.getId())
                .set(BlogUser::getNickname, name));
        nicknameGuard.onSaved(name);
        // 写入冷却期（原子占位，避免并发重复修改）
        redisService.set(key, System.currentTimeMillis(),
                Duration.ofDays(portalProperties.getNicknameCooldownDays()));
    }

    /** 用户名剩余冷却时间的中文提示 */
    private String nicknameCooldownText(BlogUser user) {
        Long seconds = redisService.getExpire(PortalConstants.NICKNAME_COOLDOWN_KEY + user.getLtUuid());
        if (seconds == null || seconds <= 0) {
            return "一段时间";
        }
        if (seconds >= 86400) {
            return (seconds + 86399) / 86400 + " 天后";
        }
        if (seconds >= 3600) {
            return (seconds + 3599) / 3600 + " 小时后";
        }
        return seconds + " 秒后";
    }

    @Override
    public PortalConfigVO config() {
        PortalConfigVO vo = new PortalConfigVO();
        Map<String, String> values = settingService.getConfigValues(
                List.of(PortalConstants.KEY_COMMENT_ANONYMOUS, PortalConstants.KEY_REGISTER_ENABLED,
                        PortalConstants.KEY_CABINET_ENABLED, PortalConstants.KEY_CABINET_ANONYMOUS));
        vo.setCommentAnonymous(BlogSettingService.parseBoolean(
                values.get(PortalConstants.KEY_COMMENT_ANONYMOUS), false));
        // 注册开关默认开启，与 registerEnabled() 保持一致
        vo.setRegisterEnabled(BlogSettingService.parseBoolean(
                values.get(PortalConstants.KEY_REGISTER_ENABLED), true));
        // 文件柜分享默认开启，匿名分享默认关闭
        vo.setCabinetEnabled(BlogSettingService.parseBoolean(
                values.get(PortalConstants.KEY_CABINET_ENABLED), true));
        vo.setCabinetAnonymous(BlogSettingService.parseBoolean(
                values.get(PortalConstants.KEY_CABINET_ANONYMOUS), false));
        return vo;
    }

    @Override
    public PortalUserProfileVO getUserProfile(String userId) {
        Condition.checkNotBlank(userId, BizErrors.E23000009);
        long uid;
        try {
            uid = Long.parseLong(userId.trim());
        } catch (NumberFormatException e) {
            return null;
        }
        BlogUser user = lambdaQuery()
                .select(BlogUser::getLtUuid, BlogUser::getNickname, BlogUser::getAvatar)
                .eq(BlogUser::getLtUuid, uid)
                .last("LIMIT 1")
                .one();
        return MapstructUtils.convert(user, PortalUserProfileVO.class);
    }

    @Override
    public String updateAvatar(MultipartFile file) {
        BlogUser user = currentUserOrNull();
        if (user == null) {
            throw new BizRuntimeException("未登录或登录已过期");
        }
        if (storageService == null) {
            throw new BizRuntimeException("存储服务未启用，无法上传头像");
        }
        // 第一层：魔数判定真实图片类型，拒绝脚本伪装、SVG 与超过 2MB 的文件
        String ext = ImageFileValidator.validate(file, ImageFileValidator.AVATAR_MAX_SIZE);
        String objectKey;
        try {
            // 第二层：重编码。解码成像素再重写，物理清除「图片头 + 尾部后门」的夹带字节。
            // WebP 会被重写为 png，因此后缀与 MIME 都以重编码结果为准。
            byte[] raw = file.getBytes();
            ImageReencoder.Result encoded = ImageReencoder.reencode(raw, ext);
            // 原始文件名不可信，用服务端生成的安全文件名；头像放到独立 avatar/ 目录便于治理
            String safeName = "avatar." + encoded.ext();
            objectKey = storageService.upload(
                    new ByteArrayInputStream(encoded.bytes()), encoded.bytes().length,
                    encoded.mimeType(), "avatar/" + safeName);
        } catch (BizRuntimeException e) {
            throw e;
        } catch (Exception e) {
            throw new BizRuntimeException("头像上传失败：" + e.getMessage());
        }
        String url = storageService.generateUrl(objectKey);
        // 上传与入库一步完成，避免出现“对象存储已有图但用户头像字段没更新”的不一致
        update(Wrappers.<BlogUser>lambdaUpdate()
                .eq(BlogUser::getId, user.getId())
                .set(BlogUser::getAvatar, url));
        return url;
    }

    /** 注册是否开启（默认开启） */
    private boolean registerEnabled() {
        return settingService.getBoolean(PortalConstants.KEY_REGISTER_ENABLED, true);
    }

    /** 创建前台用户：邮箱即账号，role=user，密码可为空（首次验证码登录后再设置） */
    private BlogUser createPortalUser(String email, String nickname, String rawPassword, String ip) {
        BlogUser user = new BlogUser();
        Long ltUuid = IdWorker.nextId();
        user.setLtUuid(ltUuid);
        user.setUsername(email);
        // 默认昵称用 ltUuid 后 5 位，不暴露邮箱；用户自定义昵称优先
        String finalNickname = StringUtils.hasText(nickname) ? nickname : defaultNickname(ltUuid);
        // 昵称校验：违规词（敏感词引擎）+ 唯一性（布隆过滤器），新建无自身
        nicknameGuard.validate(finalNickname, null);
        user.setNickname(finalNickname);
        user.setEmail(email);
        user.setRole(PortalConstants.ROLE_USER);
        user.setStatus(1);
        // 未设置密码时写占位标记（非 NULL，兼容现有 NOT NULL 约束的库）
        user.setPasswordHash(StringUtils.hasText(rawPassword)
                ? BCrypt.hashpw(rawPassword, BCrypt.gensalt()) : NO_PASSWORD_MARK);
        // 与后台新建用户保持一致：每个用户持有独立 RSA 密钥对，
        // 私钥经应用主密钥 AES 加密后落库，公钥由后端保管（均不下发前端）。
        Map<String, String> keyPair = RsaKeyUtils.generateKeyPair();
        user.setPrivateKey(AesUtils.encrypt(keyPair.get("privateKey"), securityProperties.getPrivateKeySecret()));
        user.setPublicKey(keyPair.get("publicKey"));
        user.setLastLoginIp(ip);
        user.setLastLoginTime(LocalDateTime.now());
        save(user);
        nicknameGuard.onSaved(finalNickname);
        return user;
    }

    /** 建立前台登录会话（web_user 类型，与后台 sys_user 隔离） */
    private void doLogin(BlogUser user, String ip) {
        // 登录成功：清零 Redis 失败次数与锁定状态，与后台规则保持一致
        loginSecurityService.clear(user.getLtUuid());
        LoginUser loginUser = new LoginUser();
        loginUser.setUserId(user.getLtUuid());
        loginUser.setUsername(user.getUsername());
        loginUser.setNickname(user.getNickname());
        loginUser.setUserType(UserType.WEB_USER.getUserType());
        // 会话携带真实角色：admin/manager 在前台登录仍是自身角色，user 保持 user。
        // 后台接口的隔离由 userType(SYS_USER) + 后台拦截器保证，前台会话无法访问后台。
        loginUser.setRolePermission(Set.of(StrUtil.emptyToDefault(user.getRole(), PortalConstants.ROLE_USER)));
        loginUser.setMenuPermission(Set.of());
        loginUser.setLoginTime(System.currentTimeMillis());
        LoginHelper.login(loginUser, new SaLoginModel().setDevice("web"));

        // 兼容历史数据：早期前台注册未生成密钥对，登录时按需补齐（私钥加密落库、公钥保管，不下发前端）
        boolean needKeyPair = !StringUtils.hasText(user.getPrivateKey()) || !StringUtils.hasText(user.getPublicKey());
        Map<String, String> keyPair = needKeyPair ? RsaKeyUtils.generateKeyPair() : null;

        // 更新审计字段与密码状态无关，单独更新避免影响 password_hash
        update(Wrappers.<BlogUser>lambdaUpdate()
                .eq(BlogUser::getId, user.getId())
                .set(BlogUser::getLastLoginIp, ip)
                .set(BlogUser::getLastLoginTime, LocalDateTime.now())
                .set(needKeyPair, BlogUser::getPrivateKey,
                        needKeyPair ? AesUtils.encrypt(keyPair.get("privateKey"), securityProperties.getPrivateKeySecret()) : null)
                .set(needKeyPair, BlogUser::getPublicKey, needKeyPair ? keyPair.get("publicKey") : null));
    }

    private void assertEnabled(BlogUser user) {
        if (!Integer.valueOf(1).equals(user.getStatus())) {
            throw new BizRuntimeException("账号已被禁用，请联系管理员");
        }
    }

    /**
     * 按邮箱查用户，不限角色：admin / manager 同样可在前台用邮箱登录，
     * 普通 user 只能登录前台（后台登录由 {@code BlogUserServiceImpl.login} 的角色校验拦截）。
     */
    private BlogUser findByEmail(String email) {
        if (!StringUtils.hasText(email)) {
            return null;
        }
        return getOne(Wrappers.<BlogUser>lambdaQuery()
                .eq(BlogUser::getEmail, email.trim().toLowerCase()), false);
    }

    /** 新用户默认昵称：墨友_ + ltUuid 后 5 位，不暴露邮箱且基本唯一 */
    private String defaultNickname(Long ltUuid) {
        String id = String.valueOf(ltUuid);
        String suffix = id.length() > 5 ? id.substring(id.length() - 5) : id;
        return "墨友_" + suffix;
    }

    private PortalLoginVO toLoginVO(BlogUser user) {
        PortalLoginVO vo = new PortalLoginVO();
        vo.setToken(StpUtil.getTokenValue());
        vo.setUserId(user.getLtUuid());
        vo.setEmail(user.getEmail());
        vo.setNickname(user.getNickname());
        vo.setAvatar(user.getAvatar());
        boolean passwordSet = hasPassword(user);
        vo.setPasswordSet(passwordSet);
        vo.setNeedSetPassword(!passwordSet);
        // 用户名修改冷却剩余秒数（0 表示可修改）
        Long remaining = redisService.getExpire(PortalConstants.NICKNAME_COOLDOWN_KEY + user.getLtUuid());
        vo.setNicknameCooldownRemaining(remaining != null && remaining > 0 ? remaining : 0L);
        vo.setGrade(userGradeResolver.resolve(String.valueOf(user.getLtUuid())));
        return vo;
    }

    /** 是否已设置真实密码（排除占位标记） */
    private boolean hasPassword(BlogUser user) {
        String hash = user.getPasswordHash();
        return StringUtils.hasText(hash) && !NO_PASSWORD_MARK.equals(hash);
    }
}
