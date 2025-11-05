package com.rupeedesk.smsaautosender;

import android.content.Intent;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.LinearLayoutManager;
import android.net.Uri;
import android.os.Bundle;
import android.widget.*;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.firestore.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class MineActivity extends AppCompatActivity {

    private TextView tvUserId, tvReferralCode, tvReferredBy, tvBalance, tvSpins, tvShareEarnings, tvAvailableBalance, tvWithdrawalCharge;
    private EditText etAccountNumber, etBankName, etIfsc;
    private Button btnSaveBankDetails, btnSubmitWithdraw, btnSpinWheel, btnOpenTasks, btnCustomerService;
    private Spinner spinnerWithdrawAmounts;
    private RecyclerView rvWithdrawalHistory;

    private WithdrawalsAdapter withdrawalsAdapter;
    private List<WithdrawalRecord> withdrawalList = new ArrayList<>();

    private FirebaseFirestore db;
    private String userId;
    private double balance = 0.0;
    private int spins = 0;
    private double shareEarnings = 0.0;

    private final int[] allowedWithdrawals = {100, 200, 300, 500, 1000, 2000, 5000};
    private final double withdrawalChargePercent = 6.0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_mine);

        db = FirebaseFirestore.getInstance();

        userId = getSharedPreferences("AppPrefs", MODE_PRIVATE).getString("userId", null);
        if (userId == null) {
            Toast.makeText(this, "User not logged in", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        tvUserId = findViewById(R.id.tvUserId);
        tvReferralCode = findViewById(R.id.tvReferralCode);
        tvReferredBy = findViewById(R.id.tvReferredBy);
        tvBalance = findViewById(R.id.tvBalance);
        tvSpins = findViewById(R.id.tvSpins);
        tvShareEarnings = findViewById(R.id.tvShareEarnings);
        tvAvailableBalance = findViewById(R.id.tvAvailableBalance);
        tvWithdrawalCharge = findViewById(R.id.tvWithdrawalCharge);

        etAccountNumber = findViewById(R.id.etAccountNumber);
        etBankName = findViewById(R.id.etBankName);
        etIfsc = findViewById(R.id.etIfsc);

        btnSaveBankDetails = findViewById(R.id.btnSaveBankDetails);
        btnSubmitWithdraw = findViewById(R.id.btnSubmitWithdraw);
        btnSpinWheel = findViewById(R.id.btnSpinWheel);
        btnOpenTasks = findViewById(R.id.btnOpenTasks);
        btnCustomerService = findViewById(R.id.btnCustomerService);

        spinnerWithdrawAmounts = findViewById(R.id.spinnerWithdrawAmounts);
        rvWithdrawalHistory = findViewById(R.id.rvWithdrawalHistory);

        ArrayAdapter<Integer> spinnerAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item);
        for (int amt : allowedWithdrawals) spinnerAdapter.add(amt);
        spinnerAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerWithdrawAmounts.setAdapter(spinnerAdapter);

        withdrawalsAdapter = new WithdrawalsAdapter(withdrawalList);
        rvWithdrawalHistory.setLayoutManager(new LinearLayoutManager(this));
        rvWithdrawalHistory.setAdapter(withdrawalsAdapter);

        btnSaveBankDetails.setOnClickListener(v -> saveBankDetails());
        btnSubmitWithdraw.setOnClickListener(v -> submitWithdrawal());
        btnSpinWheel.setOnClickListener(v -> openSpinWheel());
        btnOpenTasks.setOnClickListener(v -> openTasksPage());
        btnCustomerService.setOnClickListener(v -> openCustomerService());

        loadUserData();
        loadWithdrawalHistory();
    }

    private void loadUserData() {
        db.collection("users").document(userId).get().addOnSuccessListener(document -> {
            if (document.exists()) {
                String userIdStr = document.getString("userId");
                String referralCode = document.getString("referralCode");
                String referredBy = document.getString("referredBy");
                balance = document.getDouble("balance") != null ? document.getDouble("balance") : 0.0;
                spins = document.getLong("spins") != null ? document.getLong("spins").intValue() : 0;
                shareEarnings = document.getDouble("shareEarnings") != null ? document.getDouble("shareEarnings") : 0.0;

                Map<String, Object> bank = (Map<String, Object>) document.get("bank");
                if (bank != null) {
                    etAccountNumber.setText((String) bank.get("accountNumber"));
                    etBankName.setText((String) bank.get("bankName"));
                    etIfsc.setText((String) bank.get("ifsc"));
                }

                tvUserId.setText("User ID: " + userIdStr);
                tvReferralCode.setText("Referral Code: " + referralCode);
                tvReferredBy.setText("Referred By: " + (referredBy != null ? referredBy : "N/A"));
                tvBalance.setText(String.format("Balance: ₹%.2f", balance));
                tvAvailableBalance.setText(String.format("Available Balance: ₹%.2f", balance));
                tvSpins.setText("Spins available: " + spins);
                tvShareEarnings.setText(String.format("Share Earnings: ₹%.2f", shareEarnings));
            }
        }).addOnFailureListener(e -> Toast.makeText(this, "Failed to load user data", Toast.LENGTH_SHORT).show());
    }

    private void saveBankDetails() {
        String accNum = etAccountNumber.getText().toString().trim();
        String bankName = etBankName.getText().toString().trim();
        String ifsc = etIfsc.getText().toString().trim();

        if (accNum.isEmpty() || bankName.isEmpty() || ifsc.isEmpty()) {
            Toast.makeText(this, "Please fill all bank details", Toast.LENGTH_SHORT).show();
            return;
        }

        db.collection("users").document(userId).update("bank",
                new BankDetails(accNum, bankName, ifsc))
                .addOnSuccessListener(aVoid -> Toast.makeText(this, "Bank details saved", Toast.LENGTH_SHORT).show())
                .addOnFailureListener(e -> Toast.makeText(this, "Failed to save bank details", Toast.LENGTH_SHORT).show());
    }

    private void submitWithdrawal() {
        int selectedAmount = (int) spinnerWithdrawAmounts.getSelectedItem();
        double charge = selectedAmount * withdrawalChargePercent / 100.0;
        double totalDeduct = selectedAmount + charge;

        if (balance < totalDeduct) {
            Toast.makeText(this, "Insufficient balance for withdrawal including charge", Toast.LENGTH_SHORT).show();
            return;
        }

        String withdrawalId = db.collection("users").document(userId)
                .collection("withdrawals").document().getId();

        WithdrawalRecord newWithdraw = new WithdrawalRecord(
                withdrawalId,
                selectedAmount,
                charge,
                selectedAmount - charge,
                "submitted",
                System.currentTimeMillis(),
                0L,
                0L);

        DocumentReference userRef = db.collection("users").document(userId);
        DocumentReference wdRef = userRef.collection("withdrawals").document(withdrawalId);

        db.runTransaction(transaction -> {
            DocumentSnapshot snapshot = transaction.get(userRef);
            double currentBalance = snapshot.getDouble("balance") != null ? snapshot.getDouble("balance") : 0.0;
            if (currentBalance < totalDeduct) {
                throw new FirebaseFirestoreException("Insufficient balance",
                        FirebaseFirestoreException.Code.ABORTED);
            }

            transaction.update(userRef, "balance", currentBalance - totalDeduct);
            transaction.set(wdRef, newWithdraw);
            return null;
        }).addOnSuccessListener(aVoid -> {
            Toast.makeText(this, "Withdrawal requested successfully", Toast.LENGTH_SHORT).show();
            balance -= totalDeduct;
            tvBalance.setText(String.format("Balance: ₹%.2f", balance));
            tvAvailableBalance.setText(String.format("Available Balance: ₹%.2f", balance));
            loadWithdrawalHistory();
        }).addOnFailureListener(e -> {
            if (e instanceof FirebaseFirestoreException) {
                Toast.makeText(this, e.getMessage(), Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(this, "Withdrawal request failed", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void loadWithdrawalHistory() {
        withdrawalList.clear();
        db.collection("users").document(userId)
                .collection("withdrawals")
                .orderBy("requestedAt", Query.Direction.DESCENDING)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    for (DocumentSnapshot doc : queryDocumentSnapshots) {
                        WithdrawalRecord wr = doc.toObject(WithdrawalRecord.class);
                        withdrawalList.add(wr);
                    }
                    withdrawalsAdapter.notifyDataSetChanged();
                });
    }

    private void openSpinWheel() {
        Toast.makeText(this, "Spin wheel feature to be implemented", Toast.LENGTH_SHORT).show();
    }

    private void openTasksPage() {
        startActivity(new Intent(this, TasksActivity.class));
    }

    private void openCustomerService() {
        String url = "https://your-customerservice-link.com"; 
        startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
    }

    public static class BankDetails {
        public String accountNumber;
        public String bankName;
        public String ifsc;

        public BankDetails() {}

        public BankDetails(String accountNumber, String bankName, String ifsc) {
            this.accountNumber = accountNumber;
            this.bankName = bankName;
            this.ifsc = ifsc;
        }
    }

    public static class WithdrawalRecord {
        public String id;
        public int amount;
        public double charge;
        public double netAmount;
        public String status;
        public long requestedAt;
        public long processedAt;
        public long completedAt;

        public WithdrawalRecord() {}

        public WithdrawalRecord(String id, int amount, double charge, double netAmount,
                                String status, long requestedAt, long processedAt, long completedAt) {
            this.id = id;
            this.amount = amount;
            this.charge = charge;
            this.netAmount = netAmount;
            this.status = status;
            this.requestedAt = requestedAt;
            this.processedAt = processedAt;
            this.completedAt = completedAt;
        }
    }

    private static class WithdrawalsAdapter extends RecyclerView.Adapter<WithdrawalsAdapter.ViewHolder> {
        private List<WithdrawalRecord> withdrawalList;

        public WithdrawalsAdapter(List<WithdrawalRecord> withdrawalList) {
            this.withdrawalList = withdrawalList;
        }

        @NonNull
        @Override
        public WithdrawalsAdapter.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View itemView = View.inflate(parent.getContext(), android.R.layout.simple_list_item_2, null);
            return new ViewHolder(itemView);
        }

        @Override
        public void onBindViewHolder(@NonNull WithdrawalsAdapter.ViewHolder holder, int position) {
            WithdrawalRecord wr = withdrawalList.get(position);
            holder.tv1.setText(String.format("₹%d - %s", wr.amount, wr.status));
            holder.tv2.setText(String.format("Charge: ₹%.2f, Net: ₹%.2f", wr.charge, wr.netAmount));
        }

        @Override
        public int getItemCount() {
            return withdrawalList.size();
        }

        static class ViewHolder extends RecyclerView.ViewHolder {
            TextView tv1, tv2;

            public ViewHolder(@NonNull View itemView) {
                super(itemView);
                tv1 = itemView.findViewById(android.R.id.text1);
                tv2 = itemView.findViewById(android.R.id.text2);
            }
        }
    }
}