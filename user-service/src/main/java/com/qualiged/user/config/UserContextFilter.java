package com.qualiged.user.config;

import jakarta.servlet.*;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Component
@Order(1)
@Slf4j
public class UserContextFilter implements Filter {

    private static final ThreadLocal<UserContext> userContext = new ThreadLocal<>();

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        
        HttpServletRequest httpRequest = (HttpServletRequest) request;
        
        // Extract user info from headers added by API Gateway
        UserContext context = new UserContext();
        context.setUserId(httpRequest.getHeader("X-User-Id"));
        context.setEmail(httpRequest.getHeader("X-User-Email"));
        context.setRole(httpRequest.getHeader("X-User-Role"));
        
        userContext.set(context);
        
        if (context.isAuthenticated()) {
            log.debug("User context set: id={}, email={}, role={}", 
                    context.getUserId(), context.getEmail(), context.getRole());
        }
        
        try {
            chain.doFilter(request, response);
        } finally {
            userContext.remove();
        }
    }

    public static UserContext getCurrentUser() {
        UserContext context = userContext.get();
        return context != null ? context : new UserContext();
    }
}
