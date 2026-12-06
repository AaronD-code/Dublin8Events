
package com.example.dublin8events;

import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.google.firebase.firestore.Source;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

public class CreateSurveyActivity extends AppCompatActivity {

    private FirebaseFirestore db;

    private Spinner eventSpinner;
    private EditText questionInput;
    private Button saveButton;

    private final ArrayList<Event> events = new ArrayList<>();
    private final ArrayList<String> eventTitles = new ArrayList<>();

    private ArrayAdapter<String> adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_create_survey);

        db = FirebaseFirestore.getInstance();

        eventSpinner = findViewById(R.id.surveyEventSpinner);
        questionInput = findViewById(R.id.surveyQuestionInput);
        saveButton = findViewById(R.id.saveSurveyButton);

        adapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_item,
                eventTitles);

        adapter.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item);

        eventSpinner.setAdapter(adapter);

        saveButton.setOnClickListener(v -> saveSurvey());

        findViewById(R.id.cancelSurveyButton)
                .setOnClickListener(v -> finish());

        checkAdminAccess();
    }

    // Check admin access
    private void checkAdminAccess() {

        FirebaseUser user = FirebaseAuth.getInstance()
                .getCurrentUser();

        if (user == null) {
            finish();
            return;
        }

        db.collection("users")
                .document(user.getUid())
                .get(Source.SERVER)
                .addOnSuccessListener(document -> {

                    if ("admin".equals(document.getString("role"))) {
                        loadEvents();
                    } else {
                        showMessage("Administrator access required");
                        finish();
                    }
                })
                .addOnFailureListener(e -> {
                    showMessage("Unable to verify access");
                    finish();
                });
    }

    // Load events for the dropdown
    private void loadEvents() {

        db.collection("events")
                .orderBy("startDate")
                .get()
                .addOnSuccessListener(result -> {

                    events.clear();
                    eventTitles.clear();

                    for (QueryDocumentSnapshot document : result) {

                        Event event = document.toObject(Event.class);

                        events.add(event);
                        eventTitles.add(event.getTitle());
                    }

                    adapter.notifyDataSetChanged();

                    saveButton.setEnabled(!events.isEmpty());

                    if (events.isEmpty()) {
                        showMessage("No events available");
                    }
                })
                .addOnFailureListener(e ->
                        showMessage("Unable to load events"));
    }

    // Check the question before publishing
    private void saveSurvey() {

        String question = questionInput.getText()
                .toString().trim();

        if (question.isEmpty()) {
            questionInput.setError("Enter a survey question");
            return;
        }

        int position = eventSpinner.getSelectedItemPosition();

        if (position < 0 || position >= events.size()) {
            showMessage("Please select an event");
            return;
        }

        Event event = events.get(position);

        saveButton.setEnabled(false);

        // Check if this event already has a survey
        db.collection("surveys")
                .document(event.getEventId())
                .get(Source.SERVER)
                .addOnSuccessListener(document -> {

                    if (document.exists()) {
                        showMessage("A survey already exists for this event");
                        saveButton.setEnabled(true);
                        return;
                    }

                    Map<String, Object> survey = new HashMap<>();

                    survey.put("eventId", event.getEventId());
                    survey.put("eventTitle", event.getTitle());
                    survey.put("question", question);
                    survey.put("createdAt",
                            FieldValue.serverTimestamp());

                    db.collection("surveys")
                            .document(event.getEventId())
                            .set(survey)
                            .addOnSuccessListener(unused -> {

                                showMessage("Survey published successfully");
                                finish();
                            })
                            .addOnFailureListener(e -> {

                                saveButton.setEnabled(true);
                                showMessage("Unable to publish survey");
                            });
                })
                .addOnFailureListener(e -> {

                    saveButton.setEnabled(true);
                    showMessage("Unable to check existing survey");
                });
    }

    private void showMessage(String message) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
    }
}
