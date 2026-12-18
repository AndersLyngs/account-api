package com.example.accountapi;

import io.restassured.config.JsonConfig;
import io.restassured.config.RestAssuredConfig;
import io.restassured.http.ContentType;
import io.restassured.path.json.config.JsonPathConfig;
import io.restassured.specification.RequestSpecification;

import java.math.BigDecimal;
import java.util.Map;

import static io.restassured.RestAssured.given;

/**
 * Shared helpers for HTTP tests.
 */
public final class ApiTestSupport {

    private ApiTestSupport() {
    }

    /**
     * Starts a JSON request that reads numbers back as {@link BigDecimal}, so money amounts compare exactly.
     *
     * @return the request specification
     */
    public static RequestSpecification request() {
        JsonConfig jsonConfig = JsonConfig.jsonConfig().numberReturnType(JsonPathConfig.NumberReturnType.BIG_DECIMAL);
        return given()
                .config(RestAssuredConfig.config().jsonConfig(jsonConfig))
                .contentType(ContentType.JSON);
    }

    /**
     * Creates an account through the API and returns its id.
     *
     * @param owner          the account owner
     * @param name           the account name
     * @param initialBalance the starting balance, as a decimal string
     * @return the new account's id
     */
    public static String createAccount(String owner, String name, String initialBalance) {
        Map<String, Object> body = Map.of("owner", owner, "name", name, "initialBalance", new BigDecimal(initialBalance));
        return request().body(body).post("/accounts").then().statusCode(201).extract().path("id");
    }
}
