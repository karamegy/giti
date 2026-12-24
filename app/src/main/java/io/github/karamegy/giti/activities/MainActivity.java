package io.github.karamegy.giti.activities;

import android.annotation.SuppressLint;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.MotionEvent;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.gms.ads.AdView;
import com.google.firebase.firestore.ListenerRegistration;

import java.util.List;

import io.github.karamegy.giti.R;
import io.github.karamegy.giti.adapters.AdminUserAdapter;
import io.github.karamegy.giti.adapters.ChatAdapter;
import io.github.karamegy.giti.ads.AdManager;
import io.github.karamegy.giti.data.FirebaseManager;
import io.github.karamegy.giti.models.PilotData;

public class MainActivity extends AppCompatActivity {

    private FirebaseManager fm;
    private PilotData pilot;

    private FrameLayout rootContainer;
    private TextView tvAvatar, tvWelcomePilot, tvPilotRank, tvHeaderGems, tvHeaderStars;
    private View secGames, secStore, secChat, secAdmin, secSupport;
    private TextView navGames, navStore, navChat, navAdmin, navSupport;
    private TextView fabStore;

    private RecyclerView rvChat, rvAdminUsers;
    private EditText etChatMessage;
    private ChatAdapter chatAdapter;
    private AdminUserAdapter adminAdapter;
    private ListenerRegistration chatListenerReg;
    private AdView bannerAdView;

    private final String[] GAME_TITLES = {
            "⭐ 1. صائد النجوم والأسطول الفرعوني",
            "☄️ 2. تحدي النيازك وكمين المرتزقة",
            "🚀 3. غزو الفضاء السريع",
            "💎 4. جامع الألماس وحراس المعبد",
            "⚡ 5. حرب الثقوب السوداء",
            "🛡️ 6. معركة حقول الألغام والطرادات",
            "🌀 7. سباق الثقوب الدودية",
            "🔥 8. حرب الليزر والصواريخ المتطورة",
            "👑 9. معركة الزعماء العمالقة (Boss Rush)",
            "🔒 10. معركة الحصار الفضائي الشاملة",
            "👥 11. صراع المجرّتين (لعب ثنائي 1v1)"
    };

    private final int[] GAME_BG = {
            R.drawable.btn_grad_cyan,
            R.drawable.btn_grad_blue,
            R.drawable.btn_grad_purple,
            R.drawable.btn_grad_orange,
            R.drawable.btn_grad_red,
            R.drawable.btn_grad_blue,
            R.drawable.btn_grad_purple,
            R.drawable.btn_grad_orange,
            R.drawable.btn_grad_red,
            R.drawable.btn_grad_green,
            R.drawable.btn_grad_gold
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        fm = FirebaseManager.getInstance(this);
        pilot = fm.getCurrentPilot();

        bindViews();

        // ضبط الهوامش العلوية والسفلية لأندرويد 15/16 حتى لا تتداخل مع الساعة أو أزرار الموبايل
        ViewCompat.setOnApplyWindowInsetsListener(rootContainer, (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.ime());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return WindowInsetsCompat.CONSUMED;
        });
        ViewCompat.requestApplyInsets(rootContainer);

        // رفع زر المتجر العائم فوق بانر الإعلان والقائمة السفلية
        FrameLayout.LayoutParams fabLp = (FrameLayout.LayoutParams) fabStore.getLayoutParams();
        fabLp.bottomMargin = (int) (130 * getResources().getDisplayMetrics().density);
        fabStore.setLayoutParams(fabLp);

        buildGamesButtons();
        setupEmojiBar();
        setupChat();
        setupAdmin();
        setupDraggableFab();
        setupActions();
        updateProfileUi();
        switchTab(0);
        AdManager.init(this, pilot.isKidsAccount());
        bannerAdView = AdManager.attachBanner(this, findViewById(R.id.adBannerContainer));
        AdManager.preloadInterstitial(this);

        // Sync latest cloud profile & check ban status
        fm.refreshCurrentPilot(new FirebaseManager.AuthCallback() {
            @Override
            public void onSuccess(PilotData updated, String message) {
                pilot = updated;
                updateProfileUi();
            }

            @Override
            public void onError(String error) {
                if (error.contains("محظور")) {
                    Toast.makeText(MainActivity.this, error, Toast.LENGTH_LONG).show();
                    goToLogin();
                }
            }
        });

        if (getIntent().getBooleanExtra("open_chat", false)) {
            switchTab(2);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (bannerAdView != null) bannerAdView.resume();
        pilot = fm.getCurrentPilot();
        updateProfileUi();
    }

    @Override
    protected void onPause() {
        if (bannerAdView != null) bannerAdView.pause();
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        if (bannerAdView != null) bannerAdView.destroy();
        super.onDestroy();
        if (chatListenerReg != null) chatListenerReg.remove();
    }

    private void bindViews() {
        rootContainer = findViewById(R.id.mainRootContainer);
        tvAvatar = findViewById(R.id.tvAvatar);
        tvWelcomePilot = findViewById(R.id.tvWelcomePilot);
        tvPilotRank = findViewById(R.id.tvPilotRank);
        tvHeaderGems = findViewById(R.id.tvHeaderGems);
        tvHeaderStars = findViewById(R.id.tvHeaderStars);

        secGames = findViewById(R.id.secGames);
        secStore = findViewById(R.id.secStore);
        secChat = findViewById(R.id.secChat);
        secAdmin = findViewById(R.id.secAdmin);
        secSupport = findViewById(R.id.secSupport);

        navGames = findViewById(R.id.navGames);
        navStore = findViewById(R.id.navStore);
        navChat = findViewById(R.id.navChat);
        navAdmin = findViewById(R.id.navAdmin);
        navSupport = findViewById(R.id.navSupport);
        fabStore = findViewById(R.id.fabStore);

        rvChat = findViewById(R.id.rvChat);
        etChatMessage = findViewById(R.id.etChatMessage);
        rvAdminUsers = findViewById(R.id.rvAdminUsers);
    }

    private void buildGamesButtons() {
        LinearLayout container = findViewById(R.id.gamesListContainer);
        float dp = getResources().getDisplayMetrics().density;
        for (int i = 0; i < GAME_TITLES.length; i++) {
            final int gameNum = i + 1;
            Button btn = new Button(this);
            btn.setText(GAME_TITLES[i]);
            btn.setTextSize(14f);
            btn.setAllCaps(false);
            btn.setTextColor(gameNum == 11 ? Color.BLACK : Color.WHITE);
            btn.setBackgroundResource(GAME_BG[i]);
            btn.setBackgroundTintList(null);

            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, (int) (50 * dp));
            lp.bottomMargin = (int) (9 * dp);
            btn.setLayoutParams(lp);

            btn.setOnClickListener(v -> {
                if (gameNum == 11) {
                    startActivity(new Intent(this, SplitGameActivity.class));
                } else {
                    Intent intent = new Intent(this, GameActivity.class);
                    intent.putExtra("game_num", gameNum);
                    startActivity(intent);
                }
            });
            container.addView(btn);
        }
    }

    private void setupEmojiBar() {
        LinearLayout emojiBar = findViewById(R.id.emojiBar);
        String[] emojis = {"🛸", "🚀", "⭐", "💎", "👑", "🔥", "⚡", "👾", "😎", "💬", "❤️", "🛡️"};
        for (String em : emojis) {
            TextView tv = new TextView(this);
            tv.setText(em);
            tv.setTextSize(22f);
            tv.setPadding(16, 4, 16, 4);
            tv.setOnClickListener(v -> {
                etChatMessage.append(em);
                etChatMessage.requestFocus();
            });
            emojiBar.addView(tv);
        }
    }

    private void setupChat() {
        rvChat.setLayoutManager(new LinearLayoutManager(this));
        chatAdapter = new ChatAdapter(pilot.name, pilot.isAdmin, msg ->
                fm.deleteChatMessage(msg.id, (ok, res) ->
                        Toast.makeText(this, res, Toast.LENGTH_SHORT).show()));
        rvChat.setAdapter(chatAdapter);

        chatListenerReg = fm.listenToChat(messages -> {
            chatAdapter.setMessages(messages);
            if (!messages.isEmpty()) {
                rvChat.scrollToPosition(messages.size() - 1);
            }
        });

        findViewById(R.id.btnSendChat).setOnClickListener(v -> {
            String txt = etChatMessage.getText().toString().trim();
            if (txt.isEmpty()) return;
            etChatMessage.setText("");
            fm.sendChatMessage(txt, "", (ok, res) -> {
                if (!ok) Toast.makeText(this, res, Toast.LENGTH_SHORT).show();
            });
        });
    }

    private void setupAdmin() {
        rvAdminUsers.setLayoutManager(new LinearLayoutManager(this));
        adminAdapter = new AdminUserAdapter((targetPilot, newBanned) ->
                fm.setPilotBanStatus(targetPilot.name, newBanned, (ok, res) -> {
                    Toast.makeText(this, res, Toast.LENGTH_SHORT).show();
                    if (ok) loadAdminUsers();
                }));
        rvAdminUsers.setAdapter(adminAdapter);
        findViewById(R.id.btnRefreshAdmin).setOnClickListener(v -> loadAdminUsers());
    }

    private void loadAdminUsers() {
        fm.loadAllPilots(new FirebaseManager.AdminUsersCallback() {
            @Override
            public void onLoaded(List<PilotData> pilots) {
                adminAdapter.setUsers(pilots);
            }

            @Override
            public void onError(String error) {
                Toast.makeText(MainActivity.this, error, Toast.LENGTH_SHORT).show();
            }
        });
    }

    @SuppressLint("ClickableViewAccessibility")
    private void setupDraggableFab() {
        final float[] dX = {0}, dY = {0};
        final float[] startX = {0}, startY = {0};
        fabStore.setOnTouchListener((v, event) -> {
            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    dX[0] = v.getX() - event.getRawX();
                    dY[0] = v.getY() - event.getRawY();
                    startX[0] = event.getRawX();
                    startY[0] = event.getRawY();
                    return true;
                case MotionEvent.ACTION_MOVE:
                    float minY = rootContainer.getPaddingTop() + 70;
                    float maxY = rootContainer.getHeight() - rootContainer.getPaddingBottom() - v.getHeight() - 120;
                    float nx = Math.max(12, Math.min(rootContainer.getWidth() - v.getWidth() - 12, event.getRawX() + dX[0]));
                    float ny = Math.max(minY, Math.min(maxY, event.getRawY() + dY[0]));
                    v.setX(nx);
                    v.setY(ny);
                    return true;
                case MotionEvent.ACTION_UP:
                    if (Math.hypot(event.getRawX() - startX[0], event.getRawY() - startY[0]) < 15) {
                        startActivity(new Intent(this, StoreActivity.class));
                    }
                    return true;
            }
            return false;
        });
    }

    private void setupActions() {
        navGames.setOnClickListener(v -> switchTab(0));
        navStore.setOnClickListener(v -> switchTab(1));
        navChat.setOnClickListener(v -> switchTab(2));
        navAdmin.setOnClickListener(v -> {
            switchTab(3);
            loadAdminUsers();
        });
        navSupport.setOnClickListener(v -> switchTab(4));

        findViewById(R.id.btnOpenLegendsStore).setOnClickListener(v ->
                startActivity(new Intent(this, StoreActivity.class)));
        findViewById(R.id.btnOpenCockpit).setOnClickListener(v ->
                startActivity(new Intent(this, CockpitActivity.class)));
        findViewById(R.id.btnQuickGarage).setOnClickListener(v -> showQuickGarageDialog());
        findViewById(R.id.btnOpenInventory).setOnClickListener(v -> showInventoryDialog());
        findViewById(R.id.btnOpenPolicy).setOnClickListener(v ->
                startActivity(new Intent(this, PolicyActivity.class)));
        findViewById(R.id.btnLogout).setOnClickListener(v -> {
            fm.logout();
            goToLogin();
        });
    }

    private void switchTab(int idx) {
        secGames.setVisibility(idx == 0 ? View.VISIBLE : View.GONE);
        secStore.setVisibility(idx == 1 ? View.VISIBLE : View.GONE);
        secChat.setVisibility(idx == 2 ? View.VISIBLE : View.GONE);
        secAdmin.setVisibility(idx == 3 ? View.VISIBLE : View.GONE);
        secSupport.setVisibility(idx == 4 ? View.VISIBLE : View.GONE);

        TextView[] navs = {navGames, navStore, navChat, navAdmin, navSupport};
        for (int i = 0; i < navs.length; i++) {
            boolean active = (i == idx);
            navs[i].setTextColor(active ? Color.parseColor("#00F3FF") : Color.parseColor("#D2DAE2"));
            navs[i].setTypeface(null, active ? Typeface.BOLD : Typeface.NORMAL);
        }
    }

    private void updateProfileUi() {
        if (pilot == null) return;
        tvAvatar.setText(pilot.ship != null ? pilot.ship : "🛸");
        tvWelcomePilot.setText("مرحباً يا بطل: " + pilot.name);
        tvPilotRank.setText(pilot.isAdmin ? "مدير النظام 🛡️" : "مجاني لجميع الأعمار (3-30) 🌟");
        tvHeaderGems.setText("💎 " + pilot.gems);
        tvHeaderStars.setText("⭐ " + pilot.stars);
        navAdmin.setVisibility(pilot.isAdmin ? View.VISIBLE : View.GONE);

        rootContainer.setBackgroundResource(
                pilot.isKidsAccount() ? R.drawable.bg_kids_gradient : R.drawable.bg_space_gradient);
    }

    private void showQuickGarageDialog() {
        final String[] ships = {"🛸 طبق فضائي فائق", "🚀 صاروخ المجرة", "🛰️ القمر الحربي", "👽 مركبة الغزاة", "👾 مدمرة الأركيد"};
        final String[] icons = {"🛸", "🚀", "🛰️", "👽", "👾"};
        new AlertDialog.Builder(this)
                .setTitle("🛸 مرآب مركبات المستقبل")
                .setItems(ships, (dialog, which) -> {
                    pilot.ship = icons[which];
                    fm.savePilotToCloud(pilot);
                    updateProfileUi();
                    Toast.makeText(this, "تم اختيار المركبة: " + icons[which], Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("إغلاق", null)
                .show();
    }

    private void showInventoryDialog() {
        StringBuilder sb = new StringBuilder();
        if (pilot.inventory == null || pilot.inventory.isEmpty()) {
            sb.append("حقيبتك فارغة حالياً.\nقم بزيارة متجر أساطير الفضاء لشراء الليزر والقدرات الخارقة!");
        } else {
            for (String item : pilot.inventory) {
                sb.append("✨ عنصر ممتلك: ").append(item).append("\n");
            }
        }
        new AlertDialog.Builder(this)
                .setTitle("🎒 حقيبة مقتنيات الطيار")
                .setMessage(sb.toString())
                .setPositiveButton("حسناً", null)
                .show();
    }

    private void goToLogin() {
        Intent i = new Intent(this, LoginActivity.class);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(i);
        finish();
    }
}
