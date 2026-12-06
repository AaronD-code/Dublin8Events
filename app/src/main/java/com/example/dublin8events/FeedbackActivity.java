
package com.example.dublin8events;

import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.ListView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.google.firebase.firestore.Source;

import java.util.ArrayList;
import java.util.Locale;

public class FeedbackActivity extends AppCompatActivity {

    private FirebaseFirestore db;

    private Spinner surveySpinner;
    private TextView questionText;
    private TextView summaryText;

    private final ArrayList<String> surveyIds = new ArrayList<>();
    private final ArrayList<String> surveyTitles = new ArrayList<>();
    private final ArrayList<String> surveyQuestions = new ArrayList<>();
    private final ArrayList<String> responses = new ArrayList<>();

    private ArrayAdapter<String> surveyAdapter;
    private ArrayAdapter<String> responseAdapter;

    private String selectedSurveyId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_feedback);

        db = FirebaseFirestore.getInstance();

        surveySpinner = findViewById(R.id.feedbackSurveySpinner);
        questionText = findViewById(R.id.feedbackQuestion);
        summaryText = findViewById(R.id.feedbackSummary);

        ListView responsesList =
                findViewById(R.id.feedbackResponsesList);

        surveyAdapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_item,
                surveyTitles);

        surveyAdapter.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item);

        surveySpinner.setAdapter(surveyAdapter);

        responseAdapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_list_item_1,
                responses);

        responsesList.setAdapter(responseAdapter);

        surveySpinner.setEnabled(false);

        surveySpinner.setOnItemSelectedListener(
                new AdapterView.OnItemSelectedListener() {

                    @Override
                    public void onItemSelected(
                            AdapterView<?> parent,
                            View view,
                            int position,
                            long id) {

                        if (position >= 0
                                && position < surveyIds.size()) {

                            selectedSurveyId =
                                    surveyIds.get(position);

                            questionText.setText(
                                    surveyQuestions.get(position));

                            loadResponses(selectedSurveyId);
                        }
                    }

                    @Override
                    public void onNothingSelected(
                            AdapterView<?> parent) {
                    }
                });

        findViewById(R.id.feedbackBackButton)
                .setOnClickListener(v -> finish());

        checkAdminAccess();
    }

    // Only administrators may view all survey responses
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

                    if ("admin".equals(
                            document.getString("role"))) {

                        loadSurveys();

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

    // Retrieve all published surveys
    private void loadSurveys() {

        db.collection("surveys")
                .get(Source.SERVER)
                .addOnSuccessListener(result -> {

                    surveyIds.clear();
                    surveyTitles.clear();
                    surveyQuestions.clear();

                    for (QueryDocumentSnapshot document : result) {

                        surveyIds.add(document.getId());

                        surveyTitles.add(
                                document.getString("eventTitle"));

                        surveyQuestions.add(
                                document.getString("question"));
                    }

                    surveyAdapter.notifyDataSetChanged();

                    if (surveyIds.isEmpty()) {

                        summaryText.setText(
                                "No surveys have been published.");

                    } else {

                        surveySpinner.setEnabled(true);
                    }
                })
                .addOnFailureListener(e ->
                        summaryText.setText(
                                "Unable to load surveys"));
    }

    // Retrieve responses for the selected survey
    private void loadResponses(String surveyId) {

        summaryText.setText("Loading feedback...");

        responses.clear();
        responseAdapter.notifyDataSetChanged();

        db.collection("surveys")
                .document(surveyId)
                .collection("responses")
                .orderBy("submittedAt")
                .get(Source.SERVER)
                .addOnSuccessListener(result -> {

                    // Ignore results from a previously selected survey
                    if (!surveyId.equals(selectedSurveyId)) {
                        return;
                    }

                    responses.clear();

                    int totalRating = 0;
                    int count = 0;

                    for (QueryDocumentSnapshot document : result) {

                        Long rating = document.getLong("rating");

                        String comment =
                                document.getString("comment");

                        if (rating != null) {

                            totalRating += rating.intValue();
                            count++;

                            responses.add(
                                    "Response " + count
                                            + "\nRating: "
                                            + rating + "/5"
                                            + "\n\n"
                                            + comment);
                        }
                    }

                    responseAdapter.notifyDataSetChanged();

                    if (count == 0) {

                        summaryText.setText(
                                "No feedback submitted yet.");

                    } else {

                        double average =
                                (double) totalRating / count;

                        summaryText.setText(
                                String.format(
                                        Locale.UK,
                                        "Responses: %d\n"
                                                + "Average rating: %.1f/5",
                                        count,
                                        average));
                    }
                })
                .addOnFailureListener(e -> {

                    if (surveyId.equals(selectedSurveyId)) {

                        summaryText.setText(
                                "Unable to load feedback");
                    }
                });
    }

    private void showMessage(String message) {

        Toast.makeText(this,
                message,
                Toast.LENGTH_LONG).show();
    }
}
