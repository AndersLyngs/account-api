package io.github.anderslyngs.accountapi.account;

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
import static org.hamcrest.Matchers.endsWith;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.startsWith;

@QuarkusTest
class AccountResourceTest {

    /**
     * Verifies that posting a new account returns 201 Created with an account owned by the logged-in user.
     */
    @Test
    void createAccountReturnsAccountOwnedByLoggedInUser() {
        Map<String, Object> body = Map.of("name", "Savings", "initialBalance", new BigDecimal("100.50"));

        Response response = as("alice").body(body).post("/accounts");

        response.then()
                .statusCode(201)
                .header("Location", endsWith("/accounts/" + response.path("id")))
                .body("id", notNullValue())
                .body("owner", equalTo("alice"))
                .body("name", equalTo("Savings"))
                .body("balance", comparesEqualTo(new BigDecimal("100.50")));
    }

    /**
     * Verifies that an owner field in the request body is ignored, so nobody can create an account for someone else.
     */
    @Test
    void createAccountIgnoresOwnerInRequestBody() {
        Map<String, Object> body = Map.of("owner", "bob", "name", "Savings");

        Response response = as("alice").body(body).post("/accounts");

        response.then()
                .statusCode(201)
                .body("owner", equalTo("alice"));
    }

    /**
     * Verifies that creating an account without credentials returns 401 Unauthorized.
     */
    @Test
    void createAccountRequiresLogin() {
        Map<String, Object> body = Map.of("name", "Savings");

        Response response = anonymous().body(body).post("/accounts");

        response.then()
                .statusCode(401)
                .header("WWW-Authenticate", startsWith("Basic"))
                .body("status", equalTo(401))
                .body("error", equalTo("Unauthorized"));
    }

    /**
     * Verifies that wrong credentials return 401 Unauthorized.
     */
    @Test
    void wrongPasswordReturns401() {
        Map<String, Object> body = Map.of("name", "Savings");

        Response response = anonymous().auth().preemptive().basic("alice", "wrong").body(body).post("/accounts");

        response.then()
                .statusCode(401)
                .header("WWW-Authenticate", startsWith("Basic"))
                .body("status", equalTo(401))
                .body("error", equalTo("Unauthorized"));
    }

    /**
     * Verifies that creating an account without a name returns 400 Bad Request naming the invalid field.
     */
    @Test
    void createAccountReturns400WhenNameIsMissing() {
        Map<String, Object> body = Map.of("initialBalance", BigDecimal.TEN);

        Response response = as("alice").body(body).post("/accounts");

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
        Map<String, Object> body = Map.of("name", "Savings", "initialBalance", new BigDecimal("-1"));

        Response response = as("alice").body(body).post("/accounts");

        response.then()
                .statusCode(400)
                .body("violations.field", hasItem("initialBalance"));
    }

    /**
     * Verifies that the account list holds the user's own accounts and none of another user's.
     */
    @Test
    void listAccountsShowsOnlyOwnAccounts() {
        String alicesAccount = createAccount("alice", "Savings", "20");
        String bobsAccount = createAccount("bob", "Checking", "20");

        Response response = as("alice").get("/accounts");

        response.then()
                .statusCode(200)
                .body("id", hasItem(alicesAccount))
                .body("id", not(hasItem(bobsAccount)))
                .body("owner", everyItem(equalTo("alice")));
    }

    /**
     * Verifies that fetching one of the user's accounts by its id returns that account.
     */
    @Test
    void getAccountReturnsAccountById() {
        String id = createAccount("alice", "Travel", "75.25");

        Response response = as("alice").get("/accounts/{id}", id);

        response.then()
                .statusCode(200)
                .body("id", equalTo(id))
                .body("owner", equalTo("alice"))
                .body("name", equalTo("Travel"))
                .body("balance", comparesEqualTo(new BigDecimal("75.25")));
    }

    /**
     * Verifies that fetching another user's account returns 404 Not Found, the same as for an unknown account.
     */
    @Test
    void getAccountReturns404ForAnotherUsersAccount() {
        String bobsAccount = createAccount("bob", "Checking", "10");

        Response response = as("alice").get("/accounts/{id}", bobsAccount);

        response.then()
                .statusCode(404)
                .body("message", equalTo("Account " + bobsAccount + " not found"));
    }

    /**
     * Verifies that fetching an account with an unknown id returns 404 Not Found with an error body.
     */
    @Test
    void getAccountReturns404ForUnknownId() {
        UUID unknownId = UUID.randomUUID();

        Response response = as("alice").get("/accounts/{id}", unknownId);

        response.then()
                .statusCode(404)
                .body("status", equalTo(404))
                .body("error", equalTo("Not Found"))
                .body("message", equalTo("Account " + unknownId + " not found"));
    }
}
