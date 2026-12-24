package io.github.karamegy.giti.adapters;

import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

import io.github.karamegy.giti.R;
import io.github.karamegy.giti.models.PilotData;

public class AdminUserAdapter extends RecyclerView.Adapter<AdminUserAdapter.Holder> {

    public interface OnBanToggleListener {
        void onToggleBan(PilotData pilot, boolean newBannedState);
    }

    private final List<PilotData> users = new ArrayList<>();
    private final OnBanToggleListener listener;

    public AdminUserAdapter(OnBanToggleListener listener) {
        this.listener = listener;
    }

    public void setUsers(List<PilotData> list) {
        users.clear();
        if (list != null) users.addAll(list);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_admin_user, parent, false);
        return new Holder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull Holder h, int position) {
        PilotData u = users.get(position);
        h.tvName.setText(u.ship + " " + u.name);
        if (u.isBanned) {
            h.tvStatus.setText("محظور ❌ | 💎 " + u.gems);
            h.tvStatus.setTextColor(Color.parseColor("#FF3838"));
            h.btnBan.setText("إلغاء الحظر");
            h.btnBan.setBackgroundResource(R.drawable.btn_grad_green);
        } else {
            h.tvStatus.setText("نشط ✅ | 💎 " + u.gems);
            h.tvStatus.setTextColor(Color.parseColor("#2ECC71"));
            h.btnBan.setText("باند / حظر");
            h.btnBan.setBackgroundResource(R.drawable.btn_grad_red);
        }
        h.btnBan.setOnClickListener(v -> {
            if (listener != null) listener.onToggleBan(u, !u.isBanned);
        });
    }

    @Override
    public int getItemCount() {
        return users.size();
    }

    static class Holder extends RecyclerView.ViewHolder {
        TextView tvName, tvStatus;
        Button btnBan;

        Holder(@NonNull View v) {
            super(v);
            tvName = v.findViewById(R.id.tvAdminUserName);
            tvStatus = v.findViewById(R.id.tvAdminUserStatus);
            btnBan = v.findViewById(R.id.btnToggleBan);
        }
    }
}
