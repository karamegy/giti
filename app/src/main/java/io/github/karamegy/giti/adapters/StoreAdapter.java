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
import io.github.karamegy.giti.models.StoreItem;

public class StoreAdapter extends RecyclerView.Adapter<StoreAdapter.Holder> {

    public interface OnBuyClickListener {
        void onBuy(StoreItem item);
    }

    private final List<StoreItem> items = new ArrayList<>();
    private PilotData pilot;
    private final OnBuyClickListener listener;

    public StoreAdapter(PilotData pilot, OnBuyClickListener listener) {
        this.pilot = pilot;
        this.listener = listener;
    }

    public void updateData(List<StoreItem> list, PilotData pilot) {
        this.pilot = pilot;
        items.clear();
        if (list != null) items.addAll(list);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_store_card, parent, false);
        return new Holder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull Holder h, int position) {
        StoreItem item = items.get(position);
        h.tvTitle.setText(item.title);
        h.tvDesc.setText(item.description);

        boolean owned = pilot != null && pilot.hasItem(item.id);
        if (owned) {
            h.btnBuy.setText("مملوك ✅");
            h.btnBuy.setBackgroundResource(R.drawable.btn_grad_green);
            h.btnBuy.setTextColor(Color.WHITE);
            h.btnBuy.setEnabled(false);
        } else {
            h.btnBuy.setEnabled(true);
            if (item.requiresAdmin) {
                h.btnBuy.setText("فتح بالدرع 🛡️");
                h.btnBuy.setBackgroundResource(R.drawable.btn_grad_blue);
                h.btnBuy.setTextColor(Color.WHITE);
            } else if ("stars".equals(item.currency)) {
                h.btnBuy.setText("شراء (" + item.cost + " ⭐)");
                h.btnBuy.setBackgroundResource(R.drawable.btn_grad_purple);
                h.btnBuy.setTextColor(Color.WHITE);
            } else {
                h.btnBuy.setText("شراء (" + item.cost + " 💎)");
                h.btnBuy.setBackgroundResource(R.drawable.btn_grad_gold);
                h.btnBuy.setTextColor(Color.BLACK);
            }
            h.btnBuy.setOnClickListener(v -> {
                if (listener != null) listener.onBuy(item);
            });
        }
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class Holder extends RecyclerView.ViewHolder {
        TextView tvTitle, tvDesc;
        Button btnBuy;

        Holder(@NonNull View v) {
            super(v);
            tvTitle = v.findViewById(R.id.tvItemTitle);
            tvDesc = v.findViewById(R.id.tvItemDesc);
            btnBuy = v.findViewById(R.id.btnBuyItem);
        }
    }
}
