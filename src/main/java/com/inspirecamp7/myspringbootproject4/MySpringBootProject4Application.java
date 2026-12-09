package com.inspirecamp7.myspringbootproject4;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

import javax.sql.DataSource;

//@Configuration + @ComponentScan + @EnableAutoConfiguration
@SpringBootApplication
public class MySpringBootProject4Application {

    public static void main(String[] args) {
		// SpringApplication.run(MySpringBootProject4Application.class, args);
        // ctrl+alt+v
        SpringApplication application = new SpringApplication(MySpringBootProject4Application.class);
        application.setWebApplicationType(WebApplicationType.SERVLET);
        application.run(args);
    }

    @Bean
    public String helloBean() {
        return new String("Hello 스프링부트");
    }

    @Bean
    public ObjectMapper objectMapper() {
        ObjectMapper objectMapper = new ObjectMapper();
        objectMapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
        return objectMapper;
    }
}
