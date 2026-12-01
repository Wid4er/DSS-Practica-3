package com.ejemplo.practica1.api;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public final class ApiModels {
    private ApiModels() { }
    public record ProductResponse(Long id, String name, BigDecimal price, String imageUrl) { }
    public record ProductInput(
            @NotBlank @Size(max = 120) String name,
            @NotNull @DecimalMin("0.01") @Digits(integer = 8, fraction = 2) BigDecimal price,
            @Size(max = 2048) @Pattern(regexp = "^(/images/[A-Za-z0-9._-]+\\.png|https://[^\\s]+)?$") String imageUrl) { }
    public record StoreResponse(Long id, String name, double latitude, double longitude,
                                String address, boolean demonstration) { }
    public record IdentityResponse(String username, List<String> roles) { }
    public record OrderItemInput(@NotNull @Positive Long productId, @Min(1) @Max(99) int quantity) { }
    public record OrderInput(@NotNull UUID requestId,
                             @NotEmpty @Size(max = 100) List<@NotNull @Valid OrderItemInput> items) { }
    public record OrderLineResponse(Long productId, String name, BigDecimal unitPrice,
                                    int quantity, BigDecimal subtotal) { }
    public record OrderResponse(Long orderId, String requestId, String status, String createdAt,
                                BigDecimal total, List<OrderLineResponse> items) { }
    public record ApiError(String code, String message) { }
}
