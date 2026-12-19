package io.github.anderslyngs.accountapi;

import io.restassured.config.JsonConfig;
import io.restassured.config.RestAssuredConfig;
import io.restassured.http.ContentType;
import io.restassured.path.json.config.JsonPathConfig;
import io.restassured.specification.RequestSpecification;

import java.math.BigDecimal;
import java.util.Map;

import static io.restassured.RestAssured.given;

/**
 * Shared helpers for HTTP tests. Requests log in with real HTTP Basic
 * authentication, using the users defined in {@code application.properties}.
 */
public final class ApiTestSupport {

    private ApiTestSupport() {
    }

    /**
     * Starts a JSON request without credentials that reads numbers back as
     * {@link BigDecimal}, so money amounts compare exactly.
     *
     * @return the request specification
     */
    public static RequestSpecification anonymous() {
        JsonConfig jsonConfig = JsonConfig.jsonConfig().numberReturnType(JsonPathConfig.NumberReturnType.BIG_DECIMAL);
        return given()
                .config(RestAssuredConfig.config().jsonConfig(jsonConfig))
                .contentType(ContentType.JSON);
    }

    /**
     * Starts a JSON request logged in as one of the test users.
     *
     * @param username {@code alice} or {@code bob}; the password is the username followed by {@code -password}
     * @return the request specification
     */
    public static RequestSpecification as(String username) {
        return anonymous().auth().preemptive().basic(username, username + "-password");
    }

    /**
     * Creates an account for a user through the API and returns its id.
     *
     * @param owner          the user to log in as, who will own the account
     * @param name           the account name
     * @param initialBalance the starting balance, as a decimal string
     * @return the new account's id
     */
    public static String createAccount(String owner, String name, String initialBalance) {
        Map<String, Object> body = Map.of("name", name, "initialBalance", new BigDecimal(initialBalance));
        return as(owner).body(body).post("/accounts").then().statusCode(201).extract().path("id");
    }
}
