package dev.sweetshop;

import dev.sweetshop.card.Card;
import dev.sweetshop.card.CardService;
import dev.sweetshop.product.Product;
import dev.sweetshop.product.ProductService;
import dev.sweetshop.user.UserAccount;
import dev.sweetshop.user.UserService;
import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import io.restassured.path.json.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;

import java.math.BigDecimal;
import java.util.Map;

import static io.restassured.RestAssured.given;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.notNullValue;

/** Контрактные тесты реального HTTP API (Basic auth, ProblemDetail, идемпотентность). */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:sweet-shop-api;DB_CLOSE_DELAY=-1;LOCK_TIMEOUT=10000"
})
class ApiIT {

    @LocalServerPort
    private int port;

    @Autowired
    private UserService userService;

    @Autowired
    private CardService cardService;

    @Autowired
    private ProductService productService;

    @BeforeEach
    void setUp() {
        RestAssured.baseURI = "http://localhost";
        RestAssured.port = port;
        RestAssured.enableLoggingOfRequestAndResponseIfValidationFails();
    }

    @Test
    void fullCheckoutFlowIsIdempotentAndCancellable() {
        String suffix = Long.toString(System.nanoTime());
        String username = "api" + suffix;
        UserAccount user = userService.register(username, "api123", "Api Tester");
        Card card = cardService.openDemoCard(user);
        Product product = productService.findAll().get(0);
        BigDecimal expectedBalance = new BigDecimal("1000.00").subtract(product.getPrice());

        given().auth().preemptive().basic(username, "api123")
                .when().get("/api/cart")
                .then().statusCode(200)
                .body("count", equalTo(0));

        given().auth().preemptive().basic(username, "api123")
                .contentType(ContentType.JSON)
                .body(Map.of("productId", product.getId(), "quantity", 1))
                .when().post("/api/cart/items")
                .then().statusCode(201)
                .body("count", equalTo(1))
                .body("items[0].name", equalTo(product.getName()));

        String idempotencyKey = "it-" + suffix;
        JsonPath first = given().auth().preemptive().basic(username, "api123")
                .header("Idempotency-Key", idempotencyKey)
                .contentType(ContentType.JSON)
                .body(Map.of("cardId", card.getId()))
                .when().post("/api/checkout")
                .then().statusCode(201)
                .body("status", equalTo("PAID"))
                .body("idempotencyKey", equalTo(idempotencyKey))
                .extract().jsonPath();

        int orderId = first.getInt("id");
        assertThat(first.getDouble("total")).isCloseTo(product.getPrice().doubleValue(), within(0.001));

        // Повтор с тем же ключом не создаёт второй заказ и не списывает деньги ещё раз.
        given().auth().preemptive().basic(username, "api123")
                .header("Idempotency-Key", idempotencyKey)
                .contentType(ContentType.JSON)
                .body(Map.of("cardId", card.getId()))
                .when().post("/api/checkout")
                .then().statusCode(201)
                .body("id", equalTo(orderId));

        assertThat(balanceOf(username)).isCloseTo(expectedBalance.doubleValue(), within(0.001));

        given().auth().preemptive().basic(username, "api123")
                .when().get("/api/orders")
                .then().statusCode(200)
                .body("size()", equalTo(1));

        given().auth().preemptive().basic(username, "api123")
                .when().post("/api/orders/" + orderId + "/cancel")
                .then().statusCode(200)
                .body("status", equalTo("CANCELLED"));

        assertThat(balanceOf(username)).isCloseTo(1000.00, within(0.001));
    }

    @Test
    void unauthorizedAndValidationErrorsAreProblemDetails() {
        given()
                .when().get("/api/cart")
                .then().statusCode(401)
                .body("status", equalTo(401))
                .body("detail", equalTo("Требуется авторизация"));

        given()
                .when().get("/api/products")
                .then().statusCode(200)
                .body("size()", equalTo(5));

        String suffix = Long.toString(System.nanoTime());
        String username = "valid" + suffix;
        userService.register(username, "valid123", "Validation Tester");

        given().auth().preemptive().basic(username, "valid123")
                .contentType(ContentType.JSON)
                .body(Map.of("productId", 1, "quantity", 0))
                .when().post("/api/cart/items")
                .then().statusCode(400)
                .body("errors.quantity", notNullValue());
    }

    private double balanceOf(String username) {
        return given().auth().preemptive().basic(username, "api123")
                .when().get("/api/cards")
                .then().statusCode(200)
                .extract().jsonPath().getDouble("[0].balance");
    }
}

