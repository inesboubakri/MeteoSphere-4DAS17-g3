package tn.esprit.signalements_vigilance;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableDiscoveryClient
@EnableFeignClients
@EnableScheduling
public class SignalementsVigilanceApplication {

    public static void main(String[] args) {
        SpringApplication.run(SignalementsVigilanceApplication.class, args);
    }
}