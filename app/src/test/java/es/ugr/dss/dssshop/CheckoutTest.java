package es.ugr.dss.dssshop;
import androidx.arch.core.executor.testing.InstantTaskExecutorRule;
import com.google.gson.JsonParser;
import es.ugr.dss.dssshop.api.ApiClient;
import es.ugr.dss.dssshop.model.Product;
import es.ugr.dss.dssshop.model.ApiModels.Identity;
import es.ugr.dss.dssshop.repository.*;
import java.math.BigDecimal;
import java.util.Collections;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import okhttp3.mockwebserver.*;
import org.junit.*;
import static org.junit.Assert.*;

public class CheckoutTest {
    @Rule public InstantTaskExecutorRule tasks=new InstantTaskExecutorRule();
    private MockWebServer server;
    private MemoryPreferences preferences;
    private CartRepository cart;
    private SessionManager session;
    private CheckoutRepository checkout;
    @Before public void before() throws Exception {
        server=new MockWebServer(); server.start(); preferences=new MemoryPreferences(); session=new SessionManager();
        Identity identity=new Identity(); identity.username="cliente"; identity.roles=Collections.singletonList("USER"); session.open(identity,"credencial-solo-en-memoria");
        cart=new CartRepository(preferences); cart.add(new Product(1L,"Aceite",new BigDecimal("9.95"),null));
        checkout=new CheckoutRepository(new ApiClient(session,server.url("/").toString(),Runnable::run),session,cart,preferences);
    }
    @After public void after() throws Exception { server.shutdown(); }
    private void awaitFinished(CheckoutRepository repository) throws Exception {
        long deadline=System.nanoTime()+TimeUnit.SECONDS.toNanos(5);
        while(repository.state().getValue().busy && System.nanoTime()<deadline) Thread.sleep(10);
        assertFalse(repository.state().getValue().busy);
    }
    private MockResponse confirmed(String requestId) {
        return new MockResponse().setHeader("Content-Type","application/json").setBody("{\"orderId\":7,\"requestId\":\""+requestId+"\",\"status\":\"CONFIRMED\",\"total\":9.95,\"items\":[{\"productId\":1,\"quantity\":1}]}");
    }
    @Test public void confirmedOrderAtomicallyClearsCartAndPending() throws Exception {
        server.setDispatcher(new Dispatcher(){@Override public MockResponse dispatch(RecordedRequest r){
            return confirmed(JsonParser.parseString(r.getBody().readUtf8()).getAsJsonObject().get("requestId").getAsString()); }});
        checkout.confirm(); awaitFinished(checkout);
        assertNotNull(checkout.state().getValue().order); assertEquals(0,cart.count()); assertFalse(preferences.contains("pendingOrder"));
    }
    @Test public void validationFailureKeepsCartAndUnlocksEditing() throws Exception {
        server.enqueue(new MockResponse().setResponseCode(400).setHeader("Content-Type","application/json").setBody("{}"));
        checkout.confirm(); awaitFinished(checkout); assertEquals(1,cart.count()); assertFalse(cart.isLocked());
    }
    @Test public void uncertainResultSurvivesProcessRecreationAndRecoveryDoesNotPostAgain() throws Exception {
        AtomicInteger posts=new AtomicInteger(); String[] key={null};
        server.setDispatcher(new Dispatcher(){@Override public MockResponse dispatch(RecordedRequest r){
            if(r.getMethod().equals("POST")) {
                posts.incrementAndGet(); key[0]=JsonParser.parseString(r.getBody().readUtf8()).getAsJsonObject().get("requestId").getAsString();
                return new MockResponse().setResponseCode(503).setHeader("Content-Type","application/json").setBody("{}");
            }
            return confirmed(key[0]);
        }});
        checkout.confirm(); awaitFinished(checkout); assertTrue(cart.isLocked()); assertEquals(1,cart.count());
        CartRepository restoredCart=new CartRepository(preferences);
        CheckoutRepository restored=new CheckoutRepository(new ApiClient(session,server.url("/").toString(),Runnable::run),session,restoredCart,preferences);
        restored.confirm(); awaitFinished(restored); assertEquals(1,posts.get()); assertEquals(0,restoredCart.count());
    }
    @Test public void doublePressCreatesOneRequest() throws Exception {
        AtomicInteger posts=new AtomicInteger();
        server.setDispatcher(new Dispatcher(){@Override public MockResponse dispatch(RecordedRequest r){
            posts.incrementAndGet();return confirmed(JsonParser.parseString(r.getBody().readUtf8()).getAsJsonObject().get("requestId").getAsString())
                    .setBodyDelay(200,TimeUnit.MILLISECONDS); }});
        checkout.confirm(); checkout.confirm(); awaitFinished(checkout); assertEquals(1,posts.get());
    }
    @Test public void failedDurableWritePreventsSending() {
        preferences.failNextCommit=true; checkout.confirm(); assertEquals(0,server.getRequestCount()); assertEquals(1,cart.count());
    }
    @Test public void credentialsAreNeverStoredWithCartOrPendingOrder() throws Exception {
        server.enqueue(new MockResponse().setResponseCode(503).setHeader("Content-Type","application/json").setBody("{}"));
        checkout.confirm(); awaitFinished(checkout);
        assertFalse(preferences.getAll().toString().contains("credencial-solo-en-memoria"));
    }
}
