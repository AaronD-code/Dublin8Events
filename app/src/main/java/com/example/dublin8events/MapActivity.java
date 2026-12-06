
package com.example.dublin8events;

import android.content.Intent;
import android.os.Bundle;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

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

    private MapView map;
    private TextView mapStatus;

    private final ArrayList<Event> events = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Configure OpenStreetMap
        Configuration.getInstance().setUserAgentValue(
                "Dublin8Events/1.0 (https://github.com/AaronD-code/Dublin8Events)");

        Configuration.getInstance().setOsmdroidBasePath(
                new File(getCacheDir(), "osmdroid"));

        Configuration.getInstance().setOsmdroidTileCache(
                new File(getCacheDir(), "osmdroid/tiles"));

        setContentView(R.layout.activity_map);

        map = findViewById(R.id.eventMap);
        mapStatus = findViewById(R.id.mapStatus);

        map.setTileSource(TileSourceFactory.MAPNIK);
        map.setMultiTouchControls(true);

        // Initially centre the map on Dublin
        map.getController().setZoom(12.0);
        map.getController().setCenter(
                new GeoPoint(53.3498, -6.2603));

        findViewById(R.id.mapBackButton)
                .setOnClickListener(v -> finish());

        loadEvents();
    }

    // Retrieve event locations from Firebase
    private void loadEvents() {

        FirebaseFirestore.getInstance()
                .collection("events")
                .get()
                .addOnSuccessListener(result -> {

                    events.clear();

                    for (QueryDocumentSnapshot document : result) {
                        Event event = document.toObject(Event.class);
                        events.add(event);
                    }

                    displayEvents(events);
                })
                .addOnFailureListener(e -> {

                    mapStatus.setText("Unable to load events");

                    Toast.makeText(this,
                            e.getMessage(),
                            Toast.LENGTH_LONG).show();
                });
    }

    // Display markers for the selected events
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

            // Open event information when a marker is selected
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

        if (map != null) {
            map.onDetach();
        }

        super.onDestroy();
    }
}
