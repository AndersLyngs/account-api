package com.example.accountapi.account;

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
import jakarta.ws.rs.core.UriInfo;

import java.net.URI;
import java.util.List;
import java.util.UUID;

/**
 * REST endpoints for accounts, under {@code /accounts}. Translates between
 * HTTP and {@link AccountService}.
 */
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
     * Creates an account: {@code POST /accounts}.
     *
     * @param request the new account's details; validated, giving {@code 400 Bad Request} if invalid
     * @param uriInfo the request URI, used to build the {@code Location} header
     * @return {@code 201 Created} with the account and its URL in the {@code Location} header
     */
    @POST
    public Response create(@Valid @NotNull CreateAccountRequest request, @Context UriInfo uriInfo) {
        Account account = service.createAccount(request.owner(), request.name(), request.initialBalance());
        URI location = uriInfo.getAbsolutePathBuilder().path(account.getId().toString()).build();
        return Response.created(location).entity(AccountResponse.from(account)).build();
    }

    /**
     * Lists all accounts: {@code GET /accounts}.
     *
     * @return the accounts, in no particular order
     */
    @GET
    public List<AccountResponse> list() {
        return service.listAccounts().stream()
                .map(AccountResponse::from)
                .toList();
    }

    /**
     * Gets one account: {@code GET /accounts/{id}}.
     *
     * @param id the account id
     * @return the account
     * @throws AccountNotFoundException if no account has that id, which gives {@code 404 Not Found}
     */
    @GET
    @Path("/{id}")
    public AccountResponse get(@PathParam("id") UUID id) {
        return AccountResponse.from(service.getAccount(id));
    }
}
