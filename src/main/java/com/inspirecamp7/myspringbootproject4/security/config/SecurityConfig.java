package com.inspirecamp7.myspringbootproject4.security.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.inspirecamp7.myspringbootproject4.security.jwt.JwtAuthenticationFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

import java.time.LocalDateTime;
import java.util.Map;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
@RequiredArgsConstructor
@Slf4j
public class SecurityConfig {
    private final JwtAuthenticationFilter jwtAuthenticationFilter;
    private final ObjectMapper objectMapper;

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        return http
                .csrf(csrf -> csrf.disable())   // REST API 라 CSRF 토큰이 필요 없다
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(
                                "/api/userinfos/welcome","/api/userinfos/new",
                                "/api/userinfos/login").permitAll()
                        .requestMatchers("/api/**").authenticated()
                        .anyRequest().permitAll())
                //세션을 만들지 않는다 ( 토큰만으로 인증한다 )
                .sessionManagement(session ->
                        session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                //Token을 검증하는 JwtAuthenticationFilter를 AuthenticationFilter 보다 먼저 동작하도록 설정함
                .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class)
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint(authenticationEntryPoint())   //401
                        .accessDeniedHandler(auditedAccessDeniedHandler()))     //403
                .build();
    }

    //UserInfoController 에서 주입 받으므로 스프링 Bean으로 등록해 주어야 함
    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration config)
            throws Exception {
        return config.getAuthenticationManager();
    }

    /**
     * 토큰이 없거나 잘못된 경우 : 401
     * ( 이 처리는 DispatcherServlet 이전의 Security 필터 체인에서 끝나므로
     *   @RestControllerAdvice 의 AuthenticationException 핸들러는 호출되지 않는다.
     *   그래서 [AUDIT] 로그를 이 자리에서 직접 남긴다. )
     */
    private AuthenticationEntryPoint authenticationEntryPoint() {
        return (request, response, authException) -> {
            log.warn("[AUDIT] 인증 실패(401) - {} {} from {} : {}",
                    request.getMethod(), request.getRequestURI(), clientIp(request), authException.getMessage());
            writeError(response, HttpServletResponse.SC_UNAUTHORIZED, "인증이 필요합니다 ( 유효한 토큰이 없습니다 )");
        };
    }

    /**
     * 로그인은 했지만 권한이 부족한 경우 : 403 (REST API 체인 전용).
     * ( 401 과 같은 이유로 필터 체인 단계에서 끝나 @RestControllerAdvice 가 호출되지
     *   않으므로, [AUDIT] 로그를 이 자리에서 직접 남긴다. 브라우저용 응답은
     *   auditedHtmlAccessDeniedHandler() 를 따로 둔다 — API 는 JSON, 브라우저는 에러 페이지. )
     */
    private AccessDeniedHandler auditedAccessDeniedHandler() {
        return (request, response, accessDeniedException) -> {
            log.warn("[AUDIT] 접근 거부(403) - {} {} from {} : {}",
                    request.getMethod(), request.getRequestURI(), clientIp(request),
                    accessDeniedException.getMessage());
            writeError(response, HttpServletResponse.SC_FORBIDDEN, "접근 권한이 없습니다");
        };
    }

    /**
     * 클라이언트 IP 추출. 프록시 뒤라면 X-Forwarded-For 의 첫 IP 를 사용한다.
     * ( 감사 로그에 출처를 남기기 위한 용도 )
     */
    private String clientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }

    private void writeError(HttpServletResponse response, int status, String message)
            throws java.io.IOException {
        response.setStatus(status);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        objectMapper.writeValue(response.getWriter(), Map.of(
                "statusCode", status,
                "message", message,
                "timestamp", LocalDateTime.now().toString()));
    }

}