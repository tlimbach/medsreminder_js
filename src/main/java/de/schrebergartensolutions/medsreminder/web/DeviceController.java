package de.schrebergartensolutions.medsreminder.web;

import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;

import de.schrebergartensolutions.medsreminder.entities.Device;
import de.schrebergartensolutions.medsreminder.service.DeviceService;
import de.schrebergartensolutions.medsreminder.web.dto.DeviceDto;
import de.schrebergartensolutions.medsreminder.web.dto.DeviceRegistrationRequest;
import de.schrebergartensolutions.medsreminder.web.dto.DeviceRegistrationResponse;
import de.schrebergartensolutions.medsreminder.web.dto.NotificationHintRequest;
import de.schrebergartensolutions.medsreminder.web.dto.UpdateTimeZoneRequest;

@RestController
@RequestMapping("/api/devices")
@Validated
public class DeviceController {

  private final DeviceService deviceService;

  public DeviceController(DeviceService deviceService) {
    this.deviceService = deviceService;
  }

  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  public DeviceRegistrationResponse register(@RequestBody(required = false) DeviceRegistrationRequest request) {
    String publicId = request != null ? request.publicId() : null;
    DeviceService.DeviceRegistration registration = deviceService.loadOrCreate(publicId);
    DeviceDto dto = DeviceDto.from(registration.device());
    return new DeviceRegistrationResponse(dto, registration.created());
  }

  @GetMapping("/{publicId}")
  public DeviceDto getDevice(@PathVariable String publicId) {
    Device device = deviceService.requireDevice(publicId);
    return DeviceDto.from(device);
  }

  @PutMapping("/{publicId}/timezone")
  public DeviceDto updateTimeZone(@PathVariable String publicId, @Valid @RequestBody UpdateTimeZoneRequest request) {
    Device device = deviceService.requireDevice(publicId);
    deviceService.updateTimeZone(device, request.timeZoneId());
    return DeviceDto.from(deviceService.requireDevice(publicId));
  }

  @PutMapping("/{publicId}/notification-hint")
  public DeviceDto updateNotificationHint(@PathVariable String publicId,
      @Valid @RequestBody NotificationHintRequest request) {
    Device device = deviceService.requireDevice(publicId);
    deviceService.setNotificationHintDismissed(device, request.dismissed());
    return DeviceDto.from(deviceService.requireDevice(publicId));
  }
}
