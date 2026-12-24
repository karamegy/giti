package io.github.karamegy.giti.activities;

import android.graphics.Color;
import android.os.Bundle;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

import io.github.karamegy.giti.R;
import io.github.karamegy.giti.adapters.StoreAdapter;
import io.github.karamegy.giti.data.FirebaseManager;
import io.github.karamegy.giti.models.PilotData;
import io.github.karamegy.giti.models.StoreItem;

public class StoreActivity extends AppCompatActivity {

    private FirebaseManager fm;
    private PilotData pilot;
    private TextView tvGems, tvStars;
    private StoreAdapter adapter;
    private List<StoreItem> allItems;
    private String selectedCategory = "all";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_store);

        fm = FirebaseManager.getInstance(this);
        pilot = fm.getCurrentPilot();
        allItems = StoreItem.getAllItems();

        tvGems = findViewById(R.id.tvStoreGems);
        tvStars = findViewById(R.id.tvStoreStars);
        RecyclerView rv = findViewById(R.id.rvStoreItems);
        rv.setLayoutManager(new LinearLayoutManager(this));

        adapter = new StoreAdapter(pilot, this::buyItem);
        rv.setAdapter(adapter);

        setupCategoryTabs();
        findViewById(R.id.btnStoreInventory).setOnClickListener(v -> showInventory());
        findViewById(R.id.btnCloseStore).setOnClickListener(v -> finish());

        refreshUi();
    }

    private void setupCategoryTabs() {
        LinearLayout tabs = findViewById(R.id.storeTabsContainer);
        String[][] defs = {
                {"all", "الكل 🌟"},
                {"laser", "⚡ الليزر"},
                {"ship", "🛸 السفن"},
                {"bg", "🌌 الخلفيات"},
                {"powerup", "🚀 القدرات"},
                {"helmet", "👑 الخوذ"}
        };
        float dp = getResources().getDisplayMetrics().density;
        for (String[] def : defs) {
            TextView tab = new TextView(this);
            tab.setText(def[1]);
            tab.setTag(def[0]);
            tab.setTextSize(12f);
            tab.setPadding((int) (14 * dp), (int) (7 * dp), (int) (14 * dp), (int) (7 * dp));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.setMarginEnd((int) (6 * dp));
            tab.setLayoutParams(lp);

            tab.setOnClickListener(v -> {
                selectedCategory = def[0];
                styleTabs(tabs);
                refreshUi();
            });
            tabs.addView(tab);
        }
        styleTabs(tabs);
    }

    private void styleTabs(LinearLayout tabs) {
        for (int i = 0; i < tabs.getChildCount(); i++) {
            TextView t = (TextView) tabs.getChildAt(i);
            boolean active = selectedCategory.equals(t.getTag());
            t.setBackgroundResource(active ? R.drawable.btn_grad_cyan : R.drawable.bg_badge_neon);
            t.setTextColor(active ? Color.WHITE : Color.parseColor("#A4B0BE"));
        }
    }

    private void buyItem(StoreItem item) {
        if (item.requiresAdmin && !pilot.isAdmin) {
            Toast.makeText(this, "❌ هذه المركبة الملكية تتطلب صلاحيات الأدمين!", Toast.LENGTH_LONG).show();
            return;
        }
        if (pilot.hasItem(item.id)) {
            Toast.makeText(this, "⚠️ هذا العنصر مملوك لديك بالفعل!", Toast.LENGTH_SHORT).show();
            return;
        }
        if ("gems".equals(item.currency)) {
            if (pilot.gems < item.cost) {
                Toast.makeText(this, "❌ رصيد الجواهر غير كافٍ!", Toast.LENGTH_SHORT).show();
                return;
            }
            pilot.gems -= item.cost;
        } else if ("stars".equals(item.currency)) {
            if (pilot.stars < item.cost) {
                Toast.makeText(this, "❌ رصيد النجوم غير كافٍ!", Toast.LENGTH_SHORT).show();
                return;
            }
            pilot.stars -= item.cost;
        }

        pilot.inventory.add(item.id);
        fm.savePilotToCloud(pilot);
        refreshUi();
        Toast.makeText(this, "🎉 تم شراء " + item.title + " بنجاح!", Toast.LENGTH_SHORT).show();
    }

    private void refreshUi() {
        tvGems.setText("💎 الجواهر: " + pilot.gems);
        tvStars.setText("⭐ النجوم: " + pilot.stars);

        List<StoreItem> filtered = new ArrayList<>();
        for (StoreItem item : allItems) {
            if ("all".equals(selectedCategory) || selectedCategory.equals(item.category)) {
                filtered.add(item);
            }
        }
        adapter.updateData(filtered, pilot);
    }

    private void showInventory() {
        StringBuilder sb = new StringBuilder();
        if (pilot.inventory == null || pilot.inventory.isEmpty()) {
            sb.append("حقيبتك فارغة حالياً.");
        } else {
            for (String s : pilot.inventory) {
                sb.append("✨ ").append(s).append("\n");
            }
        }
        new AlertDialog.Builder(this)
                .setTitle("🎒 حقيبة مقتنيات الطيار")
                .setMessage(sb.toString())
                .setPositiveButton("حسناً", null)
                .show();
    }
}
