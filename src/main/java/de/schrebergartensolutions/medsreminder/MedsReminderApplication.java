package de.schrebergartensolutions.medsreminder;

import java.util.Locale;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class MedsReminderApplication {

	public static void main(String[] args) {
		Locale.setDefault(Locale.GERMAN);
		SpringApplication.run(MedsReminderApplication.class, args);
	}

}
