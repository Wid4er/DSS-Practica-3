package com.ejemplo.practica1.api;

import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ApiFallbackController {
    @RequestMapping("/api/{*path}")
    public void missing() { throw ApiException.missing("Ruta API inexistente"); }
}
