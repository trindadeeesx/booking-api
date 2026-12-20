package com.trindade.booking.web;

import com.trindade.booking.support.BookingFixture;
import com.trindade.booking.support.IntegrationTest;
import com.trindade.booking.support.MutableClock;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.env.Environment;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static com.trindade.booking.support.BookingFixture.at;
import static org.assertj.core.api.Assertions.assertThat;

/** The whole flow through HTTP, with real tokens and roles. */
@IntegrationTest
class BookingApiIntegrationTest {

    private static final Pattern ID = Pattern.compile("\"id\":\"([0-9a-f-]{36})\"");
    private static final Pattern TOKEN = Pattern.compile("\"token\":\"([^\"]+)\"");

    @Autowired Environment environment;
    @Autowired MutableClock clock;

    private final HttpClient http = HttpClient.newHttpClient();

    @BeforeEach
    void setUp() {
        clock.set(BookingFixture.MONDAY_8AM);
    }

    @Test
    void adminSetsUpTheShopAndACustomerBooksIt() throws Exception {
        String admin = token(post("/api/v1/auth/login", null,
                "{\"email\":\"admin@test.local\",\"password\":\"admin-password-123\"}"), 200);

        String barber = id(send(post("/api/v1/resources", admin, "{\"name\":\"Paulo\"}")), 201);
        String haircut = id(send(post("/api/v1/services", admin,
                "{\"name\":\"Corte\",\"durationMinutes\":30,\"price\":45.00}")), 201);
        assertThat(send(put("/api/v1/resources/" + barber + "/working-hours", admin,
                "{\"windows\":[{\"day\":\"MONDAY\",\"opensAt\":\"09:00\",\"closesAt\":\"12:00\"}]}")).statusCode())
                .isEqualTo(200);

        // Anyone can see the free slots.
        HttpResponse<String> slots = send(get("/api/v1/resources/" + barber + "/availability?serviceId=" + haircut
                + "&date=2030-01-07", null));
        assertThat(slots.statusCode()).isEqualTo(200);
        assertThat(slots.body()).contains(at(9, 0).toString(), "America/Sao_Paulo");

        String customer = register("cliente");
        String otherCustomer = register("outro");
        String staff = createStaff(admin);
        String body = "{\"resourceId\":\"" + barber + "\",\"serviceId\":\"" + haircut + "\",\"startsAt\":\""
                + at(10, 0) + "\"}";

        assertThat(send(post("/api/v1/bookings", null, body)).statusCode()).isEqualTo(401);
        String booking = id(send(post("/api/v1/bookings", customer, body)), 201);
        assertThat(send(post("/api/v1/bookings", otherCustomer, body)).body()).contains("\"code\":\"SLOT_TAKEN\"");

        // Customers cannot confirm, and cannot see other people's bookings.
        assertThat(send(post("/api/v1/bookings/" + booking + "/confirm", customer, "")).statusCode()).isEqualTo(403);
        assertThat(send(get("/api/v1/bookings/" + booking, otherCustomer)).statusCode()).isEqualTo(404);
        assertThat(send(get("/api/v1/bookings?date=2030-01-07", customer)).statusCode()).isEqualTo(403);

        HttpResponse<String> confirmed = send(post("/api/v1/bookings/" + booking + "/confirm", staff, ""));
        assertThat(confirmed.statusCode()).isEqualTo(200);
        assertThat(confirmed.body()).contains("\"status\":\"CONFIRMED\"");
        assertThat(send(get("/api/v1/bookings?date=2030-01-07", staff)).body()).contains(booking);

        // 10:00 booking, now is 08:30: inside the 2-hour cancellation notice.
        clock.set(at(8, 30));
        HttpResponse<String> late = send(post("/api/v1/bookings/" + booking + "/cancel", customer, ""));
        assertThat(late.statusCode()).isEqualTo(422);
        assertThat(late.body()).contains("\"code\":\"TOO_LATE_TO_CANCEL\"");

        // After the appointment, staff closes it.
        clock.set(at(10, 40));
        assertThat(send(post("/api/v1/bookings/" + booking + "/complete", staff, "")).body())
                .contains("\"status\":\"COMPLETED\"");
        assertThat(send(post("/api/v1/bookings/" + booking + "/cancel", staff, "")).body())
                .contains("\"code\":\"INVALID_TRANSITION\"");
    }

    @Test
    void wrongPasswordIsUnauthorized() throws Exception {
        HttpResponse<String> response = send(post("/api/v1/auth/login", null,
                "{\"email\":\"admin@test.local\",\"password\":\"wrong-password\"}"));
        assertThat(response.statusCode()).isEqualTo(401);
    }

    @Test
    void exportsTheOpenApiContract() throws Exception {
        HttpResponse<String> response = send(get("/v3/api-docs", null));

        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.body()).contains("\"/api/v1/bookings\"", "No double booking", "bearerAuth");

        Path out = Path.of("target", "openapi", "openapi.json");
        Files.createDirectories(out.getParent());
        Files.writeString(out, response.body());
    }

    private String register(String name) throws Exception {
        return token(post("/api/v1/auth/register", null, "{\"name\":\"" + name + "\",\"email\":\"" + name + "-"
                + UUID.randomUUID() + "@example.com\",\"password\":\"password-123\"}"), 201);
    }

    private String createStaff(String admin) throws Exception {
        String email = "staff-" + UUID.randomUUID() + "@example.com";
        id(send(post("/api/v1/users", admin, "{\"name\":\"Equipe\",\"email\":\"" + email
                + "\",\"password\":\"password-123\",\"role\":\"STAFF\"}")), 201);
        return token(post("/api/v1/auth/login", null,
                "{\"email\":\"" + email + "\",\"password\":\"password-123\"}"), 200);
    }

    private String token(HttpRequest request, int expectedStatus) throws Exception {
        HttpResponse<String> response = send(request);
        assertThat(response.statusCode()).as(response.body()).isEqualTo(expectedStatus);
        Matcher matcher = TOKEN.matcher(response.body());
        assertThat(matcher.find()).isTrue();
        return matcher.group(1);
    }

    private static String id(HttpResponse<String> response, int expectedStatus) {
        assertThat(response.statusCode()).as(response.body()).isEqualTo(expectedStatus);
        Matcher matcher = ID.matcher(response.body());
        assertThat(matcher.find()).as(response.body()).isTrue();
        return matcher.group(1);
    }

    private HttpRequest post(String path, String token, String json) {
        return request(path, token).header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json)).build();
    }

    private HttpRequest put(String path, String token, String json) {
        return request(path, token).header("Content-Type", "application/json")
                .PUT(HttpRequest.BodyPublishers.ofString(json)).build();
    }

    private HttpRequest get(String path, String token) {
        return request(path, token).GET().build();
    }

    private HttpRequest.Builder request(String path, String token) {
        HttpRequest.Builder builder = HttpRequest.newBuilder(
                URI.create("http://localhost:" + environment.getRequiredProperty("local.server.port") + path));
        if (token != null) {
            builder.header("Authorization", "Bearer " + token);
        }
        return builder;
    }

    private HttpResponse<String> send(HttpRequest request) throws Exception {
        return http.send(request, HttpResponse.BodyHandlers.ofString());
    }
}
