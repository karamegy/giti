package io.github.karamegy.giti.activities;

import android.os.Bundle;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import io.github.karamegy.giti.R;

public class PolicyActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_policy);

        TextView tv = findViewById(R.id.tvPolicyContent);
        tv.setText(
                "🌌 سياسة الخصوصية وإقرار الأذونات - مكتبة الألعاب الفضائية\n" +
                "الإصدار العائلي الشامل (آمن ومناسب لجميع الأعمار 3 - 30 سنة)\n\n" +
                "1. البيانات التي نجمعها:\n" +
                "• اسم الطيار وحساب Google (عند اختيار الدخول بجوجل).\n" +
                "• نتائج الألعاب القياسية والجواهر والنجوم والمقتنيات لحفظ تقدمك سحابياً.\n" +
                "• رسائل ولقطات شات الطيارين العام الخاضع لإشراف الإدارة.\n\n" +
                "2. خدمات الطرف الثالث:\n" +
                "• نستخدم Google Firebase Authentication و Cloud Firestore بتشفير HTTPS آمن.\n\n" +
                "3. أمان الأطفال والعائلة (COPPA & Family Policy):\n" +
                "• التطبيق مجاني 100% وخالٍ من أي معاملات مالية حقيقية أو اشتراكات مدفوعة.\n" +
                "• جميع الجواهر والنجوم داخل اللعبة افتراضية ومجانية تماماً.\n\n" +
                "4. الأذونات التقنية في النظام:\n" +
                "• INTERNET & ACCESS_NETWORK_STATE: مزامنة السحابة وشات الطيارين.\n" +
                "• VIBRATE: اهتزاز تفاعلي أثناء المعارك والانفجارات.\n" +
                "• WAKE_LOCK: منع إطفاء الشاشة أثناء اللعب.\n" +
                "• POST_NOTIFICATIONS: تنبيهات اختيارية لأندرويد 13+.\n\n" +
                "5. معلومات المطور والمالك (DSA Declaration):\n" +
                "• الاسم: كرم حمدي عبد العظيم محمود عجاج (Karam.apk / Malak Haret)\n" +
                "• المقر: جمهورية مصر العربية - محافظة الجيزة 🇪🇬\n" +
                "• البريد: haretg@gmail.com | eelkady188@gmail.com\n" +
                "• الهاتف: +201114099799\n" +
                "• يحق لك في أي وقت طلب حذف حسابك وبياناتك عبر التواصل المباشر."
        );

        findViewById(R.id.btnClosePolicy).setOnClickListener(v -> finish());
    }
}
