
package com.example.dublin8events;

import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.ListView;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.ArrayList;

public class EventsActivity extends AppCompatActivity {

    private FirebaseFirestore db;
    private ListView eventsListView;
    private ProgressBar progressBar;

    private final ArrayList<Event> events = new ArrayList<>();
    private final ArrayList<String> eventTitles = new ArrayList<>();

    private ArrayAdapter<String> adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_events);

        db = FirebaseFirestore.getInstance();

        eventsListView = findViewById(R.id.eventsListView);
        progressBar = findViewById(R.id.eventsProgressBar);

        Button backButton = findViewById(R.id.backButton);

        backButton.setOnClickListener(v -> finish());

        // Connect the event list to the ListView
        adapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_list_item_1,
                eventTitles
        );

        eventsListView.setAdapter(adapter);

        loadEvents();
    }

    // Retrieve community events from Firestore
    private void loadEvents() {

        progressBar.setVisibility(View.VISIBLE);

        db.collection("events")
                .orderBy("startDate")
                .get()
                .addOnSuccessListener(result -> {

                    events.clear();
                    eventTitles.clear();

                    for (QueryDocumentSnapshot document : result) {

                        Event event = document.toObject(Event.class);

                        events.add(event);

                        String displayText = event.getTitle()
                                + "\n" + event.getCategory()
                                + "\n" + event.getVenueName();

                        eventTitles.add(displayText);
                    }

                    adapter.notifyDataSetChanged();

                    progressBar.setVisibility(View.GONE);

                    if (events.isEmpty()) {
                        showMessage("No events available");
                    }
                })
                .addOnFailureListener(e -> {

                    progressBar.setVisibility(View.GONE);

                    showMessage("Unable to load events: "
                            + e.getMessage());
                });
    }

    private void showMessage(String message) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
    }
}
