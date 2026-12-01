package com.example.demo;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import com.ejemplo.practica1.Practica1Application;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import com.ejemplo.practica1.TestAccounts;

@SpringBootTest(classes = Practica1Application.class, properties = {
        "spring.datasource.url=jdbc:h2:mem:practica1-test;DB_CLOSE_DELAY=-1",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.h2.console.enabled=false"
})
class Practica1ApplicationTests {

    @DynamicPropertySource
    static void credentials(DynamicPropertyRegistry registry) { TestAccounts.configure(registry); }

	@Test
	void contextLoads() {
	}

}
