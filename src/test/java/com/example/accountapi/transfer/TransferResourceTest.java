package com.example.accountapi.transfer;

import io.quarkus.test.junit.QuarkusTest;
import io.restassured.response.Response;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;

import static com.example.accountapi.ApiTestSupport.createAccount;
import static com.example.accountapi.ApiTestSupport.request;
import static org.hamcrest.Matchers.comparesEqualTo;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasItem;

@QuarkusTest
class TransferResourceTest {

    /**
     * Verifies that a valid transfer returns the transfer and updates both account balances.
     */
    @Test
    void transferMovesFundsAndReturnsTransfer() {
        String from = createAccount("alice", "Savings", "100.00");
        String to = createAccount("bob", "Checking", "5.00");

        Response response = request().body(transferBody(from, to, "40.25")).post("/transfers");

        response.then()
                .statusCode(200)
                .body("fromAccountId", equalTo(from))
                .body("toAccountId", equalTo(to))
                .body("amount", comparesEqualTo(new BigDecimal("40.25")));
        request().get("/accounts/{id}", from).then().body("balance", comparesEqualTo(new BigDecimal("59.75")));
        request().get("/accounts/{id}", to).then().body("balance", comparesEqualTo(new BigDecimal("45.25")));
    }

    /**
     * Verifies that a transfer larger than the source balance returns 409 Conflict.
     */
    @Test
    void transferReturns409WhenBalanceIsInsufficient() {
        String from = createAccount("alice", "Savings", "10.00");
        String to = createAccount("bob", "Checking", "0");

        Response response = request().body(transferBody(from, to, "10.01")).post("/transfers");

        response.then()
                .statusCode(409)
                .body("status", equalTo(409))
                .body("error", equalTo("Conflict"));
    }

    /**
     * Verifies that a transfer to an account that does not exist returns 404 Not Found.
     */
    @Test
    void transferReturns404WhenAccountDoesNotExist() {
        String from = createAccount("alice", "Savings", "10.00");
        String unknownId = UUID.randomUUID().toString();

        Response response = request().body(transferBody(from, unknownId, "1.00")).post("/transfers");

        response.then()
                .statusCode(404)
                .body("message", equalTo("Account " + unknownId + " not found"));
    }

    /**
     * Verifies that a transfer from an account to itself returns 400 Bad Request.
     */
    @Test
    void transferReturns400WhenAccountsAreTheSame() {
        String account = createAccount("alice", "Savings", "10.00");

        Response response = request().body(transferBody(account, account, "1.00")).post("/transfers");

        response.then()
                .statusCode(400)
                .body("message", equalTo("Cannot transfer from an account to itself"));
    }

    /**
     * Verifies that a transfer with a non-positive amount returns 400 Bad Request naming the amount field.
     */
    @Test
    void transferReturns400WhenAmountIsNotPositive() {
        String from = createAccount("alice", "Savings", "10.00");
        String to = createAccount("bob", "Checking", "0");

        Response response = request().body(transferBody(from, to, "0")).post("/transfers");

        response.then()
                .statusCode(400)
                .body("violations.field", hasItem("amount"));
    }

    /**
     * Verifies that a transfer with more than two decimals returns 400 Bad Request naming the amount field.
     */
    @Test
    void transferReturns400WhenAmountHasTooManyDecimals() {
        String from = createAccount("alice", "Savings", "10.00");
        String to = createAccount("bob", "Checking", "0");

        Response response = request().body(transferBody(from, to, "1.001")).post("/transfers");

        response.then()
                .statusCode(400)
                .body("violations.field", hasItem("amount"));
    }

    /**
     * Verifies that a transfer with an account id that is not a UUID returns 400 Bad Request naming that field.
     */
    @Test
    void transferReturns400WhenAccountIdIsNotAUuid() {
        Map<String, Object> body = Map.of("fromAccountId", "abc", "toAccountId", UUID.randomUUID().toString(), "amount", 1);

        Response response = request().body(body).post("/transfers");

        response.then()
                .statusCode(400)
                .body("status", equalTo(400))
                .body("violations.field", hasItem("fromAccountId"));
    }

    /**
     * Verifies that a transfer whose body is not valid JSON returns 400 Bad Request with the standard error body.
     */
    @Test
    void transferReturns400WhenBodyIsNotValidJson() {
        String body = "{\"amount\": ";

        Response response = request().body(body).post("/transfers");

        response.then()
                .statusCode(400)
                .body("status", equalTo(400))
                .body("message", equalTo("Request body is not valid JSON"));
    }

    private static Map<String, Object> transferBody(String from, String to, String amount) {
        return Map.of("fromAccountId", from, "toAccountId", to, "amount", new BigDecimal(amount));
    }
}
