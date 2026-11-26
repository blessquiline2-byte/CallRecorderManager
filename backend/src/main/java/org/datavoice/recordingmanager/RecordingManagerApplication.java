package org.datavoice.recordingmanager;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Starts the DataVoice Call Recording Manager Spring Boot application.
 *
 * @author Brandon N
 */
@SpringBootApplication
public class RecordingManagerApplication {

    /**
     * Starts the Spring application using the supplied command-line arguments.
     *
     * @param args command-line arguments passed to Spring Boot
     */
    public static void main(String[] args) {
        SpringApplication.run(RecordingManagerApplication.class, args);
    }
}
