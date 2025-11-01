package de.schrebergartensolutions.medsreminder.web;

import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;

import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.vaadin.flow.server.webpush.WebPushKeys;
import com.vaadin.flow.server.webpush.WebPushSubscription;

import de.schrebergartensolutions.medsreminder.entities.Device;
import de.schrebergartensolutions.medsreminder.service.DeviceService;
import de.schrebergartensolutions.medsreminder.service.WebPushService;
import de.schrebergartensolutions.medsreminder.web.dto.DeviceDto;
import de.schrebergartensolutions.medsreminder.web.dto.RemoveSubscriptionRequest;
import de.schrebergartensolutions.medsreminder.web.dto.SubscriptionRequest;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/devices/{publicId}/subscriptions")
@Validated
public class SubscriptionController {

  private final DeviceService deviceService;
  private final WebPushService webPushService;

  public SubscriptionController(DeviceService deviceService, WebPushService webPushService) {
    this.deviceService = deviceService;
    this.webPushService = webPushService;
  }

  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  public DeviceDto storeSubscription(@PathVariable String publicId, @Valid @RequestBody SubscriptionRequest request) {
    Device device = deviceService.requireDevice(publicId);
    WebPushKeys keys = new WebPushKeys(request.p256dh(), request.auth());
    WebPushSubscription subscription = new WebPushSubscription(request.endpoint(), keys);
    webPushService.store(device, subscription);
    return DeviceDto.from(deviceService.requireDevice(publicId));
  }

  @DeleteMapping
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void removeSubscription(@PathVariable String publicId,
      @Valid @RequestBody RemoveSubscriptionRequest request) {
    deviceService.requireDevice(publicId);
    webPushService.removeEndpoint(request.endpoint());
  }

  @PostMapping("/test")
  @ResponseStatus(HttpStatus.ACCEPTED)
  public void sendTestNotification(@PathVariable String publicId) {
    Device device = deviceService.requireDevice(publicId);
    ZoneId zone = resolveZone(device);
    String timestamp = ZonedDateTime.now(zone).truncatedTo(ChronoUnit.SECONDS)
        .format(DateTimeFormatter.ofPattern("HH:mm:ss"));
    String notificationMessage = "Testbenachrichtigung um %s".formatted(timestamp);
    webPushService.sendNotificationToDevice(device.getId(), info -> {
      var options = new java.util.HashMap<String, Object>();
      var data = new java.util.HashMap<String, Object>();
      data.put("defaultTarget", "/");
      data.put("message", notificationMessage);
      options.put("body", "Kurze Erinnerung – Testsignal um %s".formatted(timestamp));
      options.put("data", data);
      return webPushService.createMessage("Meds-Reminder", options);
    });
  }

  private ZoneId resolveZone(Device device) {
    String zoneId = device.getTimeZoneId();
    if (zoneId != null && !zoneId.isBlank()) {
      try {
        return ZoneId.of(zoneId.trim());
      } catch (Exception ignored) {
        // fall through to system default
      }
    }
    return ZoneId.systemDefault();
  }
}
