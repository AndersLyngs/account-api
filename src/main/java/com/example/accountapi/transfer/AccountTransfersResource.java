package com.example.accountapi.transfer;

import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;

import java.util.List;
import java.util.UUID;

/**
 * REST endpoint for an account's transfer history, under
 * {@code /accounts/{accountId}/transfers}. It lives in the transfer package,
 * not next to the account endpoints, so the account package does not depend
 * on transfers.
 */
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
     * Lists every transfer into or out of an account, newest first:
     * {@code GET /accounts/{accountId}/transfers}.
     *
     * @param accountId the account id
     * @return the account's transfers
     * @throws com.example.accountapi.account.AccountNotFoundException if the account does not exist,
     *                                                                 which gives {@code 404 Not Found}
     */
    @GET
    public List<TransferResponse> list(@PathParam("accountId") UUID accountId) {
        return service.listTransfersForAccount(accountId).stream()
                .map(TransferResponse::from)
                .toList();
    }
}
