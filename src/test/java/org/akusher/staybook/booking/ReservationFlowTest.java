package org.akusher.staybook.booking;

import org.akusher.staybook.booking.service.StayDates;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@EnabledIfEnvironmentVariable(named = "STAYBOOK_TEST_FLOW", matches = "true")
class ReservationFlowTest {
    private final HttpClient client = HttpClient.newHttpClient();
    private final JsonMapper json = new JsonMapper();

    @Value("${local.server.port}")
    int port;

    private HttpRequest request(String method, String path, String token, Object body) {
        var builder = HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/api" + path))
                .timeout(Duration.ofSeconds(20))
                .header("Content-Type", "application/json");
        if (token != null) {
            builder.header("Authorization", "Bearer " + token);
        }
        return builder.method(method, body == null ? HttpRequest.BodyPublishers.noBody()
                : HttpRequest.BodyPublishers.ofString(json.writeValueAsString(body))).build();
    }

    private JsonNode call(String method, String path, String token, Object body, int status) throws Exception {
        var response = client.send(request(method, path, token, body), HttpResponse.BodyHandlers.ofString());
        assertThat(response.statusCode()).as("%s %s", method, path).isEqualTo(status);
        return json.readTree(response.body());
    }

    private String login(String email, String password) throws Exception {
        return call("POST", "/auth/login", null, Map.of("email", email, "password", password), 200)
                .get("token").asString();
    }

    private String registerGuest() throws Exception {
        String email = UUID.randomUUID() + "@example.org";
        String password = UUID.randomUUID().toString();
        var user = call("POST", "/auth/register", null, Map.of("email", email, "password", password,
                "firstName", "Test", "lastName", "Guest", "role", "ADMIN"), 201);
        assertThat(user.get("role").asString()).isEqualTo("USER");
        assertThat(user.has("passwordHash")).isFalse();
        return login(email, password);
    }

    @Test
    void concurrentGuestsCannotReserveTheSameRoomOrChangeAnotherGuestsBooking() throws Exception {
        String admin = login("admin@staybook.com", System.getenv("ADMIN_PASSWORD"));
        String guest = registerGuest();
        String other = registerGuest();
        call("GET", "/admin/bookings", null, null, 401);
        call("GET", "/admin/bookings", guest, null, 403);
        var room = call("POST", "/admin/rooms", admin, Map.of("roomNumber", UUID.randomUUID().toString(),
                "roomType", "DELUXE", "pricePerNight", 125, "capacity", 2), 201);
        long roomId = room.get("id").asLong();
        var arrival = StayDates.today().plusDays(10);
        var departure = arrival.plusDays(3);
        String search = "/rooms/available?guests=2&checkInDate=" + arrival + "&checkOutDate=" + departure;
        var stay = Map.of("roomId", roomId, "guests", 2, "checkInDate", arrival.toString(),
                "checkOutDate", departure.toString(), "status", "CONFIRMED", "userId", -1);
        assertThat(call("GET", search, null, null, 200)).anyMatch(r -> r.get("id").asLong() == roomId);

        var first = client.sendAsync(request("POST", "/bookings", guest, stay), HttpResponse.BodyHandlers.ofString());
        var second = client.sendAsync(request("POST", "/bookings", other, stay), HttpResponse.BodyHandlers.ofString());
        var one = first.join();
        var two = second.join();
        assertThat(new int[]{one.statusCode(), two.statusCode()}).containsExactlyInAnyOrder(201, 409);
        boolean firstWon = one.statusCode() == 201;
        String owner = firstWon ? guest : other;
        String stranger = firstWon ? other : guest;
        var booking = json.readTree(firstWon ? one.body() : two.body());
        assertThat(booking.get("status").asString()).isEqualTo("PENDING");
        assertThat(booking.get("totalPrice").asDouble()).isEqualTo(375);
        assertThat(call("GET", search, null, null, 200)).noneMatch(r -> r.get("id").asLong() == roomId);

        long id = booking.get("id").asLong();
        String cancel = "/bookings/" + id + "/cancel";
        String status = "/admin/bookings/" + id + "/status";
        call("PUT", cancel, stranger, null, 403);
        call("PUT", status, owner, Map.of("status", "CONFIRMED"), 403);
        call("PUT", status, admin, Map.of("status", "CONFIRMED"), 200);
        assertThat(call("GET", "/bookings/my", owner, null, 200).get(0).get("status").asString())
                .isEqualTo("CONFIRMED");
        call("POST", "/bookings", stranger, Map.of("roomId", roomId, "guests", 1,
                "checkInDate", departure.toString(), "checkOutDate", departure.plusDays(1).toString()), 201);
        call("PUT", cancel, owner, null, 200);
        call("PUT", status, admin, Map.of("status", "CONFIRMED"), 409);
        assertThat(call("GET", search, null, null, 200)).anyMatch(r -> r.get("id").asLong() == roomId);
    }
}
