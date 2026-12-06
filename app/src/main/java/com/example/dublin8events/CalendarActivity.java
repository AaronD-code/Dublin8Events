
package com.example.dublin8events;

import android.content.Intent;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.CalendarView;
import android.widget.ListView;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Locale;

public class CalendarActivity extends AppCompatActivity {

    private final ArrayList<Event> events = new ArrayList<>();
    private final ArrayList<Event> selectedEvents = new ArrayList<>();
    private final ArrayList<String> eventTitles = new ArrayList<>();

    private ArrayAdapter<String> adapter;
    private TextView calendarStatus;

    private final ZoneId dublinZone = ZoneId.of("Europe/Dublin");

    private LocalDate selectedDate;
    private boolean eventsLoaded = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_calendar);

        CalendarView calendar = findViewById(R.id.eventsCalendar);

        ListView eventList = findViewById(R.id.calendarEventsList);

        calendarStatus = findViewById(R.id.calendarStatus);

        selectedDate = LocalDate.now(dublinZone);

        adapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_list_item_1,
                eventTitles);

        eventList.setAdapter(adapter);

        // Update events when a date is selected
        calendar.setOnDateChangeListener(
                (view, year, month, dayOfMonth) -> {

                    selectedDate = LocalDate.of(
                            year, month + 1, dayOfMonth);

                    if (eventsLoaded) {
                        showEventsForDate();
                    }
                });

        // Open the selected event
        eventList.setOnItemClickListener(
                (parent, view, position, id) -> {

                    Event event = selectedEvents.get(position);

                    Intent intent = new Intent(
                            this, EventDetailsActivity.class);

                    intent.putExtra("eventId", event.getEventId());

                    startActivity(intent);
                });

        findViewById(R.id.calendarBackButton)
                .setOnClickListener(v -> finish());

        loadEvents();
    }

    // Retrieve all events from Firebase
    private void loadEvents() {

        FirebaseFirestore.getInstance()
                .collection("events")
                .orderBy("startDate")
                .get()
                .addOnSuccessListener(result -> {

                    events.clear();

                    for (QueryDocumentSnapshot document : result) {
                        events.add(document.toObject(Event.class));
                    }

                    eventsLoaded = true;

                    showEventsForDate();
                })
                .addOnFailureListener(e ->
                        calendarStatus.setText(
                                "Unable to load events"));
    }

    // Display events taking place on the selected date
    private void showEventsForDate() {

        selectedEvents.clear();
        eventTitles.clear();

        for (Event event : events) {

            try {

                LocalDate start = Instant.parse(
                                event.getStartDate())
                        .atZone(dublinZone)
                        .toLocalDate();

                LocalDate end = Instant.parse(
                                event.getEndDate())
                        .atZone(dublinZone)
                        .toLocalDate();

                // Include events spanning multiple days
                if (!selectedDate.isBefore(start)
                        && !selectedDate.isAfter(end)) {

                    selectedEvents.add(event);

                    eventTitles.add(
                            event.getTitle()
                                    + "\n"
                                    + event.getVenueName());
                }

            } catch (Exception e) {
                // Skip events containing invalid dates
            }
        }

        adapter.notifyDataSetChanged();

        String formattedDate = selectedDate.format(
                DateTimeFormatter.ofPattern(
                        "dd MMM yyyy", Locale.UK));

        if (selectedEvents.isEmpty()) {

            calendarStatus.setText(
                    "No events on " + formattedDate);

        } else {

            calendarStatus.setText(
                    selectedEvents.size()
                            + " event(s) on "
                            + formattedDate);
        }
    }
}
