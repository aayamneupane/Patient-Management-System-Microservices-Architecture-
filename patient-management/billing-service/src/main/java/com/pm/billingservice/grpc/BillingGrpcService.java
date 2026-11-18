package com.pm.billingservice.grpc;

import billing.BillingResponse;
import billing.BillingServiceGrpc.BillingServiceImplBase;
import io.grpc.stub.StreamObserver;
import net.devh.boot.grpc.server.service.GrpcService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@GrpcService
public class BillingGrpcService extends BillingServiceImplBase {
    private static final Logger log = LoggerFactory.getLogger(BillingGrpcService.class);

    @Override

    /* Creates a billing account using the provided request.
     *
     * @param billingRequest the details needed to create the billing account
     * @param responseObserver the observer used to return the response or report an error
     */
    public void createBillingAccount(billing.BillingRequest billingRequest,
     StreamObserver<billing.BillingResponse> responseObserver) {
        log.info("createBillingAccount request received {}", billingRequest.toString());

        // Business Logic :: to perform -> save to DB, perform billing calculations etc
        BillingResponse response = BillingResponse.newBuilder()
                .setAccountId("12345") // giving dummy data for now
                .setStatus("ACTIVE")
                .build();

        // Send the response to the client.
        responseObserver.onNext(response);

        // Signal that the RPC has completed successfully.
        responseObserver.onCompleted();

    }

}
