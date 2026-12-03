package mx.edu.itch.eventoitch.gateway;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * API Gateway de EventoITCH: única URL que conoce el frontend. Enruta {@code /api/v1/<recurso>/**} al
 * servicio dueño, que localiza en Eureka. Las rutas y filtros están en {@code application.properties}
 * (ADR-0004 en eventoitch-docs); no valida el JWT, solo lo reenvía.
 */
@SpringBootApplication
public class GatewayApplication {

	public static void main(String[] args) {
		SpringApplication.run(GatewayApplication.class, args);
	}

}
