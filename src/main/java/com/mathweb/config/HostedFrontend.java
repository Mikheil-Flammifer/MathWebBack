package com.mathweb.config;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.CacheControl;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.ViewControllerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/** Serves the packaged React application when a public application hostname is configured. */
@Configuration
public class HostedFrontend implements WebMvcConfigurer {
    private static final String[] PAGES = {
            "/", "/home", "/subscribe", "/terms", "/privacy", "/refund",
            "/login", "/register", "/verify-otp", "/forgot-password", "/reset-password",
            "/videos/**", "/quests/**", "/problems/**", "/progress/**", "/notifications",
            "/exams/**", "/homework/**", "/profile", "/admin/**"
    };
    private static final String LOCATION = "classpath:/hosted-frontend/";
    private final String host;

    public HostedFrontend(@Value("${app.hosted-frontend.host:}") String host) {
        this.host = host.trim();
        if (!this.host.isEmpty() && !this.host.matches("[a-zA-Z0-9.-]+")) {
            throw new IllegalArgumentException("HOSTED_FRONTEND_HOST must be a hostname");
        }
    }

    public boolean matchesHost(HttpServletRequest request) {
        return !host.isEmpty() && host.equalsIgnoreCase(request.getServerName());
    }

    public boolean isFrontendRequest(HttpServletRequest request) {
        if (!matchesHost(request) || !("GET".equals(request.getMethod()) || "HEAD".equals(request.getMethod()))) {
            return false;
        }
        String path = request.getRequestURI();
        if (path.startsWith("/assets/") || path.startsWith("/icons/")
                || "/index.html".equals(path) || "/favicon.svg".equals(path)
                || "/icons.svg".equals(path) || "/sw.js".equals(path)) {
            return true;
        }
        for (String page : PAGES) {
            if (page.endsWith("/**")) {
                String base = page.substring(0, page.length() - 3);
                if (base.equals(path) || path.startsWith(base + "/")) return true;
            } else if (page.equals(path)) {
                return true;
            }
        }
        return false;
    }

    public String origin() {
        return host.isEmpty() ? "" : "https://" + host;
    }

    @Override
    public void addViewControllers(ViewControllerRegistry registry) {
        if (host.isEmpty()) return;
        for (String page : PAGES) {
            registry.addViewController(page).setViewName("forward:/index.html");
        }
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        if (host.isEmpty()) return;
        registry.addResourceHandler("/**")
                .addResourceLocations(LOCATION)
                .setCacheControl(CacheControl.noCache());
    }
}
