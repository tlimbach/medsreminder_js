package de.schrebergartensolutions.medsreminder.data;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import de.schrebergartensolutions.medsreminder.entities.Device;

public interface DeviceRepository extends JpaRepository<Device, Long> {

  Optional<Device> findByPublicId(String publicId);
}
