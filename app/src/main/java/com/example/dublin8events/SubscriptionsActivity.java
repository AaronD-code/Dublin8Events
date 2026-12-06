
package com.example.dublin8events;

import android.content.Intent;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;

public class SubscriptionsActivity extends AppCompatActivity {

    private FirebaseFirestore db;
    private TextView status;

    private final ArrayList<Event> subscribedEvents = new ArrayList<>();
    private final ArrayList<String> eventTitles = new ArrayList<>();

    private ArrayAdapter<String> adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_subscriptions);

        db = FirebaseFirestore.getInstance();

        status = findViewById(R.id.subscriptionsStatus);

        ListView list = findViewById(R.id.subscriptionsList);

        adapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_list_item_1,
                eventTitles);

        list.setAdapter(adapter);

        // Open the selected subscribed event
        list.setOnItemClickListener((parent, view, position, id) -> {

            Event event = subscribedEvents.get(position);

            Intent intent = new Intent(
                    this, EventDetailsActivity.class);

            intent.putExtra("eventId", event.getEventId());

            startActivity(intent);
        });

        findViewById(R.id.subscriptionsBackButton)
                .setOnClickListener(v -> finish());
    }

    // Refresh when returning from the event details screen
    @Override
    protected void onResume() {
        super.onResume();
        loadSubscriptions();
    }

    // Retrieve the current user's subscriptions
    private void loadSubscriptions() {

        FirebaseUser user = FirebaseAuth.getInstance()
                .getCurrentUser();

        if (user == null) {
            finish();
            return;
        }

        status.setText("Loading subscriptions...");

        subscribedEvents.clear();
        eventTitles.clear();

        adapter.notifyDataSetChanged();

        db.collection("users")
                .document(user.getUid())
                .collection("subscriptions")
                .get()
                .addOnSuccessListener(result -> {

                    Set<String> eventIds = new HashSet<>();

                    for (QueryDocumentSnapshot document : result) {
                        eventIds.add(document.getId());
                    }

                    if (eventIds.isEmpty()) {
                        status.setText("You have no subscribed events yet.");
                        return;
                    }

                    loadSubscribedEvents(eventIds);
                })
                .addOnFailureListener(e -> {

                    status.setText("Unable to load subscriptions");

                    Toast.makeText(this,
                            e.getMessage(),
                            Toast.LENGTH_LONG).show();
                });
    }

    // Match subscriptions to their event information
    private void loadSubscribedEvents(Set<String> eventIds) {

        db.collection("events")
                .orderBy("startDate")
                .get()
                .addOnSuccessListener(result -> {

                    subscribedEvents.clear();
                    eventTitles.clear();

                    for (QueryDocumentSnapshot document : result) {

                        if (eventIds.contains(document.getId())) {

                            Event event = document.toObject(Event.class);

                            subscribedEvents.add(event);

                            eventTitles.add(
                                    event.getTitle()
                                            + "\n"
                                            + event.getCategory()
                                            + "\n"
                                            + event.getVenueName());
                        }
                    }

                    adapter.notifyDataSetChanged();

                    status.setText(subscribedEvents.size()
                            + " subscribed event(s)");
                })
                .addOnFailureListener(e ->
                        status.setText("Unable to load event information"));
    }
}
