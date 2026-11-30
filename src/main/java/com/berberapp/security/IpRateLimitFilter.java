package com.berberapp.security;

import com.berberapp.config.RateLimitProperties;
import com.berberapp.service.RateLimitService;

public final class IpRateLimitFilter
        extends RateLimitFilter {

    public IpRateLimitFilter(
            RateLimitProperties properties,
            RateLimitService service,
            SecurityErrorWriter errors) {

        super(properties, service, errors, false);
    }
}