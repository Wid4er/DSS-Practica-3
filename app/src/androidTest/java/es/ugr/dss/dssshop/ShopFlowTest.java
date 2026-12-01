package es.ugr.dss.dssshop;

import android.content.Intent;
import android.graphics.Bitmap;
import android.os.SystemClock;
import android.view.View;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import androidx.test.espresso.*;
import androidx.recyclerview.widget.RecyclerView;
import com.google.android.material.card.MaterialCardView;
import com.google.gson.JsonParser;
import java.io.*;
import java.util.UUID;
import org.hamcrest.Matcher;
import org.junit.*;
import org.junit.runner.RunWith;
import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.*;
import static androidx.test.espresso.assertion.ViewAssertions.*;
import static androidx.test.espresso.matcher.ViewMatchers.*;
import static org.hamcrest.Matchers.*;
import static org.junit.Assert.*;

/** Pruebas contra el backend REAL en el host. No sustituye Retrofit por respuestas locales. */
@RunWith(AndroidJUnit4.class)
public class ShopFlowTest {
    private ActivityScenario<MainActivity> scenario;
    private ShopApplication app;
    private NetworkIdle idle;
    private static class NetworkIdle implements IdlingResource {
        ShopApplication app; volatile ResourceCallback callback;
        NetworkIdle(ShopApplication app) { this.app=app; app.api.whenIdle(()->{if(callback!=null) callback.onTransitionToIdle();}); }
        public String getName() { return "HTTP real DSSShop"; }
        public boolean isIdleNow() { return app.api.runningCalls()==0; }
        public void registerIdleTransitionCallback(ResourceCallback callback) { this.callback=callback; }
    }
    @Before public void setup() {
        app=(ShopApplication)InstrumentationRegistry.getInstrumentation().getTargetContext().getApplicationContext();
        InstrumentationRegistry.getInstrumentation().runOnMainSync(()->{
            app.logout(); app.checkout.resetCompleted();
            if(!app.checkout.hasPending()) app.cart.clear();
        });
        idle=new NetworkIdle(app); IdlingRegistry.getInstance().register(idle);
        Intent launch=new Intent(app,MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TASK);
        scenario=ActivityScenario.launch(launch);
    }
    @After public void cleanup() {
        scenario.close(); IdlingRegistry.getInstance().unregister(idle); app.api.whenIdle(null);
    }
    @AfterClass public static void removePrivateFixture() {
        InstrumentationRegistry.getInstrumentation().getTargetContext().deleteFile("test-login.json");
        try { shellDone("rm -f /data/local/tmp/dssshop-test-login.json"); }
        catch(IOException ignored) { }
    }
    private static String shellDone(String command) throws IOException {
        try(var stream=new android.os.ParcelFileDescriptor.AutoCloseInputStream(
                InstrumentationRegistry.getInstrumentation().getUiAutomation().executeShellCommand(command))) {
            var bytes=new ByteArrayOutputStream();
            byte[] buffer=new byte[1024]; int count;
            while((count=stream.read(buffer))!=-1) bytes.write(buffer,0,count);
            return bytes.toString("UTF-8");
        }
    }
    private Matcher<View> card(String name) {
        return isDescendantOfA(allOf(isAssignableFrom(MaterialCardView.class),hasDescendant(withText(name))));
    }
    private void addOil() { onView(allOf(withId(R.id.btnAddToCart),card("Aceite de oliva 1 L"))).perform(click()); }
    private void login(String user,String password) {
        onView(withId(R.id.txtUsername)).perform(replaceText(user));
        onView(withId(R.id.txtPassword)).perform(replaceText(password),closeSoftKeyboard());
        onView(withId(R.id.btnLogin)).perform(click());
    }
    private String secret(String role) throws Exception {
        try(var in=new android.os.ParcelFileDescriptor.AutoCloseInputStream(
                InstrumentationRegistry.getInstrumentation().getUiAutomation()
                        .executeShellCommand("cat /data/local/tmp/dssshop-test-login.json"))) {
            return JsonParser.parseReader(new InputStreamReader(in)).getAsJsonObject().get(role).getAsString();
        }
    }
    private void capture(String name) throws Exception {
        SystemClock.sleep(800); InstrumentationRegistry.getInstrumentation().waitForIdleSync();
        File dir=new File(app.getFilesDir(),"evidencias"); assertTrue(dir.exists()||dir.mkdirs());
        Bitmap screenshot=null;
        for(int attempt=0;attempt<10 && screenshot==null;attempt++) {
            screenshot=InstrumentationRegistry.getInstrumentation().getUiAutomation().takeScreenshot();
            if(screenshot==null) SystemClock.sleep(200);
        }
        assertNotNull(screenshot);
        try(var out=new FileOutputStream(new File(dir,name+".png"))) { screenshot.compress(Bitmap.CompressFormat.PNG,100,out); }
        screenshot.recycle();
        String variant=InstrumentationRegistry.getArguments().getString("evidenceVariant","Practica3");
        if(!variant.matches("Practica3")) throw new IOException("Variante de evidencia no válida");
        String destination="/data/local/tmp/dssshop-evidencias/"+variant;
        String stored=shellDone("sh /data/local/tmp/dssshop-capturar-test.sh "+new File(dir,name+".png").getAbsolutePath()+" "+destination+"/"+name+".png");
        assertTrue("La captura debe copiarse antes de desinstalar la app",stored.contains("CAPTURE_OK"));
    }
    private ViewAction scrollTo(int position) {
        return new ViewAction() {
            public Matcher<View> getConstraints(){return isAssignableFrom(RecyclerView.class);}
            public String getDescription(){return "desplazar a la fila "+position;}
            public void perform(UiController controller,View view){((RecyclerView)view).scrollToPosition(position);controller.loopMainThreadUntilIdle();}
        };
    }
    @Test public void catalogueLoadsFromServerAndSearchFiltersIt() throws Exception {
        onView(withText("Aceite de oliva 1 L")).check(matches(isDisplayed()));
        onView(withId(R.id.recyclerProducts)).check((v,e)->assertEquals(5,((RecyclerView)v).getAdapter().getItemCount()));
        capture("T02_catalogo_pixel8_api35");
        onView(withId(R.id.txtSearch)).perform(replaceText("queso"),closeSoftKeyboard());
        onView(withId(R.id.recyclerProducts)).check((v,e)->assertEquals(1,((RecyclerView)v).getAdapter().getItemCount()));
        onView(withText("Queso Pera 400 g")).check(matches(isDisplayed()));
    }
    @Test public void recycledRowsAddCorrectProduct() {
        onView(withId(R.id.recyclerProducts)).perform(scrollTo(4));
        onView(allOf(withId(R.id.btnAddToCart),card("Queso Pera 400 g"))).perform(click());
        onView(withId(R.id.btnCart)).perform(click());
        onView(withText("Queso Pera 400 g")).check(matches(isDisplayed()));
        onView(withId(R.id.txtTotal)).check(matches(withText(containsString("8,75"))));
    }
    @Test public void repeatedAddQuantityRemoveAndNavigationKeepCartConsistent() throws Exception {
        addOil(); addOil(); onView(withId(R.id.btnCart)).perform(click());
        onView(withId(R.id.txtQuantity)).check(matches(withText("2")));
        onView(withId(R.id.txtTotal)).check(matches(withText(containsString("19,90"))));
        onView(withId(R.id.btnMinus)).perform(click());
        onView(withId(R.id.txtTotal)).check(matches(withText(containsString("9,95"))));
        capture("T07_carrito_pixel8_api35");
        onView(withId(R.id.btnBack)).perform(click()); onView(withId(R.id.btnCart)).perform(click());
        onView(withId(R.id.txtQuantity)).check(matches(withText("1")));
        onView(withId(R.id.btnRemove)).perform(click());
        onView(withId(R.id.txtStatus)).check(matches(withText(R.string.cart_empty)));
    }
    @Test public void activityRecreationPreservesCart() {
        addOil(); scenario.recreate(); onView(withId(R.id.btnCart)).perform(click());
        onView(withId(R.id.txtQuantity)).check(matches(withText("1")));
        onView(withId(R.id.txtTotal)).check(matches(withText(containsString("9,95"))));
    }
    @Test public void landscapeKeepsSearchAndCartAccessible() throws Exception {
        scenario.onActivity(a->a.setRequestedOrientation(android.content.pm.ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE));
        SystemClock.sleep(700);
        onView(withId(R.id.txtSearch)).check(matches(isDisplayed()));
        onView(withId(R.id.btnCart)).check(matches(isDisplayed()));
        capture("T09_orientacion_horizontal_pixel8_api35");
        scenario.onActivity(a->a.setRequestedOrientation(android.content.pm.ActivityInfo.SCREEN_ORIENTATION_PORTRAIT));
        SystemClock.sleep(400);
    }
    @Test public void invalidLoginShowsAuthenticationError() {
        onView(withId(R.id.btnSession)).perform(click()); login("cliente",UUID.randomUUID().toString());
        onView(withId(R.id.txtStatus)).check(matches(withText(containsString("credenciales"))));
        onView(withId(R.id.txtPassword)).check(matches(withText("")));
    }
    @Test public void checkoutRegistersRealOrderAndClearsCartAfterConfirmation() throws Exception {
        addOil(); onView(withId(R.id.btnCart)).perform(click()); onView(withId(R.id.btnCheckout)).perform(click());
        onView(withId(R.id.btnLogin)).perform(click()); login("cliente",secret("user"));
        onView(withId(R.id.btnConfirm)).perform(click());
        onView(withId(R.id.txtSummary)).check(matches(withText(containsString("Pedido registrado #"))));
        assertEquals(0,app.cart.count()); capture("T10_pedido_confirmado_pixel8_api35");
    }
    @Test public void adminCreatesAndDeletesViaRealApi() throws Exception {
        onView(withId(R.id.btnSession)).perform(click()); login("admin",secret("admin"));
        onView(withId(R.id.btnAdmin)).check(matches(isDisplayed()));
        assertTrue("El login real debe conservar el rol ADMIN",app.session.isAdmin());
        onView(withId(R.id.btnAdmin)).perform(click());
        assertTrue("La navegación no debe cerrar la sesión",app.session.isAdmin());
        onView(withId(R.id.txtName)).perform(replaceText("Producto UI temporal"));
        onView(withId(R.id.txtPrice)).perform(replaceText("4.25"),closeSoftKeyboard());
        onView(withId(R.id.btnCreate)).perform(click());
        onView(withId(R.id.txtStatus)).check(matches(withText(R.string.created)));
        onView(withId(R.id.recyclerProducts)).perform(scrollTo(5));
        capture("T15_admin_pixel8_api35");
        onView(allOf(withId(R.id.btnAddToCart),card("Producto UI temporal"))).perform(click());
        onView(withText(R.string.cancel)).perform(click());
        onView(allOf(withId(R.id.btnAddToCart),card("Producto UI temporal"))).perform(click());
        onView(withId(android.R.id.button1)).perform(click());
        onView(withId(R.id.txtStatus)).check(matches(withText(R.string.deleted)));
    }
    @Test public void adminLandscapeFormRemainsUsable() throws Exception {
        onView(withId(R.id.btnSession)).perform(click()); login("admin",secret("admin"));
        onView(withId(R.id.btnAdmin)).check(matches(isDisplayed())).perform(click());
        InstrumentationRegistry.getInstrumentation().runOnMainSync(()-> {
            for(var activity:androidx.test.runner.lifecycle.ActivityLifecycleMonitorRegistry.getInstance()
                    .getActivitiesInStage(androidx.test.runner.lifecycle.Stage.RESUMED))
                activity.setRequestedOrientation(android.content.pm.ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE);
        });
        SystemClock.sleep(500);
        String name="Horizontal "+UUID.randomUUID().toString().substring(0,8);
        try {
            onView(withId(R.id.txtName)).perform(androidx.test.espresso.action.ViewActions.scrollTo(),replaceText(name));
            onView(withId(R.id.txtPrice)).perform(androidx.test.espresso.action.ViewActions.scrollTo(),replaceText("2.15"),closeSoftKeyboard());
            onView(withId(R.id.btnCreate)).check(matches(isCompletelyDisplayed())).perform(click());
            onView(withId(R.id.txtStatus)).check(matches(withText(R.string.created)));
            var products=app.api.products().getProducts().execute().body(); assertNotNull(products);
            var product=products.stream().filter(p->name.equals(p.getName())).findFirst().orElseThrow();
            assertEquals(204,app.api.products().delete(product.getId()).execute().code());
        } finally {
            InstrumentationRegistry.getInstrumentation().runOnMainSync(()-> {
                for(var activity:androidx.test.runner.lifecycle.ActivityLifecycleMonitorRegistry.getInstance()
                        .getActivitiesInStage(androidx.test.runner.lifecycle.Stage.RESUMED))
                    activity.setRequestedOrientation(android.content.pm.ActivityInfo.SCREEN_ORIENTATION_PORTRAIT);
            });
        }
    }
    @Test public void userRoleDoesNotExposeAdministration() throws Exception {
        onView(withId(R.id.btnSession)).perform(click()); login("cliente",secret("user"));
        onView(withId(R.id.btnAdmin)).check(matches(withEffectiveVisibility(Visibility.GONE)));
    }
    @Test public void storesLoadFromApiWithoutPretendingMapIsConfigured() throws Exception {
        onView(withId(R.id.btnMaps)).perform(click());
        onView(withId(R.id.recyclerStores)).check((v,e)->assertEquals(3,((RecyclerView)v).getAdapter().getItemCount()));
        if(!BuildConfig.MAPS_CONFIGURED) onView(withId(R.id.txtMapNotice)).check(matches(withText(R.string.maps_key_missing)));
        capture("T12_almacenes_sin_clave_maps_pixel8_api35");
    }
}
