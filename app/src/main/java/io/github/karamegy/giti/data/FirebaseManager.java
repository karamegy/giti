package io.github.karamegy.giti.data;

import android.content.Context;
import android.content.SharedPreferences;

import com.google.firebase.auth.AuthCredential;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.GoogleAuthProvider;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.SetOptions;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import io.github.karamegy.giti.models.ChatMessage;
import io.github.karamegy.giti.models.PilotData;

public class FirebaseManager {
    private static final String PREFS_NAME = "SpaceArcadeV11Prefs";
    private static final String KEY_PILOT_NAME = "currentSpacePilotV10";
    private static final String KEY_PILOT_CACHE = "cachedPilotJsonV11";
    private static final String KEY_SOUND_ENABLED = "spaceSoundEnabled";

    private static final String COL_PILOTS = "spacePilotsV10";
    private static final String COL_CHAT = "spaceChatV10";

    private static FirebaseManager instance;
    private final SharedPreferences prefs;
    private final FirebaseAuth auth;
    private final FirebaseFirestore db;
    private PilotData currentPilot;

    public interface AuthCallback {
        void onSuccess(PilotData pilot, String message);
        void onError(String error);
    }

    public interface ChatCallback {
        void onMessagesUpdated(List<ChatMessage> messages);
    }

    public interface AdminUsersCallback {
        void onLoaded(List<PilotData> pilots);
        void onError(String error);
    }

    public interface SimpleCallback {
        void onDone(boolean success, String message);
    }

    private FirebaseManager(Context context) {
        Context appCtx = context.getApplicationContext();
        this.prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        this.auth = FirebaseAuth.getInstance();
        this.db = FirebaseFirestore.getInstance();
        String cached = prefs.getString(KEY_PILOT_CACHE, "");
        if (!cached.isEmpty()) {
            this.currentPilot = PilotData.fromJson(cached);
        }
    }

    public static synchronized FirebaseManager getInstance(Context context) {
        if (instance == null) {
            instance = new FirebaseManager(context);
        }
        return instance;
    }

    public String getSavedPilotName() {
        return prefs.getString(KEY_PILOT_NAME, "");
    }

    public PilotData getCurrentPilot() {
        if (currentPilot == null) {
            String savedName = getSavedPilotName();
            currentPilot = new PilotData(savedName.isEmpty() ? "طيار الفضاء" : savedName, "");
        }
        return currentPilot;
    }

    public void setCurrentPilot(PilotData pilot) {
        this.currentPilot = pilot;
        prefs.edit()
                .putString(KEY_PILOT_NAME, pilot.name)
                .putString(KEY_PILOT_CACHE, pilot.toJson())
                .apply();
    }

    public void logout() {
        try {
            auth.signOut();
        } catch (Exception ignored) {}
        currentPilot = null;
        prefs.edit()
                .remove(KEY_PILOT_NAME)
                .remove(KEY_PILOT_CACHE)
                .apply();
    }

    public boolean isSoundEnabled() {
        return prefs.getBoolean(KEY_SOUND_ENABLED, true);
    }

    public void setSoundEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_SOUND_ENABLED, enabled).apply();
    }

    public void loginOrCreatePilot(String rawName, String password, boolean isRegister, AuthCallback callback) {
        String name = rawName != null ? rawName.trim() : "";
        if (name.isEmpty()) {
            callback.onError("الرجاء إدخال اسم الطيار أو البطل!");
            return;
        }
        DocumentReference docRef = db.collection(COL_PILOTS).document(name);
        docRef.get().addOnSuccessListener(doc -> {
            if (doc.exists()) {
                PilotData pilot = PilotData.fromFirestoreMap(name, doc.getData());
                if (pilot.isBanned) {
                    callback.onError("❌ حسابك محظور نهائياً من قبل الإدارة.");
                    return;
                }
                if (isRegister) {
                    pilot.password = password != null ? password.trim() : "";
                    savePilotToCloud(pilot);
                }
                setCurrentPilot(pilot);
                callback.onSuccess(pilot, isRegister ? "🎉 أهلاً بك في مكتبة الألعاب الفضائية!" : "🚀 تم تسجيل الدخول بنجاح!");
            } else {
                PilotData newPilot = new PilotData(name, password != null ? password.trim() : "");
                Map<String, Object> data = newPilot.toFirestoreMap();
                data.put("lastLogin", FieldValue.serverTimestamp());
                docRef.set(data);
                setCurrentPilot(newPilot);
                callback.onSuccess(newPilot, "🎉 أهلاً بك يا بطل في مكتبة الألعاب الفضائية!");
            }
        }).addOnFailureListener(e -> {
            // Offline fallback so the player can always play without internet
            PilotData offline = new PilotData(name, password != null ? password.trim() : "");
            setCurrentPilot(offline);
            callback.onSuccess(offline, "🚀 تم الدخول في الوضع المحلي (بدون إنترنت)");
        });
    }

    public void signInWithGoogleIdToken(String idToken, AuthCallback callback) {
        AuthCredential credential = GoogleAuthProvider.getCredential(idToken, null);
        auth.signInWithCredential(credential)
                .addOnSuccessListener(authResult -> {
                    FirebaseUser user = authResult.getUser();
                    if (user == null) {
                        callback.onError("تعذر قراءة بيانات حساب Google.");
                        return;
                    }
                    String name = user.getDisplayName();
                    if (name == null || name.trim().isEmpty()) {
                        String email = user.getEmail();
                        name = (email != null && email.contains("@")) ? email.split("@")[0] : "Pilot_" + user.getUid().substring(0, 6);
                    }
                    loginOrCreatePilot(name, "", false, callback);
                })
                .addOnFailureListener(e -> callback.onError("❌ تعذر تسجيل الدخول عبر Google: " + e.getMessage()));
    }

    public void refreshCurrentPilot(AuthCallback callback) {
        String name = getSavedPilotName();
        if (name.isEmpty()) {
            callback.onError("لا توجد جلسة نشطة");
            return;
        }
        db.collection(COL_PILOTS).document(name).get()
                .addOnSuccessListener(doc -> {
                    if (doc.exists()) {
                        PilotData pilot = PilotData.fromFirestoreMap(name, doc.getData());
                        if (pilot.isBanned) {
                            logout();
                            callback.onError("❌ حسابك محظور نهائياً من قبل الإدارة.");
                            return;
                        }
                        setCurrentPilot(pilot);
                        callback.onSuccess(pilot, "");
                    } else {
                        callback.onSuccess(getCurrentPilot(), "");
                    }
                })
                .addOnFailureListener(e -> callback.onSuccess(getCurrentPilot(), ""));
    }

    public void savePilotToCloud(PilotData pilot) {
        if (pilot == null || pilot.name == null || pilot.name.isEmpty()) return;
        setCurrentPilot(pilot);
        db.collection(COL_PILOTS).document(pilot.name)
                .set(pilot.toFirestoreMap(), SetOptions.merge());
    }

    public ListenerRegistration listenToChat(ChatCallback callback) {
        return db.collection(COL_CHAT)
                .orderBy("timestamp", Query.Direction.ASCENDING)
                .limitToLast(60)
                .addSnapshotListener((snapshots, error) -> {
                    if (error != null || snapshots == null) return;
                    List<ChatMessage> list = new ArrayList<>();
                    for (DocumentSnapshot doc : snapshots.getDocuments()) {
                        String sender = doc.getString("sender");
                        String rank = doc.getString("rank");
                        String msg = doc.getString("message");
                        String img = doc.getString("image");
                        list.add(new ChatMessage(
                                doc.getId(),
                                sender != null ? sender : "طيار",
                                rank != null ? rank : "بطل الفضاء",
                                msg != null ? msg : "",
                                img != null ? img : ""
                        ));
                    }
                    callback.onMessagesUpdated(list);
                });
    }

    public void sendChatMessage(String text, String base64Image, SimpleCallback callback) {
        PilotData pilot = getCurrentPilot();
        if (pilot.isBanned || pilot.isMuted) {
            callback.onDone(false, "❌ تم حظرك أو كتمك من الشات بواسطة الإدارة.");
            return;
        }
        Map<String, Object> msg = new HashMap<>();
        msg.put("sender", pilot.name);
        msg.put("rank", pilot.isAdmin ? "مدير النظام 🛡️" : "بطل الفضاء");
        msg.put("message", text != null ? text : "");
        msg.put("image", base64Image != null ? base64Image : "");
        msg.put("timestamp", FieldValue.serverTimestamp());

        db.collection(COL_CHAT).add(msg)
                .addOnSuccessListener(ref -> callback.onDone(true, "تم الإرسال"))
                .addOnFailureListener(e -> callback.onDone(false, "تعذر الإرسال حالياً"));
    }

    public void deleteChatMessage(String msgId, SimpleCallback callback) {
        if (msgId == null || msgId.isEmpty()) return;
        db.collection(COL_CHAT).document(msgId).delete()
                .addOnSuccessListener(v -> callback.onDone(true, "🗑️ تم حذف الرسالة"))
                .addOnFailureListener(e -> callback.onDone(false, "❌ تعذر حذف الرسالة"));
    }

    public void loadAllPilots(AdminUsersCallback callback) {
        db.collection(COL_PILOTS).get()
                .addOnSuccessListener(query -> {
                    List<PilotData> pilots = new ArrayList<>();
                    for (DocumentSnapshot doc : query.getDocuments()) {
                        pilots.add(PilotData.fromFirestoreMap(doc.getId(), doc.getData()));
                    }
                    callback.onLoaded(pilots);
                })
                .addOnFailureListener(e -> callback.onError("تعذر جلب المستخدمين: " + e.getMessage()));
    }

    public void setPilotBanStatus(String username, boolean banned, SimpleCallback callback) {
        db.collection(COL_PILOTS).document(username)
                .update("isBanned", banned)
                .addOnSuccessListener(v -> callback.onDone(true, "✅ تم تحديث حالة الحظر للمستخدم: " + username))
                .addOnFailureListener(e -> callback.onDone(false, "❌ تعذر تحديث الحالة"));
    }
}
