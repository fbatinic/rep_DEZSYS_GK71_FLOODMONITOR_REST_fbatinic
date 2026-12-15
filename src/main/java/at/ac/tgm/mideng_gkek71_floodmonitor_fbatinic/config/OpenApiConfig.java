package at.ac.tgm.mideng_gkek71_floodmonitor_fbatinic.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI floodMonitorOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Flood Monitor REST API")
                        .version("1.0.0")
                        .description("""
                                REST-API für Hochwassermessstationen.

                                Standardformat: JSON.
                                XML kann über den Accept-Header angefordert werden.

                                Authentifizierung: Für diese Schul-Demo ist
                                keine Authentifizierung eingerichtet.
                                """));
    }
}