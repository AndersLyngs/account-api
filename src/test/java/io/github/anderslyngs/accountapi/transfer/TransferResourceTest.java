package io.github.anderslyngs.accountapi.transfer;

import io.quarkus.test.junit.QuarkusTest;
import io.restassured.response.Response;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;

import static io.github.anderslyngs.accountapi.ApiTestSupport.anonymous;
import static io.github.anderslyngs.accountapi.ApiTestSupport.as;
import static io.github.anderslyngs.accountapi.ApiTestSupport.createAccount;
import static org.hamcrest.Matchers.comparesEqualTo;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.endsWith;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.matchesPattern;
import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.startsWith;

@QuarkusTest
class TransferResourceTest {

    /**
     * Verifies that a transfer to another user's account returns 201 Created with the recorded transfer and updates both balances.
     */
    @Test
    void transferMovesFundsAndReturnsTransfer() {
        String from = createAccount("alice", "Savings", "100.00");
        String to = createAccount("bob", "Checking", "5.00");

        Response response = as("alice").body(transferBody(from, to, "40.25")).post("/transfers");

        response.then()
                .statusCode(201)
                .header("Location", endsWith("/transfers/" + response.path("id")))
                .body("id", notNullValue())
                .body("createdAt", matchesPattern("\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}:\\d{2}(\\.\\d+)?Z"))
                .body("fromAccountId", equalTo(from))
                .body("toAccountId", equalTo(to))
                .body("amount", comparesEqualTo(new BigDecimal("40.25")));
        as("alice").get("/accounts/{id}", from).then().body("balance", comparesEqualTo(new BigDecimal("59.75")));
        as("bob").get("/accounts/{id}", to).then().body("balance", comparesEqualTo(new BigDecimal("45.25")));
    }

    /**
     * Verifies that a transfer from another user's account returns 404 Not Found and leaves its balance unchanged.
     */
    @Test
    void transferReturns404WhenSourceAccountBelongsToAnotherUser() {
        String alicesAccount = createAccount("alice", "Savings", "100.00");
        String bobsAccount = createAccount("bob", "Checking", "0");

        Response response = as("bob").body(transferBody(alicesAccount, bobsAccount, "50.00")).post("/transfers");

        response.then()
                .statusCode(404)
                .body("message", equalTo("Account " + alicesAccount + " not found"));
        as("alice").get("/accounts/{id}", alicesAccount).then().body("balance", comparesEqualTo(new BigDecimal("100.00")));
    }

    /**
     * Verifies that a transfer without credentials returns 401 Unauthorized.
     */
    @Test
    void transferRequiresLogin() {
        String from = createAccount("alice", "Savings", "10.00");
        String to = createAccount("bob", "Checking", "0");

        Response response = anonymous().body(transferBody(from, to, "1.00")).post("/transfers");

        response.then()
                .statusCode(401)
                .header("WWW-Authenticate", startsWith("Basic"))
                .body("status", equalTo(401))
                .body("error", equalTo("Unauthorized"));
    }

    /**
     * Verifies that a transfer larger than the source balance returns 409 Conflict.
     */
    @Test
    void transferReturns409WhenBalanceIsInsufficient() {
        String from = createAccount("alice", "Savings", "10.00");
        String to = createAccount("bob", "Checking", "0");

        Response response = as("alice").body(transferBody(from, to, "10.01")).post("/transfers");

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

        Response response = as("alice").body(transferBody(from, unknownId, "1.00")).post("/transfers");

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

        Response response = as("alice").body(transferBody(account, account, "1.00")).post("/transfers");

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

        Response response = as("alice").body(transferBody(from, to, "0")).post("/transfers");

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

        Response response = as("alice").body(transferBody(from, to, "1.001")).post("/transfers");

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

        Response response = as("alice").body(body).post("/transfers");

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

        Response response = as("alice").body(body).post("/transfers");

        response.then()
                .statusCode(400)
                .body("status", equalTo(400))
                .body("message", equalTo("Request body is not valid JSON"));
    }

    /**
     * Verifies that the owner of the target account can fetch a transfer they received.
     */
    @Test
    void getTransferReturnsTransferToItsRecipient() {
        String from = createAccount("alice", "Savings", "10.00");
        String to = createAccount("bob", "Checking", "0");
        String transferId = makeTransfer("alice", from, to, "2.50");

        Response response = as("bob").get("/transfers/{id}", transferId);

        response.then()
                .statusCode(200)
                .body("id", equalTo(transferId))
                .body("fromAccountId", equalTo(from))
                .body("toAccountId", equalTo(to))
                .body("amount", comparesEqualTo(new BigDecimal("2.50")));
    }

    /**
     * Verifies that a user who owns neither account of a transfer gets 404 Not Found for it.
     */
    @Test
    void getTransferReturns404ForUserNotInvolved() {
        String savings = createAccount("alice", "Savings", "10.00");
        String checking = createAccount("alice", "Checking", "0");
        String transferId = makeTransfer("alice", savings, checking, "1.00");

        Response response = as("bob").get("/transfers/{id}", transferId);

        response.then()
                .statusCode(404)
                .body("message", equalTo("Transfer " + transferId + " not found"));
    }

    /**
     * Verifies that fetching a transfer with an unknown id returns 404 Not Found.
     */
    @Test
    void getTransferReturns404ForUnknownId() {
        UUID unknownId = UUID.randomUUID();

        Response response = as("alice").get("/transfers/{id}", unknownId);

        response.then()
                .statusCode(404)
                .body("message", equalTo("Transfer " + unknownId + " not found"));
    }

    /**
     * Verifies that an account's history lists its incoming and outgoing transfers, newest first.
     */
    @Test
    void accountHistoryListsTransfersNewestFirst() {
        String alice = createAccount("alice", "Savings", "100.00");
        String bob = createAccount("bob", "Checking", "100.00");
        String outgoing = makeTransfer("alice", alice, bob, "1.00");
        String incoming = makeTransfer("bob", bob, alice, "2.00");

        Response response = as("alice").get("/accounts/{id}/transfers", alice);

        response.then()
                .statusCode(200)
                .body("id", contains(incoming, outgoing));
    }

    /**
     * Verifies that a failed transfer does not appear in the account's history.
     */
    @Test
    void accountHistoryLeavesOutFailedTransfers() {
        String from = createAccount("alice", "Savings", "1.00");
        String to = createAccount("bob", "Checking", "0");
        as("alice").body(transferBody(from, to, "5.00")).post("/transfers").then().statusCode(409);

        Response response = as("alice").get("/accounts/{id}/transfers", from);

        response.then()
                .statusCode(200)
                .body("$", empty());
    }

    /**
     * Verifies that asking for the history of another user's account returns 404 Not Found.
     */
    @Test
    void accountHistoryReturns404ForAnotherUsersAccount() {
        String alicesAccount = createAccount("alice", "Savings", "10.00");

        Response response = as("bob").get("/accounts/{id}/transfers", alicesAccount);

        response.then()
                .statusCode(404)
                .body("message", equalTo("Account " + alicesAccount + " not found"));
    }

    /**
     * Verifies that asking for the history of an account that does not exist returns 404 Not Found.
     */
    @Test
    void accountHistoryReturns404ForUnknownAccount() {
        UUID unknownId = UUID.randomUUID();

        Response response = as("alice").get("/accounts/{id}/transfers", unknownId);

        response.then()
                .statusCode(404)
                .body("message", equalTo("Account " + unknownId + " not found"));
    }

    private static String makeTransfer(String user, String from, String to, String amount) {
        return as(user).body(transferBody(from, to, amount)).post("/transfers")
                .then().statusCode(201).extract().path("id");
    }

    private static Map<String, Object> transferBody(String from, String to, String amount) {
        return Map.of("fromAccountId", from, "toAccountId", to, "amount", new BigDecimal(amount));
    }
}
