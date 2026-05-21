package com.cts.hams.as.config;

import com.cts.hams.security.GatewayHmacSigner;
import feign.RequestInterceptor;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/**
 * Forwards the gateway-signed identity headers verbatim on every outgoing
 * Feign call. Downstream services verify the HMAC themselves so we don't
 * need to re-sign here.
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
        };
    }

    private void forward(HttpServletRequest req, feign.RequestTemplate template, String name) {
        String v = req.getHeader(name);
        if (v != null) template.header(name, v);
    }
}
