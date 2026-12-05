package mx.edu.itch.eventoitch.gateway;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.reactive.server.WebTestClient;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;

/**
 * Comprueba la tabla de rutas de ADR-0004 contra un backend falso que responde con la ruta y el query que
 * recibe. Eureka se reemplaza por discovery simple apuntando a ese backend.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = "eureka.client.enabled=false")
class RutasGatewayTest {

    private static final String[] SERVICIOS = {
            "ms-autenticacion", "ms-usuarios", "ms-qr", "ms-clima", "ms-agenda", "inscripciones", "ms-eventos",
            "ms-asistencia", "categorias"};

    private static final HttpServer BACKEND = iniciarBackend();

    @Value("${local.server.port}")
    private int puerto;

    private WebTestClient cliente;

    @DynamicPropertySource
    static void apuntarServiciosAlBackend(DynamicPropertyRegistry registro) {
        String uri = "http://localhost:" + BACKEND.getAddress().getPort();
        for (String servicio : SERVICIOS) {
            registro.add("spring.cloud.discovery.client.simple.instances." + servicio + "[0].uri", () -> uri);
        }
        // Constancias no esta en Eureka: su ruta usa la URL directa de la variable CONSTANCIAS_URI.
        registro.add("CONSTANCIAS_URI", () -> uri);
    }

    @BeforeEach
    void crearCliente() {
        cliente = WebTestClient.bindToServer().baseUrl("http://localhost:" + puerto).build();
    }

    @AfterAll
    static void detenerBackend() {
        BACKEND.stop(0);
    }

    @ParameterizedTest
    @CsvSource({
            "/api/v1/auth/login, /api/v1/auth/login",
            "/api/v1/usuarios/5?page=0, /api/v1/usuarios/5?page=0",
            "/api/v1/codigos-qr/3/imagen, /api/v1/codigos-qr/3/imagen",
            "/api/v1/consultas-clima, /api/v1/consultas-clima",
            "/api/v1/agendas/7, /api/agenda/7",
            "/api/v1/agendas/buscar?eventoId=1, /api/agenda/buscar?eventoId=1",
            "/api/v1/inscripciones/2, /api/inscripciones/2",
            "/api/v1/eventos, /api/evento",
            "/api/v1/asistencias/estudiante/4, /api/asistencia/estudiante/4",
            "/api/v1/asistencias, /api/asistencia",
            "/api/v1/categorias?activas=true, /api/categorias?activas=true",
            "/api/v1/categorias/3, /api/categorias/3",
            "/api/v1/constancias/9/pdf, /api/constancias/9/pdf"
    })
    void enrutaAlServicioYReescribeLaRuta(String rutaPublica, String rutaEsperada) {
        cliente.get().uri(rutaPublica).exchange()
                .expectStatus().isOk()
                .expectBody(String.class).isEqualTo(rutaEsperada);
    }

    @Test
    void noExponeLosEndpointsInternos() {
        cliente.get().uri("/api/v1/interno/usuarios/1").exchange().expectStatus().isNotFound();
    }

    @Test
    void reenviaElHeaderAuthorization() {
        cliente.get().uri("/api/v1/usuarios/eco-authorization")
                .header(HttpHeaders.AUTHORIZATION, "Bearer token-de-prueba")
                .exchange()
                .expectStatus().isOk()
                .expectBody(String.class).isEqualTo("Bearer token-de-prueba");
    }

    private static HttpServer iniciarBackend() {
        try {
            HttpServer servidor = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
            servidor.createContext("/", intercambio -> {
                String ruta = intercambio.getRequestURI().toString();
                String cuerpo = ruta.endsWith("eco-authorization")
                        ? intercambio.getRequestHeaders().getFirst(HttpHeaders.AUTHORIZATION)
                        : ruta;
                byte[] bytes = cuerpo.getBytes(StandardCharsets.UTF_8);
                intercambio.sendResponseHeaders(200, bytes.length);
                intercambio.getResponseBody().write(bytes);
                intercambio.close();
            });
            servidor.start();
            return servidor;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
