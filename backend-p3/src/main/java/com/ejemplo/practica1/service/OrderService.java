package com.ejemplo.practica1.service;
import com.ejemplo.practica1.api.ApiException;
import java.util.HashSet;
import java.util.concurrent.locks.ReentrantLock;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import static com.ejemplo.practica1.api.ApiModels.OrderInput;

@Service
public class OrderService {
    private final OrderTransactions transactions;
    private final ReentrantLock[] locks = new ReentrantLock[64];
    public OrderService(OrderTransactions transactions) {
        this.transactions = transactions;
        for (int i = 0; i < locks.length; i++) locks[i] = new ReentrantLock();
    }
    public OrderTransactions.Creation create(String owner, OrderInput input) {
        var ids = new HashSet<Long>();
        for (var item : input.items())
            if (!ids.add(item.productId())) throw ApiException.invalid("No repitas un producto en el pedido");
        String fingerprint = input.items().stream().sorted(java.util.Comparator.comparing(i -> i.productId()))
                .map(i -> i.productId() + ":" + i.quantity()).collect(Collectors.joining(","));
        var lock = locks[Math.floorMod(owner.hashCode(), locks.length)];
        // El commit del bean transaccional termina ANTES de liberar el lock.
        // La restricción UNIQUE también protege la persistencia; el alcance de despliegue es una JVM/H2 local.
        lock.lock();
        try { return transactions.create(owner, input, fingerprint); }
        finally { lock.unlock(); }
    }
}
