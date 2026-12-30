package com.abhishek.banking;

import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class TransferController {
    private final TransferService service;

    public TransferController(TransferService service) {
        this.service = service;
    }

    public record TransferRequest(String fromId, String toId, long amountPaise) {}
    public record TransferResponse(String fromId, long fromBalancePaise,
                                   String toId, long toBalancePaise) {}
    public record AccountResponse(String accountId, long balancePaise) {}

    @PostMapping("/transfers")
    public TransferResponse transfer(@RequestHeader("Idempotency-Key") String idempotencyKey,
            @RequestBody TransferRequest request) {
        service.transferOnce(idempotencyKey, request.fromId(), request.toId(), request.amountPaise());
        return new TransferResponse(
                request.fromId(), service.find(request.fromId()).balancePaise(),
                request.toId(), service.find(request.toId()).balancePaise());
    }

    @GetMapping("/accounts/{accountId}")
    public AccountResponse account(@PathVariable String accountId) {
        Account account = service.find(accountId);
        return new AccountResponse(account.id(), account.balancePaise());
    }

    @GetMapping("/accounts/{accountId}/history")
    public List<LedgerEntry> history(@PathVariable String accountId) {
        return service.history(accountId);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Map<String, String> handleBadRequest(IllegalArgumentException e) {
        return Map.of("error", e.getMessage());
    }
}
