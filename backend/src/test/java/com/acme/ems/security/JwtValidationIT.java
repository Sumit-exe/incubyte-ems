package com.acme.ems.security;

import com.acme.ems.support.ApiTest;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.PlainJWT;
import com.nimbusds.jwt.SignedJWT;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.function.UnaryOperator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.MediaType;

/** Builds tokens by hand, each valid except for one thing. */
class JwtValidationIT extends ApiTest {

    private static final String SECRET = "test-only-secret-test-only-secret";

    private String adminId;

    @BeforeEach
    void findAdmin() {
        adminId = database.sql("SELECT id FROM user_account WHERE role = 'ADMIN'")
                .mapValue(Long.class).one().block().toString();
    }

    @ParameterizedTest
    @ValueSource(strings = {"/api/employees", "/api/employees/1/salaries", "/api/insights/summary",
        "/api/reference", "/api/users", "/api/unknown"})
    void refusesRequestsWithoutAToken(String path) {
        web.get().uri(path).exchange()
                .expectStatus().isUnauthorized()
                .expectHeader().contentType(MediaType.APPLICATION_PROBLEM_JSON)
                .expectBody().jsonPath("$.detail").isEqualTo("Sign in to continue.");
    }

    @Test
    void acceptsAWellFormedToken() throws Exception {
        get(signed(SECRET, claims -> claims), "/api/employees").expectStatus().isOk();
    }

    @Test
    void refusesATokenSignedWithAnotherKey() throws Exception {
        assertRefused(signed("another-secret-another-secret-123", claims -> claims));
    }

    @Test
    void refusesAnUnsignedToken() {
        assertRefused(new PlainJWT(claims().build()).serialize());
    }

    @Test
    void refusesATokenThatWasAltered() throws Exception {
        String[] mine = signed(SECRET, claims -> claims.subject("999")).split("\\.");
        String[] admins = signed(SECRET, claims -> claims).split("\\.");

        assertRefused(mine[0] + "." + admins[1] + "." + mine[2]);
    }

    @Test
    void refusesAnExpiredToken() throws Exception {
        Date anHourAgo = Date.from(Instant.now().minus(Duration.ofHours(1)));
        assertRefused(signed(SECRET, claims -> claims.expirationTime(anHourAgo)));
    }

    @Test
    void refusesATokenThatNeverExpires() throws Exception {
        assertRefused(signed(SECRET, claims -> claims.expirationTime(null)));
    }

    @Test
    void refusesATokenFromAnotherIssuer() throws Exception {
        assertRefused(signed(SECRET, claims -> claims.issuer("someone-else")));
    }

    @Test
    void refusesATokenMeantForAnotherService() throws Exception {
        assertRefused(signed(SECRET, claims -> claims.audience("another-api")));
    }

    @ParameterizedTest
    @ValueSource(strings = {"999999", "not-a-number"})
    void refusesATokenForNobody(String subject) throws Exception {
        assertRefused(signed(SECRET, claims -> claims.subject(subject)));
    }

    @Test
    void refusesATokenWithoutASubject() throws Exception {
        assertRefused(signed(SECRET, claims -> claims.subject(null)));
    }

    private void assertRefused(String token) {
        get(token, "/api/employees").expectStatus().isUnauthorized();
    }

    private String signed(String secret, UnaryOperator<JWTClaimsSet.Builder> change) throws Exception {
        SignedJWT token = new SignedJWT(new JWSHeader(JWSAlgorithm.HS256), change.apply(claims()).build());
        token.sign(new MACSigner(secret));
        return token.serialize();
    }

    private JWTClaimsSet.Builder claims() {
        Instant now = Instant.now();
        return new JWTClaimsSet.Builder()
                .issuer(TokenService.ISSUER)
                .audience(TokenService.AUDIENCE)
                .subject(adminId)
                .issueTime(Date.from(now))
                .expirationTime(Date.from(now.plus(Duration.ofHours(1))));
    }
}
