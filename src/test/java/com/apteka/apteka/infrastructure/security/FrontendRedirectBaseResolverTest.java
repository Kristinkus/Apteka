package com.apteka.apteka.infrastructure.security;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;

class FrontendRedirectBaseResolverTest {

    @Test
    void usesConfiguredWhenSpringPort8082() {
        var req = new MockHttpServletRequest();
        req.setScheme("http");
        req.setServerName("localhost");
        req.setServerPort(8082);
        req.setRequestURI("/login/oauth2/code/google");
        assertThat(FrontendRedirectBaseResolver.resolve(req, "http://localhost:5173"))
                .isEqualTo("http://localhost:5173");
    }

    @Test
    void usesRequestOriginWhenVitePort() {
        var req = new MockHttpServletRequest();
        req.setScheme("http");
        req.setServerName("localhost");
        req.setServerPort(5173);
        req.setRequestURI("/login/oauth2/code/google");
        assertThat(FrontendRedirectBaseResolver.resolve(req, "http://localhost:80"))
                .isEqualTo("http://localhost:5173");
    }
}
