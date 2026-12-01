package com.ejemplo.practica1;
import org.springframework.test.context.DynamicPropertyRegistry;

public final class TestAccounts {
    private TestAccounts() { }
    public static final String ADMIN_PASSWORD = "admin";
    public static final String USER_PASSWORD = "user";
    public static void configure(DynamicPropertyRegistry registry) {
        registry.add("p3.auth.admin-password", () -> ADMIN_PASSWORD);
        registry.add("p3.auth.user-password", () -> USER_PASSWORD);
    }
}
