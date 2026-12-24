package io.github.karamegy.giti.adapters;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.util.Base64;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

import io.github.karamegy.giti.R;
import io.github.karamegy.giti.models.ChatMessage;

public class ChatAdapter extends RecyclerView.Adapter<ChatAdapter.Holder> {

    public interface OnDeleteListener {
        void onDelete(ChatMessage msg);
    }

    private final List<ChatMessage> items = new ArrayList<>();
    private final String currentPilotName;
    private final boolean isAdmin;
    private final OnDeleteListener deleteListener;

    public ChatAdapter(String currentPilotName, boolean isAdmin, OnDeleteListener deleteListener) {
        this.currentPilotName = currentPilotName;
        this.isAdmin = isAdmin;
        this.deleteListener = deleteListener;
    }

    public void setMessages(List<ChatMessage> list) {
        items.clear();
        if (list != null) items.addAll(list);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_chat_message, parent, false);
        return new Holder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull Holder h, int position) {
        ChatMessage m = items.get(position);
        boolean isMe = currentPilotName != null && currentPilotName.equals(m.sender);
        h.container.setBackgroundResource(isMe ? R.drawable.bg_chat_bubble_me : R.drawable.bg_chat_bubble_other);
        h.tvSender.setText(m.sender + " (" + (m.rank != null ? m.rank : "عضو") + ")");

        if (m.message != null && !m.message.isEmpty()) {
            h.tvBody.setVisibility(View.VISIBLE);
            h.tvBody.setText(m.message);
        } else {
            h.tvBody.setVisibility(View.GONE);
        }

        if (isAdmin && m.id != null && !m.id.isEmpty()) {
            h.btnDelete.setVisibility(View.VISIBLE);
            h.btnDelete.setOnClickListener(v -> {
                if (deleteListener != null) deleteListener.onDelete(m);
            });
        } else {
            h.btnDelete.setVisibility(View.GONE);
        }

        if (m.image != null && m.image.startsWith("data:image")) {
            Bitmap bmp = decodeDataUri(m.image);
            if (bmp != null) {
                h.ivSnap.setVisibility(View.VISIBLE);
                h.ivSnap.setImageBitmap(bmp);
            } else {
                h.ivSnap.setVisibility(View.GONE);
            }
        } else {
            h.ivSnap.setVisibility(View.GONE);
        }
    }

    private Bitmap decodeDataUri(String uri) {
        try {
            int comma = uri.indexOf(',');
            if (comma < 0) return null;
            byte[] bytes = Base64.decode(uri.substring(comma + 1), Base64.DEFAULT);
            return BitmapFactory.decodeByteArray(bytes, 0, bytes.length);
        } catch (Exception e) {
            return null;
        }
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class Holder extends RecyclerView.ViewHolder {
        LinearLayout container;
        TextView tvSender, tvBody, btnDelete;
        ImageView ivSnap;

        Holder(@NonNull View v) {
            super(v);
            container = v.findViewById(R.id.chatBubbleContainer);
            tvSender = v.findViewById(R.id.tvChatSender);
            tvBody = v.findViewById(R.id.tvChatBody);
            btnDelete = v.findViewById(R.id.btnDeleteChat);
            ivSnap = v.findViewById(R.id.ivChatSnapshot);
        }
    }
}
