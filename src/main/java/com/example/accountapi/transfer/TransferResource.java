package com.example.accountapi.transfer;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;

/**
 * REST endpoint for transfers, under {@code /transfers}. Translates between
 * HTTP and {@link TransferService}.
 */
@Path("/transfers")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class TransferResource {

    private final TransferService service;

    /**
     * Creates the resource.
     *
     * @param service the transfer business logic
     */
    public TransferResource(TransferService service) {
        this.service = service;
    }

    /**
     * Moves money between two accounts: {@code POST /transfers}.
     * <p>
     * Errors: {@code 400} for an invalid request or the same account on both sides,
     * {@code 404} if an account does not exist, and {@code 409} if the source
     * account has insufficient funds.
     *
     * @param request the transfer details; validated, giving {@code 400 Bad Request} if invalid
     * @return the completed transfer
     */
    @POST
    public Transfer transfer(@Valid @NotNull TransferRequest request) {
        return service.transfer(request.fromAccountId(), request.toAccountId(), request.amount());
    }
}
