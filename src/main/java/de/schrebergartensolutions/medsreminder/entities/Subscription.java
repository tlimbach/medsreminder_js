package de.schrebergartensolutions.medsreminder.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

/**
 * Persists the browser push subscription so we can restore it after
 * application restarts.
 */
@Entity
@Table(name = "subscription", uniqueConstraints = {
    @UniqueConstraint(name = "uk_subscription_endpoint", columnNames = "endpoint")
})
public class Subscription {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(nullable = false, length = 1024)
  private String endpoint;

  @Column(nullable = false, length = 256)
  private String p256dh;

  @Column(nullable = false, length = 256)
  private String auth;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "device_id", nullable = false)
  private Device device;

  protected Subscription() {
    // for JPA
  }

  public Subscription(Device device, String endpoint, String p256dh, String auth) {
    this.device = device;
    this.endpoint = endpoint;
    this.p256dh = p256dh;
    this.auth = auth;
  }

  public Long getId() {
    return id;
  }

  public String getEndpoint() {
    return endpoint;
  }

  public void setEndpoint(String endpoint) {
    this.endpoint = endpoint;
  }

  public String getP256dh() {
    return p256dh;
  }

  public void setP256dh(String p256dh) {
    this.p256dh = p256dh;
  }

  public String getAuth() {
    return auth;
  }

  public void setAuth(String auth) {
    this.auth = auth;
  }

  public Device getDevice() {
    return device;
  }

  public void setDevice(Device device) {
    this.device = device;
  }
}
