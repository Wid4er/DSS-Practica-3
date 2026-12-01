package com.ejemplo.practica1.api;
import com.ejemplo.practica1.service.OrderService;
import com.ejemplo.practica1.service.OrderTransactions;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import static com.ejemplo.practica1.api.ApiModels.*;

@RestController
@RequestMapping("/api/orders")
public class OrderApiController {
    private final OrderService service;
    private final OrderTransactions transactions;
    public OrderApiController(OrderService service, OrderTransactions transactions) {
        this.service = service; this.transactions = transactions;
    }
    @PostMapping
    public ResponseEntity<OrderResponse> create(@Valid @RequestBody OrderInput input, Authentication identity) {
        var result = service.create(identity.getName(), input);
        return ResponseEntity.status(result.created() ? 201 : 200)
                .location(URI.create("/api/orders/" + result.order().orderId())).body(result.order());
    }
    @GetMapping("/{id}")
    public OrderResponse get(@PathVariable Long id, Authentication identity) {
        return transactions.get(id, identity.getName(),
                identity.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN")));
    }
    @GetMapping("/by-request/{requestId}")
    public OrderResponse byRequest(@PathVariable UUID requestId, Authentication identity) {
        return transactions.byRequest(requestId.toString(), identity.getName());
    }
}
