
package com.example.dublin8events;

import android.content.Context;

import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.WriteBatch;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Scanner;

public class EventImporter {

    public interface ImportCallback {
        void onSuccess(int count);
        void onFailure(String message);
    }

    // Read the supplied JSON file and upload events
    public static void importEvents(Context context,
                                    ImportCallback callback) {

        FirebaseFirestore db = FirebaseFirestore.getInstance();

        try {
            InputStream input = context.getAssets()
                    .open("community_events.json");

            String json;

            try (Scanner scanner = new Scanner(
                    input, StandardCharsets.UTF_8.name())) {
                scanner.useDelimiter("\\A");
                json = scanner.hasNext() ? scanner.next() : "";
            }

            JSONArray events = new JSONArray(json);

            WriteBatch batch = db.batch();

            for (int i = 0; i < events.length(); i++) {

                JSONObject event = events.getJSONObject(i);

                JSONObject organization =
                        event.getJSONObject("partner_organization");

                JSONObject datetime =
                        event.getJSONObject("datetime");

                JSONObject location =
                        event.getJSONObject("location");

                JSONObject coordinates =
                        location.getJSONObject("coordinates");

                String eventId = event.getString("event_id");

                Map<String, Object> data = new HashMap<>();

                data.put("eventId", eventId);
                data.put("title", event.getString("title"));
                data.put("description", event.getString("description"));
                data.put("category", event.getString("category"));

                data.put("organization",
                        organization.getString("name"));

                data.put("partnerId",
                        organization.getString("partner_id"));

                data.put("contactEmail",
                        organization.getString("contact_email"));

                data.put("startDate", datetime.getString("start"));
                data.put("endDate", datetime.getString("end"));
                data.put("recurrence", datetime.getString("recurrence"));

                data.put("venueName", location.getString("venue_name"));
                data.put("address", location.getString("address"));
                data.put("eircode", location.getString("eircode"));
                data.put("area", location.getString("area"));

                data.put("latitude", coordinates.getDouble("lat"));
                data.put("longitude", coordinates.getDouble("lng"));

                data.put("capacity", event.getInt("capacity"));
                data.put("free", event.getBoolean("is_free"));

                List<String> accessibility = new ArrayList<>();
                JSONArray accessibilityArray =
                        event.getJSONArray("accessibility");

                for (int j = 0; j < accessibilityArray.length(); j++) {
                    accessibility.add(accessibilityArray.getString(j));
                }

                data.put("accessibility", accessibility);

                batch.set(db.collection("events")
                        .document(eventId), data);
            }

            // Upload all events together
            batch.commit()
                    .addOnSuccessListener(unused ->
                            callback.onSuccess(events.length()))
                    .addOnFailureListener(e ->
                            callback.onFailure(e.getMessage()));

        } catch (Exception e) {
            callback.onFailure(e.getMessage());
        }
    }
}
