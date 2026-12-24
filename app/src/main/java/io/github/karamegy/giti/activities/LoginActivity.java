package io.github.karamegy.giti.activities;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.gms.auth.api.signin.GoogleSignIn;
import com.google.android.gms.auth.api.signin.GoogleSignInAccount;
import com.google.android.gms.auth.api.signin.GoogleSignInClient;
import com.google.android.gms.auth.api.signin.GoogleSignInOptions;
import com.google.android.gms.common.api.ApiException;
import com.google.android.gms.tasks.Task;

import io.github.karamegy.giti.R;
import io.github.karamegy.giti.data.FirebaseManager;
import io.github.karamegy.giti.models.PilotData;

public class LoginActivity extends AppCompatActivity {

    private EditText etUsername, etPassword;
    private ProgressBar progress;
    private FirebaseManager fm;
    private GoogleSignInClient googleSignInClient;

    private final ActivityResultLauncher<Intent> googleLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getData() == null) {
                    setLoading(false);
                    return;
                }
                Task<GoogleSignInAccount> task = GoogleSignIn.getSignedInAccountFromIntent(result.getData());
                try {
                    GoogleSignInAccount account = task.getResult(ApiException.class);
                    if (account != null && account.getIdToken() != null) {
                        fm.signInWithGoogleIdToken(account.getIdToken(), new FirebaseManager.AuthCallback() {
                            @Override
                            public void onSuccess(PilotData pilot, String message) {
                                setLoading(false);
                                Toast.makeText(LoginActivity.this, "🎉 أهلاً بك يا " + pilot.name, Toast.LENGTH_SHORT).show();
                                openMainHub();
                            }

                            @Override
                            public void onError(String error) {
                                setLoading(false);
                                Toast.makeText(LoginActivity.this, error, Toast.LENGTH_LONG).show();
                            }
                        });
                    } else {
                        setLoading(false);
                        Toast.makeText(this, "❌ تعذر الحصول على رمز Google", Toast.LENGTH_SHORT).show();
                    }
                } catch (ApiException e) {
                    setLoading(false);
                    if (e.getStatusCode() != 12501) {
                        Toast.makeText(this, "❌ تعذر الدخول بحساب Google (كود " + e.getStatusCode() + ")", Toast.LENGTH_LONG).show();
                    }
                }
            }
    );

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        fm = FirebaseManager.getInstance(this);

        // Auto-resume existing session
        if (!fm.getSavedPilotName().isEmpty()) {
            openMainHub();
            return;
        }

        setContentView(R.layout.activity_login);

        etUsername = findViewById(R.id.etUsername);
        etPassword = findViewById(R.id.etPassword);
        progress = findViewById(R.id.loginProgress);

        Button btnLogin = findViewById(R.id.btnLogin);
        Button btnRegister = findViewById(R.id.btnRegister);
        Button btnGoogle = findViewById(R.id.btnGoogleLogin);
        Button btnPrivacy = findViewById(R.id.btnPrivacy);

        GoogleSignInOptions gso = new GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                .requestIdToken(getString(R.string.default_web_client_id))
                .requestEmail()
                .build();
        googleSignInClient = GoogleSignIn.getClient(this, gso);

        btnLogin.setOnClickListener(v -> doNameAuth(false));
        btnRegister.setOnClickListener(v -> doNameAuth(true));
        btnGoogle.setOnClickListener(v -> {
            setLoading(true);
            googleLauncher.launch(googleSignInClient.getSignInIntent());
        });
        btnPrivacy.setOnClickListener(v -> startActivity(new Intent(this, PolicyActivity.class)));
    }

    private void doNameAuth(boolean isRegister) {
        String name = etUsername.getText().toString().trim();
        String pass = etPassword.getText().toString().trim();
        if (name.isEmpty()) {
            Toast.makeText(this, "الرجاء إدخال اسم الطيار أولاً!", Toast.LENGTH_SHORT).show();
            return;
        }
        setLoading(true);
        fm.loginOrCreatePilot(name, pass, isRegister, new FirebaseManager.AuthCallback() {
            @Override
            public void onSuccess(PilotData pilot, String message) {
                setLoading(false);
                Toast.makeText(LoginActivity.this, message, Toast.LENGTH_SHORT).show();
                openMainHub();
            }

            @Override
            public void onError(String error) {
                setLoading(false);
                Toast.makeText(LoginActivity.this, error, Toast.LENGTH_LONG).show();
            }
        });
    }

    private void setLoading(boolean loading) {
        if (progress != null) {
            progress.setVisibility(loading ? View.VISIBLE : View.GONE);
        }
    }

    private void openMainHub() {
        Intent i = new Intent(this, MainActivity.class);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(i);
        finish();
    }
}
