package com.ejemplo.practica1.api;
import com.ejemplo.practica1.repository.StoreRepo;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import static com.ejemplo.practica1.api.ApiModels.StoreResponse;

@RestController
public class StoreApiController {
    private final StoreRepo stores;
    public StoreApiController(StoreRepo stores) { this.stores = stores; }
    @GetMapping("/api/stores")
    public List<StoreResponse> list() {
        return stores.findAll().stream().map(s -> new StoreResponse(s.getId(), s.getName(),
                s.getLatitude(), s.getLongitude(), s.getAddress(), true)).toList();
    }
}
