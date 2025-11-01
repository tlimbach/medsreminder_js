package de.schrebergartensolutions.medsreminder.service;

import java.io.Serializable;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.vaadin.flow.server.webpush.WebPush;
import com.vaadin.flow.server.webpush.WebPushException;
import com.vaadin.flow.server.webpush.WebPushKeys;
import com.vaadin.flow.server.webpush.WebPushMessage;
import com.vaadin.flow.server.webpush.WebPushSubscription;

import de.schrebergartensolutions.medsreminder.data.SubscriptionRepository;
import de.schrebergartensolutions.medsreminder.entities.Device;
import de.schrebergartensolutions.medsreminder.entities.Subscription;
import jakarta.annotation.PostConstruct;

@Service
public class WebPushService {

  private static final Logger LOGGER = LoggerFactory.getLogger(WebPushService.class);
  public static final String NOTIFICATION_ICON = "/images/notification-icon.png";
  public static final String NOTIFICATION_BADGE = "/images/notification-badge.png";

  @Value("${public.key}")
  private String publicKey;

  @Value("${private.key}")
  private String privateKey;

  @Value("${subject}")
  private String subject;

  private final Map<String, StoredSubscription> subscriptions = new ConcurrentHashMap<>();
  private final Object subscriptionsReloadLock = new Object();
  private final SubscriptionRepository subscriptionRepository;
  private WebPush webPush;

  public WebPushService(SubscriptionRepository subscriptionRepository) {
    this.subscriptionRepository = subscriptionRepository;
  }

  @PostConstruct
  void restoreSubscriptions() {
    loadSubscriptionsFromDatabase(true);
    if (!subscriptions.isEmpty()) {
      LOGGER.info("Dispatching immediate notifications for restored subscriptions.");
      sendNotificationsForStoredSubscriptions();
    }
  }

  /**
   * Lazily initialize the WebPush instance with configured keys.
   */
  public WebPush getWebPush() {
    if (webPush == null) {
      webPush = new WebPush(publicKey, privateKey, subject);
    }
    return webPush;
  }

  @Transactional
  public void store(Device device, WebPushSubscription subscription) {
    StoredSubscription stored = new StoredSubscription(subscription, device.getId(), device.getPublicId());
    subscriptions.put(subscription.endpoint(), stored);
    Subscription entity = subscriptionRepository.findByEndpoint(subscription.endpoint())
        .orElseGet(() -> new Subscription(device, subscription.endpoint(), subscription.keys().p256dh(),
            subscription.keys().auth()));
    entity.setDevice(device);
    entity.setEndpoint(subscription.endpoint());
    entity.setP256dh(subscription.keys().p256dh());
    entity.setAuth(subscription.keys().auth());
    subscriptionRepository.save(entity);
    LOGGER.info("Subscribed device {} to {}", device.getPublicId(), subscription.endpoint());
  }

  @Transactional
  public void remove(WebPushSubscription subscription) {
    if (subscription == null) {
      LOGGER.warn("Received null subscription to remove; ignoring.");
      return;
    }
    subscriptions.remove(subscription.endpoint());
    subscriptionRepository.deleteByEndpoint(subscription.endpoint());
    LOGGER.info("Unsubscribed {}", subscription.endpoint());
  }

  /**
   * Removes the subscription identified by its endpoint without requiring the
   * WebPushSubscription instance.
   */
  public void removeEndpoint(String endpoint) {
    if (endpoint == null || endpoint.isBlank()) {
      return;
    }
    subscriptions.remove(endpoint);
    subscriptionRepository.deleteByEndpoint(endpoint);
    LOGGER.info("Unsubscribed {}", endpoint);
  }

  public void sendNotification(WebPushMessage message) {
    sendNotification(info -> message);
  }

  public void sendNotification(String title, String body) {
    Map<String, Object> options = new HashMap<>();
    options.put("body", body);
    sendNotification(createMessage(title, options));
  }

  public void sendNotification(Function<SubscriptionInfo, WebPushMessage> messageFactory) {
    ensureSubscriptionsLoaded();
    if (subscriptions.isEmpty()) {
      LOGGER.info("No subscriptions available to deliver push notification.");
      return;
    }

    subscriptions.values().forEach(stored -> {
      WebPushMessage message = messageFactory.apply(stored.toInfo());
      deliverMessage(stored, message);
    });
  }

  public boolean isEmpty() {
    return subscriptions.isEmpty();
  }

  public int getSubscriptionCount() {
    ensureSubscriptionsLoaded();
    return subscriptions.size();
  }

  public void sendNotificationToDevice(Long deviceId, Function<SubscriptionInfo, WebPushMessage> messageFactory) {
    if (deviceId == null) {
      LOGGER.warn("Cannot deliver notification without device id.");
      return;
    }
    ensureSubscriptionsLoaded();
    var targeted = subscriptions.values().stream()
        .filter(stored -> deviceId.equals(stored.deviceId()))
        .toList();
    if (targeted.isEmpty()) {
      LOGGER.info("No subscriptions available for device {}.", deviceId);
      return;
    }
    targeted.forEach(stored -> {
      WebPushMessage message = messageFactory.apply(stored.toInfo());
      deliverMessage(stored, message);
    });
  }

  private static WebPushSubscription toSubscription(Subscription entity) {
    WebPushKeys keys = new WebPushKeys(entity.getP256dh(), entity.getAuth());
    return new WebPushSubscription(entity.getEndpoint(), keys);
  }

  private static StoredSubscription toStoredSubscription(Subscription entity) {
    Device device = entity.getDevice();
    return new StoredSubscription(toSubscription(entity), device.getId(), device.getPublicId());
  }

  public record SubscriptionInfo(WebPushSubscription subscription, Long deviceId, String deviceLabel) {
  }

  private record StoredSubscription(WebPushSubscription subscription, Long deviceId, String deviceLabel) {
    SubscriptionInfo toInfo() {
      return new SubscriptionInfo(subscription, deviceId, deviceLabel);
    }
  }

  private void sendNotificationsForStoredSubscriptions() {
    sendNotification(info -> {
      String title = "Meds-Reminder";
      String body = "Kurze Erinnerung – Erinnerungen sind aktiv.";
      Map<String, Object> options = new HashMap<>();
      options.put("body", body);
      return createMessage(title, options);
    });
  }

  public WebPushMessage createMessage(String title, Map<String, Object> options) {
    Map<String, Object> enriched = new HashMap<>();
    if (options != null) {
      enriched.putAll(options);
    }
    enriched.putIfAbsent("icon", NOTIFICATION_ICON);
    enriched.putIfAbsent("badge", NOTIFICATION_BADGE);
    return new WebPushMessage(title, (Serializable) enriched);
  }

  private void deliverMessage(StoredSubscription stored, WebPushMessage message) {
    try {
      LOGGER.debug("Sending push payload {}", message.toJson());
      getWebPush().sendNotification(stored.subscription(), message);
    } catch (WebPushException ex) {
      LOGGER.warn("Removing subscription {} after failed push attempt: {}", stored.subscription().endpoint(),
          ex.getMessage());
      subscriptions.remove(stored.subscription().endpoint());
      subscriptionRepository.deleteByEndpoint(stored.subscription().endpoint());
    }
  }

  private void ensureSubscriptionsLoaded() {
    if (!subscriptions.isEmpty()) {
      return;
    }
    loadSubscriptionsFromDatabase(false);
  }

  private void loadSubscriptionsFromDatabase(boolean logWhenEmpty) {
    synchronized (subscriptionsReloadLock) {
      subscriptions.clear();
      subscriptionRepository.findAllWithDevice().forEach(entity -> {
        StoredSubscription stored = toStoredSubscription(entity);
        subscriptions.put(stored.subscription().endpoint(), stored);
      });
    }
    if (subscriptions.isEmpty()) {
      if (logWhenEmpty) {
        LOGGER.info("No stored subscriptions found during restoration.");
      }
    } else {
      LOGGER.info("Loaded {} subscription(s) from storage.", subscriptions.size());
    }
  }
}
