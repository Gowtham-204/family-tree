package com.kinleaf.familytree.config;

import org.springframework.boot.autoconfigure.web.servlet.error.ErrorViewResolver;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.web.servlet.ModelAndView;

@Configuration
public class WebMvcConfig {

    @Bean
    public ErrorViewResolver spaErrorViewResolver() {
        return (request, status, model) -> {
            Object pathObj = model.get("path");
            String path = pathObj != null ? pathObj.toString() : "";
            if (path.startsWith("/api/")) {
                return null;
            }
            if (status == HttpStatus.NOT_FOUND) {
                return new ModelAndView("forward:/index.html");
            }
            return null;
        };
    }
}
