package com.cts.hams.medical.config;

import com.cts.hams.security.GatewayHmacSigner;
import feign.RequestInterceptor;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/**
 * Forwards both the gateway-signed identity envelope and the original JWT
 * Authorization header on outgoing Feign calls. Downstream services that
 * use HeaderAuthFilter accept the signed envelope; hams-auth itself accepts
 * the Authorization header.
 */
@Configuration
public class FeignConfig {

    @Bean
    public RequestInterceptor identityHeaderForwarder() {
        return template -> {
            ServletRequestAttributes attrs =
                    (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
            if (attrs == null) return;
            HttpServletRequest req = attrs.getRequest();
            forward(req, template, GatewayHmacSigner.HEADER_USER_ID);
            forward(req, template, GatewayHmacSigner.HEADER_ROLE);
            forward(req, template, GatewayHmacSigner.HEADER_EMAIL);
            forward(req, template, GatewayHmacSigner.HEADER_TIMESTAMP);
            forward(req, template, GatewayHmacSigner.HEADER_SIGNATURE);
            forward(req, template, HttpHeaders.AUTHORIZATION);
        };
    }

    private void forward(HttpServletRequest req, feign.RequestTemplate template, String name) {
        String v = req.getHeader(name);
        if (v != null) template.header(name, v);
    }
}
