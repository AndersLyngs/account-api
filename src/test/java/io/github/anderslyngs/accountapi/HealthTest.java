package io.github.anderslyngs.accountapi;

import io.quarkus.test.junit.QuarkusTest;
import io.restassured.response.Response;
import org.junit.jupiter.api.Test;

import static io.github.anderslyngs.accountapi.ApiTestSupport.anonymous;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasItem;

@QuarkusTest
class HealthTest {

    /**
     * Verifies that the liveness check reports the application as up without requiring a login.
     */
    @Test
    void livenessIsUpWithoutLogin() {
        Response response = anonymous().get("/q/health/live");

        response.then()
                .statusCode(200)
                .body("status", equalTo("UP"));
    }

    /**
     * Verifies that the readiness check reports the application as up and includes the database connection.
     */
    @Test
    void readinessIsUpAndChecksTheDatabase() {
        Response response = anonymous().get("/q/health/ready");

        response.then()
                .statusCode(200)
                .body("status", equalTo("UP"))
                .body("checks.name", hasItem("Database connections health check"));
    }
}
