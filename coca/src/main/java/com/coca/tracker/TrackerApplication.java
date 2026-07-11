package com.coca.tracker;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import java.awt.Desktop;
import java.net.URI;

@SpringBootApplication
public class TrackerApplication {
    public static void main(String[] args) {
        SpringApplication.run(TrackerApplication.class, args);
        
        try {
            System.setProperty("java.awt.headless", "false");
            Desktop desktop = Desktop.getDesktop();
            desktop.browse(new URI("http://localhost:8080/index.html"));
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}