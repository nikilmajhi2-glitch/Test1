package com.rupeedesk.smsaautosender;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.provider.Settings;
import android.text.TextUtils;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.firestore.FirebaseFirestore;

public class LoginActivity extends AppCompatActivity {

    private EditText etMobile, etPin;
    private Button btnLogin;
    private FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        etMobile = findViewById(R.id.etMobile);
        etPin = findViewById(R.id.etPin);
        btnLogin = findViewById(R.id.btnLogin);

        db = FirebaseFirestore.getInstance();

        btnLogin.setOnClickListener(v -> attemptLogin());
    }

    private void attemptLogin() {
        String mobile = etMobile.getText().toString().trim();
        String pin = etPin.getText().toString().trim();
        String deviceId = Settings.Secure.getString(getContentResolver(), Settings.Secure.ANDROID_ID);

        if (TextUtils.isEmpty(mobile) || mobile.length() < 10) {
            etMobile.setError("Enter valid mobile number");
            return;
        }
        if (TextUtils.isEmpty(pin) || pin.length() != 6) {
            etPin.setError("Enter 6-digit PIN");
            return;
        }

        db.collection("users").document(mobile).get().addOnSuccessListener(document -> {
            if (!document.exists()) {
                Toast.makeText(this, "User not registered", Toast.LENGTH_SHORT).show();
                return;
            }

            String storedDeviceId = document.getString("deviceId");
            String storedPinHash = document.getString("pinHash");

            if (storedDeviceId == null || storedDeviceId.isEmpty()) {
                db.collection("users").document(mobile)
                        .update("deviceId", deviceId)
                        .addOnSuccessListener(aVoid -> validatePin(pin, storedPinHash, mobile))
                        .addOnFailureListener(e -> Toast.makeText(this, "Error binding device", Toast.LENGTH_SHORT).show());
            } else if (!deviceId.equals(storedDeviceId)) {
                Toast.makeText(this, "Device mismatch. Contact admin for PIN reset.", Toast.LENGTH_LONG).show();
            } else {
                validatePin(pin, storedPinHash, mobile);
            }
        }).addOnFailureListener(e -> Toast.makeText(this, "Login failed", Toast.LENGTH_SHORT).show());
    }

    private void validatePin(String inputPin, String storedPinHash, String mobile) {
        if (PinUtils.hashPin(inputPin).equals(storedPinHash)) {
            Toast.makeText(this, "Login successful", Toast.LENGTH_SHORT).show();
            saveLogin(mobile);
            Intent intent = new Intent(this, MineActivity.class);
            startActivity(intent);
            finish();
        } else {
            Toast.makeText(this, "Invalid PIN", Toast.LENGTH_SHORT).show();
        }
    }

    private void saveLogin(String userId) {
        SharedPreferences prefs = getSharedPreferences("AppPrefs", Context.MODE_PRIVATE);
        prefs.edit().putString("userId", userId).apply();
    }
}