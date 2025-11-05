package com.rupeedesk.smsaautosender;

import android.os.Bundle;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.rupeedesk.smsaautosender.model.SmsTask;

import java.util.ArrayList;
import java.util.List;

public class TasksActivity extends AppCompatActivity implements SmsTaskAdapter.OnTaskSendListener {

    private RecyclerView rvSmsTasks;
    private SmsTaskAdapter adapter;
    private List<SmsTask> taskList = new ArrayList<>();
    private FirebaseFirestore db;
    private CollectionReference tasksCollection;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_tasks);

        db = FirebaseFirestore.getInstance();
        tasksCollection = db.collection("smsInventory");

        rvSmsTasks = findViewById(R.id.rvSmsTasks);
        rvSmsTasks.setLayoutManager(new LinearLayoutManager(this));

        adapter = new SmsTaskAdapter(taskList, this);
        rvSmsTasks.setAdapter(adapter);

        fetchSmsTasks();
    }

    private void fetchSmsTasks() {
        tasksCollection.get().addOnCompleteListener(task -> {
            if (task.isSuccessful() && task.getResult() != null) {
                taskList.clear();
                for (QueryDocumentSnapshot doc : task.getResult()) {
                    SmsTask smsTask = doc.toObject(SmsTask.class);
                    smsTask.setId(doc.getId());
                    taskList.add(smsTask);
                }
                adapter.notifyDataSetChanged();
            } else {
                Toast.makeText(this, "Failed to load SMS tasks", Toast.LENGTH_SHORT).show();
            }
        });
    }

    @Override
    public void onSendClicked(SmsTask task) {
        boolean sent = SmsUtils.sendSms(this, task.getRecipient(), task.getMessage());
        if (sent) {
            Toast.makeText(this, "SMS sent to " + task.getRecipient(), Toast.LENGTH_SHORT).show();
            tasksCollection.document(task.getId()).delete()
                    .addOnSuccessListener(aVoid -> fetchSmsTasks())
                    .addOnFailureListener(e -> Toast.makeText(this, "Failed to update task", Toast.LENGTH_SHORT).show());
            // TODO: Update spins and earnings here if needed
        } else {
            Toast.makeText(this, "Failed to send SMS", Toast.LENGTH_SHORT).show();
        }
    }
}