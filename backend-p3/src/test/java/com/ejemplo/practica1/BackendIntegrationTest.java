package com.ejemplo.practica1;

import com.ejemplo.practica1.api.ApiModels.*;
import com.ejemplo.practica1.config.DemoSeed;
import com.ejemplo.practica1.model.Product;
import com.ejemplo.practica1.repository.*;
import com.ejemplo.practica1.service.OrderService;
import java.math.BigDecimal;
import java.util.*;
import java.util.concurrent.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.MockMvcPrint;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.ObjectMapper;
import static org.assertj.core.api.Assertions.*;
import static org.springframework.http.MediaType.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:p3-integration;DB_CLOSE_DELAY=-1",
        "spring.jpa.hibernate.ddl-auto=create-drop", "debug=false", "logging.level.root=INFO"})
@AutoConfigureMockMvc(print = MockMvcPrint.NONE)
class BackendIntegrationTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired ProductRepo products;
    @Autowired OrderRepo orders;
    @Autowired StoreRepo stores;
    @Autowired SeedMarkerRepo markers;
    @Autowired DemoSeed seed;
    @Autowired JdbcTemplate jdbc;
    @Autowired OrderService orderService;

    @DynamicPropertySource
    static void credentials(DynamicPropertyRegistry registry) { TestAccounts.configure(registry); }

    @BeforeEach void resetDemo() {
        jdbc.update("delete from cart_item");
        orders.deleteAll(); products.deleteAll(); stores.deleteAll(); markers.deleteAll();
        seed.run(null);
    }

    private Product first() { return products.findAll().get(0); }
    private String orderBody(UUID requestId, int quantity) {
        return "{\"requestId\":\"" + requestId + "\",\"items\":[{\"productId\":"
                + first().getId() + ",\"quantity\":" + quantity + "}]}";
    }
    private long createOrder(String body) throws Exception {
        var result = mvc.perform(post("/api/orders").with(httpBasic("user", TestAccounts.USER_PASSWORD))
                .contentType(APPLICATION_JSON).content(body)).andExpect(status().isCreated()).andReturn();
        return json.readTree(result.getResponse().getContentAsString()).get("orderId").asLong();
    }

    @Test void catalogueIsPublicJsonArrayWithoutRedirectOrSession() throws Exception {
        var r = mvc.perform(get("/api/products").accept(APPLICATION_JSON))
                .andExpect(status().isOk()).andExpect(content().contentTypeCompatibleWith(APPLICATION_JSON))
                .andExpect(header().doesNotExist("Location")).andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(5)).andExpect(jsonPath("$[0].id").isNumber())
                .andExpect(jsonPath("$[0].name").value("Aceite de oliva 1 L"))
                .andExpect(jsonPath("$[0].price").value(9.95))
                .andExpect(jsonPath("$[0].imageUrl").value("/images/aceite.png")).andReturn();
        assertThat(r.getRequest().getSession(false)).isNull();
    }
    @Test void searchAndEmptyResultUseJson() throws Exception {
        mvc.perform(get("/api/products").param("name", "CAFE")).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
        mvc.perform(get("/api/products").param("name", "sin-coincidencias"))
                .andExpect(status().isOk()).andExpect(content().json("[]"));
    }
    @Test void getProductAndMissingProduct() throws Exception {
        mvc.perform(get("/api/products/no-es-id")).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
        mvc.perform(get("/api/products/" + first().getId())).andExpect(status().isOk());
        mvc.perform(get("/api/products/999999")).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"));
    }
    @Test void unknownApiIsJson404() throws Exception {
        mvc.perform(get("/api/no-existe").accept(APPLICATION_JSON)).andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(APPLICATION_JSON));
    }
    @Test void identityRequiresCredentialsWithoutHtmlRedirect() throws Exception {
        mvc.perform(get("/api/auth/me")).andExpect(status().isUnauthorized())
                .andExpect(header().doesNotExist("Location"))
                .andExpect(content().contentTypeCompatibleWith(APPLICATION_JSON));
        mvc.perform(get("/api/auth/me").with(httpBasic("user", TestAccounts.USER_PASSWORD)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.username").value("user"))
                .andExpect(jsonPath("$.roles[0]").value("USER"))
                .andExpect(jsonPath("$.password").doesNotExist());
    }
    @Test void invalidCredentialsAre401Json() throws Exception {
        mvc.perform(get("/api/auth/me").with(httpBasic("user", UUID.randomUUID().toString())))
                .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.code").value("UNAUTHENTICATED"));
    }
    @Test void anonymousCannotCreateOrDeleteProducts() throws Exception {
        mvc.perform(post("/api/products").contentType(APPLICATION_JSON)
                .content("{\"name\":\"x\",\"price\":1}")).andExpect(status().isUnauthorized());
        mvc.perform(delete("/api/products/" + first().getId())).andExpect(status().isUnauthorized());
        assertThat(products.count()).isEqualTo(5);
    }
    @Test void ordinaryUserCannotManageProducts() throws Exception {
        mvc.perform(post("/api/products").with(httpBasic("user", TestAccounts.USER_PASSWORD))
                .contentType(APPLICATION_JSON).content("{\"name\":\"x\",\"price\":1}"))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value("FORBIDDEN"));
        mvc.perform(delete("/api/products/" + first().getId())
                .with(httpBasic("user", TestAccounts.USER_PASSWORD))).andExpect(status().isForbidden());
    }
    @Test void adminCreatesAndDeletesPersistentProduct() throws Exception {
        var r = mvc.perform(post("/api/products").with(httpBasic("admin", TestAccounts.ADMIN_PASSWORD))
                .contentType(APPLICATION_JSON).content("{\"name\":\"Prueba admin\",\"price\":3.25}"))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.id").isNumber()).andReturn();
        long id = json.readTree(r.getResponse().getContentAsString()).get("id").asLong();
        assertThat(products.findById(id)).isPresent();
        mvc.perform(get(r.getResponse().getHeader("Location"))).andExpect(status().isOk());
        mvc.perform(delete("/api/products/" + id).with(httpBasic("admin", TestAccounts.ADMIN_PASSWORD)))
                .andExpect(status().isNoContent()).andExpect(content().string(""));
        assertThat(products.findById(id)).isEmpty();
    }
    @Test void invalidProductFieldsAre400() throws Exception {
        for (String body : List.of("{\"name\":\" \",\"price\":1}", "{\"name\":\"x\",\"price\":-1}",
                "{\"name\":\"x\",\"price\":1.001}", "{\"name\":\"x\"}",
                "{\"name\":\"x\",\"price\":1,\"imageUrl\":\"http://no-se-admite\"}")) {
            mvc.perform(post("/api/products").with(httpBasic("admin", TestAccounts.ADMIN_PASSWORD))
                    .contentType(APPLICATION_JSON).content(body)).andExpect(status().isBadRequest());
        }
        assertThat(products.count()).isEqualTo(5);
    }
    @Test void malformedJsonIs400AndWrongMediaIs415() throws Exception {
        mvc.perform(post("/api/products").with(httpBasic("admin", TestAccounts.ADMIN_PASSWORD))
                .contentType(APPLICATION_JSON).content("{malformado")).andExpect(status().isBadRequest());
        mvc.perform(post("/api/products").with(httpBasic("admin", TestAccounts.ADMIN_PASSWORD))
                .contentType(TEXT_PLAIN).content("texto")).andExpect(status().isUnsupportedMediaType());
    }
    @Test void deleteMissingIs404() throws Exception {
        mvc.perform(delete("/api/products/999999").with(httpBasic("admin", TestAccounts.ADMIN_PASSWORD)))
                .andExpect(status().isNotFound());
    }
    @Test void storesComeFromDatabaseAndAreDeclaredDemonstration() throws Exception {
        mvc.perform(get("/api/stores")).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3)).andExpect(jsonPath("$[0].latitude").isNumber())
                .andExpect(jsonPath("$[0].longitude").isNumber()).andExpect(jsonPath("$[0].demonstration").value(true));
    }
    @Test void seedDoesNotResurrectDeletedCatalogue() {
        products.deleteAll(); seed.run(null);
        assertThat(products.count()).isZero();
    }
    @Test void checkoutRequiresAuthentication() throws Exception {
        mvc.perform(post("/api/orders").contentType(APPLICATION_JSON).content(orderBody(UUID.randomUUID(), 1)))
                .andExpect(status().isUnauthorized());
        assertThat(orders.count()).isZero();
    }
    @Test void orderUsesCurrentServerPriceAndIsQueryable() throws Exception {
        Product p = first(); p.setPrice(7.35); products.save(p);
        long id = createOrder(orderBody(UUID.randomUUID(), 2));
        mvc.perform(get("/api/orders/" + id).with(httpBasic("user", TestAccounts.USER_PASSWORD)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.total").value(14.70))
                .andExpect(jsonPath("$.items[0].unitPrice").value(7.35));
        assertThat(orders.count()).isEqualTo(1);
    }
    @Test void ordersRemainHistoricalAfterProductDeletion() throws Exception {
        long productId = first().getId();
        long orderId = createOrder(orderBody(UUID.randomUUID(), 1));
        mvc.perform(delete("/api/products/" + productId).with(httpBasic("admin", TestAccounts.ADMIN_PASSWORD)))
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/orders/" + orderId).with(httpBasic("user", TestAccounts.USER_PASSWORD)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.items[0].name").value("Aceite de oliva 1 L"))
                .andExpect(jsonPath("$.total").value(9.95));
    }
    @Test void anotherUserCannotReadAnOrderButAdminCan() throws Exception {
        String body = orderBody(UUID.randomUUID(), 1);
        var r = mvc.perform(post("/api/orders").with(httpBasic("admin", TestAccounts.ADMIN_PASSWORD))
                .contentType(APPLICATION_JSON).content(body)).andExpect(status().isCreated()).andReturn();
        long id = json.readTree(r.getResponse().getContentAsString()).get("orderId").asLong();
        mvc.perform(get("/api/orders/" + id).with(httpBasic("user", TestAccounts.USER_PASSWORD)))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/orders/" + id).with(httpBasic("admin", TestAccounts.ADMIN_PASSWORD)))
                .andExpect(status().isOk());
    }
    @Test void idempotentReplayReturnsSameOrderAndCanRecoverByRequest() throws Exception {
        UUID key = UUID.randomUUID(); String body = orderBody(key, 1); long id = createOrder(body);
        mvc.perform(post("/api/orders").with(httpBasic("user", TestAccounts.USER_PASSWORD))
                .contentType(APPLICATION_JSON).content(body)).andExpect(status().isOk())
                .andExpect(jsonPath("$.orderId").value(id));
        mvc.perform(get("/api/orders/by-request/" + key).with(httpBasic("user", TestAccounts.USER_PASSWORD)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.orderId").value(id));
        assertThat(orders.count()).isEqualTo(1);
    }
    @Test void reusingKeyWithDifferentItemsIs409() throws Exception {
        UUID key = UUID.randomUUID(); createOrder(orderBody(key, 1));
        mvc.perform(post("/api/orders").with(httpBasic("user", TestAccounts.USER_PASSWORD))
                .contentType(APPLICATION_JSON).content(orderBody(key, 2))).andExpect(status().isConflict());
        assertThat(orders.count()).isEqualTo(1);
    }
    @Test void invalidOrdersDoNotPersistAnything() throws Exception {
        for (String body : List.of("{\"requestId\":\"" + UUID.randomUUID() + "\",\"items\":[]}",
                orderBody(UUID.randomUUID(), 0), orderBody(UUID.randomUUID(), 100),
                "{\"requestId\":\"" + UUID.randomUUID() + "\",\"items\":[null]}")) {
            mvc.perform(post("/api/orders").with(httpBasic("user", TestAccounts.USER_PASSWORD))
                    .contentType(APPLICATION_JSON).content(body)).andExpect(status().isBadRequest());
        }
        assertThat(orders.count()).isZero();
    }
    @Test void missingProductRollsBackWholeOrder() throws Exception {
        String body = "{\"requestId\":\"" + UUID.randomUUID() + "\",\"items\":[{\"productId\":" + first().getId()
                + ",\"quantity\":1},{\"productId\":999999,\"quantity\":1}]}";
        mvc.perform(post("/api/orders").with(httpBasic("user", TestAccounts.USER_PASSWORD))
                .contentType(APPLICATION_JSON).content(body)).andExpect(status().isNotFound());
        assertThat(orders.count()).isZero();
    }
    @Test void concurrentRetriesCreateExactlyOneOrder() throws Exception {
        var input = new OrderInput(UUID.randomUUID(), List.of(new OrderItemInput(first().getId(), 2)));
        var start = new CountDownLatch(1);
        var pool = Executors.newFixedThreadPool(4);
        try {
            List<Future<Long>> results = new ArrayList<>();
            for (int i = 0; i < 4; i++) results.add(pool.submit(() -> {
                start.await(); return orderService.create("user", input).order().orderId();
            }));
            start.countDown();
            Set<Long> ids = new HashSet<>();
            for (var result : results) ids.add(result.get(10, TimeUnit.SECONDS));
            assertThat(ids).hasSize(1); assertThat(orders.count()).isEqualTo(1);
        } finally { pool.shutdownNow(); }
    }
    @Test void webPagesRemainHtmlAndAdminIsProtected() throws Exception {
        for (String route : List.of("/", "/products", "/products/search?name=cafe", "/cart", "/login"))
            mvc.perform(get(route)).andExpect(status().isOk()).andExpect(content().contentTypeCompatibleWith(TEXT_HTML));
        mvc.perform(get("/admin")).andExpect(status().is3xxRedirection());
        mvc.perform(get("/admin").with(user("user").roles("USER"))).andExpect(status().isForbidden());
        mvc.perform(get("/admin").with(user("admin").roles("ADMIN"))).andExpect(status().isOk());
    }
    @Test void webLoginAndCsrfStillWork() throws Exception {
        mvc.perform(formLogin("/login").user("admin").password(TestAccounts.ADMIN_PASSWORD))
                .andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/products"));
        mvc.perform(post("/products/add").with(user("admin").roles("ADMIN"))
                .param("name", "Desde web").param("price", "4.20")).andExpect(status().isForbidden());
        mvc.perform(post("/products/add").with(user("admin").roles("ADMIN")).with(csrf())
                .param("name", "Desde web").param("price", "4.20"))
                .andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/admin"));
        mvc.perform(get("/api/products").param("name", "Desde web"))
                .andExpect(jsonPath("$.length()").value(1)).andExpect(jsonPath("$[0].price").value(4.20));
    }
    @Test void anonymousWebCartKeepsSessionAndSupportsRemove() throws Exception {
        var r = mvc.perform(post("/cart/add/" + first().getId()).with(csrf()).param("quantity", "2"))
                .andExpect(status().is3xxRedirection()).andReturn();
        MockHttpSession session = (MockHttpSession) r.getRequest().getSession(false);
        mvc.perform(get("/cart").session(session)).andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Aceite de oliva")));
        mvc.perform(post("/cart/remove/" + first().getId()).session(session).with(csrf()))
                .andExpect(status().is3xxRedirection());
        mvc.perform(get("/cart").session(session))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("El carrito está vacío")));
    }
    @Test void authenticatedWebCartPersistsAcrossSessions() throws Exception {
        mvc.perform(post("/cart/add/" + first().getId()).with(user("user").roles("USER")).with(csrf()))
                .andExpect(status().is3xxRedirection());
        assertThat(jdbc.queryForObject("select count(*) from cart_item", Integer.class)).isEqualTo(1);
        mvc.perform(get("/cart").with(user("user").roles("USER")).session(new MockHttpSession()))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Aceite de oliva")));
    }
}
