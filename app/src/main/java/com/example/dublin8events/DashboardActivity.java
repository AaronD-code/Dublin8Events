
package com.example.dublin8events;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Source;

public class DashboardActivity extends AppCompatActivity {

    private FirebaseAuth auth;
    private FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_dashboard);

        auth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        Button logoutButton = findViewById(R.id.logoutButton);
        logoutButton.setOnClickListener(v -> logout());

        FirebaseUser currentUser = auth.getCurrentUser();

        // Prevent access without authentication
        if (currentUser == null) {
            logout();
            return;
        }

        loadUserRole(currentUser.getUid());
    }

    // Retrieve the user's role from Firestore
    private void loadUserRole(String userId) {

        db.collection("users").document(userId)
                .get(Source.SERVER)
                .addOnSuccessListener(document -> {

                    String role = document.getString("role");

                    if ("admin".equals(role)) {
                        showAdminDashboard();
                    } else if ("user".equals(role)) {
                        showUserDashboard();
                    } else {
                        showMessage("Invalid user profile");
                        logout();
                    }
                })
                .addOnFailureListener(e -> {
                    showMessage("Unable to load user profile");
                    logout();
                });
    }

    // Display administrator options
    private void showAdminDashboard() {

        TextView title = findViewById(R.id.dashboardTitle);
        TextView welcome = findViewById(R.id.welcomeText);

        title.setText("Admin Dashboard");
        welcome.setText("Welcome, administrator");

        findViewById(R.id.browseEventsButton).setVisibility(View.GONE);
        findViewById(R.id.mapButton).setVisibility(View.GONE);
        findViewById(R.id.calendarButton).setVisibility(View.GONE);
        findViewById(R.id.subscriptionsButton).setVisibility(View.GONE);

        findViewById(R.id.addEventButton).setVisibility(View.VISIBLE);
        findViewById(R.id.manageEventsButton).setVisibility(View.VISIBLE);
        findViewById(R.id.createSurveyButton).setVisibility(View.VISIBLE);
        findViewById(R.id.viewFeedbackButton).setVisibility(View.VISIBLE);

        Button importButton = findViewById(R.id.importEventsButton);

        importButton.setVisibility(View.VISIBLE);
        importButton.setOnClickListener(v -> importSampleEvents());

        findViewById(R.id.manageEventsButton).setOnClickListener(v -> {
            Intent intent = new Intent(this, EventsActivity.class);
            startActivity(intent);
        });
        findViewById(R.id.addEventButton).setOnClickListener(v -> {
            Intent intent = new Intent(this, AddEventActivity.class);
            startActivity(intent);
        });
        findViewById(R.id.createSurveyButton).setOnClickListener(v -> {
            Intent intent = new Intent(this, CreateSurveyActivity.class);
            startActivity(intent);
        });
        findViewById(R.id.viewFeedbackButton).setOnClickListener(v -> {
            Intent intent = new Intent(this, FeedbackActivity.class);
            startActivity(intent);
        });
    }

    // Display regular user options
    private void showUserDashboard() {

        TextView title = findViewById(R.id.dashboardTitle);
        TextView welcome = findViewById(R.id.welcomeText);

        title.setText("Dublin 8 Events");
        welcome.setText("Welcome, community member");

        findViewById(R.id.browseEventsButton).setVisibility(View.VISIBLE);
        findViewById(R.id.mapButton).setVisibility(View.VISIBLE);
        findViewById(R.id.calendarButton).setVisibility(View.VISIBLE);
        findViewById(R.id.subscriptionsButton).setVisibility(View.VISIBLE);

        findViewById(R.id.addEventButton).setVisibility(View.GONE);
        findViewById(R.id.manageEventsButton).setVisibility(View.GONE);
        findViewById(R.id.createSurveyButton).setVisibility(View.GONE);
        findViewById(R.id.viewFeedbackButton).setVisibility(View.GONE);
        findViewById(R.id.importEventsButton).setVisibility(View.GONE);

        findViewById(R.id.browseEventsButton).setOnClickListener(v -> {
            Intent intent = new Intent(this, EventsActivity.class);
            startActivity(intent);
        });
        findViewById(R.id.mapButton).setOnClickListener(v -> {
            Intent intent = new Intent(this, MapActivity.class);
            startActivity(intent);
        });
        findViewById(R.id.calendarButton).setOnClickListener(v -> {
            Intent intent = new Intent(this, CalendarActivity.class);
            startActivity(intent);
        });
        findViewById(R.id.subscriptionsButton).setOnClickListener(v -> {
            Intent intent = new Intent(this, SubscriptionsActivity.class);
            startActivity(intent);
        });
    }

    // Sign out and return to the login screen
    private void logout() {

        auth.signOut();

        Intent intent = new Intent(this, MainActivity.class);

        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                | Intent.FLAG_ACTIVITY_CLEAR_TASK);

        startActivity(intent);
        finish();
    }

    private void showMessage(String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }
    // Import the supplied community events into Firestore
    private void importSampleEvents() {

        Button importButton = findViewById(R.id.importEventsButton);

        importButton.setEnabled(false);

        showMessage("Importing events...");

        EventImporter.importEvents(this,
                new EventImporter.ImportCallback() {

                    @Override
                    public void onSuccess(int count) {
                        showMessage(count + " events imported successfully");
                        importButton.setEnabled(true);
                    }

                    @Override
                    public void onFailure(String message) {
                        showMessage("Import failed: " + message);
                        importButton.setEnabled(true);
                    }
                });
    }
}
