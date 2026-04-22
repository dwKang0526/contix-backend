package com.contixlab.contix.security;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

/**
 * Spring Security 설정.
 *
 * 인증 불필요 (permitAll):
 *   - POST /webhook/**      : Slack Event API (서명 검증으로 보안 처리)
 *   - GET  /actuator/health : 헬스체크
 *   - POST /auth/**         : 로그인/토큰 발급 (추후 구현)
 *
 * 역할별 접근 제한:
 *   - GET /api/teams/**     : MANAGER 이상만
 *   - GET /api/alerts/**    : MANAGER 이상만
 *   - 나머지 /api/**        : 인증된 모든 사용자
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity          // @PreAuthorize 어노테이션 사용 활성화
@RequiredArgsConstructor
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtAuthenticationFilter;

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            // JWT 사용 → CSRF / Session 불필요
            .csrf(AbstractHttpConfigurer::disable)
            .sessionManagement(session ->
                session.sessionCreationPolicy(SessionCreationPolicy.STATELESS)
            )

            // 요청별 인가 규칙
            .authorizeHttpRequests(auth -> auth
                // 인증 불필요
                .requestMatchers(HttpMethod.POST, "/webhook/**").permitAll()
                .requestMatchers("/actuator/health", "/actuator/info").permitAll()
                .requestMatchers("/auth/**").permitAll()

                // MANAGER 이상만 (팀 현황, 리스크 알림)
                .requestMatchers("/api/teams/**").hasAnyRole("OWNER", "ADMIN", "MANAGER")
                .requestMatchers("/api/alerts/**").hasAnyRole("OWNER", "ADMIN", "MANAGER")
                .requestMatchers(HttpMethod.POST, "/api/work-items/*/approve").hasAnyRole("OWNER", "ADMIN", "MANAGER")

                // 인증된 모든 사용자
                .anyRequest().authenticated()
            )

            // JWT 필터를 UsernamePasswordAuthenticationFilter 앞에 삽입
            .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }
}
