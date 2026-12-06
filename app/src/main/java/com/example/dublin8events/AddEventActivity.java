
package com.example.dublin8events;

import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Source;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.TimeZone;

import android.location.Address;
import android.location.Geocoder;
import android.widget.TextView;
import java.util.List;

public class AddEventActivity extends AppCompatActivity {

    private EditText titleInput;
    private EditText descriptionInput;
    private EditText organizationInput;
    private EditText venueInput;
    private EditText addressInput;
    private EditText latitudeInput;
    private EditText longitudeInput;
    private EditText capacityInput;

    private Spinner categorySpinner;
    private CheckBox freeCheckbox;

    private Button startDateButton;
    private Button endDateButton;
    private Button saveButton;

    private Calendar startDate;
    private Calendar endDate;

    private FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_event);

        db = FirebaseFirestore.getInstance();

        titleInput = findViewById(R.id.eventTitleInput);
        descriptionInput = findViewById(R.id.eventDescriptionInput);
        organizationInput = findViewById(R.id.eventOrganizationInput);
        venueInput = findViewById(R.id.eventVenueInput);
        addressInput = findViewById(R.id.eventAddressInput);
        latitudeInput = findViewById(R.id.eventLatitudeInput);
        longitudeInput = findViewById(R.id.eventLongitudeInput);
        capacityInput = findViewById(R.id.eventCapacityInput);

        categorySpinner = findViewById(R.id.eventCategorySpinner);
        freeCheckbox = findViewById(R.id.eventFreeCheckbox);

        startDateButton = findViewById(R.id.startDateButton);
        endDateButton = findViewById(R.id.endDateButton);
        saveButton = findViewById(R.id.saveEventButton);

        setupCategories();

        findViewById(R.id.findCoordinatesButton)
                .setOnClickListener(v -> findCoordinates());

        startDateButton.setOnClickListener(v -> selectDate(true));
        endDateButton.setOnClickListener(v -> selectDate(false));

        saveButton.setEnabled(false);
        saveButton.setOnClickListener(v -> saveEvent());

        findViewById(R.id.cancelEventButton)
                .setOnClickListener(v -> finish());

        checkAdminAccess();
    }

    // Only administrators can create events
    private void checkAdminAccess() {

        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();

        if (user == null) {
            finish();
            return;
        }

        db.collection("users").document(user.getUid())
                .get(Source.SERVER)
                .addOnSuccessListener(document -> {

                    if ("admin".equals(document.getString("role"))) {
                        saveButton.setEnabled(true);
                    } else {
                        showMessage("Administrator access required");
                        finish();
                    }
                })
                .addOnFailureListener(e -> {
                    showMessage("Unable to verify administrator access");
                    finish();
                });
    }

    // Categories taken from the supplied event dataset
    private void setupCategories() {

        String[] categories = {
                "Arts & Culture",
                "Education & Skills",
                "Environment & Volunteering",
                "Health & Wellbeing",
                "Sustainability & Makers",
                "Family & Youth",
                "Advice & Support",
                "Social & Integration",
                "Other"
        };

        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_item,
                categories
        );

        adapter.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item);

        categorySpinner.setAdapter(adapter);
    }

    // Allow the administrator to select a date and time
    private void selectDate(boolean isStartDate) {

        Calendar selected = Calendar.getInstance(
                TimeZone.getTimeZone("Europe/Dublin"));

        DatePickerDialog datePicker = new DatePickerDialog(
                this,
                (view, year, month, day) -> {

                    selected.set(year, month, day);

                    TimePickerDialog timePicker = new TimePickerDialog(
                            this,
                            (timeView, hour, minute) -> {

                                selected.set(Calendar.HOUR_OF_DAY, hour);
                                selected.set(Calendar.MINUTE, minute);
                                selected.set(Calendar.SECOND, 0);
                                selected.set(Calendar.MILLISECOND, 0);

                                SimpleDateFormat displayFormat =
                                        new SimpleDateFormat(
                                                "dd MMM yyyy, HH:mm",
                                                Locale.UK);

                                displayFormat.setTimeZone(
                                        TimeZone.getTimeZone("Europe/Dublin"));

                                String formattedDate =
                                        displayFormat.format(selected.getTime());

                                if (isStartDate) {
                                    startDate = selected;
                                    startDateButton.setText(
                                            "Start: " + formattedDate);
                                } else {
                                    endDate = selected;
                                    endDateButton.setText(
                                            "End: " + formattedDate);
                                }
                            },
                            selected.get(Calendar.HOUR_OF_DAY),
                            selected.get(Calendar.MINUTE),
                            true
                    );

                    timePicker.show();
                },
                selected.get(Calendar.YEAR),
                selected.get(Calendar.MONTH),
                selected.get(Calendar.DAY_OF_MONTH)
        );

        datePicker.getDatePicker()
                .setMinDate(System.currentTimeMillis());

        datePicker.show();
    }

    // Convert dates to the format used by the imported events
    private String formatDate(Calendar date) {

        SimpleDateFormat format = new SimpleDateFormat(
                "yyyy-MM-dd'T'HH:mm:ss'Z'",
                Locale.US
        );

        format.setTimeZone(TimeZone.getTimeZone("UTC"));

        return format.format(date.getTime());
    }

    // Retrieve text from an input field
    private String getText(EditText input) {
        return input.getText().toString().trim();
    }

    // Validate and save the new event
    private void saveEvent() {

        String title = getText(titleInput);
        String description = getText(descriptionInput);
        String organization = getText(organizationInput);
        String venue = getText(venueInput);
        String address = getText(addressInput);

        if (title.isEmpty() || description.isEmpty()
                || organization.isEmpty() || venue.isEmpty()
                || address.isEmpty()) {

            showMessage("Please complete all event details");
            return;
        }

        if (startDate == null || endDate == null) {
            showMessage("Please select both dates");
            return;
        }

        if (startDate.getTimeInMillis() <= System.currentTimeMillis()) {
            showMessage("The start date must be in the future");
            return;
        }

        if (!endDate.after(startDate)) {
            showMessage("End date must be after the start date");
            return;
        }

        double latitude;
        double longitude;
        int capacity;

        try {
            latitude = Double.parseDouble(getText(latitudeInput));
            longitude = Double.parseDouble(getText(longitudeInput));
            capacity = Integer.parseInt(getText(capacityInput));

        } catch (NumberFormatException e) {
            showMessage("Enter valid coordinates and capacity");
            return;
        }

        if (!Double.isFinite(latitude) || !Double.isFinite(longitude)
                || latitude < -90 || latitude > 90
                || longitude < -180 || longitude > 180) {

            showMessage("Invalid location coordinates");
            return;
        }

        if (capacity <= 0) {
            showMessage("Capacity must be greater than zero");
            return;
        }

        // Generate a unique Firestore document ID
        DocumentReference eventRef =
                db.collection("events").document();

        Map<String, Object> event = new HashMap<>();

        event.put("eventId", eventRef.getId());
        event.put("title", title);
        event.put("description", description);
        event.put("category",
                categorySpinner.getSelectedItem().toString());
        event.put("organization", organization);

        event.put("startDate", formatDate(startDate));
        event.put("endDate", formatDate(endDate));
        event.put("recurrence", "none");

        event.put("venueName", venue);
        event.put("address", address);
        event.put("latitude", latitude);
        event.put("longitude", longitude);

        event.put("capacity", capacity);
        event.put("free", freeCheckbox.isChecked());

        // Prevent repeated submissions
        saveButton.setEnabled(false);

        eventRef.set(event)
                .addOnSuccessListener(unused -> {
                    showMessage("Event created successfully");
                    finish();
                })
                .addOnFailureListener(e -> {
                    saveButton.setEnabled(true);
                    showMessage("Unable to save event: " + e.getMessage());
                });
    }

    private void showMessage(String message) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
    }

    // Automatically retrieve coordinates from the venue address
    private void findCoordinates() {

        String address = getText(addressInput);

        if (address.isEmpty()) {
            addressInput.setError("Please enter a venue address");
            return;
        }

        Button findButton =
                findViewById(R.id.findCoordinatesButton);

        TextView status =
                findViewById(R.id.coordinatesStatus);

        if (!Geocoder.isPresent()) {
            status.setText("Address lookup unavailable. Enter coordinates manually.");
            return;
        }

        findButton.setEnabled(false);

        status.setText("Searching for address...");

        // Perform the network lookup away from the UI thread
        new Thread(() -> {

            try {

                Geocoder geocoder =
                        new Geocoder(this, Locale.UK);

                List<Address> results =
                        geocoder.getFromLocationName(
                                address + ", Ireland", 1);

                runOnUiThread(() -> {

                    if (isFinishing() || isDestroyed()) {
                        return;
                    }

                    findButton.setEnabled(true);

                    if (!address.equals(getText(addressInput))) {
                        status.setText("Address changed. Please search again.");
                        return;
                    }

                    if (results != null && !results.isEmpty()) {

                        Address location = results.get(0);

                        latitudeInput.setText(
                                String.valueOf(location.getLatitude()));

                        longitudeInput.setText(
                                String.valueOf(location.getLongitude()));

                        status.setText(
                                "Location found: "
                                        + location.getAddressLine(0)
                                        + ". Please verify the result.");

                    } else {

                        status.setText(
                                "Address not found. Try a more specific address.");
                    }
                });

            } catch (Exception e) {

                runOnUiThread(() -> {

                    if (isFinishing() || isDestroyed()) {
                        return;
                    }

                    findButton.setEnabled(true);

                    status.setText(
                            "Location lookup failed. Enter coordinates manually.");
                });
            }

        }).start();
    }

}
