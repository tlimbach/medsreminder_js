package de.schrebergartensolutions.medsreminder.entities;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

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

@Entity
@Table(name = "medication_reminder_slot", uniqueConstraints = {
        @UniqueConstraint(name = "uk_reminder_device_slot", columnNames = { "device_id", "slot_index" })
})
public class MedicationReminderSlot {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "device_id", nullable = false)
    private Device device;

    @Column(name = "slot_index", nullable = false)
    private int slotIndex;

    @Column(name = "slot_time")
    private LocalTime slotTime;

    @Column(name = "current_reminder_date")
    private LocalDate currentReminderDate;

    @Column(name = "completed_at")
    private LocalDateTime completedAt;

    @Column(name = "reminder_sent_at")
    private LocalDateTime reminderSentAt;

    protected MedicationReminderSlot() {
        // for JPA
    }

    public MedicationReminderSlot(Device device, int slotIndex) {
        this.device = device;
        this.slotIndex = slotIndex;
    }

    public Long getId() {
        return id;
    }

    public Device getDevice() {
        return device;
    }

    public void setDevice(Device device) {
        this.device = device;
    }

    public int getSlotIndex() {
        return slotIndex;
    }

    public void setSlotIndex(int slotIndex) {
        this.slotIndex = slotIndex;
    }

    public LocalTime getSlotTime() {
        return slotTime;
    }

    public void setSlotTime(LocalTime slotTime) {
        this.slotTime = slotTime;
    }

    public LocalDate getCurrentReminderDate() {
        return currentReminderDate;
    }

    public void setCurrentReminderDate(LocalDate currentReminderDate) {
        this.currentReminderDate = currentReminderDate;
    }

    public LocalDateTime getCompletedAt() {
        return completedAt;
    }

    public void setCompletedAt(LocalDateTime completedAt) {
        this.completedAt = completedAt;
    }

    public LocalDateTime getReminderSentAt() {
        return reminderSentAt;
    }

    public void setReminderSentAt(LocalDateTime reminderSentAt) {
        this.reminderSentAt = reminderSentAt;
    }

    public boolean isCompleted() {
        return completedAt != null;
    }

    public void resetForDate(LocalDate date) {
        this.currentReminderDate = date;
        this.completedAt = null;
        this.reminderSentAt = null;
    }
}
