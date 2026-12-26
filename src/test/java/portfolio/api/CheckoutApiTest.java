package portfolio.api;

import org.testng.annotations.Test;

import java.math.BigDecimal;
import java.util.Map;

import static io.restassured.module.jsv.JsonSchemaValidator.matchesJsonSchemaInClasspath;
import static org.hamcrest.Matchers.*;

public class CheckoutApiTest extends ApiTestBase {

    @Test
    public void searchReturnsMatchingProducts() {
        api().queryParam("query", "wireless")
            .when().get("/api/products")
            .then()
            .statusCode(200)
            .body("items", not(empty()))
            .body("items.sku", everyItem(not(blankOrNullString())))
            .body("items.title", everyItem(containsStringIgnoringCase("wireless")));
    }

    @Test
    public void cartSubtotalFollowsQuantity() {
        api().body(Map.of("quantity", 2))
            .when().patch("/api/cart/items/sku-101")
            .then()
            .statusCode(200)
            .body("itemCount", equalTo(2))
            .body("subtotal", comparesEqualTo(new BigDecimal("39.80")));
    }

    @Test
    public void expiredPromoCodeIsRejected() {
        api().body(Map.of("code", "EXPIRED-DEMO"))
            .when().post("/api/checkout/apply-promo")
            .then()
            .statusCode(422)
            .body(matchesJsonSchemaInClasspath("schemas/business-error.schema.json"))
            .body("code", equalTo("PROMO_EXPIRED"));
    }

    // Boundary pair on sku-202 (3 items in stock). A rejected order must not reserve anything,
    // so ordering exactly 3 afterwards still has to work.
    @Test
    public void orderAboveStockIsRejected() {
        api().body(Map.of("sku", "sku-202", "quantity", 4))
            .when().post("/api/orders")
            .then()
            .statusCode(409)
            .body(matchesJsonSchemaInClasspath("schemas/business-error.schema.json"))
            .body("code", equalTo("OUT_OF_STOCK"));
    }

    @Test(dependsOnMethods = "orderAboveStockIsRejected")
    public void orderOfExactlyRemainingStockIsAccepted() {
        api().body(Map.of("sku", "sku-202", "quantity", 3))
            .when().post("/api/orders")
            .then()
            .statusCode(201)
            .body("status", equalTo("CREATED"));
    }
}
