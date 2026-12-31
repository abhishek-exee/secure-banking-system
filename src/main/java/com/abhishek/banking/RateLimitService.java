package com.abhishek.banking;

import java.time.Duration;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

@Service
public class RateLimitService {

    private static final int MAX_TRANSFERS_PER_MINUTE = 5;

    private final StringRedisTemplate redis;

    public RateLimitService(StringRedisTemplate redis) {
        this.redis = redis;
    }

    public void checkAllowed(String accountId) {
        String key = "rate:" + accountId;
        Long count = redis.opsForValue().increment(key);
        if (count != null && count == 1) {
            redis.expire(key, Duration.ofMinutes(1));
        }
        if (count != null && count > MAX_TRANSFERS_PER_MINUTE) {
            throw new IllegalArgumentException("Too many transfers, wait 1 minute");
        }
    }
}
