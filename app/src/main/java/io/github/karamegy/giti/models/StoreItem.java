package io.github.karamegy.giti.models;

import java.util.ArrayList;
import java.util.List;

public class StoreItem {
    public final String id;
    public final String category; // laser, ship, bg, powerup, helmet
    public final String title;
    public final String description;
    public final String currency; // gems, stars, admin
    public final int cost;
    public final boolean requiresAdmin;

    public StoreItem(String id, String category, String title, String description,
                     String currency, int cost, boolean requiresAdmin) {
        this.id = id;
        this.category = category;
        this.title = title;
        this.description = description;
        this.currency = currency;
        this.cost = cost;
        this.requiresAdmin = requiresAdmin;
    }

    public static List<StoreItem> getAllItems() {
        List<StoreItem> list = new ArrayList<>();
        // Lasers
        list.add(new StoreItem("plasma_blue", "laser", "⚡ ليزر البلازما الأزرق القوسي",
                "شعاع أزرق فائق السرعة بضرر مضاعف لدحر النيازك.", "gems", 500, false));
        list.add(new StoreItem("lava_red", "laser", "🔥 ليزر الحمم البركانية الحمراء",
                "قوة تدميرية هائلة محترقة ومستعرة.", "gems", 500, false));
        list.add(new StoreItem("emerald_quantum", "laser", "💚 ليزر الزمرد الكمومي الفائق",
                "طاقة متطورة ذات ترددات كمومية متطافرة.", "gems", 500, false));
        list.add(new StoreItem("blackhole_purple", "laser", "💜 ليزر الثقب الأسود البنفسجي",
                "أقوى أنواع الليزر الكوني لابتلاع الحواجز بضرر ثلاثي.", "gems", 500, false));
        list.add(new StoreItem("supernova_gold", "laser", "🟡 ليزر السوبرنوفا الذهبي المتفجر",
                "يطلق نبضات شمسية فتاكة تضيء كامل المجرة.", "gems", 500, false));
        // Admin Ships
        list.add(new StoreItem("admin_mothership", "ship", "🛸 مركبة الأدمين القائدة الملكية",
                "تتطلب درع وصلاحيات الأدمين المطلقة.", "admin", 0, true));
        list.add(new StoreItem("android_cruiser", "ship", "🚀 صاروخ مجرة الأندرويد الفاخر",
                "سفينة فضاء مجهزة للسرعات الفائقة في المجرة.", "admin", 0, true));
        list.add(new StoreItem("alien_destroyer", "ship", "👾 مدمرة الفضاء الأجنبية",
                "مركبة حربية متطورة ذات تقنيات فضائية محظورة.", "admin", 0, true));
        // Backgrounds
        list.add(new StoreItem("orion_nebula", "bg", "✨ خلفية سديم أوريون النجمي",
                "خلفية ساحرة مليئة بالسحب النجمية الأرجوانية المتلألئة.", "stars", 1000, false));
        list.add(new StoreItem("milkyway_deep", "bg", "🌌 خلفية ثقب درب التبانة العميق",
                "أعمق درجات الفضاء الكوني والنجوم البعيدة.", "stars", 1000, false));
        // Powerups
        list.add(new StoreItem("time_warp", "powerup", "⏳ محرك الالتواء الزمني (Time Warp)",
                "يبطئ حركة النيازك والأعداء بمقدار 25% تلقائياً.", "gems", 400, false));
        list.add(new StoreItem("gem_multiplier", "powerup", "🌟 مضاعف الجواهر الكوني (2x)",
                "يضاعف الجواهر المكتسبة في المعارك بنسبة 2x.", "gems", 600, false));
        list.add(new StoreItem("ai_drone", "powerup", "🛸 طائرة الدرون المرافقة الذكية (AI Drone)",
                "درون مزدوج يرافق مركبتك ويطلق ليزراً جانبياً تلقائياً.", "gems", 800, false));
        // Royal Helmets
        list.add(new StoreItem("golden_emperor", "helmet", "👑 خوذة الإمبراطور الذهبية الملكية",
                "تمنح مركبتك هالة إمبراطورية ذهبية ومضاعفة للهيبة.", "stars", 1200, false));
        list.add(new StoreItem("cyber_mind", "helmet", "🔮 خوذة العقل الإلكتروني السيبراني",
                "تمنحك هالة سيبرانية مضيئة ورؤية قتالية متطورة.", "stars", 1200, false));
        return list;
    }
}
