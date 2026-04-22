package com.contixlab.contix.security;

import com.contixlab.contix.domain.user.UserRole;
import io.jsonwebtoken.*;
import io.jsonwebtoken.security.Keys;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.UUID;

/**
 * JWT 생성 / 검증 / 파싱 유틸.
 *
 * Payload 구조:
 * {
 *   "sub"            : "user-uuid",
 *   "email"          : "user@example.com",
 *   "role"           : "MANAGER",
 *   "organizationId" : "org-uuid",
 *   "iat"            : ...,
 *   "exp"            : ...
 * }
 */
@Component
public class JwtTokenProvider {

    private static final Logger log = LoggerFactory.getLogger(JwtTokenProvider.class);

    private static final String CLAIM_EMAIL  = "email";
    private static final String CLAIM_ROLE   = "role";
    private static final String CLAIM_ORG_ID = "organizationId";

    private final SecretKey secretKey;
    private final long expirationMs;

    public JwtTokenProvider(
            @Value("${jwt.secret}") String secret,
            @Value("${jwt.expiration-ms}") long expirationMs
    ) {
        this.secretKey    = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.expirationMs = expirationMs;
    }

    // ------------------------------------------------------------------
    // 토큰 생성
    // ------------------------------------------------------------------

    public String generate(UUID userId, String email, UserRole role, UUID organizationId) {
        Date now    = new Date();
        Date expiry = new Date(now.getTime() + expirationMs);

        return Jwts.builder()
                .subject(userId.toString())
                .claim(CLAIM_EMAIL,  email)
                .claim(CLAIM_ROLE,   role.name())
                .claim(CLAIM_ORG_ID, organizationId.toString())
                .issuedAt(now)
                .expiration(expiry)
                .signWith(secretKey)
                .compact();
    }

    // ------------------------------------------------------------------
    // 토큰 검증
    // ------------------------------------------------------------------

    public boolean validate(String token) {
        try {
            parseClaims(token);
            return true;
        } catch (ExpiredJwtException e) {
            log.warn("JWT 만료: {}", e.getMessage());
        } catch (UnsupportedJwtException e) {
            log.warn("JWT 미지원 형식: {}", e.getMessage());
        } catch (MalformedJwtException e) {
            log.warn("JWT 형식 오류: {}", e.getMessage());
        } catch (SecurityException e) {
            log.warn("JWT 서명 오류: {}", e.getMessage());
        } catch (IllegalArgumentException e) {
            log.warn("JWT 빈 값: {}", e.getMessage());
        }
        return false;
    }

    // ------------------------------------------------------------------
    // 클레임 추출
    // ------------------------------------------------------------------

    public UUID getUserId(String token) {
        return UUID.fromString(parseClaims(token).getSubject());
    }

    public String getEmail(String token) {
        return parseClaims(token).get(CLAIM_EMAIL, String.class);
    }

    public UserRole getRole(String token) {
        return UserRole.valueOf(parseClaims(token).get(CLAIM_ROLE, String.class));
    }

    public UUID getOrganizationId(String token) {
        return UUID.fromString(parseClaims(token).get(CLAIM_ORG_ID, String.class));
    }

    /** 토큰에서 UserPrincipal 직접 생성 (DB 조회 없이) */
    public UserPrincipal toPrincipal(String token) {
        Claims claims = parseClaims(token);
        return new UserPrincipal(
                UUID.fromString(claims.getSubject()),
                UUID.fromString(claims.get(CLAIM_ORG_ID, String.class)),
                claims.get(CLAIM_EMAIL, String.class),
                UserRole.valueOf(claims.get(CLAIM_ROLE, String.class))
        );
    }

    // ------------------------------------------------------------------
    // private
    // ------------------------------------------------------------------

    private Claims parseClaims(String token) {
        return Jwts.parser()
                .verifyWith(secretKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }
}
