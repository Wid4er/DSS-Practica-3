package es.ugr.dss.dssshop;
import com.google.gson.Gson;
import es.ugr.dss.dssshop.api.ApiClient;
import es.ugr.dss.dssshop.model.ApiModels.OrderInput;
import es.ugr.dss.dssshop.model.ApiModels.OrderItem;
import es.ugr.dss.dssshop.repository.SessionManager;
import java.math.BigDecimal;
import java.util.Collections;
import okhttp3.mockwebserver.*;
import org.junit.*;
import static org.junit.Assert.*;

public class ApiContractTest {
    private MockWebServer server;
    private ApiClient api;
    @Before public void before() throws Exception { server=new MockWebServer(); server.start(); api=new ApiClient(new SessionManager(),server.url("/").toString(),Runnable::run); }
    @After public void after() throws Exception { server.shutdown(); }
    @Test public void productArrayDeserializesWithDecimalPrice() throws Exception {
        server.enqueue(new MockResponse().setHeader("Content-Type","application/json").setBody("[{\"id\":1,\"name\":\"Cafe\",\"price\":3.40,\"imageUrl\":null}]"));
        var response=api.products().getProducts().execute();
        assertEquals(new BigDecimal("3.40"),response.body().get(0).getPrice());
        var request=server.takeRequest(); assertEquals("/api/products",request.getPath()); assertEquals("application/json",request.getHeader("Accept"));
    }
    @Test public void html200IsRejectedAsInvalidApi() throws Exception {
        server.enqueue(new MockResponse().setHeader("Content-Type","text/html").setBody("<html>login</html>"));
        assertThrows(java.net.ProtocolException.class,()->api.products().getProducts().execute());
    }
    @Test public void http403IsAResponseRatherThanNetworkException() throws Exception {
        server.enqueue(new MockResponse().setResponseCode(403).setHeader("Content-Type","application/json").setBody("{\"code\":\"FORBIDDEN\"}"));
        assertEquals(403,api.products().getProducts().execute().code());
    }
    @Test public void orderRequestDoesNotSerializeClientPricesOrTotal() {
        String body=new Gson().toJson(new OrderInput("uuid",Collections.singletonList(new OrderItem(1L,2))));
        assertTrue(body.contains("productId")); assertFalse(body.contains("price")); assertFalse(body.contains("total"));
    }
}
