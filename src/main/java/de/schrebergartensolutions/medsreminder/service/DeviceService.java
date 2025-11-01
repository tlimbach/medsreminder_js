package de.schrebergartensolutions.medsreminder.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import de.schrebergartensolutions.medsreminder.data.DeviceRepository;
import de.schrebergartensolutions.medsreminder.entities.Device;
import de.schrebergartensolutions.medsreminder.exception.DeviceNotFoundException;

@Service
public class DeviceService {

  private static final Logger LOGGER = LoggerFactory.getLogger(DeviceService.class);

  private final DeviceRepository deviceRepository;

  public DeviceService(DeviceRepository deviceRepository) {
    this.deviceRepository = deviceRepository;
  }

  @Transactional(readOnly = true)
  public Device requireDevice(String publicId) {
    if (publicId == null || publicId.isBlank()) {
      throw new DeviceNotFoundException("<empty>");
    }
    return deviceRepository.findByPublicId(publicId.trim())
        .orElseThrow(() -> new DeviceNotFoundException(publicId));
  }

  @Transactional
  public DeviceRegistration loadOrCreate(String publicId) {
    Device device = null;
    boolean created = false;
    if (publicId != null && !publicId.isBlank()) {
      device = deviceRepository.findByPublicId(publicId.trim()).orElse(null);
    }
    if (device == null) {
      device = Device.newRandomDevice();
      created = true;
      LOGGER.info("Registered new device {}", device.getPublicId());
    }
    touch(device);
    device = deviceRepository.save(device);
    return new DeviceRegistration(device, created);
  }

  @Transactional
  public void updateTimeZone(Device device, String zoneId) {
    if (device == null || zoneId == null || zoneId.isBlank()) {
      return;
    }
    String trimmed = zoneId.trim();
    java.time.ZoneId resolved;
    try {
      resolved = java.time.ZoneId.of(trimmed);
    } catch (java.time.DateTimeException ex) {
      LOGGER.warn("Ignoring invalid timezone '{}' for device {}", zoneId, device.getPublicId());
      return;
    }
    if (resolved.getId().equals(device.getTimeZoneId())) {
      return;
    }
    device.setTimeZoneId(resolved.getId());
    touch(device);
    deviceRepository.save(device);
    LOGGER.info("Updated timezone for device {} to {}", device.getPublicId(), resolved.getId());
  }

  @Transactional
  public void setNotificationHintDismissed(Device device, boolean dismissed) {
    if (device == null) {
      return;
    }
    if (device.isNotificationPermissionHintDismissed() == dismissed) {
      return;
    }
    device.setNotificationPermissionHintDismissed(dismissed);
    touch(device);
    deviceRepository.save(device);
  }

  private void touch(Device device) {
    if (device == null) {
      return;
    }
    device.markSeen();
  }

  public record DeviceRegistration(Device device, boolean created) {
  }
}
