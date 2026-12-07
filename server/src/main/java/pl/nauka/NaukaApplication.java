package pl.nauka;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class NaukaApplication {

    public static void main(String[] args) {
        SpringApplication.run(NaukaApplication.class, args);
    }
}
