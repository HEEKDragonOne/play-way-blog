package com.tothefor.blog.service.impl;

import com.tothefor.blog.pojo.entity.BlogUser;
import com.tothefor.blog.service.PortalUserService;
import com.tothefor.core.BizErrors;
import com.tothefor.core.BizRuntimeException;
import com.tothefor.core.config.SecurityProperties;
import com.tothefor.core.service.SignatureKeyPair;
import com.tothefor.core.service.SignatureKeyProvider;
import com.tothefor.core.util.AesUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

/** 前台用户 RSA 密钥提供者 */
@Component
@RequiredArgsConstructor
public class PortalSignatureKeyProvider implements SignatureKeyProvider {

    private final PortalUserService portalUserService;
    private final SecurityProperties securityProperties;

    @Override
    public SignatureKeyPair currentKeyPair() {
        BlogUser user = portalUserService.currentUserOrNull();
        if (user == null) {
            throw new BizRuntimeException("未登录或登录已过期");
        }
        if (!StringUtils.hasText(user.getPublicKey())) {
            throw new BizRuntimeException(BizErrors.E23000014);
        }
        return new SignatureKeyPair(user.getPublicKey(),
                AesUtils.decrypt(user.getPrivateKey(), securityProperties.getPrivateKeySecret()));
    }
}
