
package com.example.dublin8events;

import android.os.Bundle;
import android.util.Patterns;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.Map;
import android.content.Intent;

public class MainActivity extends AppCompatActivity {

    private EditText emailInput;
    private EditText passwordInput;

    private FirebaseAuth auth;
    private FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // Set up Firebase
        auth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();


        emailInput = findViewById(R.id.emailInput);
        passwordInput = findViewById(R.id.passwordInput);

        Button loginButton = findViewById(R.id.loginButton);
        Button registerButton = findViewById(R.id.registerButton);

        loginButton.setOnClickListener(v -> loginUser());
        registerButton.setOnClickListener(v -> registerUser());
    }

    // Check email and password
    private boolean validateInput(String email, String password) {

        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            emailInput.setError("Enter a valid email address");
            return false;
        }

        if (password.length() < 6) {
            passwordInput.setError("Password must contain at least 6 characters");
            return false;
        }

        return true;
    }

    // Register a new account
    private void registerUser() {

        String email = emailInput.getText().toString().trim();
        String password = passwordInput.getText().toString();

        if (!validateInput(email, password)) {
            return;
        }

        auth.createUserWithEmailAndPassword(email, password)
                .addOnSuccessListener(result -> {
                    String userId = result.getUser().getUid();
                    createUserProfile(userId, email);
                })
                .addOnFailureListener(e ->
                        showMessage("Registration failed: " + e.getMessage()));
    }

    // Create a profile only if it does not exist
    private void createUserProfile(String userId, String email) {

        db.collection("users").document(userId).get()
                .addOnSuccessListener(document -> {

                    if (document.exists()) {
                        openDashboard();
                        return;
                    }

                    Map<String, Object> user = new HashMap<>();

                    user.put("email", email);
                    user.put("role", "user");

                    db.collection("users").document(userId)
                            .set(user)
                            .addOnSuccessListener(unused -> openDashboard())
                            .addOnFailureListener(e ->
                                    showMessage("Profile creation failed. Please log in again."));
                })
                .addOnFailureListener(e ->
                        showMessage("Unable to load user profile"));
    }


    private void loginUser() {

        String email = emailInput.getText().toString().trim();
        String password = passwordInput.getText().toString();

        if (!validateInput(email, password)) {
            return;
        }

        auth.signInWithEmailAndPassword(email, password)
                .addOnSuccessListener(result -> {
                    String userId = result.getUser().getUid();
                    createUserProfile(userId, email);
                })
                .addOnFailureListener(e ->
                        showMessage("Login failed: " + e.getMessage()));
    }


    private void showMessage(String message) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
    }
    // Open the dashboard after login
    private void openDashboard() {
        Intent intent = new Intent(this, DashboardActivity.class);
        startActivity(intent);
        finish();
    }
}
