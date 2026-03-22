package com.nova.authorized.auth;

import com.nova.authorized.exception.BusinessException;
import com.nova.authorized.feign.GatewayFeignClient;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
public class SecurityContext {

    private static final String CACHE_ATTR = "SecurityContext.TOKEN_INFO";

    private final GatewayFeignClient gatewayFeignClient;
    private final HttpServletRequest request;

    public SecurityContext(GatewayFeignClient gatewayFeignClient, HttpServletRequest request) {
        this.gatewayFeignClient = gatewayFeignClient;
        this.request = request;
    }

    public TokenInfo getCurrentUser() {
        // 同一请求内缓存，避免重复 Feign 调用
        Object cached = request.getAttribute(CACHE_ATTR);
        if (cached instanceof TokenInfo tokenInfo) {
            return tokenInfo;
        }

        String authHeader = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            throw new BusinessException(401, "Missing or invalid Authorization header");
        }
        String token = authHeader.substring(7);

        Map<String, Object> claims = gatewayFeignClient.parseToken(token);

        TokenInfo tokenInfo = new TokenInfo();
        tokenInfo.setUserId(Long.valueOf(claims.get("userId").toString()));
        Object tenantId = claims.get("tenantId");
        if (tenantId != null) {
            tokenInfo.setTenantId(Long.valueOf(tenantId.toString()));
        }

        request.setAttribute(CACHE_ATTR, tokenInfo);
        return tokenInfo;
    }
}
