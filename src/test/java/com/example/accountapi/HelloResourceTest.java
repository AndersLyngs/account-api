package com.example.accountapi;

import io.quarkus.test.junit.QuarkusTest;
import io.restassured.response.Response;
import org.junit.jupiter.api.Test;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;

@QuarkusTest
class HelloResourceTest {

    @Test
    void helloReturnsGreetingAsJson() {
        Response response = given().when().get("/hello");

        response.then()
                .statusCode(200)
                .contentType("application/json")
                .body("message", equalTo("Hello from the Account API"));
    }
}
