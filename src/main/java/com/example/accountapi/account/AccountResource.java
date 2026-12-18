package com.example.accountapi.account;

import io.quarkus.security.Authenticated;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.SecurityContext;
import jakarta.ws.rs.core.UriInfo;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

import java.net.URI;
import java.util.List;
import java.util.UUID;

/**
 * REST endpoints for accounts, under {@code /accounts}. Translates between
 * HTTP and {@link AccountService}. Requires a logged-in user, and only ever
 * shows that user's own accounts.
 */
@Authenticated
@Tag(name = "Accounts")
@Path("/accounts")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class AccountResource {

    private final AccountService service;

    /**
     * Creates the resource.
     *
     * @param service the account business logic
     */
    public AccountResource(AccountService service) {
        this.service = service;
    }

    /**
     * Creates an account for the logged-in user: {@code POST /accounts}.
     *
     * @param request  the new account's details; validated, giving {@code 400 Bad Request} if invalid
     * @param uriInfo  the request URI, used to build the {@code Location} header
     * @param security the logged-in user
     * @return {@code 201 Created} with the account and its URL in the {@code Location} header
     */
    @POST
    @Operation(summary = "Create an account for the logged-in user",
            description = "Returns 201 with the account. 400 for invalid input.")
    public Response create(@Valid @NotNull CreateAccountRequest request, @Context UriInfo uriInfo,
                           @Context SecurityContext security) {
        Account account = service.createAccount(username(security), request.name(), request.initialBalance());
        URI location = uriInfo.getAbsolutePathBuilder().path(account.getId().toString()).build();
        return Response.created(location).entity(AccountResponse.from(account)).build();
    }

    /**
     * Lists the logged-in user's accounts: {@code GET /accounts}.
     *
     * @param security the logged-in user
     * @return the accounts, in no particular order
     */
    @GET
    @Operation(summary = "List the logged-in user's accounts")
    public List<AccountResponse> list(@Context SecurityContext security) {
        return service.listAccounts(username(security)).stream()
                .map(AccountResponse::from)
                .toList();
    }

    /**
     * Gets one account: {@code GET /accounts/{id}}.
     *
     * @param id       the account id
     * @param security the logged-in user
     * @return the account
     * @throws AccountNotFoundException if no account has that id or it belongs to someone else,
     *                                  which gives {@code 404 Not Found}
     */
    @GET
    @Path("/{id}")
    @Operation(summary = "Get one of the logged-in user's accounts",
            description = "404 if the account does not exist or belongs to another user.")
    public AccountResponse get(@PathParam("id") UUID id, @Context SecurityContext security) {
        return AccountResponse.from(service.getAccount(id, username(security)));
    }

    private static String username(SecurityContext security) {
        return security.getUserPrincipal().getName();
    }
}
