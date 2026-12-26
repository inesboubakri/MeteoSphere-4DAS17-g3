package tn.esprit.prevision;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.cloud.openfeign.EnableFeignClients;

@SpringBootApplication
@EnableDiscoveryClient
@EnableFeignClients // active les clients Feign
public class PrevisionApplication {

    public static void main(String[] args) {
        SpringApplication.run(PrevisionApplication.class, args);
    }

}
