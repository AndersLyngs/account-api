package com.example.accountapi.transfer;

import io.quarkus.security.Authenticated;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.SecurityContext;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

import java.util.List;
import java.util.UUID;

/**
 * REST endpoint for an account's transfer history, under
 * {@code /accounts/{accountId}/transfers}. It lives in the transfer package,
 * not next to the account endpoints, so the account package does not depend
 * on transfers. Requires a logged-in user who owns the account.
 */
@Authenticated
@Tag(name = "Transfers")
@Path("/accounts/{accountId}/transfers")
@Produces(MediaType.APPLICATION_JSON)
public class AccountTransfersResource {

    private final TransferService service;

    /**
     * Creates the resource.
     *
     * @param service the transfer business logic
     */
    public AccountTransfersResource(TransferService service) {
        this.service = service;
    }

    /**
     * Lists every transfer into or out of one of the logged-in user's accounts,
     * newest first: {@code GET /accounts/{accountId}/transfers}.
     *
     * @param accountId the account id
     * @param security  the logged-in user
     * @return the account's transfers
     * @throws com.example.accountapi.account.AccountNotFoundException if the account does not exist or
     *                                                                 belongs to someone else, which
     *                                                                 gives {@code 404 Not Found}
     */
    @GET
    @Operation(summary = "List the transfers into and out of one of your accounts, newest first",
            description = "404 if the account does not exist or belongs to another user.")
    public List<TransferResponse> list(@PathParam("accountId") UUID accountId, @Context SecurityContext security) {
        return service.listTransfersForAccount(accountId, security.getUserPrincipal().getName()).stream()
                .map(TransferResponse::from)
                .toList();
    }
}
