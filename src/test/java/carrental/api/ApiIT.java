package carrental.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.net.CookieManager;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpResponse;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.stream.IntStream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** Starts the real server on a free port with a temporary database, and talks to it over HTTP. */
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
class ApiIT {
    /** Random, so there is no password in the repository. */
    private static final String PASSWORD = UUID.randomUUID().toString();
    private static final String PHONE = "5550001111";

    @TempDir
    static Path folder;

    @Value("${local.server.port}")
    private int port;

    private final CookieManager cookies = new CookieManager();
    private final HttpClient http = HttpClient.newBuilder().cookieHandler(cookies).build();
    private String carId;

    @DynamicPropertySource
    static void settings(DynamicPropertyRegistry registry) {
        registry.add("carrental.database", () -> folder.resolve("api.db").toString());
        registry.add("carrental.admin-password", () -> PASSWORD);
    }

    /** Every test gets a car of its own, so tests cannot affect each other. */
    @BeforeEach
    void addCarAsAdmin() throws Exception {
        logIn();
        carId = "T" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        assertEquals(201, addCar(carId, "Tatra", "50").statusCode());
    }

    @Test
    void listsAndSearchesAvailableCars() throws Exception {
        assertTrue(ids(get("/api/cars")).containsAll(List.of("C001", "C002", "C003", carId)));
        assertEquals(List.of("C001"), ids(get("/api/cars?brand=toy")));
        assertFalse(ids(get("/api/cars?maxPrice=49.99")).contains(carId));
        assertTrue(ids(get("/api/cars?brand=TATRA&maxPrice=50")).contains(carId));
        assertEquals(ids(get("/api/cars")), ids(get("/api/cars?brand=")));
    }

    @Test
    void quotesAPriceWithoutRentingTheCar() throws Exception {
        JsonNode quote = json(get("/api/cars/" + carId + "/quote?days=3"));
        assertEquals(150.00, quote.get("totalPrice").asDouble());
        assertEquals(LocalDate.now().toString(), quote.get("startDate").asString());
        assertEquals(LocalDate.now().plusDays(3).toString(), quote.get("dueDate").asString());
        assertTrue(ids(get("/api/cars")).contains(carId));
    }

    @Test
    void rentsAndReturnsACar() throws Exception {
        HttpResponse<String> rented = rent(carId, PHONE, 2);
        assertEquals(201, rented.statusCode(), rented.body());
        assertEquals(100.00, json(rented).get("totalPrice").asDouble());
        assertFalse(ids(get("/api/cars")).contains(carId));

        HttpResponse<String> returned = returnCar(carId, PHONE);
        assertEquals(200, returned.statusCode(), returned.body());
        assertEquals(0.00, json(returned).get("lateFee").asDouble());
        assertTrue(ids(get("/api/cars")).contains(carId));
    }

    @Test
    void secondRentalOfTheSameCarIsRefused() throws Exception {
        assertEquals(201, rent(carId, PHONE, 2).statusCode());
        assertProblem(409, "already rented", rent(carId, "5550002222", 2));
    }

    @Test
    void manyRentalsOfTheSameCarAtOnceGiveOneSuccess() {
        List<CompletableFuture<HttpResponse<String>>> attempts = IntStream.range(0, 8)
                .mapToObj(i -> http.sendAsync(rentRequest(carId, "555100000" + i, 1), BodyHandlers.ofString()))
                .toList();
        List<Integer> statuses = attempts.stream().map(attempt -> attempt.join().statusCode()).sorted().toList();
        assertEquals(List.of(201, 409, 409, 409, 409, 409, 409, 409), statuses);
    }

    @Test
    void carCanBeBookedInAdvanceForDatesThatDoNotOverlap() throws Exception {
        LocalDate start = LocalDate.now().plusDays(30);
        assertEquals(201, book(start, 5).statusCode());
        assertProblem(409, "already rented for some of those dates", book(start.plusDays(4), 5));
        assertEquals(201, book(start.plusDays(5), 5).statusCode());

        assertTrue(ids(get("/api/cars")).contains(carId));
        assertFalse(ids(get("/api/cars?days=2&startDate=" + start.minusDays(1))).contains(carId));
        assertProblem(409, "already rented",
                get("/api/cars/" + carId + "/quote?days=2&startDate=" + start.minusDays(1)));
        assertEquals(start.minusDays(1).toString(),
                json(get("/api/cars/" + carId + "/quote?days=1&startDate=" + start.minusDays(1)))
                        .get("startDate").asString());
        assertProblem(409, "No rental in progress", returnCar(carId, PHONE));
    }

    @Test
    void futureBookingCanBeCancelledWithItsPhoneAndDate() throws Exception {
        LocalDate start = LocalDate.now().plusDays(10);
        book(start, 2);
        assertProblem(404, "No future booking matches", cancel("5550009999", start));
        assertProblem(400, "Enter the pick-up date", cancel(PHONE, null));

        HttpResponse<String> cancelled = cancel(PHONE, start);
        assertEquals(200, cancelled.statusCode(), cancelled.body());
        assertEquals(LocalDate.now().toString(), json(cancelled).get("cancelledOn").asString());
        assertFalse(cancelled.body().contains(PHONE), cancelled.body());
        assertEquals(201, book(start, 2).statusCode());
    }

    @Test
    void invalidStartDatesGive400() throws Exception {
        assertProblem(400, "The pick-up date must be", book(LocalDate.now().minusDays(1), 1));
        assertProblem(400, "The pick-up date must be", get("/api/cars?startDate=2000-01-01"));
        assertProblem(400, "startDate", get("/api/cars?startDate=soon"));
        assertProblem(400, "Rental days must be", get("/api/cars?days=0"));
    }

    @Test
    void returnNeedsTheRightPhoneNumber() throws Exception {
        rent(carId, PHONE, 2);
        assertProblem(409, "No rental in progress matches", returnCar(carId, "5550009999"));
        assertFalse(ids(get("/api/cars")).contains(carId));
    }

    @Test
    void publicResponsesDoNotRevealStoredNames() throws Exception {
        String phone = "5557770000";
        send(json("POST", "/api/rentals",
                "{\"name\":\"Secret Person\",\"phone\":\"" + phone + "\",\"carId\":\"" + carId + "\",\"days\":1}"));
        String body = returnCar(carId, phone).body() + rent(carId, phone, 1).body();
        assertFalse(body.contains("Secret Person") || body.contains(phone), body);
    }

    @ParameterizedTest
    @CsvSource({
        "'',      5550001111, 1,   Name cannot be blank",
        "Asha,    12,         1,   Enter a phone number",
        "Asha,    5550001111, 0,   Rental days must be between",
        "Asha,    5550001111, 366, Rental days must be between"
    })
    void invalidRentalDetailsGive400(String name, String phone, int days, String message) throws Exception {
        assertProblem(400, message, send(json("POST", "/api/rentals",
                "{\"name\":\"%s\",\"phone\":\"%s\",\"carId\":\"%s\",\"days\":%d}".formatted(name, phone, carId, days))));
    }

    @Test
    void otherBadRequestsGiveClearErrors() throws Exception {
        assertProblem(404, "There is no car with ID NOPE", get("/api/cars/NOPE/quote?days=1"));
        assertProblem(404, "There is no car with ID NOPE", rent("NOPE", PHONE, 1));
        assertProblem(400, "days", get("/api/cars/" + carId + "/quote"));
        assertProblem(400, "days", get("/api/cars/" + carId + "/quote?days=two"));
        assertProblem(400, "maxPrice", get("/api/cars?maxPrice=cheap"));
        assertProblem(400, "Name cannot be blank", send(json("POST", "/api/rentals", "{}")));
        assertProblem(400, "read request", send(json("POST", "/api/rentals", "{broken")));
        assertProblem(404, "", get("/api/nothing-here"));
        assertProblem(405, "", get("/api/rentals"));
    }

    @Test
    void adminEndpointsNeedALogin() throws Exception {
        cookies.getCookieStore().removeAll();
        for (String path : List.of("/api/admin/session", "/api/admin/cars", "/api/admin/rentals")) {
            assertProblem(401, "Please log in", get(path));
        }
        // With a valid token but no login, so that the login check itself is what refuses these.
        get("/api/cars");
        assertProblem(401, "Please log in", addCar("X1", "Kia", "10"));
        assertProblem(401, "Please log in", send(request("/api/admin/cars/" + carId).DELETE().build()));
        assertTrue(ids(get("/api/cars")).contains(carId));
    }

    @Test
    void wrongPasswordIsRefused() throws Exception {
        cookies.getCookieStore().removeAll();
        assertProblem(401, "Wrong username or password", login("wrong"));
        assertEquals(401, get("/api/admin/session").statusCode());
    }

    @Test
    void adminChangesNeedTheCsrfToken() throws Exception {
        HttpRequest withoutToken = HttpRequest.newBuilder(uri("/api/admin/cars/" + carId)).DELETE().build();
        assertProblem(403, "refused", send(withoutToken));
        assertTrue(ids(get("/api/cars")).contains(carId));
    }

    @Test
    void logoutEndsTheSession() throws Exception {
        assertEquals(204, get("/api/admin/session").statusCode());
        assertEquals(204, send(json("POST", "/api/admin/logout", "")).statusCode());
        assertEquals(401, get("/api/admin/session").statusCode());
    }

    @Test
    void adminManagesCarsAndSeesHistory() throws Exception {
        assertProblem(409, "is or was used", addCar(carId, "Kia", "10"));
        assertProblem(400, "Daily price", addCar("X2", "Kia", "-1"));

        rent(carId, PHONE, 2);
        assertProblem(409, "cannot be removed", send(request("/api/admin/cars/" + carId).DELETE().build()));
        returnCar(carId, PHONE);
        assertEquals(204, send(request("/api/admin/cars/" + carId).DELETE().build()).statusCode());
        assertFalse(get("/api/admin/cars").body().contains(carId));

        JsonNode history = json(get("/api/admin/rentals"));
        JsonNode entry = history.valueStream()
                .filter(rental -> rental.get("car").get("id").asString().equals(carId)).findFirst().orElseThrow();
        assertEquals(PHONE, entry.get("customerPhone").asString());
        assertEquals(LocalDate.now().toString(), entry.get("returnedOn").asString());
    }

    private void logIn() throws Exception {
        assertEquals(204, login(PASSWORD).statusCode());
        assertEquals(204, get("/api/admin/session").statusCode()); // also supplies the CSRF cookie
    }

    private HttpResponse<String> login(String password) throws Exception {
        return send(request("/api/admin/login").header("Content-Type", "application/x-www-form-urlencoded")
                .POST(BodyPublishers.ofString("username=admin&password=" + password)).build());
    }

    private HttpResponse<String> addCar(String id, String brand, String price) throws Exception {
        return send(json("POST", "/api/admin/cars",
                "{\"id\":\"%s\",\"brand\":\"%s\",\"model\":\"Test\",\"dailyRate\":%s}".formatted(id, brand, price)));
    }

    private HttpRequest rentRequest(String car, String phone, int days) {
        return json("POST", "/api/rentals",
                "{\"name\":\"Asha\",\"phone\":\"%s\",\"carId\":\"%s\",\"days\":%d}".formatted(phone, car, days));
    }

    private HttpResponse<String> rent(String car, String phone, int days) throws Exception {
        return send(rentRequest(car, phone, days));
    }

    private HttpResponse<String> book(LocalDate start, int days) throws Exception {
        return send(json("POST", "/api/rentals",
                "{\"name\":\"Asha\",\"phone\":\"%s\",\"carId\":\"%s\",\"startDate\":\"%s\",\"days\":%d}"
                        .formatted(PHONE, carId, start, days)));
    }

    private HttpResponse<String> cancel(String phone, LocalDate start) throws Exception {
        return send(json("POST", "/api/cancellations", "{\"carId\":\"%s\",\"phone\":\"%s\",\"startDate\":%s}"
                .formatted(carId, phone, start == null ? "null" : "\"" + start + "\"")));
    }

    private HttpResponse<String> returnCar(String car, String phone) throws Exception {
        return send(json("POST", "/api/returns", "{\"carId\":\"%s\",\"phone\":\"%s\"}".formatted(car, phone)));
    }

    private HttpResponse<String> get(String path) throws Exception {
        return send(request(path).build());
    }

    private HttpRequest json(String method, String path, String body) {
        return request(path).header("Content-Type", "application/json")
                .method(method, BodyPublishers.ofString(body)).build();
    }

    /** Copies the CSRF cookie into the header, as the frontend does. */
    private HttpRequest.Builder request(String path) {
        HttpRequest.Builder builder = HttpRequest.newBuilder(uri(path));
        cookies.getCookieStore().getCookies().stream().filter(cookie -> cookie.getName().equals("XSRF-TOKEN"))
                .findFirst().ifPresent(cookie -> builder.header("X-XSRF-TOKEN", cookie.getValue()));
        return builder;
    }

    private URI uri(String path) {
        return URI.create("http://127.0.0.1:" + port + path);
    }

    private HttpResponse<String> send(HttpRequest request) throws Exception {
        return http.send(request, BodyHandlers.ofString());
    }

    private static JsonNode json(HttpResponse<String> response) {
        return JsonMapper.shared().readTree(response.body());
    }

    private static List<String> ids(HttpResponse<String> response) {
        return json(response).valueStream().map(car -> car.get("id").asString()).toList();
    }

    private static void assertProblem(int status, String message, HttpResponse<String> response) {
        assertEquals(status, response.statusCode(), response.body());
        assertTrue(json(response).path("detail").asString("").contains(message), response.body());
    }
}
