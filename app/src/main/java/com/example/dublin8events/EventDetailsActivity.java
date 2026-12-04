
package com.example.dublin8events;

import android.os.Bundle;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.firestore.FirebaseFirestore;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import android.content.Intent;

public class EventDetailsActivity extends AppCompatActivity {

    private FirebaseFirestore db;
    private String eventId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_event_details);

        db = FirebaseFirestore.getInstance();

        // Retrieve the selected event ID
        eventId = getIntent().getStringExtra("eventId");

        findViewById(R.id.backToEventsButton)
                .setOnClickListener(v -> finish());

        if (eventId == null || eventId.isEmpty()) {
            showMessage("No event selected");
            showMessage("No event selected");
            finish();
            return;
        }

        loadEventDetails();
    }

    // Retrieve the selected event from Firestore
    private void loadEventDetails() {

        db.collection("events").document(eventId)
                .get()
                .addOnSuccessListener(document -> {

                    Event event = document.toObject(Event.class);

                    if (event != null) {
                        displayEvent(event);
                    } else {
                        showMessage("Event not found");
                        finish();
                    }
                })
                .addOnFailureListener(e -> {
                    showMessage("Unable to load event details");
                    finish();
                });
    }

    // Display the event information
    private void displayEvent(Event event) {

        setText(R.id.detailTitle, event.getTitle());

        setText(R.id.detailCategory, event.getCategory());

        setText(R.id.detailDescription, event.getDescription());

        setText(R.id.detailOrganization,
                "Organised by: " + event.getOrganization());

        setText(R.id.detailStartDate,
                "Starts: " + formatDate(event.getStartDate()));

        setText(R.id.detailEndDate,
                "Ends: " + formatDate(event.getEndDate()));

        setText(R.id.detailVenue,
                "Venue: " + event.getVenueName());

        setText(R.id.detailAddress,
                "Address: " + event.getAddress());

        setText(R.id.detailCapacity,
                "Capacity: " + event.getCapacity() + " people");

        setText(R.id.detailCost,
                event.isFree() ? "Free event" : "Paid event");

        setText(R.id.detailRecurrence,
                "Recurrence: " + event.getRecurrence());
    }

    // Convert UTC dates into readable Dublin dates
    private String formatDate(String date) {

        if (date == null || date.isEmpty()) {
            return "Not specified";
        }

        try {
            DateTimeFormatter formatter =
                    DateTimeFormatter.ofPattern(
                            "dd MMM yyyy, HH:mm", Locale.UK);

            return Instant.parse(date)
                    .atZone(ZoneId.of("Europe/Dublin"))
                    .format(formatter);

        } catch (Exception e) {
            return date;
        }
    }

    // Update a TextView using its ID
    private void setText(int viewId, String text) {
        TextView textView = findViewById(viewId);
        textView.setText(text);
    }

    private void showMessage(String message) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
    }
}
