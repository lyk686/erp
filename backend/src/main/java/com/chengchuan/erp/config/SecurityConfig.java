package com.chengchuan.erp.config;

import com.chengchuan.erp.mapper.AppUserMapper;
import com.chengchuan.erp.security.ErpUser;
import com.chengchuan.erp.service.AuditService;

import jakarta.servlet.*;
import jakarta.servlet.http.*;

import org.springframework.context.annotation.*;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.*;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.intercept.AuthorizationFilter;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {
    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    UserDetailsService userDetailsService(AppUserMapper userMapper) {
        return username -> {
            var user = userMapper.selectByUsername(username);
            if (user == null) throw new UsernameNotFoundException("账号或密码错误");
            return new ErpUser(
                    user.getId(),
                    user.getUsername(),
                    user.getDisplayName(),
                    user.getPasswordHash(),
                    user.getRole(),
                    Boolean.TRUE.equals(user.getActive()),
                    user.getAuthVersion());
        };
    }

    @Bean
    SecurityFilterChain securityFilterChain(
            HttpSecurity http, AppUserMapper userMapper, AuditService audit) throws Exception {
        http.authorizeHttpRequests(
                        authorize ->
                                authorize
                                        .requestMatchers(
                                                "/api/auth/csrf", "/api/auth/login", "/api/health")
                                        .permitAll()
                                        .requestMatchers(
                                                HttpMethod.POST, "/api/orders", "/api/orders/**")
                                        .hasAnyRole("ADMIN", "OPERATOR")
                                        .requestMatchers(
                                                HttpMethod.POST, "/api/purchases/*/receive")
                                        .hasAnyRole("ADMIN", "WAREHOUSE")
                                        .requestMatchers(
                                                HttpMethod.POST,
                                                "/api/purchases",
                                                "/api/purchases/**")
                                        .hasAnyRole("ADMIN", "BUYER")
                                        .requestMatchers(HttpMethod.POST, "/api/returns/*/receive")
                                        .hasAnyRole("ADMIN", "WAREHOUSE")
                                        .requestMatchers(
                                                HttpMethod.POST, "/api/returns", "/api/returns/**")
                                        .hasAnyRole("ADMIN", "OPERATOR")
                                        .requestMatchers(
                                                HttpMethod.POST,
                                                "/api/shipments/**",
                                                "/api/inventory/**")
                                        .hasAnyRole("ADMIN", "WAREHOUSE")
                                        .requestMatchers(HttpMethod.POST, "/api/settlements/**")
                                        .hasAnyRole("ADMIN", "FINANCE")
                                        .requestMatchers(
                                                HttpMethod.POST,
                                                "/api/products",
                                                "/api/masters",
                                                "/api/mappings")
                                        .hasAnyRole("ADMIN", "BUYER")
                                        .requestMatchers(
                                                HttpMethod.PUT,
                                                "/api/products/**",
                                                "/api/masters/**",
                                                "/api/mappings/**")
                                        .hasAnyRole("ADMIN", "BUYER")
                                        .requestMatchers(HttpMethod.POST, "/api/users")
                                        .hasRole("ADMIN")
                                        .requestMatchers(HttpMethod.PUT, "/api/users/**")
                                        .hasRole("ADMIN")
                                        .requestMatchers("/api/**")
                                        .authenticated()
                                        .anyRequest()
                                        .permitAll())
                .csrf(csrf -> csrf.csrfTokenRequestHandler(new CsrfTokenRequestAttributeHandler()))
                .formLogin(
                        login ->
                                login.loginProcessingUrl("/api/auth/login")
                                        .successHandler(
                                                (request, response, authentication) -> {
                                                    audit.record(
                                                            "登录",
                                                            "USER",
                                                            authentication.getName(),
                                                            "登录成功");
                                                    write(response, 200, "{\"ok\":true}");
                                                })
                                        .failureHandler(
                                                (request, response, exception) -> {
                                                    audit.recordAs(
                                                            "anonymous",
                                                            "登录失败",
                                                            "SECURITY",
                                                            "login",
                                                            "账号或密码错误");
                                                    write(
                                                            response,
                                                            401,
                                                            "{\"message\":\"账号或密码错误，或账号已停用\"}");
                                                }))
                .logout(
                        logout ->
                                logout.logoutUrl("/api/auth/logout")
                                        .logoutSuccessHandler(
                                                (request, response, authentication) ->
                                                        write(response, 200, "{\"ok\":true}")))
                .exceptionHandling(
                        exception ->
                                exception
                                        .authenticationEntryPoint(
                                                (request, response, cause) ->
                                                        write(
                                                                response,
                                                                401,
                                                                "{\"message\":\"请先登录\"}"))
                                        .accessDeniedHandler(
                                                (request, response, cause) -> {
                                                    audit.record(
                                                            "拒绝访问",
                                                            "SECURITY",
                                                            request.getRequestURI(),
                                                            "权限不足或CSRF验证失败");
                                                    write(
                                                            response,
                                                            403,
                                                            "{\"message\":\"权限不足或安全令牌已失效，请刷新页面\"}");
                                                }));
        http.addFilterBefore(
                new OncePerRequestFilter() {
                    @Override
                    protected void doFilterInternal(
                            HttpServletRequest request,
                            HttpServletResponse response,
                            FilterChain chain)
                            throws ServletException, IOException {
                        var authentication = SecurityContextHolder.getContext().getAuthentication();
                        if (authentication != null
                                && authentication.getPrincipal() instanceof ErpUser principal) {
                            var user = userMapper.selectById(principal.id());
                            if (user == null
                                    || !Boolean.TRUE.equals(user.getActive())
                                    || user.getAuthVersion() != principal.version()) {
                                SecurityContextHolder.clearContext();
                                var session = request.getSession(false);
                                if (session != null) session.invalidate();
                                write(response, 401, "{\"message\":\"账号权限或密码已变化，请重新登录\"}");
                                return;
                            }
                        }
                        chain.doFilter(request, response);
                    }
                },
                AuthorizationFilter.class);
        return http.build();
    }

    private static void write(HttpServletResponse response, int status, String json)
            throws IOException {
        response.setStatus(status);
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write(json);
    }
}
