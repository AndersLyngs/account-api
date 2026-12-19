package io.github.anderslyngs.accountapi.error;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.List;

/**
 * The JSON body of every error the API returns, so clients can handle all
 * errors the same way.
 *
 * @param status     the HTTP status code
 * @param error      the HTTP reason phrase, such as "Not Found"
 * @param message    what went wrong, in words
 * @param violations the invalid fields, for validation errors; left out of the JSON when empty
 */
public record ErrorResponse(
        int status,
        String error,
        String message,
        @JsonInclude(JsonInclude.Include.NON_EMPTY) List<Violation> violations) {

    /**
     * One invalid field in a request.
     *
     * @param field   the name of the invalid field
     * @param message why the value is invalid
     */
    public record Violation(String field, String message) {
    }
}
