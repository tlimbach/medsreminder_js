package de.schrebergartensolutions.medsreminder.service;

import java.util.concurrent.TimeUnit;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class MedicationReminderScheduler {

    private final Logger logger = LoggerFactory.getLogger(getClass());
    private final MedicationReminderService reminderService;

    public MedicationReminderScheduler(MedicationReminderService reminderService) {
        this.reminderService = reminderService;
    }

    @Scheduled(fixedDelayString = "${medication.reminder.check-interval-minutes:15}", timeUnit = TimeUnit.MINUTES)
    public void evaluateReminders() {
        logger.debug("Running medication reminder evaluation.");
        reminderService.processDueReminders();
    }
}
