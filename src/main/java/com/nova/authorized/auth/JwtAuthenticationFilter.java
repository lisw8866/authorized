package com.nova.authorized.auth;

import com.nova.authorized.entity.vo.TenantUserDetailVO;
import com.nova.authorized.enums.TenantType;
import com.nova.authorized.service.AuthService;
import io.jsonwebtoken.Claims;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.lang.NonNull;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

@Component
@Slf4j
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtProvider jwtProvider;

    private final AuthService authService;

    public JwtAuthenticationFilter(JwtProvider jwtProvider, AuthService authService) {
        this.jwtProvider = jwtProvider;
        this.authService = authService;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, @NonNull HttpServletResponse response, @NonNull FilterChain filterChain) throws ServletException, IOException {

        String header = request.getHeader("Authorization");

        if (StringUtils.hasText(header) && header.startsWith("Bearer ")) {

            String token = header.substring(7);


            try {
                // 解析 Token
                Claims claims = jwtProvider.parseToken(token);
                String scope = claims.get("type", String.class);
                Long userId = Long.valueOf(claims.getSubject());

                // ====== TEMP TOKEN 阶段 ======
                if (JwtProvider.TEMP_TOKEN_SCOPE.equals(scope)) {
                    // TEMP token 只做身份标识，不加载租户权限
                    AuthUser authUser = new AuthUser(userId, null, AuthScope.TEMP.getCode(), null, null,
                            List.of(new SimpleGrantedAuthority("ROLE_TEMP_USER"))
                    );
                    // 授权
                    UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(authUser, null, authUser.getAuthorities());
                    SecurityContextHolder.getContext().setAuthentication(authentication);
                }
                // ====== ACCESS TOKEN 阶段 ======
                else if (JwtProvider.ACCESS_TOKEN_SCOPE.equals(scope)) {
                    Long tenantId = claims.get("tenantId", Long.class);
                    if (tenantId == null) {
                        throw new RuntimeException("Invalid token: tenantId missing");
                    }
                    TenantUserDetailVO vo = this.authService.loadUserTenantDetailById(tenantId, userId);
                    String authScope = switch (TenantType.of(vo.getTenantType())) {
                        case PLATFORM -> AuthScope.PLATFORM.getCode();
                        case ORGANIZATION -> AuthScope.TENANT.getCode();
                        case PERSONAL -> AuthScope.PERSONAL.getCode();
                    };
                    // 核心：实时加载 (角色 和 权限)
                    List<String> authorizes = this.authService.loadAuthorize(tenantId, userId);
                    List<SimpleGrantedAuthority> authorities = authorizes.stream().map(SimpleGrantedAuthority::new).toList();
                    AuthUser authUser = new AuthUser(userId, tenantId, authScope,  vo.getUsername(),null, authorities);
                    // 授权
                    UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(authUser, null, authorities);
                    authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                    SecurityContextHolder.getContext().setAuthentication(authentication);
                } else {
                    // TODO 未知的 TOKEN 类型
                    log.warn("未知的 TOKEN 类型");
                }
            } catch (Exception e) {
                // token 解析失败 → 不注入认证信息
                log.warn("JWT parse failed: {}", e.getMessage());
            }

        }

        filterChain.doFilter(request, response);
    }
}