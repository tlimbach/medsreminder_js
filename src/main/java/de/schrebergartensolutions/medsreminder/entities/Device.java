package de.schrebergartensolutions.medsreminder.entities;

import java.time.LocalDateTime;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

/**
 * Represents an anonymous client device (browser install) that interacts with
 * the application. Devices are identified by a stable UUID that is mirrored
 * into the browser's local storage.
 */
@Entity
@Table(name = "device", uniqueConstraints = {
    @UniqueConstraint(name = "uk_device_public_id", columnNames = { "public_id" })
})
public class Device {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "public_id", nullable = false, length = 64)
  private String publicId;

  @Column(name = "time_zone_id", length = 64)
  private String timeZoneId;

  @Column(name = "notification_hint_dismissed")
  private Boolean notificationPermissionHintDismissed;

  @Column(name = "created_at", nullable = false)
  private LocalDateTime createdAt;

  @Column(name = "updated_at", nullable = false)
  private LocalDateTime updatedAt;

  protected Device() {
    // for JPA
  }

  public Device(String publicId) {
    this.publicId = publicId;
  }

  public static Device newRandomDevice() {
    return new Device(UUID.randomUUID().toString());
  }

  @PrePersist
  void onCreate() {
    LocalDateTime now = LocalDateTime.now();
    this.createdAt = now;
    this.updatedAt = now;
  }

  @PreUpdate
  void onUpdate() {
    this.updatedAt = LocalDateTime.now();
  }

  public Long getId() {
    return id;
  }

  public String getPublicId() {
    return publicId;
  }

  public void setPublicId(String publicId) {
    this.publicId = publicId;
  }

  public String getTimeZoneId() {
    return timeZoneId;
  }

  public void setTimeZoneId(String timeZoneId) {
    this.timeZoneId = timeZoneId;
  }

  public boolean isNotificationPermissionHintDismissed() {
    return Boolean.TRUE.equals(notificationPermissionHintDismissed);
  }

  public void setNotificationPermissionHintDismissed(boolean dismissed) {
    this.notificationPermissionHintDismissed = dismissed;
  }

  public LocalDateTime getCreatedAt() {
    return createdAt;
  }

  public LocalDateTime getUpdatedAt() {
    return updatedAt;
  }

  public void markSeen() {
    this.updatedAt = LocalDateTime.now();
  }
}
