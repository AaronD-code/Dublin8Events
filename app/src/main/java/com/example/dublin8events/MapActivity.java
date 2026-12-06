
package com.example.dublin8events;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationManager;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.location.LocationManagerCompat;

import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import org.osmdroid.config.Configuration;
import org.osmdroid.tileprovider.tilesource.TileSourceFactory;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.Marker;

import java.io.File;
import java.util.ArrayList;

public class MapActivity extends AppCompatActivity {

    private static final int LOCATION_REQUEST = 100;
    private static final float NEARBY_RADIUS = 5000;

    private MapView map;
    private TextView mapStatus;
    private Button nearbyButton;
    private Button showAllButton;

    private final ArrayList<Event> events = new ArrayList<>();

    private androidx.core.os.CancellationSignal locationSignal;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        Configuration.getInstance().setUserAgentValue(
                "Dublin8Events/1.0 (https://github.com/AaronD-code/Dublin8Events)");

        Configuration.getInstance().setOsmdroidBasePath(
                new File(getCacheDir(), "osmdroid"));

        Configuration.getInstance().setOsmdroidTileCache(
                new File(getCacheDir(), "osmdroid/tiles"));

        setContentView(R.layout.activity_map);

        map = findViewById(R.id.eventMap);
        mapStatus = findViewById(R.id.mapStatus);
        nearbyButton = findViewById(R.id.nearbyEventsButton);
        showAllButton = findViewById(R.id.showAllEventsButton);

        map.setTileSource(TileSourceFactory.MAPNIK);
        map.setMultiTouchControls(true);

        resetMapPosition();

        nearbyButton.setEnabled(false);
        showAllButton.setEnabled(false);

        nearbyButton.setOnClickListener(v -> findNearbyEvents());

        showAllButton.setOnClickListener(v -> {
            displayEvents(events);
            resetMapPosition();
        });

        findViewById(R.id.mapBackButton)
                .setOnClickListener(v -> finish());

        loadEvents();
    }

    // Centre the map on Dublin
    private void resetMapPosition() {
        map.getController().setZoom(12.0);
        map.getController().setCenter(
                new GeoPoint(53.3498, -6.2603));
    }

    // Retrieve events from Firestore
    private void loadEvents() {

        FirebaseFirestore.getInstance()
                .collection("events")
                .get()
                .addOnSuccessListener(result -> {

                    events.clear();

                    for (QueryDocumentSnapshot document : result) {
                        events.add(document.toObject(Event.class));
                    }

                    displayEvents(events);

                    nearbyButton.setEnabled(true);
                    showAllButton.setEnabled(true);
                })
                .addOnFailureListener(e -> {
                    mapStatus.setText("Unable to load events");
                    showMessage(e.getMessage());
                });
    }

    // Display event markers
    private void displayEvents(ArrayList<Event> eventList) {

        map.getOverlays().clear();

        for (Event event : eventList) {

            GeoPoint location = new GeoPoint(
                    event.getLatitude(),
                    event.getLongitude());

            Marker marker = new Marker(map);

            marker.setPosition(location);
            marker.setAnchor(
                    Marker.ANCHOR_CENTER,
                    Marker.ANCHOR_BOTTOM);

            marker.setTitle(event.getTitle());
            marker.setSnippet(event.getVenueName());

            marker.setOnMarkerClickListener((selectedMarker, mapView) -> {

                Intent intent = new Intent(
                        this, EventDetailsActivity.class);

                intent.putExtra("eventId", event.getEventId());

                startActivity(intent);

                return true;
            });

            map.getOverlays().add(marker);
        }

        mapStatus.setText(eventList.size()
                + " events displayed - tap a marker for details");

        map.invalidate();
    }

    // Check whether location permission has been granted
    private boolean hasLocationPermission() {

        return ActivityCompat.checkSelfPermission(
                this, Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED

                || ActivityCompat.checkSelfPermission(
                this, Manifest.permission.ACCESS_COARSE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;
    }

    // Request permission or retrieve the current location
    private void findNearbyEvents() {

        if (!hasLocationPermission()) {

            ActivityCompat.requestPermissions(
                    this,
                    new String[]{
                            Manifest.permission.ACCESS_FINE_LOCATION,
                            Manifest.permission.ACCESS_COARSE_LOCATION
                    },
                    LOCATION_REQUEST);

            return;
        }

        getCurrentLocation();
    }

    // Handle the user's permission choice
    @Override
    public void onRequestPermissionsResult(
            int requestCode,
            String[] permissions,
            int[] grantResults) {

        super.onRequestPermissionsResult(
                requestCode, permissions, grantResults);

        if (requestCode == LOCATION_REQUEST) {

            if (hasLocationPermission()) {
                getCurrentLocation();
            } else {
                showMessage("Location permission is needed for nearby events");
            }
        }
    }

    // Obtain the user's current location
    private void getCurrentLocation() {

        LocationManager manager = (LocationManager)
                getSystemService(LOCATION_SERVICE);

        if (manager == null) {
            showMessage("Location service unavailable");
            return;
        }

        String provider = null;

        boolean precisePermission =
                ActivityCompat.checkSelfPermission(
                        this, Manifest.permission.ACCESS_FINE_LOCATION)
                        == PackageManager.PERMISSION_GRANTED;

        if (precisePermission && manager.isProviderEnabled(
                LocationManager.GPS_PROVIDER)) {

            provider = LocationManager.GPS_PROVIDER;

        } else if (manager.isProviderEnabled(
                LocationManager.NETWORK_PROVIDER)) {

            provider = LocationManager.NETWORK_PROVIDER;
        }

        if (provider == null) {
            showMessage("Please enable location in your phone settings");
            return;
        }

        nearbyButton.setEnabled(false);
        showAllButton.setEnabled(false);

        mapStatus.setText("Finding your location...");

        locationSignal = new androidx.core.os.CancellationSignal();

        try {

            LocationManagerCompat.getCurrentLocation(
                    manager,
                    provider,
                    locationSignal,
                    androidx.core.content.ContextCompat.getMainExecutor(this),
                    location -> {

                        if (isFinishing() || isDestroyed()) {
                            return;
                        }

                        locationSignal = null;

                        nearbyButton.setEnabled(true);
                        showAllButton.setEnabled(true);

                        if (location != null) {
                            filterNearbyEvents(location);
                        } else {
                            mapStatus.setText("Unable to find your location");
                            showMessage("Try again with location enabled");
                        }
                    });

        } catch (SecurityException e) {

            nearbyButton.setEnabled(true);
            showAllButton.setEnabled(true);

            mapStatus.setText("Location permission unavailable");
        }
    }

    // Find events within five kilometres
    private void filterNearbyEvents(Location userLocation) {

        ArrayList<Event> nearbyEvents = new ArrayList<>();

        for (Event event : events) {

            float[] distance = new float[1];

            Location.distanceBetween(
                    userLocation.getLatitude(),
                    userLocation.getLongitude(),
                    event.getLatitude(),
                    event.getLongitude(),
                    distance);

            if (distance[0] <= NEARBY_RADIUS) {
                nearbyEvents.add(event);
            }
        }

        displayEvents(nearbyEvents);

        // Add the user's current location to the map
        GeoPoint userPoint = new GeoPoint(
                userLocation.getLatitude(),
                userLocation.getLongitude());

        Marker userMarker = new Marker(map);

        userMarker.setPosition(userPoint);
        userMarker.setTitle("Your location");

        userMarker.setAnchor(
                Marker.ANCHOR_CENTER,
                Marker.ANCHOR_BOTTOM);

        map.getOverlays().add(userMarker);

        map.getController().setZoom(12.5);
        map.getController().animateTo(userPoint);

        if (nearbyEvents.isEmpty()) {
            mapStatus.setText("No events within 5 km of your location");
        } else {
            mapStatus.setText(nearbyEvents.size()
                    + " events within 5 km of your location");
        }

        map.invalidate();
    }

    private void showMessage(String message) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
    }

    @Override
    protected void onResume() {
        super.onResume();

        if (map != null) {
            map.onResume();
        }
    }

    @Override
    protected void onPause() {

        if (map != null) {
            map.onPause();
        }

        super.onPause();
    }

    @Override
    protected void onDestroy() {

        if (locationSignal != null) {
            locationSignal.cancel();
        }

        if (map != null) {
            map.onDetach();
        }

        super.onDestroy();
    }
}
