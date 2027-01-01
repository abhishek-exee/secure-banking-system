package com.abhishek.banking;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

class SecurityRulesTest {

    @Test
    void ownerRuleRejectsTransferFromAnotherAccount() {
        TransferService service = mock(TransferService.class);
        RateLimitService rateLimit = mock(RateLimitService.class);
        TransferController controller = new TransferController(service, rateLimit);
        HttpServletRequest httpRequest = mock(HttpServletRequest.class);
        when(httpRequest.getAttribute("accountId")).thenReturn("E");

        assertThrows(IllegalArgumentException.class,
                () -> controller.transfer(httpRequest, "owner-test-1",
                        new TransferController.TransferRequest("A", "B", 10_000)));

        verify(rateLimit, never()).checkAllowed(anyString());
        verify(service, never()).transferOnce(anyString(), anyString(), anyString(), anyLong());
    }

    @Test
    void sixthTransferInOneMinuteIsRejected() {
        StringRedisTemplate redis = mock(StringRedisTemplate.class);
        @SuppressWarnings("unchecked")
        ValueOperations<String, String> values = mock(ValueOperations.class);
        when(redis.opsForValue()).thenReturn(values);
        when(values.increment("rate:E")).thenReturn(6L);
        RateLimitService rateLimit = new RateLimitService(redis);

        assertThrows(IllegalArgumentException.class,
                () -> rateLimit.checkAllowed("E"));
    }
}
