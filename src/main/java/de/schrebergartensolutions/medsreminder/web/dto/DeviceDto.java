package de.schrebergartensolutions.medsreminder.web.dto;

import java.time.LocalDateTime;

import de.schrebergartensolutions.medsreminder.entities.Device;

public record DeviceDto(Long id, String publicId, String timeZoneId, boolean notificationHintDismissed,
    LocalDateTime createdAt, LocalDateTime updatedAt) {

  public static DeviceDto from(Device device) {
    return new DeviceDto(device.getId(), device.getPublicId(), device.getTimeZoneId(),
        device.isNotificationPermissionHintDismissed(), device.getCreatedAt(), device.getUpdatedAt());
  }
}
