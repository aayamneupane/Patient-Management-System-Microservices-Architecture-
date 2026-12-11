package com.pm.patientservice.grpc;

import billing.BillingRequest;
import billing.BillingResponse;
import billing.BillingServiceGrpc;
import com.pm.patientservice.exception.BillingServiceUnavailableException;
import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import io.grpc.StatusRuntimeException;
import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.concurrent.TimeUnit;

// gRPC client used by the Patient Service to call the Billing Service.
@Service
public class BillingServiceGrpcClient {

    private static final Logger log = LoggerFactory.getLogger(BillingServiceGrpcClient.class);

    private final ManagedChannel channel;
    private final BillingServiceGrpc.BillingServiceBlockingStub blockingStub;
    private final long deadlineSeconds;

    // Defaults let the service run locally; docker-compose overrides them with
    // BILLING_SERVICE_ADDRESS / BILLING_SERVICE_GRPC_PORT environment variables.
    public BillingServiceGrpcClient(
            @Value("${billing.service.address:localhost}") String serverAddress,
            @Value("${billing.service.grpc.port:9001}") int serverPort,
            @Value("${billing.service.grpc.deadline-seconds:5}") long deadlineSeconds) {

        log.info("Connecting to Billing Service GRPC service at {}:{}", serverAddress, serverPort);

        // usePlaintext(): no TLS between internal services (fine for local learning setup).
        this.channel = ManagedChannelBuilder.forAddress(serverAddress, serverPort).usePlaintext().build();
        this.blockingStub = BillingServiceGrpc.newBlockingStub(channel);
        this.deadlineSeconds = deadlineSeconds;
    }

    public BillingResponse createBillingAccount(String patientId, String name, String email) {
        // Build the generated request object from the patient data.
        BillingRequest request = BillingRequest.newBuilder()
                .setPatientId(patientId)
                .setName(name)
                .setEmail(email)
                .build();

        try {
            // A deadline stops the patient request hanging forever if billing is down/misconfigured.
            BillingResponse response = blockingStub
                    .withDeadlineAfter(deadlineSeconds, TimeUnit.SECONDS)
                    .createBillingAccount(request);
            log.info("Received response from billing service via GRPC: {}", response);
            return response;
        } catch (StatusRuntimeException e) {
            log.error("Billing service GRPC call failed for patient {}: status={}, description={}",
                    patientId, e.getStatus().getCode(), e.getStatus().getDescription());
            throw new BillingServiceUnavailableException(
                    "Billing service call failed: " + e.getStatus().getCode(), e);
        }
    }

    @PreDestroy
    void shutdown() throws InterruptedException {
        channel.shutdown().awaitTermination(5, TimeUnit.SECONDS);
    }
}
