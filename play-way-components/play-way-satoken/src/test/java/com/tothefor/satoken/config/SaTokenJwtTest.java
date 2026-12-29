package com.tothefor.satoken.config;

import cn.dev33.satoken.jwt.StpLogicJwtForSimple;
import cn.dev33.satoken.stp.StpLogic;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** JWT 接入验证 */
class SaTokenJwtTest {

    private static final String SECRET = "playway_jwt_secret_key_2026_tothefor";

    @Test
    void shouldInjectJwtSimpleStpLogic() {
        StpLogic stpLogic = new SaTokenConfig().getStpLogicJwt();
        assertInstanceOf(StpLogicJwtForSimple.class, stpLogic);
        assertTrue(stpLogic.isSupportExtra());
        assertFalse(stpLogic.getConfigOfIsShare());
    }

    @Test
    void shouldCreateJwtWithExtraPayload() {
        StpLogicJwtForSimple stpLogic = (StpLogicJwtForSimple) new SaTokenConfig().getStpLogicJwt();
        stpLogic.setConfig(new cn.dev33.satoken.config.SaTokenConfig().setJwtSecretKey(SECRET));

        String token = stpLogic.createTokenValue("WEB_USER_1", "app", 7200,
            Map.of("userId", 1L, "userName", "test"));

        // Simple 模式仅替换 token 风格，有效期由 Redis 映射控制，JWT 载荷不含 exp
        assertEquals(3, token.split("\\.").length);
        assertEquals("WEB_USER_1", stpLogic.getExtra(token, "loginId"));
        assertEquals(1L, ((Number) stpLogic.getExtra(token, "userId")).longValue());
        assertEquals("test", stpLogic.getExtra(token, "userName"));
    }
}
