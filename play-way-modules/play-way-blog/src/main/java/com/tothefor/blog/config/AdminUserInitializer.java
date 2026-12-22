package com.tothefor.blog.config;

import cn.dev33.satoken.secure.BCrypt;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.tothefor.blog.constant.UserRoleConstants;
import com.tothefor.blog.mapper.BlogUserMapper;
import com.tothefor.blog.pojo.entity.BlogUser;
import com.tothefor.core.config.SecurityProperties;
import com.tothefor.core.util.AesUtils;
import com.tothefor.core.util.IdWorker;
import com.tothefor.core.util.RsaKeyUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.Map;

/**
 * 内置管理员初始化。
 *
 * <p>blog_user 表初次启动为空，不预置任何账号数据。应用启动后若表为空，则按当前
 * {@code private-key-secret} 现场生成 admin：RSA 密钥对由后端生成，私钥经该主密钥
 * 加密后落库。这样每个部署者用自己的 secret 生成属于自己的私钥密文，避免出现
 * “写死的数据在其他 secret 下解不开”的问题。</p>
 *
 * <p>初始登录密码取 {@code private-key-secret} 的值，部署者设置什么 secret 就用什么
 * 密码，登录后可在个人信息页自行修改。</p>
 */
@Slf4j
@Configuration
@RequiredArgsConstructor
public class AdminUserInitializer {

    /**
     * 内置管理员账号名，与 BlogUserServiceImpl 中的受保护账号保持一致
     */
    private static final String ADMIN_USERNAME = "admin";
    /**
     * 内置管理员昵称
     */
    private static final String ADMIN_NICKNAME = "管理员";

    private final BlogUserMapper blogUserMapper;
    private final SecurityProperties securityProperties;

    /**
     * 启动完成后执行一次：仅当 blog_user 表为空时创建内置 admin，已有用户则跳过，绝不覆盖。
     */
    @Bean
    public ApplicationRunner adminUserInitRunner() {
        return args -> {
            try {
                Long count = blogUserMapper.selectCount(Wrappers.<BlogUser>lambdaQuery());
                if (count != null && count > 0) {
                    return;
                }

                String secret = securityProperties.getPrivateKeySecret();
                Map<String, String> keyPair = RsaKeyUtils.generateKeyPair();

                BlogUser admin = new BlogUser();
                admin.setLtUuid(IdWorker.nextId());
                admin.setUsername(ADMIN_USERNAME);
                admin.setPasswordHash(BCrypt.hashpw("admin123", BCrypt.gensalt()));
                admin.setPrivateKey(AesUtils.encrypt(keyPair.get("privateKey"), secret));
                admin.setPublicKey(keyPair.get("publicKey"));
                admin.setNickname(ADMIN_NICKNAME);
                admin.setEmail("admin@playway.com");
                admin.setRole(UserRoleConstants.ADMIN);
                admin.setStatus(1);
                blogUserMapper.insert(admin);

                log.info("[初始化] 已生成内置管理员 admin，初始密码为 admin123 配置值，请登录后及时修改");
            } catch (Exception e) {
                // 初始化失败不阻断启动（如表尚未创建）；此时表仍为空，下次启动会重试
                log.warn("[初始化] 内置管理员生成失败", e);
            }
        };
    }
}
