package com.example.accountapi.transfer;

import io.quarkus.logging.Log;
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
import java.util.UUID;

/**
 * REST endpoints for transfers, under {@code /transfers}. Translates between
 * HTTP and {@link TransferService}. Requires a logged-in user.
 */
@Authenticated
@Tag(name = "Transfers")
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
     * Moves money from one of the logged-in user's accounts to any account:
     * {@code POST /transfers}.
     * <p>
     * Errors: {@code 400} for an invalid request or the same account on both sides,
     * {@code 404} if an account does not exist or the source account belongs to
     * someone else, and {@code 409} if the source account has insufficient funds.
     *
     * @param request  the transfer details; validated, giving {@code 400 Bad Request} if invalid
     * @param uriInfo  the request URI, used to build the {@code Location} header
     * @param security the logged-in user
     * @return {@code 201 Created} with the recorded transfer and its URL in the {@code Location} header
     */
    @POST
    @Operation(summary = "Transfer money from one of your accounts to any account",
            description = "Returns 201 with the recorded transfer. 400 for invalid input or the same account "
                    + "on both sides, 404 if an account does not exist or the source account is not yours, "
                    + "409 if the source account has insufficient funds.")
    public Response transfer(@Valid @NotNull TransferRequest request, @Context UriInfo uriInfo,
                             @Context SecurityContext security) {
        String user = security.getUserPrincipal().getName();
        Transfer transfer = service.transfer(user, request.fromAccountId(), request.toAccountId(), request.amount());
        // Logged here, after the service's transaction has committed, so the log
        // never reports a transfer that was rolled back.
        Log.infof("Transfer %s by %s: %s from account %s to account %s", transfer.getId(), user,
                transfer.getAmount().toPlainString(), transfer.getFromAccountId(), transfer.getToAccountId());
        URI location = uriInfo.getAbsolutePathBuilder().path(transfer.getId().toString()).build();
        return Response.created(location).entity(TransferResponse.from(transfer)).build();
    }

    /**
     * Gets one transfer: {@code GET /transfers/{id}}.
     *
     * @param id       the transfer id
     * @param security the logged-in user
     * @return the transfer
     * @throws TransferNotFoundException if no transfer has that id or the user owns neither of its
     *                                   accounts, which gives {@code 404 Not Found}
     */
    @GET
    @Path("/{id}")
    @Operation(summary = "Get a transfer into or out of one of your accounts",
            description = "404 if the transfer does not exist or involves none of your accounts.")
    public TransferResponse get(@PathParam("id") UUID id, @Context SecurityContext security) {
        return TransferResponse.from(service.getTransfer(id, security.getUserPrincipal().getName()));
    }
}
