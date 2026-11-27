package com.bookreader.server;

import java.util.TimeZone;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.cache.annotation.EnableCaching;

@SpringBootApplication(exclude = UserDetailsServiceAutoConfiguration.class)
@ConfigurationPropertiesScan
@EnableCaching
public class BookReaderServerApplication {

    public static void main(String[] args) {
        // The server always works in UTC. Otherwise the JDBC driver sends the OS time zone to PostgreSQL,
        // and old names such as "Europe/Kiev" are rejected ("invalid value for parameter TimeZone").
        TimeZone.setDefault(TimeZone.getTimeZone("UTC"));
        SpringApplication.run(BookReaderServerApplication.class, args);
    }
}
