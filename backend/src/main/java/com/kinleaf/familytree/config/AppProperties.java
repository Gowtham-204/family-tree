package com.kinleaf.familytree.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.Arrays;
import java.util.List;

@ConfigurationProperties(prefix = "app")
public class AppProperties {

    private String jwtSecret;
    private long accessTokenMinutes = 15;
    private long refreshTokenDays = 7;
    private boolean cookieSecure = false;
    private String corsAllowedOrigins = "http://localhost:5173";
    private String baseUrl = "http://localhost:8080";
    private String uploadDir = "./uploads";
    private String mailFrom = "noreply@kinleaf.app";
    private boolean logDevResetLinks = false;
    private Seed seed = new Seed();

    public static class Seed {
        private boolean enabled = true;
        private String demoPassword = "KinLeafDemo@2026";

        public boolean isEnabled() { return enabled; }
        public void setEnabled(boolean enabled) { this.enabled = enabled; }
        public String getDemoPassword() { return demoPassword; }
        public void setDemoPassword(String demoPassword) { this.demoPassword = demoPassword; }
    }

    public List<String> getCorsOriginsList() {
        if (corsAllowedOrigins == null || corsAllowedOrigins.isBlank()) {
            return List.of();
        }
        return Arrays.stream(corsAllowedOrigins.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .toList();
    }

    public String getJwtSecret() { return jwtSecret; }
    public void setJwtSecret(String jwtSecret) { this.jwtSecret = jwtSecret; }
    public long getAccessTokenMinutes() { return accessTokenMinutes; }
    public void setAccessTokenMinutes(long accessTokenMinutes) { this.accessTokenMinutes = accessTokenMinutes; }
    public long getRefreshTokenDays() { return refreshTokenDays; }
    public void setRefreshTokenDays(long refreshTokenDays) { this.refreshTokenDays = refreshTokenDays; }
    public boolean isCookieSecure() { return cookieSecure; }
    public void setCookieSecure(boolean cookieSecure) { this.cookieSecure = cookieSecure; }
    public String getCorsAllowedOrigins() { return corsAllowedOrigins; }
    public void setCorsAllowedOrigins(String corsAllowedOrigins) { this.corsAllowedOrigins = corsAllowedOrigins; }
    public String getBaseUrl() { return baseUrl; }
    public void setBaseUrl(String baseUrl) { this.baseUrl = baseUrl; }
    public String getUploadDir() { return uploadDir; }
    public void setUploadDir(String uploadDir) { this.uploadDir = uploadDir; }
    public String getMailFrom() { return mailFrom; }
    public void setMailFrom(String mailFrom) { this.mailFrom = mailFrom; }
    public boolean isLogDevResetLinks() { return logDevResetLinks; }
    public void setLogDevResetLinks(boolean logDevResetLinks) { this.logDevResetLinks = logDevResetLinks; }
    public Seed getSeed() { return seed; }
    public void setSeed(Seed seed) { this.seed = seed; }
}
