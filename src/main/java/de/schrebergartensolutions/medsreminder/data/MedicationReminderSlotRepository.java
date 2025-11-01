package de.schrebergartensolutions.medsreminder.data;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import de.schrebergartensolutions.medsreminder.entities.MedicationReminderSlot;

public interface MedicationReminderSlotRepository extends JpaRepository<MedicationReminderSlot, Long> {

    List<MedicationReminderSlot> findByDeviceIdOrderBySlotIndexAsc(Long deviceId);

    Optional<MedicationReminderSlot> findByDeviceIdAndSlotIndex(Long deviceId, int slotIndex);
}
