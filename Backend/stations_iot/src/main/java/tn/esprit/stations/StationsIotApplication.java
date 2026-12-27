package tn.esprit.stations;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class StationsIotApplication {
    public static void main(String[] args) {
        SpringApplication.run(StationsIotApplication.class, args);
    }
}
