package tn.esprit.backend.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class HelloController {

    @GetMapping("/hello")
    public String hello() {
        return "Bonjour ! Application deployee automatiquement par Jenkins dans un conteneur Docker (v1)";
    }
}
