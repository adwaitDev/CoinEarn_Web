package com.adwait.aitrading.config;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.Getter;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import javax.crypto.SecretKey;
import java.io.IOException;
import java.util.List;


@Component
public class JwtTokenValidator extends OncePerRequestFilter {

    //private final JwtConstant jwtConstant;
    private final JwtTokenProvider jwtTokenProvider;

    public JwtTokenValidator(JwtTokenProvider jwtTokenProvider  ) {
        this.jwtTokenProvider = jwtTokenProvider;
    }
    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain) throws ServletException, IOException {
        String jwt = request.getHeader(JwtConstant.JWT_HEADER);

        if(jwt != null && jwt.startsWith("Bearer ")){
            jwt = jwt.substring(7);

            if(!jwt.isEmpty() && !jwt.equals("null") && !jwt.equals("undefined")){
                try{
                    //SecretKey key = Keys.hmacShaKeyFor(jwtTokenProvider.getSecretKey().getBytes());

                    // In older Jwt (ver: 0.11.x) :-
                    // jwtClaims claims = Jwts.parserBuilder().setSigningKey(key).build().parseClaimsJws(jwt).getBody();
                    Claims claims = Jwts.parser().verifyWith(jwtTokenProvider.getKey()).build().parseSignedClaims(jwt).getPayload();

                    String email = String.valueOf(claims.get("email"));
                    String authorities = String.valueOf(claims.get("authorities"));

                    List<GrantedAuthority> authorities_list = AuthorityUtils.commaSeparatedStringToAuthorityList(authorities);

                    Authentication auth = new UsernamePasswordAuthenticationToken(
                            email,
                            null,
                            authorities_list
                    );

                    SecurityContextHolder.getContext().setAuthentication(auth);

                }catch(Exception e){
                    System.out.println("JWT validation failed: " + e.getClass() + " - " + e.getMessage());
                    //throw new RuntimeException("Invalid token.");

                    // Testing block instead of above line:-
                    SecurityContextHolder.clearContext();
                    response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                    // Extra-Testing lines below
                    response.setContentType("application/json");
                    response.setCharacterEncoding("UTF-8");
                    response.getWriter().write("{\"error\": \"Invalid or expired JWT token\"}");
                    //response.getWriter().write("Invalid or expired JWT token");
                    return;
                }
            }
        }
        filterChain.doFilter(request, response);
    }
    // Skips JWT validation on public routes/endpoints [Ex: /auth/**, /signin, /signup, /h2-console/**]
    // and only focus on protected endpoints [/api/**] as per AppConfig rules.
    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getServletPath();
        return !path.startsWith("/api/");
    }

}
