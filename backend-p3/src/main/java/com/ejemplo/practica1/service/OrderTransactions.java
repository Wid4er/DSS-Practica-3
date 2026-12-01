package com.ejemplo.practica1.service;
import com.ejemplo.practica1.api.ApiException;
import com.ejemplo.practica1.model.CustomerOrder;
import com.ejemplo.practica1.repository.OrderRepo;
import com.ejemplo.practica1.repository.ProductRepo;
import java.math.BigDecimal;
import java.math.RoundingMode;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import static com.ejemplo.practica1.api.ApiModels.*;

@Service
public class OrderTransactions {
    public record Creation(OrderResponse order, boolean created) { }
    private final OrderRepo orders;
    private final ProductRepo products;
    public OrderTransactions(OrderRepo orders, ProductRepo products) { this.orders = orders; this.products = products; }

    @Transactional
    public Creation create(String owner, OrderInput input, String fingerprint) {
        var previous = orders.findByOwnerAndRequestId(owner, input.requestId().toString());
        if (previous.isPresent()) {
            if (!previous.get().getFingerprint().equals(fingerprint))
                throw new ApiException(HttpStatus.CONFLICT, "IDEMPOTENCY_CONFLICT", "Esta solicitud ya se usó con otros artículos");
            return new Creation(response(previous.get()), false);
        }
        CustomerOrder order = new CustomerOrder(owner, input.requestId().toString(), fingerprint);
        for (var item : input.items()) {
            var p = products.findById(item.productId()).orElseThrow(() -> ApiException.missing("Un producto ya no está disponible"));
            if (!Double.isFinite(p.getPrice()) || p.getPrice() <= 0)
                throw ApiException.invalid("Un producto tiene un precio inválido");
            BigDecimal price = BigDecimal.valueOf(p.getPrice()).setScale(2, RoundingMode.HALF_UP);
            order.addLine(p.getId(), p.getName(), price, item.quantity());
        }
        return new Creation(response(orders.saveAndFlush(order)), true);
    }

    @Transactional(readOnly = true)
    public OrderResponse get(Long id, String owner, boolean admin) {
        var order = orders.findById(id).orElseThrow(() -> ApiException.missing("Pedido inexistente"));
        if (!admin && !owner.equals(order.getOwner()))
            throw new ApiException(HttpStatus.FORBIDDEN, "FORBIDDEN", "Este pedido pertenece a otro usuario");
        return response(order);
    }

    @Transactional(readOnly = true)
    public OrderResponse byRequest(String requestId, String owner) {
        return orders.findByOwnerAndRequestId(owner, requestId).map(OrderTransactions::response)
                .orElseThrow(() -> ApiException.missing("No hay pedido confirmado para esta solicitud"));
    }

    private static OrderResponse response(CustomerOrder order) {
        return new OrderResponse(order.getId(), order.getRequestId(), "CONFIRMED",
                order.getCreatedAt().toString(), order.getTotal(), order.getItems().stream().map(i ->
                new OrderLineResponse(i.getProductId(), i.getName(), i.getUnitPrice(), i.getQuantity(),
                        i.getUnitPrice().multiply(BigDecimal.valueOf(i.getQuantity())))).toList());
    }
}
