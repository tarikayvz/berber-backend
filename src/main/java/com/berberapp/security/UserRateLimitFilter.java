package com.berberapp.security;

import com.berberapp.config.RateLimitProperties;
import com.berberapp.service.RateLimitService;

public final class UserRateLimitFilter extends RateLimitFilter {
    public UserRateLimitFilter(RateLimitProperties properties, RateLimitService service, SecurityErrorWriter errors) {
        super(properties, service, errors, true);
    }
}
