package io.github.anderslyngs.accountapi;

import io.quarkus.test.junit.QuarkusTest;
import io.restassured.response.Response;
import org.junit.jupiter.api.Test;

import static io.github.anderslyngs.accountapi.ApiTestSupport.anonymous;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasKey;
import static org.hamcrest.Matchers.notNullValue;

@QuarkusTest
class OpenApiTest {

    /**
     * Verifies that the OpenAPI document describes every endpoint and the Basic authentication scheme.
     */
    @Test
    void openApiDocumentDescribesEndpointsAndBasicAuth() {
        Response response = anonymous().queryParam("format", "json").get("/q/openapi");

        response.then()
                .statusCode(200)
                .body("info.title", equalTo("Account API"))
                .body("paths", hasKey("/accounts"))
                .body("paths", hasKey("/accounts/{id}"))
                .body("paths", hasKey("/accounts/{accountId}/transfers"))
                .body("paths", hasKey("/transfers"))
                .body("paths", hasKey("/transfers/{id}"))
                .body("paths.'/transfers'.post.summary", notNullValue())
                .body("components.securitySchemes.SecurityScheme.scheme", equalTo("basic"));
    }

    /**
     * Verifies that Swagger UI is served without requiring a login.
     */
    @Test
    void swaggerUiIsAvailableWithoutLogin() {
        Response response = anonymous().get("/q/swagger-ui/");

        response.then().statusCode(200);
    }
}
