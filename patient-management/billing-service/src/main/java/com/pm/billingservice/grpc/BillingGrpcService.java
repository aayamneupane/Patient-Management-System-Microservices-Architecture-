package com.pm.billingservice.grpc;

import billing.BillingResponse;
import billing.BillingServiceGrpc.BillingServiceImplBase;
import io.grpc.stub.StreamObserver;
import net.devh.boot.grpc.server.service.GrpcService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

// gRPC server side: implements the BillingService defined in the .proto file (listens on port 9001).
// @GrpcService registers it with the grpc-spring-boot-starter server.
@GrpcService
public class BillingGrpcService extends BillingServiceImplBase {
    private static final Logger log = LoggerFactory.getLogger(BillingGrpcService.class);

    /* Creates a billing account using the provided request.
     *
     * @param billingRequest the details needed to create the billing account
     * @param responseObserver gRPC replies through this callback instead of a return value
     */
    @Override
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
