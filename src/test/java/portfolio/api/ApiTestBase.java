package portfolio.api;

import com.sun.net.httpserver.HttpServer;
import io.qameta.allure.restassured.AllureRestAssured;
import io.restassured.RestAssured;
import io.restassured.builder.RequestSpecBuilder;
import io.restassured.config.JsonConfig;
import io.restassured.config.LogConfig;
import io.restassured.config.RestAssuredConfig;
import io.restassured.http.ContentType;
import io.restassured.path.json.config.JsonPathConfig.NumberReturnType;
import io.restassured.specification.RequestSpecification;
import org.testng.annotations.AfterSuite;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.BeforeSuite;
import portfolio.stub.FakeMarketApi;

import java.io.IOException;

/**
 * Runs against the local fake by default. Pass -DbaseUrl=... to use another environment.
 */
public abstract class ApiTestBase {
    private static HttpServer fake;
    private static String baseUrl;

    private RequestSpecification spec;

    @BeforeSuite(alwaysRun = true)
    public void startFake() throws IOException {
        baseUrl = System.getProperty("baseUrl", "");
        if (baseUrl.isBlank()) {
            fake = FakeMarketApi.start(0);
            baseUrl = "http://localhost:" + fake.getAddress().getPort();
        }
    }

    @BeforeClass(alwaysRun = true)
    public void buildSpec() {
        RestAssuredConfig config = RestAssuredConfig.config()
                // money is compared as BigDecimal, never as float
                .jsonConfig(JsonConfig.jsonConfig().numberReturnType(NumberReturnType.BIG_DECIMAL))
                .logConfig(LogConfig.logConfig().enableLoggingOfRequestAndResponseIfValidationFails());

        spec = new RequestSpecBuilder()
                .setBaseUri(baseUrl)
                .setContentType(ContentType.JSON)
                .setAccept(ContentType.JSON)
                .setConfig(config)
                .addFilter(new AllureRestAssured())
                .build();
    }

    protected RequestSpecification api() {
        return RestAssured.given().spec(spec);
    }

    @AfterSuite(alwaysRun = true)
    public void stopFake() {
        if (fake != null) {
            fake.stop(0);
        }
    }
}
