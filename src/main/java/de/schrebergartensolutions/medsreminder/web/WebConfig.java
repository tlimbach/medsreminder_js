package de.schrebergartensolutions.medsreminder.web;

import java.util.Arrays;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebConfig implements WebMvcConfigurer {

  private final List<String> allowedOrigins;

  public WebConfig(@Value("${app.cors.allowed-origins:*}") String allowedOrigins) {
    if (allowedOrigins == null || allowedOrigins.isBlank() || "*".equals(allowedOrigins.trim())) {
      this.allowedOrigins = List.of("*");
    } else {
      this.allowedOrigins = Arrays.stream(allowedOrigins.split(","))
          .map(String::trim)
          .filter(s -> !"*".equals(s))
          .toList();
    }
  }

  @Override
  public void addCorsMappings(CorsRegistry registry) {
    var mapping = registry.addMapping("/api/**");
    if (allowedOrigins.contains("*")) {
      mapping.allowedOrigins("*");
    } else {
      mapping.allowedOrigins(allowedOrigins.toArray(String[]::new));
    }
    mapping.allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS")
        .allowCredentials(false);
  }
}
