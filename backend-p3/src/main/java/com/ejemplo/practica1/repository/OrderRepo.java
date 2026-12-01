package com.ejemplo.practica1.repository;
import com.ejemplo.practica1.model.CustomerOrder;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
public interface OrderRepo extends JpaRepository<CustomerOrder, Long> {
    Optional<CustomerOrder> findByOwnerAndRequestId(String owner, String requestId);
}
