package com.hims.interop.sandbox;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Background sandbox dispatcher (enabled only when ihms.sandbox.auto-dispatch=true):
 * periodically completes queued ABDM requests and marks queued SMS / WhatsApp messages
 * as SENT -> DELIVERED so all async notification &amp; interop flows finish automatically
 * in dev/demo environments without external credentials.
 */
@Component
@ConditionalOnProperty(name = "ihms.sandbox.auto-dispatch", havingValue = "true")
public class SandboxAutoDispatchJob {

    private static final Logger log = LoggerFactory.getLogger(SandboxAutoDispatchJob.class);

    private final SandboxGatewayService sandboxService;

    public SandboxAutoDispatchJob(SandboxGatewayService sandboxService) {
        this.sandboxService = sandboxService;
    }

    @Scheduled(fixedDelayString = "${ihms.sandbox.dispatch-interval-ms:15000}", initialDelay = 10000)
    public void run() {
        try {
            sandboxService.dispatchPendingQueues();
        } catch (Exception ex) {
            log.debug("Sandbox auto-dispatch skipped cycle: {}", ex.getMessage());
        }
    }
}
