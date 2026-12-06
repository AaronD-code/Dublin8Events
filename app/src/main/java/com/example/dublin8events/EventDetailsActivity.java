
package com.example.dublin8events;

import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Source;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

import android.content.Intent;
import android.content.ActivityNotFoundException;
import android.provider.CalendarContract;

public class EventDetailsActivity extends AppCompatActivity {

    private FirebaseFirestore db;
    private String eventId;

    private Button subscribeButton;
    private DocumentReference subscriptionRef;
    private boolean subscribed = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_event_details);

        db = FirebaseFirestore.getInstance();

        eventId = getIntent().getStringExtra("eventId");

        subscribeButton = findViewById(R.id.subscribeButton);

        subscribeButton.setEnabled(false);

        subscribeButton.setOnClickListener(v -> toggleSubscription());

        findViewById(R.id.backToEventsButton)
                .setOnClickListener(v -> finish());

        FirebaseUser user = FirebaseAuth.getInstance()
                .getCurrentUser();

        if (user == null || eventId == null || eventId.isEmpty()) {
            showMessage("Unable to open event");
            finish();
            return;
        }

        // Each user has their own subscriptions
        subscriptionRef = db.collection("users")
                .document(user.getUid())
                .collection("subscriptions")
                .document(eventId);

        loadEventDetails();
    }

    // Retrieve event information
    private void loadEventDetails() {

        db.collection("events").document(eventId)
                .get()
                .addOnSuccessListener(document -> {

                    Event event = document.toObject(Event.class);

                    if (event != null) {
                        displayEvent(event);
                        checkSubscription();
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

    // Check whether the user is already subscribed
    private void checkSubscription() {

        subscriptionRef.get(Source.SERVER)
                .addOnSuccessListener(document -> {

                    subscribed = document.exists();

                    updateSubscriptionButton();

                    subscribeButton.setEnabled(true);
                })
                .addOnFailureListener(e ->
                        showMessage("Unable to check subscription"));
    }

    // Subscribe or unsubscribe from the event
    private void toggleSubscription() {

        subscribeButton.setEnabled(false);

        if (subscribed) {

            subscriptionRef.delete()
                    .addOnSuccessListener(unused -> {

                        subscribed = false;

                        updateSubscriptionButton();

                        subscribeButton.setEnabled(true);

                        showMessage("Unsubscribed successfully");
                    })
                    .addOnFailureListener(e -> {
                        subscribeButton.setEnabled(true);
                        showMessage("Unable to unsubscribe");
                    });

        } else {

            Map<String, Object> subscription = new HashMap<>();

            subscription.put("eventId", eventId);
            subscription.put("subscribedAt",
                    FieldValue.serverTimestamp());

            subscriptionRef.set(subscription)
                    .addOnSuccessListener(unused -> {

                        subscribed = true;

                        updateSubscriptionButton();

                        subscribeButton.setEnabled(true);

                        showMessage("Subscribed successfully");
                    })
                    .addOnFailureListener(e -> {
                        subscribeButton.setEnabled(true);
                        showMessage("Unable to subscribe: "
                                + e.getMessage());
                    });
        }
    }

    private void updateSubscriptionButton() {

        if (subscribed) {
            subscribeButton.setText("Unsubscribe from Event");
        } else {
            subscribeButton.setText("Subscribe to Event");
        }
    }

    // Display event information
    private void displayEvent(Event event) {

        Button calendarButton = findViewById(R.id.addToCalendarButton);

        calendarButton.setEnabled(true);

        calendarButton.setOnClickListener(v -> addToCalendar(event));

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

    // Format event dates in Irish local time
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

    private void setText(int viewId, String text) {
        TextView textView = findViewById(viewId);
        textView.setText(text);
    }

    private void showMessage(String message) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
    }

    // Add an event to the user's phone calendar
    private void addToCalendar(Event event) {

        try {

            long startTime = Instant.parse(
                    event.getStartDate()).toEpochMilli();

            long endTime = Instant.parse(
                    event.getEndDate()).toEpochMilli();

            if (startTime <= System.currentTimeMillis()) {
                showMessage("This event has already started or passed");
                return;
            }

            Intent intent = new Intent(Intent.ACTION_INSERT);

            intent.setData(CalendarContract.Events.CONTENT_URI);

            intent.putExtra(CalendarContract.Events.TITLE,
                    event.getTitle());

            intent.putExtra(CalendarContract.Events.DESCRIPTION,
                    event.getDescription());

            intent.putExtra(CalendarContract.Events.EVENT_LOCATION,
                    event.getVenueName() + ", " + event.getAddress());

            intent.putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME,
                    startTime);

            intent.putExtra(CalendarContract.EXTRA_EVENT_END_TIME,
                    endTime);

            startActivity(intent);

        } catch (ActivityNotFoundException e) {

            showMessage("No calendar application installed");

        } catch (Exception e) {

            showMessage("Unable to add event to calendar");
        }
    }

}
