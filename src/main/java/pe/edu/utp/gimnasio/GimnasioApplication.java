package pe.edu.utp.gimnasio;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/** Imperium Cross: sistema integral de gestion de un box de CrossFit. */
@SpringBootApplication
@EnableScheduling // tarea diaria que actualiza el estado de las membresias (RF-04.6)
public class GimnasioApplication {

    public static void main(String[] args) {
        SpringApplication.run(GimnasioApplication.class, args);
    }
}
