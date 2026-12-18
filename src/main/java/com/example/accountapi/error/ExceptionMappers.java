package com.example.accountapi.error;

import com.example.accountapi.account.AccountNotFoundException;
import com.example.accountapi.account.InsufficientFundsException;
import com.example.accountapi.transfer.InvalidTransferException;
import com.example.accountapi.transfer.TransferNotFoundException;
import io.quarkus.logging.Log;
import io.quarkus.security.AuthenticationFailedException;
import io.quarkus.security.UnauthorizedException;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Path;
import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.HttpHeaders;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.Response.Status;
import jakarta.ws.rs.core.Response.StatusType;
import org.jboss.resteasy.reactive.server.ServerExceptionMapper;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.DatabindException;
import tools.jackson.databind.exc.MismatchedInputException;

import java.util.Comparator;
import java.util.List;

/**
 * Turns exceptions into HTTP responses with an {@link ErrorResponse} body.
 * Domain code throws domain exceptions and never deals with HTTP status codes.
 */
public class ExceptionMappers {

    /**
     * Maps an unknown account to {@code 404 Not Found}.
     *
     * @param e the exception
     * @return the error response
     */
    @ServerExceptionMapper
    public Response accountNotFound(AccountNotFoundException e) {
        return error(Status.NOT_FOUND, e.getMessage(), List.of());
    }

    /**
     * Maps an unknown transfer to {@code 404 Not Found}.
     *
     * @param e the exception
     * @return the error response
     */
    @ServerExceptionMapper
    public Response transferNotFound(TransferNotFoundException e) {
        return error(Status.NOT_FOUND, e.getMessage(), List.of());
    }

    /**
     * Maps a request without valid credentials to {@code 401 Unauthorized}, with
     * the {@code WWW-Authenticate} header that tells the client to log in with
     * HTTP Basic authentication.
     *
     * @param e the exception: missing credentials ({@link UnauthorizedException})
     *          or wrong ones ({@link AuthenticationFailedException})
     * @return the error response
     */
    @ServerExceptionMapper({UnauthorizedException.class, AuthenticationFailedException.class})
    public Response unauthorized(RuntimeException e) {
        return Response.fromResponse(error(Status.UNAUTHORIZED, "Valid credentials are required", List.of()))
                .header(HttpHeaders.WWW_AUTHENTICATE, "Basic realm=\"account-api\"")
                .build();
    }

    /**
     * Maps a withdrawal larger than the balance to {@code 409 Conflict}: the request
     * is well-formed but conflicts with the account's current state.
     *
     * @param e the exception
     * @return the error response
     */
    @ServerExceptionMapper
    public Response insufficientFunds(InsufficientFundsException e) {
        return error(Status.CONFLICT, e.getMessage(), List.of());
    }

    /**
     * Maps a transfer that breaks a business rule to {@code 400 Bad Request}.
     *
     * @param e the exception
     * @return the error response
     */
    @ServerExceptionMapper
    public Response invalidTransfer(InvalidTransferException e) {
        return error(Status.BAD_REQUEST, e.getMessage(), List.of());
    }

    /**
     * Maps failed Bean Validation to {@code 400 Bad Request}, listing each invalid field.
     *
     * @param e the exception
     * @return the error response
     */
    @ServerExceptionMapper
    public Response validationFailed(ConstraintViolationException e) {
        List<ErrorResponse.Violation> violations = e.getConstraintViolations().stream()
                .map(v -> new ErrorResponse.Violation(fieldName(v), v.getMessage()))
                .sorted(Comparator.comparing(ErrorResponse.Violation::field))
                .toList();
        return error(Status.BAD_REQUEST, "Request is invalid", violations);
    }

    /**
     * Maps a JSON value of the wrong type, such as an account id that is not a UUID,
     * to {@code 400 Bad Request} naming the field. Replaces Quarkus' built-in mapper
     * for this exception, which uses a different body.
     *
     * @param e the exception
     * @return the error response
     */
    @ServerExceptionMapper
    public Response mismatchedInput(MismatchedInputException e) {
        return unreadableJson(e);
    }

    /**
     * Keeps the status of errors raised by the framework, such as an unknown path,
     * but gives them the same body as other errors. Malformed JSON arrives here
     * wrapped in a {@code 400}, and gets a clearer message.
     *
     * @param e the exception
     * @return the error response
     */
    @ServerExceptionMapper
    public Response webApplicationException(WebApplicationException e) {
        if (e.getCause() instanceof JacksonException jackson) {
            return unreadableJson(jackson);
        }
        return error(e.getResponse().getStatusInfo(), e.getMessage(), List.of());
    }

    /**
     * Maps anything unexpected to {@code 500 Internal Server Error} without
     * exposing internal details to the client; the details go to the log.
     *
     * @param e the exception
     * @return the error response
     */
    @ServerExceptionMapper
    public Response unexpected(Exception e) {
        Log.error("Unexpected error", e);
        return error(Status.INTERNAL_SERVER_ERROR, "An unexpected error occurred", List.of());
    }

    private static Response unreadableJson(JacksonException e) {
        if (e instanceof DatabindException && !e.getPath().isEmpty()) {
            String field = e.getPath().getLast().getPropertyName();
            List<ErrorResponse.Violation> violations = List.of(new ErrorResponse.Violation(field, "has an invalid value"));
            return error(Status.BAD_REQUEST, "Request is invalid", violations);
        }
        return error(Status.BAD_REQUEST, "Request body is not valid JSON", List.of());
    }

    private static Response error(StatusType status, String message, List<ErrorResponse.Violation> violations) {
        ErrorResponse body = new ErrorResponse(status.getStatusCode(), status.getReasonPhrase(), message, violations);
        return Response.status(status).entity(body).build();
    }

    /** The last part of a property path such as {@code transfer.request.amount}. */
    private static String fieldName(ConstraintViolation<?> violation) {
        String name = null;
        for (Path.Node node : violation.getPropertyPath()) {
            name = node.getName();
        }
        return name;
    }
}
