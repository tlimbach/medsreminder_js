package de.schrebergartensolutions.medsreminder.web;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import de.schrebergartensolutions.medsreminder.web.dto.AppConfigResponse;

@RestController
@RequestMapping("/api/config")
public class AppConfigController {

  private final String publicKey;
  private final String subject;

  public AppConfigController(@Value("${public.key}") String publicKey, @Value("${subject}") String subject) {
    this.publicKey = publicKey;
    this.subject = subject;
  }

  @GetMapping
  public AppConfigResponse getConfig() {
    return new AppConfigResponse(publicKey, subject);
  }
}
