package tn.esprit.backend.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Configuration CORS centralisee.
 * Correction SonarQube java:S5122 : on n'autorise plus toutes les origines ("*"),
 * seulement le frontend Angular (ng serve sur le port 4200). En Docker, le frontend
 * passe par le proxy Nginx (meme origine) et n'a pas besoin de CORS.
 */
@Configuration
public class WebConfig implements WebMvcConfigurer {

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/**")
                .allowedOrigins("http://localhost:4200")
                .allowedMethods("GET", "POST", "PUT", "DELETE");
    }
}
