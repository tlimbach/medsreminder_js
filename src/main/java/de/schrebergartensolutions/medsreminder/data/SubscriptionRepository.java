package de.schrebergartensolutions.medsreminder.data;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.transaction.annotation.Transactional;

import de.schrebergartensolutions.medsreminder.entities.Subscription;

public interface SubscriptionRepository extends JpaRepository<Subscription, Long> {

  @Query("select s from Subscription s join fetch s.device")
  List<Subscription> findAllWithDevice();

  Optional<Subscription> findByEndpoint(String endpoint);

  List<Subscription> findByDeviceId(Long deviceId);

  @Transactional
  @Modifying
  void deleteByEndpoint(String endpoint);
}
