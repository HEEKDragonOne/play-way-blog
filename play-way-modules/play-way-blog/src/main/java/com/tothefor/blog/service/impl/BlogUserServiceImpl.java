package com.tothefor.blog.service.impl;

import cn.dev33.satoken.secure.BCrypt;
import cn.dev33.satoken.stp.SaLoginModel;
import cn.dev33.satoken.stp.StpUtil;
import cn.hutool.core.util.RandomUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.tothefor.blog.pojo.bo.LoginBO;
import com.tothefor.blog.pojo.bo.UserSaveBO;
import com.tothefor.blog.constant.UserRoleConstants;
import com.tothefor.blog.pojo.entity.BlogUser;
import com.tothefor.blog.mapper.BlogUserMapper;
import com.tothefor.blog.service.BlogUserService;
import com.tothefor.blog.service.CaptchaVerifyService;
import com.tothefor.blog.service.LoginSecurityService;
import com.tothefor.blog.util.NicknameGuard;
import com.tothefor.blog.pojo.vo.LoginVO;
import com.tothefor.blog.pojo.vo.ResetPasswordVO;
import com.tothefor.blog.pojo.vo.UserGradeVO;
import com.tothefor.blog.pojo.vo.UserVO;
import com.tothefor.core.BizRuntimeException;
import com.tothefor.core.config.SecurityProperties;
import com.tothefor.core.util.AesUtils;
import com.tothefor.core.util.IdWorker;
import com.tothefor.core.util.RsaKeyUtils;
import com.tothefor.satoken.core.domain.LoginUser;
import com.tothefor.satoken.core.enums.UserType;
import com.tothefor.satoken.utils.LoginHelper;
import lombok.RequiredArgsConstructor;
import com.tothefor.core.util.MapstructUtils;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/** 博客后台用户服务实现 */
@Service
@RequiredArgsConstructor
public class BlogUserServiceImpl extends ServiceImpl<BlogUserMapper, BlogUser> implements BlogUserService {

    /** 随机密码字符集：去除易混淆字符 */
    private static final String PASSWORD_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnpqrstuvwxyz23456789";
    /** 重置密码长度 */
    private static final int PASSWORD_LENGTH = 12;
    /** 受保护的初始管理员账号：不可经用户管理改/删/禁用/重置，仅本人可在个人信息页修改 */
    private static final String PROTECTED_ADMIN = "admin";

    private final CaptchaVerifyService captchaVerifyService;
    private final SecurityProperties securityProperties;
    private final LoginSecurityService loginSecurityService;
    private final NicknameGuard nicknameGuard;
    private final UserGradeResolver userGradeResolver;

    @Override
    public LoginVO login(LoginBO bo, String ip) {
        // 1. 校验验证码（一次性，未启用时直接放行）
        captchaVerifyService.verify(bo.getUuid(), bo.getCode());

        // 2. 账号校验
        if (!StringUtils.hasText(bo.getUsername()) || !StringUtils.hasText(bo.getPassword())) {
            throw new BizRuntimeException("账号或密码不能为空");
        }
        BlogUser user = getOne(Wrappers.<BlogUser>lambdaQuery()
                .eq(BlogUser::getUsername, bo.getUsername().trim()));
        if (user == null) {
            throw new BizRuntimeException("账号或密码错误");
        }
        if (!Integer.valueOf(1).equals(user.getStatus())) {
            throw new BizRuntimeException("账号已被禁用，请联系管理员");
        }
        // 锁定检查（状态存 Redis）
        long remain = loginSecurityService.lockRemainingSeconds(user.getLtUuid());
        if (remain > 0) {
            throw new BizRuntimeException("账号已锁定，请 " + (remain + 59) / 60 + " 分钟后再试");
        }

        // 3. 密码校验：BCrypt.checkpw 自动从摘要中取盐重算
        if (!BCrypt.checkpw(bo.getPassword(), user.getPasswordHash())) {
            loginSecurityService.recordFailure(user.getLtUuid());
            throw new BizRuntimeException("账号或密码错误");
        }

        // 3.1 角色校验：普通用户（user）只能登录前台，禁止登录后台
        if (!UserRoleConstants.canLoginAdmin(user.getRole())) {
            throw new BizRuntimeException("该账号为普通用户，请使用前台登录");
        }

        // 4. 登录成功：清零 Redis 失败次数与锁定状态，仅记录登录信息
        loginSecurityService.clear(user.getLtUuid());
        BlogUser update = new BlogUser();
        update.setId(user.getId());
        update.setLastLoginIp(ip);
        update.setLastLoginTime(LocalDateTime.now());
        updateById(update);

        // 5. 建立 Sa-Token 会话
        LoginUser loginUser = new LoginUser();
        loginUser.setUserId(user.getLtUuid());
        loginUser.setUsername(user.getUsername());
        loginUser.setNickname(user.getNickname());
        loginUser.setAvatar(user.getAvatar());
        loginUser.setUserType(UserType.SYS_USER.getUserType());
        loginUser.setRolePermission(Set.of(StrUtil.emptyToDefault(user.getRole(), UserRoleConstants.MANAGER)));
        loginUser.setMenuPermission(Set.of("*:*:*"));
        loginUser.setLoginTime(System.currentTimeMillis());
        LoginHelper.login(loginUser, new SaLoginModel().setDevice("pc"));

        LoginVO vo = new LoginVO();
        vo.setToken(StpUtil.getTokenValue());
        vo.setUserId(user.getLtUuid());
        vo.setUsername(user.getUsername());
        vo.setNickname(user.getNickname());
        vo.setAvatar(user.getAvatar());
        vo.setRole(user.getRole());
        vo.setGrade(userGradeResolver.resolve(String.valueOf(user.getLtUuid())));
        return vo;
    }

    @Override
    public void logout() {
        StpUtil.logout();
    }

    @Override
    public LoginVO currentUser() {
        LoginUser loginUser = LoginHelper.getLoginUser();
        if (loginUser == null) {
            throw new BizRuntimeException("未登录或登录已过期");
        }
        LoginVO vo = new LoginVO();
        vo.setToken(StpUtil.getTokenValue());
        vo.setUserId(loginUser.getUserId());
        vo.setUsername(loginUser.getUsername());
        vo.setNickname(loginUser.getNickname());
        vo.setAvatar(currentLoginUser().getAvatar());
        if (loginUser.getRolePermission() != null && !loginUser.getRolePermission().isEmpty()) {
            vo.setRole(loginUser.getRolePermission().iterator().next());
        }
        vo.setGrade(userGradeResolver.resolve(String.valueOf(loginUser.getUserId())));
        return vo;
    }

    @Override
    public UserVO getProfile() {
        BlogUser user = currentLoginUser();
        return toVO(user);
    }

    @Override
    public void updateProfile(UserSaveBO bo) {
        BlogUser user = currentLoginUser();
        // 登录账号一经注册不可修改（含内置 admin 与普通账号），个人信息页仅允许改昵称/头像/邮箱/手机。
        // 账号名的修改统一收敛到「用户管理」由管理员操作，避免绕过；此处强制沿用库中原值。
        String username = user.getUsername();
        // 昵称校验：违规词 + 唯一性（昵称未变则跳过），昵称允许清空故仅在有值时校验
        if (StringUtils.hasText(bo.getNickname())) {
            nicknameGuard.validate(bo.getNickname(), user.getNickname());
        }
        // 角色、状态、ltUuid 与密钥一律不可改。
        // 用 LambdaUpdateWrapper 显式 set，允许把选填字段清空为 null（updateById 默认忽略 null）。
        update(Wrappers.<BlogUser>lambdaUpdate()
                .eq(BlogUser::getId, user.getId())
                .set(BlogUser::getUsername, username)
                .set(BlogUser::getNickname, bo.getNickname())
                .set(BlogUser::getAvatar, bo.getAvatar())
                .set(BlogUser::getEmail, bo.getEmail())
                .set(BlogUser::getPhone, bo.getPhone()));
        if (StringUtils.hasText(bo.getNickname())) {
            nicknameGuard.onSaved(bo.getNickname());
        }
        // 同步会话中的账号与昵称，避免个人信息改完后顶部展示仍是旧值
        LoginUser loginUser = LoginHelper.getLoginUser();
        if (loginUser != null) {
            loginUser.setUsername(username);
            loginUser.setNickname(bo.getNickname());
            loginUser.setAvatar(bo.getAvatar());
            StpUtil.getTokenSession().set(LoginHelper.LOGIN_USER_KEY, loginUser);
        }
    }

    @Override
    public void changePassword(String oldPassword, String newPassword) {
        BlogUser user = currentLoginUser();
        if (!StringUtils.hasText(oldPassword) || !StringUtils.hasText(newPassword)) {
            throw new BizRuntimeException("旧密码和新密码不能为空");
        }
        if (!BCrypt.checkpw(oldPassword, user.getPasswordHash())) {
            throw new BizRuntimeException("旧密码不正确");
        }
        update(Wrappers.<BlogUser>lambdaUpdate()
                .eq(BlogUser::getId, user.getId())
                .set(BlogUser::getPasswordHash, BCrypt.hashpw(newPassword, BCrypt.gensalt())));
    }

    @Override
    public List<UserVO> listUsers() {
        // 用户管理展示全部账号：内置超管、管理者与普通读者，按角色下拉筛选由前端完成
        List<BlogUser> users = list(Wrappers.<BlogUser>lambdaQuery()
                .select(BlogUser::getLtUuid, BlogUser::getUsername, BlogUser::getNickname,
                        BlogUser::getAvatar, BlogUser::getEmail, BlogUser::getPhone,
                        BlogUser::getRole, BlogUser::getStatus, BlogUser::getLastLoginIp,
                        BlogUser::getLastLoginTime, BlogUser::getCreateTime)
                .orderByDesc(BlogUser::getId));
        List<Long> ids = users.stream().map(BlogUser::getLtUuid).toList();
        // 登录安全状态一次批量读取，避免每个用户两次 Redis 往返
        Map<Long, Integer> failCounts = loginSecurityService.failCounts(ids);
        Map<Long, Long> lockRemains = loginSecurityService.lockRemainingSeconds(ids);
        Map<String, UserGradeVO> grades = userGradeResolver.resolveBatch(
                ids.stream().filter(Objects::nonNull).map(String::valueOf).toList());
        return users.stream()
                .map(user -> toVO(user, failCounts.get(user.getLtUuid()),
                        lockRemains.get(user.getLtUuid()), grades.get(String.valueOf(user.getLtUuid()))))
                .toList();
    }

    @Override
    public Long createUser(UserSaveBO bo) {
        String username = StrUtil.trim(bo.getUsername());
        if (!StringUtils.hasText(username)) {
            throw new BizRuntimeException("登录账号不能为空");
        }
        long exists = count(Wrappers.<BlogUser>lambdaQuery().eq(BlogUser::getUsername, username));
        if (exists > 0) {
            throw new BizRuntimeException("登录账号已存在");
        }

        // 角色规范化：默认 manager；禁止通过用户管理新建内置 admin 账号
        String role = StrUtil.emptyToDefault(bo.getRole(), UserRoleConstants.MANAGER);
        if (!UserRoleConstants.isManageableRole(role)) {
            throw new BizRuntimeException("角色不合法，仅可新建管理者或普通用户");
        }

        // 昵称校验：违规词 + 唯一性（新建，无需排除自身）
        String nickname = StrUtil.emptyToDefault(bo.getNickname(), username);
        nicknameGuard.validate(nickname, null);

        BlogUser user = new BlogUser();
        user.setLtUuid(IdWorker.nextId());
        user.setUsername(username);
        user.setNickname(nickname);
        user.setAvatar(bo.getAvatar());
        user.setEmail(bo.getEmail());
        user.setPhone(bo.getPhone());
        user.setRole(role);
        user.setStatus(bo.getStatus() == null ? 1 : bo.getStatus());

        // 后端自动生成 RSA 密钥对：私钥加密落库，公钥由后端配对保管、不下发
        Map<String, String> keyPair = RsaKeyUtils.generateKeyPair();
        user.setPrivateKey(AesUtils.encrypt(keyPair.get("privateKey"), securityProperties.getPrivateKeySecret()));
        user.setPublicKey(keyPair.get("publicKey"));

        // 新建用户不生成密码（密码在列表「重置密码」时才生成），此处写入随机占位摘要，确保无法被猜中登录
        user.setPasswordHash(BCrypt.hashpw(RandomUtil.randomString(PASSWORD_CHARS, PASSWORD_LENGTH), BCrypt.gensalt()));

        save(user);
        nicknameGuard.onSaved(nickname);
        return user.getLtUuid();
    }

    @Override
    public void updateUser(Long ltUuid, UserSaveBO bo) {
        BlogUser user = getUser(ltUuid);
        assertNotProtected(user, "修改");
        // 账号名：允许修改，为空保留原值；不可占用内置 admin，且必须唯一
        String username = resolveEditableUsername(bo.getUsername(), user);
        // 角色规范化：为空保留原值；仅允许管理者/普通用户，不允许改为内置 admin
        String role = StrUtil.emptyToDefault(bo.getRole(), user.getRole());
        if (!UserRoleConstants.isManageableRole(role)) {
            throw new BizRuntimeException("角色不合法，仅可设置为管理者或普通用户");
        }
        // 昵称校验：违规词 + 唯一性（昵称未变则跳过），昵称允许清空故仅在有值时校验
        if (StringUtils.hasText(bo.getNickname())) {
            nicknameGuard.validate(bo.getNickname(), user.getNickname());
        }
        // 显式 set，允许清空昵称/头像/邮箱/手机等选填字段
        update(Wrappers.<BlogUser>lambdaUpdate()
                .eq(BlogUser::getId, user.getId())
                .set(BlogUser::getUsername, username)
                .set(BlogUser::getNickname, bo.getNickname())
                .set(BlogUser::getAvatar, bo.getAvatar())
                .set(BlogUser::getEmail, bo.getEmail())
                .set(BlogUser::getPhone, bo.getPhone())
                .set(BlogUser::getRole, role)
                .set(bo.getStatus() != null, BlogUser::getStatus, bo.getStatus()));
        if (StringUtils.hasText(bo.getNickname())) {
            nicknameGuard.onSaved(bo.getNickname());
        }
    }

    /**
     * 解析编辑时的登录账号：为空保留原值；目标账号不可为内置 admin；同一账号名只允许本人使用。
     *
     * @param rawUsername 页面提交的账号名
     * @param self        当前被编辑的用户
     * @return 规范化后的账号名
     */
    private String resolveEditableUsername(String rawUsername, BlogUser self) {
        String username = StrUtil.trim(rawUsername);
        if (!StringUtils.hasText(username) || username.equals(self.getUsername())) {
            return self.getUsername();
        }
        if (PROTECTED_ADMIN.equalsIgnoreCase(username)) {
            throw new BizRuntimeException("admin 为系统内置账号，登录账号不可占用");
        }
        // 内置 admin 本人也不能改掉自己的账号名，避免绕过账号保护
        if (PROTECTED_ADMIN.equalsIgnoreCase(StrUtil.trim(self.getUsername()))) {
            throw new BizRuntimeException("admin 为系统内置账号，登录账号不可修改，请到用户管理处理其他账号");
        }
        long exists = count(Wrappers.<BlogUser>lambdaQuery()
                .eq(BlogUser::getUsername, username)
                .ne(BlogUser::getId, self.getId()));
        if (exists > 0) {
            throw new BizRuntimeException("登录账号已存在");
        }
        return username;
    }

    @Override
    public void deleteUser(Long ltUuid) {
        BlogUser user = getUser(ltUuid);
        assertNotProtected(user, "删除");
        removeById(user.getId());
    }

    @Override
    public void updateStatus(Long ltUuid, Integer status) {
        BlogUser user = getUser(ltUuid);
        assertNotProtected(user, "禁用/启用");
        if (status == null || (status != 0 && status != 1)) {
            throw new BizRuntimeException("状态值不合法");
        }
        BlogUser update = new BlogUser();
        update.setId(user.getId());
        update.setStatus(status);
        updateById(update);
        // 禁用时强制下线：管理者踢后台会话，普通用户踢前台会话（两者都踢更彻底）
        if (status == 0) {
            StpUtil.kickout(UserType.SYS_USER.getUserType() + "_" + user.getLtUuid());
            StpUtil.kickout(UserType.WEB_USER.getUserType() + "_" + user.getLtUuid());
        }
    }

    @Override
    public ResetPasswordVO resetPassword(Long ltUuid) {
        BlogUser user = getUser(ltUuid);
        assertNotProtected(user, "重置密码");
        String rawPassword = RandomUtil.randomString(PASSWORD_CHARS, PASSWORD_LENGTH);

        BlogUser update = new BlogUser();
        update.setId(user.getId());
        update.setPasswordHash(BCrypt.hashpw(rawPassword, BCrypt.gensalt()));
        updateById(update);
        // 重置密码同时清除 Redis 中的失败次数与锁定状态
        loginSecurityService.clear(user.getLtUuid());

        ResetPasswordVO vo = new ResetPasswordVO();
        vo.setUsername(user.getUsername());
        vo.setPassword(rawPassword);
        return vo;
    }

    /** 按 ltUuid 查询用户（不限角色），不存在时抛业务异常 */
    private BlogUser getUser(Long ltUuid) {
        BlogUser user = ltUuid == null ? null : getOne(Wrappers.<BlogUser>lambdaQuery()
                .eq(BlogUser::getLtUuid, ltUuid));
        if (user == null) {
            throw new BizRuntimeException("用户不存在");
        }
        return user;
    }

    /** 取当前登录用户对应的数据库记录 */
    private BlogUser currentLoginUser() {
        LoginUser loginUser = LoginHelper.getLoginUser();
        if (loginUser == null || loginUser.getUserId() == null) {
            throw new BizRuntimeException("未登录或登录已过期");
        }
        return getUser(loginUser.getUserId());
    }

    /**
     * 校验目标账号是否受保护。admin 是不允许被其他途径变更的初始管理员账号，
     * 仅本人可在个人信息页修改自己的基本信息，用户管理接口一律拒绝。
     */
    private void assertNotProtected(BlogUser user, String action) {
        if (PROTECTED_ADMIN.equalsIgnoreCase(StrUtil.trim(user.getUsername()))) {
            throw new BizRuntimeException("admin 为系统内置管理员，不可" + action + "；如需修改请本人到个人信息页操作");
        }
    }

    @Override
    public void resetLoginSecurity(Long ltUuid) {
        BlogUser user = getUser(ltUuid);
        assertNotProtected(user, "重置登录状态");
        loginSecurityService.clear(ltUuid);
    }

    /** 实体转出参：密码摘要、私钥与公钥均不对外下发；登录安全状态取自 Redis */
    private UserVO toVO(BlogUser user) {
        return toVO(user, loginSecurityService.failCount(user.getLtUuid()),
                loginSecurityService.lockRemainingSeconds(user.getLtUuid()),
                userGradeResolver.resolve(String.valueOf(user.getLtUuid())));
    }

    /** 使用批量读取的登录安全与等级状态组装出参 */
    private UserVO toVO(BlogUser user, Integer failCount, Long remainSeconds, UserGradeVO grade) {
        UserVO vo = MapstructUtils.convert(user, UserVO.class);
        vo.setManageable(!PROTECTED_ADMIN.equalsIgnoreCase(StrUtil.trim(user.getUsername())));
        vo.setLoginFailCount(failCount == null ? 0 : failCount);
        long remain = remainSeconds == null ? 0L : remainSeconds;
        vo.setLocked(remain > 0);
        vo.setLockRemainingSeconds(remain);
        vo.setGrade(grade);
        return vo;
    }
}
