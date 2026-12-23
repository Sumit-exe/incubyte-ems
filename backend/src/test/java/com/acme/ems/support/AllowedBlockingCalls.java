package com.acme.ems.support;

import reactor.blockhound.BlockHound;
import reactor.blockhound.integration.BlockHoundIntegration;

/** Found by BlockHound through META-INF/services. */
public class AllowedBlockingCalls implements BlockHoundIntegration {

    /**
     * Signing in to PostgreSQL needs a random number. Linux reads it from /dev/urandom, which counts
     * as reading a file but never waits.
     */
    @Override
    public void applyTo(BlockHound.Builder builder) {
        builder.allowBlockingCallsInside("com.ongres.scram.common.ScramFunctions", "nonce");
    }
}
