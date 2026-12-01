package es.ugr.dss.dssshop.ui;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.*;
import android.content.pm.PackageManager;
import android.location.LocationManager;
import android.net.Uri;
import android.os.*;
import android.view.View;
import android.widget.*;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.*;
import com.google.android.gms.common.ConnectionResult;
import com.google.android.gms.common.GoogleApiAvailability;
import com.google.android.gms.location.*;
import com.google.android.gms.maps.*;
import com.google.android.gms.maps.model.*;
import com.google.android.gms.tasks.CancellationTokenSource;
import es.ugr.dss.dssshop.BuildConfig;
import es.ugr.dss.dssshop.R;
import es.ugr.dss.dssshop.adapter.StoreAdapter;
import es.ugr.dss.dssshop.model.ApiModels.Store;
import java.util.*;

public class MapsActivity extends BaseActivity implements OnMapReadyCallback {
    private GoogleMap map;
    private StoreAdapter adapter;
    private List<Store> stores = new ArrayList<>();
    private TextView status, notice;
    private CancellationTokenSource locationCancellation;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private boolean mapLoaded;
    private final ActivityResultLauncher<String[]> permissions = registerForActivityResult(
            new ActivityResultContracts.RequestMultiplePermissions(), result -> {
                if (hasLocationPermission()) locate(); else status.setText(R.string.location_denied);
            });

    @Override protected void onCreate(Bundle saved) {
        super.onCreate(saved); setContentView(R.layout.activity_maps); insets(R.id.root);
        status=findViewById(R.id.txtStatus); notice=findViewById(R.id.txtMapNotice);
        RecyclerView list=findViewById(R.id.recyclerStores); list.setLayoutManager(new LinearLayoutManager(this));
        adapter=new StoreAdapter(this::directions); list.setAdapter(adapter);
        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        findViewById(R.id.btnRetry).setOnClickListener(v -> loadStores());
        findViewById(R.id.btnLocation).setOnClickListener(v -> {
            if (hasLocationPermission()) locate();
            else permissions.launch(new String[]{Manifest.permission.ACCESS_FINE_LOCATION,Manifest.permission.ACCESS_COARSE_LOCATION});
        });
        if (!BuildConfig.MAPS_CONFIGURED) {
            notice.setText(R.string.maps_key_missing); findViewById(R.id.btnLocation).setEnabled(false);
        } else if (GoogleApiAvailability.getInstance().isGooglePlayServicesAvailable(this) != ConnectionResult.SUCCESS) {
            notice.setText(R.string.play_services_missing); findViewById(R.id.btnLocation).setEnabled(false);
        } else {
            SupportMapFragment fragment=(SupportMapFragment)getSupportFragmentManager().findFragmentById(R.id.mapContainer);
            if(fragment==null) {
                fragment=SupportMapFragment.newInstance();
                getSupportFragmentManager().beginTransaction().replace(R.id.mapContainer,fragment).commitNow();
            }
            fragment.getMapAsync(this);
            handler.postDelayed(() -> { if(!mapLoaded) notice.setText(R.string.maps_not_loaded); },15000);
        }
        loadStores();
    }
    private void loadStores() {
        status.setText(R.string.loading);
        request(shop().api.stores().getStores(),(body,code,error) -> {
            if(error!=null || body==null || body.stream().anyMatch(s -> s==null || !s.isValid())) {
                status.setText(error==null?getString(R.string.invalid_response):error); return;
            }
            stores=new ArrayList<>(body); adapter.submit(stores); markers();
            status.setText(stores.isEmpty()?getString(R.string.no_stores):getString(R.string.marker_directions));
        });
    }
    @Override public void onMapReady(GoogleMap ready) {
        map=ready;
        map.setOnMapLoadedCallback(() -> { mapLoaded=true; notice.setVisibility(View.GONE); });
        map.setOnInfoWindowClickListener(marker -> { if(marker.getTag() instanceof Store) directions((Store)marker.getTag()); });
        markers();
    }
    private void markers() {
        if(map==null) return; map.clear();
        for(Store s:stores) {
            Marker marker=map.addMarker(new MarkerOptions().position(new LatLng(s.latitude,s.longitude))
                    .title(s.name).snippet(getString(R.string.directions)));
            if(marker!=null) marker.setTag(s);
        }
        if(!stores.isEmpty()) map.moveCamera(CameraUpdateFactory.newLatLngZoom(new LatLng(stores.get(0).latitude,stores.get(0).longitude),12.5f));
    }
    private boolean hasLocationPermission() {
        return ContextCompat.checkSelfPermission(this,Manifest.permission.ACCESS_FINE_LOCATION)==PackageManager.PERMISSION_GRANTED
                || ContextCompat.checkSelfPermission(this,Manifest.permission.ACCESS_COARSE_LOCATION)==PackageManager.PERMISSION_GRANTED;
    }
    @SuppressLint("MissingPermission") // Cada acceso se protege por comprobación runtime y captura de revocación.
    private void locate() {
        if(map==null || !hasLocationPermission()) return;
        LocationManager manager=(LocationManager)getSystemService(LOCATION_SERVICE);
        boolean enabled=Build.VERSION.SDK_INT>=28?manager.isLocationEnabled():
                manager.isProviderEnabled(LocationManager.GPS_PROVIDER)||manager.isProviderEnabled(LocationManager.NETWORK_PROVIDER);
        if(!enabled) { status.setText(R.string.location_disabled); return; }
        if(locationCancellation!=null) locationCancellation.cancel();
        locationCancellation=new CancellationTokenSource();
        try {
            map.setMyLocationEnabled(true);
            boolean fine=ContextCompat.checkSelfPermission(this,Manifest.permission.ACCESS_FINE_LOCATION)==PackageManager.PERMISSION_GRANTED;
            CurrentLocationRequest request=new CurrentLocationRequest.Builder().setDurationMillis(10000)
                    .setPriority(fine?Priority.PRIORITY_HIGH_ACCURACY:Priority.PRIORITY_BALANCED_POWER_ACCURACY).build();
            LocationServices.getFusedLocationProviderClient(this).getCurrentLocation(request,locationCancellation.getToken())
                    .addOnSuccessListener(this,position -> {
                        if(position==null) { status.setText(R.string.location_null); return; }
                        map.animateCamera(CameraUpdateFactory.newLatLngZoom(new LatLng(position.getLatitude(),position.getLongitude()),14));
                        status.setText("");
                    }).addOnFailureListener(this,error -> status.setText(R.string.location_unavailable));
        } catch(SecurityException revoked) { status.setText(R.string.location_denied); }
    }
    private void directions(Store s) {
        String coordinates=String.format(Locale.US,"%f,%f",s.latitude,s.longitude);
        Intent nativeMaps=new Intent(Intent.ACTION_VIEW,Uri.parse("google.navigation:q="+coordinates)).setPackage("com.google.android.apps.maps");
        try {
            if(nativeMaps.resolveActivity(getPackageManager())!=null) startActivity(nativeMaps);
            else startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse("https://www.google.com/maps/dir/?api=1&destination="+coordinates)));
        } catch(ActivityNotFoundException noApp) { message(getString(R.string.no_navigation)); }
    }
    @Override protected void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        if(locationCancellation!=null) locationCancellation.cancel();
        super.onDestroy();
    }
}
