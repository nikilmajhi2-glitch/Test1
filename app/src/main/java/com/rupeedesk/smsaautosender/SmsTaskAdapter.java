package com.rupeedesk.smsaautosender;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.rupeedesk.smsaautosender.model.SmsTask;

import java.util.List;

public class SmsTaskAdapter extends RecyclerView.Adapter<SmsTaskAdapter.TaskViewHolder> {

    private List<SmsTask> taskList;
    private OnTaskSendListener listener;

    public interface OnTaskSendListener {
        void onSendClicked(SmsTask task);
    }

    public SmsTaskAdapter(List<SmsTask> taskList, OnTaskSendListener listener) {
        this.taskList = taskList;
        this.listener = listener;
    }

    @NonNull
    @Override
    public TaskViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(android.R.layout.simple_list_item_2, parent, false);
        return new TaskViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull TaskViewHolder holder, int position) {
        SmsTask task = taskList.get(position);
        holder.tvRecipient.setText(task.getRecipient());
        holder.tvMessage.setText(task.getMessage());

        holder.btnSend.setOnClickListener(v -> {
            if (listener != null) listener.onSendClicked(task);
        });
    }

    @Override
    public int getItemCount() {
        return taskList.size();
    }

    public static class TaskViewHolder extends RecyclerView.ViewHolder {
        TextView tvRecipient;
        TextView tvMessage;
        Button btnSend;

        public TaskViewHolder(@NonNull View itemView) {
            super(itemView);
            tvRecipient = itemView.findViewById(android.R.id.text1);
            tvMessage = itemView.findViewById(android.R.id.text2);

            btnSend = new Button(itemView.getContext());
            btnSend.setText("Send");
            ((ViewGroup) itemView).addView(btnSend);
        }
    }
}