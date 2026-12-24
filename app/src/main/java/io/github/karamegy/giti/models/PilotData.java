package io.github.karamegy.giti.models;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class PilotData {
    public String name = "";
    public String password = "";
    public Map<String, Long> highScores = new HashMap<>();
    public String ship = "🛸";
    public long gems = 1500;
    public long stars = 3500;
    public List<String> inventory = new ArrayList<>();
    public boolean isBanned = false;
    public boolean isMuted = false;
    public boolean isAdmin = false;

    public PilotData() {
        initDefaultScores();
    }

    public PilotData(String name, String password) {
        this.name = name;
        this.password = password;
        this.isAdmin = "admin".equalsIgnoreCase(name);
        initDefaultScores();
    }

    private void initDefaultScores() {
        for (int i = 1; i <= 10; i++) {
            String key = String.valueOf(i);
            if (!highScores.containsKey(key)) {
                highScores.put(key, 0L);
            }
        }
    }

    public long getHighScore(int gameNum) {
        if (highScores == null) highScores = new HashMap<>();
        Long val = highScores.get(String.valueOf(gameNum));
        return val != null ? val : 0L;
    }

    public void setHighScore(int gameNum, long score) {
        if (highScores == null) highScores = new HashMap<>();
        highScores.put(String.valueOf(gameNum), score);
    }

    public boolean hasItem(String itemId) {
        return inventory != null && inventory.contains(itemId);
    }

    public boolean isKidsAccount() {
        if (name == null) return false;
        String lower = name.toLowerCase(Locale.ROOT);
        return lower.contains("child") || lower.contains("kid") || lower.contains("family")
                || lower.contains("junior") || lower.contains("kids")
                || lower.contains("أطفال") || lower.contains("طفل") || lower.contains("صغير");
    }

    public Map<String, Object> toFirestoreMap() {
        Map<String, Object> map = new HashMap<>();
        map.put("name", name);
        map.put("password", password != null ? password : "");
        map.put("highScores", highScores != null ? highScores : new HashMap<String, Long>());
        map.put("ship", ship != null ? ship : "🛸");
        map.put("gems", gems);
        map.put("stars", stars);
        map.put("inventory", inventory != null ? inventory : new ArrayList<String>());
        map.put("isBanned", isBanned);
        map.put("isMuted", isMuted);
        map.put("isAdmin", isAdmin || "admin".equalsIgnoreCase(name));
        return map;
    }

    @SuppressWarnings("unchecked")
    public static PilotData fromFirestoreMap(String fallbackName, Map<String, Object> map) {
        PilotData p = new PilotData();
        if (map == null) {
            p.name = fallbackName;
            p.isAdmin = "admin".equalsIgnoreCase(fallbackName);
            return p;
        }
        p.name = map.get("name") instanceof String ? (String) map.get("name") : fallbackName;
        p.password = map.get("password") instanceof String ? (String) map.get("password") : "";
        p.ship = map.get("ship") instanceof String ? (String) map.get("ship") : "🛸";
        p.gems = toLong(map.get("gems"), 1500L);
        p.stars = toLong(map.get("stars"), 3500L);
        p.isBanned = Boolean.TRUE.equals(map.get("isBanned"));
        p.isMuted = Boolean.TRUE.equals(map.get("isMuted"));
        p.isAdmin = Boolean.TRUE.equals(map.get("isAdmin")) || "admin".equalsIgnoreCase(p.name);

        if (map.get("inventory") instanceof List) {
            List<?> rawList = (List<?>) map.get("inventory");
            p.inventory = new ArrayList<>();
            for (Object o : rawList) {
                if (o != null) p.inventory.add(String.valueOf(o));
            }
        }
        if (map.get("highScores") instanceof Map) {
            Map<?, ?> rawScores = (Map<?, ?>) map.get("highScores");
            for (Map.Entry<?, ?> entry : rawScores.entrySet()) {
                if (entry.getKey() != null) {
                    p.highScores.put(String.valueOf(entry.getKey()), toLong(entry.getValue(), 0L));
                }
            }
        }
        p.initDefaultScores();
        return p;
    }

    private static long toLong(Object val, long def) {
        if (val instanceof Number) return ((Number) val).longValue();
        try {
            if (val != null) return Long.parseLong(String.valueOf(val));
        } catch (Exception ignored) {}
        return def;
    }

    public String toJson() {
        try {
            JSONObject obj = new JSONObject();
            obj.put("name", name);
            obj.put("password", password);
            obj.put("ship", ship);
            obj.put("gems", gems);
            obj.put("stars", stars);
            obj.put("isBanned", isBanned);
            obj.put("isMuted", isMuted);
            obj.put("isAdmin", isAdmin);

            JSONArray invArr = new JSONArray();
            if (inventory != null) {
                for (String s : inventory) invArr.put(s);
            }
            obj.put("inventory", invArr);

            JSONObject scoresObj = new JSONObject();
            if (highScores != null) {
                for (Map.Entry<String, Long> e : highScores.entrySet()) {
                    scoresObj.put(e.getKey(), e.getValue());
                }
            }
            obj.put("highScores", scoresObj);
            return obj.toString();
        } catch (Exception e) {
            return "{}";
        }
    }

    public static PilotData fromJson(String json) {
        PilotData p = new PilotData();
        if (json == null || json.isEmpty()) return p;
        try {
            JSONObject obj = new JSONObject(json);
            p.name = obj.optString("name", "");
            p.password = obj.optString("password", "");
            p.ship = obj.optString("ship", "🛸");
            p.gems = obj.optLong("gems", 1500);
            p.stars = obj.optLong("stars", 3500);
            p.isBanned = obj.optBoolean("isBanned", false);
            p.isMuted = obj.optBoolean("isMuted", false);
            p.isAdmin = obj.optBoolean("isAdmin", false) || "admin".equalsIgnoreCase(p.name);

            JSONArray invArr = obj.optJSONArray("inventory");
            if (invArr != null) {
                p.inventory = new ArrayList<>();
                for (int i = 0; i < invArr.length(); i++) {
                    p.inventory.add(invArr.optString(i));
                }
            }
            JSONObject scoresObj = obj.optJSONObject("highScores");
            if (scoresObj != null) {
                Iterator<String> keys = scoresObj.keys();
                while (keys.hasNext()) {
                    String k = keys.next();
                    p.highScores.put(k, scoresObj.optLong(k, 0));
                }
            }
            p.initDefaultScores();
        } catch (Exception ignored) {}
        return p;
    }
}
