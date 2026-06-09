package com.qualiged.document.security;

import com.qualiged.document.exception.UnauthorizedException;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;

@Component
public class JwtUtil {

    @Value("${jwt.secret:mySecretKeyForJwtTokenGenerationThatShouldBeVeryLongAndSecure}")
    private String secret;

    private SecretKey getSigningKey() {
        return Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }

    public Long extractUserId(String token) {
        try {
            Claims claims = Jwts.parserBuilder()
                    .setSigningKey(getSigningKey())
                    .build()
                    .parseClaimsJws(token)
                    .getBody();

            Object userIdClaim = claims.get("userId");
            if (userIdClaim == null) {
                throw new UnauthorizedException("JWT invalide: userId manquant");
            }
            if (userIdClaim instanceof Integer integer) {
                return integer.longValue();
            }
            if (userIdClaim instanceof Long l) {
                return l;
            }
            return Long.parseLong(userIdClaim.toString());
        } catch (Exception e) {
            throw new UnauthorizedException("Token JWT invalide ou expiré");
        }
    }

    public String extractRole(String token) {
        try {
            Claims claims = Jwts.parserBuilder()
                    .setSigningKey(getSigningKey())
                    .build()
                    .parseClaimsJws(token)
                    .getBody();
            Object roleClaim = claims.get("role");
            return roleClaim != null ? roleClaim.toString().trim() : "";
        } catch (Exception e) {
            throw new UnauthorizedException("Token JWT invalide ou expiré");
        }
    }
}
