package com.mathweb.security;

import io.jsonwebtoken.*;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.util.Date;
import java.util.UUID;

@Slf4j
@Component
public class JwtTokenProvider {

    @Value("${jwt.secret}")
    private String jwtSecret;

    @Value("${jwt.access-token-expiration}")
    private long accessTokenExpiration;

    @Value("${jwt.refresh-token-expiration}")
    private long refreshTokenExpiration;

    // ===== GENERATE =====

    public String generateAccessToken(UserPrincipal userPrincipal) {
        return buildToken(
                String.valueOf(userPrincipal.getId()),
                userPrincipal.getEmail(),
                accessTokenExpiration, "access", userPrincipal.getSessionVersion()
        );
    }

    public String generateRefreshToken(UserPrincipal userPrincipal) {
        return buildToken(
                String.valueOf(userPrincipal.getId()),
                userPrincipal.getEmail(),
                refreshTokenExpiration, "refresh", userPrincipal.getSessionVersion()
        );
    }

    private String buildToken(String subject, String email, long expiration, String type, long sessionVersion) {
        Date now = new Date();
        Date expiryDate = new Date(now.getTime() + expiration);

        return Jwts.builder()
                // Unique id: JWT timestamps have 1 second resolution, so without a jti two tokens
                // issued for the same user within the same second would be identical.
                .id(UUID.randomUUID().toString())
                .subject(subject)
                .claim("email", email)
                .claim("token_type", type)
                .claim("session_version", sessionVersion)
                .issuedAt(now)
                .expiration(expiryDate)
                .signWith(getSigningKey())
                .compact();
    }

    // ===== EXTRACT =====

    public Long getUserIdFromToken(String token) {
        String subject = parseClaims(token).getSubject();
        return Long.parseLong(subject);
    }

    public String getEmailFromToken(String token) {
        return parseClaims(token).get("email", String.class);
    }

    public Date getExpirationFromToken(String token) {
        return parseClaims(token).getExpiration();
    }

    public String getTokenId(String token) {
        return parseClaims(token).getId();
    }

    public long getSessionVersion(String token) {
        Number version = parseClaims(token).get("session_version", Number.class);
        // Existing typed access tokens predate this claim and belong to version zero.
        return version == null ? 0L : version.longValue();
    }

    // ===== VALIDATE =====

    public boolean validateToken(String token) {
        try {
            parseClaims(token);
            return true;
        } catch (ExpiredJwtException e) {
            log.debug("JWT token is expired: {}", e.getMessage());
        } catch (JwtException | IllegalArgumentException e) {
            log.warn("Invalid JWT token: {}", e.getMessage());
        }
        return false;
    }

    /** Only explicitly typed access tokens are accepted for API authentication. */
    public boolean validateAccessToken(String token) {
        try {
            return "access".equals(parseClaims(token).get("token_type", String.class));
        } catch (JwtException | IllegalArgumentException e) {
            return false;
        }
    }

    // ===== HELPERS =====

    private Claims parseClaims(String token) {
        return Jwts.parser()
                .verifyWith(getSigningKey())
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    private SecretKey getSigningKey() {
        byte[] keyBytes = Decoders.BASE64.decode(jwtSecret);
        return Keys.hmacShaKeyFor(keyBytes);
    }
}
