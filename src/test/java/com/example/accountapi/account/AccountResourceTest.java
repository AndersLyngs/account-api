package com.example.accountapi.account;

import io.quarkus.test.junit.QuarkusTest;
import io.restassured.response.Response;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;

import static com.example.accountapi.ApiTestSupport.createAccount;
import static com.example.accountapi.ApiTestSupport.request;
import static org.hamcrest.Matchers.comparesEqualTo;
import static org.hamcrest.Matchers.endsWith;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.notNullValue;

@QuarkusTest
class AccountResourceTest {

    /**
     * Verifies that posting a new account returns 201 Created with the account and its location.
     */
    @Test
    void createAccountReturnsCreatedAccount() {
        Map<String, Object> body = Map.of("owner", "alice", "name", "Savings", "initialBalance", new BigDecimal("100.50"));

        Response response = request().body(body).post("/accounts");

        response.then()
                .statusCode(201)
                .header("Location", endsWith("/accounts/" + response.path("id")))
                .body("id", notNullValue())
                .body("owner", equalTo("alice"))
                .body("name", equalTo("Savings"))
                .body("balance", comparesEqualTo(new BigDecimal("100.50")));
    }

    /**
     * Verifies that creating an account without a name returns 400 Bad Request naming the invalid field.
     */
    @Test
    void createAccountReturns400WhenNameIsMissing() {
        Map<String, Object> body = Map.of("owner", "alice", "initialBalance", BigDecimal.TEN);

        Response response = request().body(body).post("/accounts");

        response.then()
                .statusCode(400)
                .body("status", equalTo(400))
                .body("violations.field", hasItem("name"));
    }

    /**
     * Verifies that creating an account with a negative initial balance returns 400 Bad Request.
     */
    @Test
    void createAccountReturns400WhenInitialBalanceIsNegative() {
        Map<String, Object> body = Map.of("owner", "alice", "name", "Savings", "initialBalance", new BigDecimal("-1"));

        Response response = request().body(body).post("/accounts");

        response.then()
                .statusCode(400)
                .body("violations.field", hasItem("initialBalance"));
    }

    /**
     * Verifies that the account list includes an account created through the API.
     */
    @Test
    void listAccountsIncludesCreatedAccount() {
        String id = createAccount("bob", "Checking", "20");

        Response response = request().get("/accounts");

        response.then()
                .statusCode(200)
                .body("id", hasItem(id));
    }

    /**
     * Verifies that fetching an account by its id returns that account.
     */
    @Test
    void getAccountReturnsAccountById() {
        String id = createAccount("carol", "Travel", "75.25");

        Response response = request().get("/accounts/{id}", id);

        response.then()
                .statusCode(200)
                .body("id", equalTo(id))
                .body("owner", equalTo("carol"))
                .body("name", equalTo("Travel"))
                .body("balance", comparesEqualTo(new BigDecimal("75.25")));
    }

    /**
     * Verifies that fetching an account with an unknown id returns 404 Not Found with an error body.
     */
    @Test
    void getAccountReturns404ForUnknownId() {
        UUID unknownId = UUID.randomUUID();

        Response response = request().get("/accounts/{id}", unknownId);

        response.then()
                .statusCode(404)
                .body("status", equalTo(404))
                .body("error", equalTo("Not Found"))
                .body("message", equalTo("Account " + unknownId + " not found"));
    }
}
