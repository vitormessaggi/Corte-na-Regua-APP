package com.example.cortenaregua;

import android.os.Bundle;
import android.text.method.PasswordTransformationMethod;
import android.util.Patterns;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.IdRes;
import androidx.annotation.LayoutRes;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import androidx.lifecycle.ViewModelProvider;

import com.google.firebase.auth.FirebaseUser;

public class MainActivity extends AppCompatActivity {
    private static final String CREATING_ACCOUNT = "creating_account";

    private AuthViewModel auth;
    private boolean creatingAccount;
    private OnBackPressedCallback backFromRegistration;
    @LayoutRes private int currentLayout;

    private EditText nameField;
    private EditText emailField;
    private EditText passwordField;
    private Button submitButton;
    private View switchForm;
    private TextView feedback;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.enableEdgeToEdge(getWindow());
        WindowInsetsControllerCompat bars = WindowCompat.getInsetsController(
                getWindow(), getWindow().getDecorView());
        bars.setAppearanceLightStatusBars(false);
        bars.setAppearanceLightNavigationBars(false);

        auth = new ViewModelProvider(this).get(AuthViewModel.class);
        creatingAccount = savedInstanceState != null
                && savedInstanceState.getBoolean(CREATING_ACCOUNT);
        backFromRegistration = new OnBackPressedCallback(false) {
            @Override
            public void handleOnBackPressed() {
                changeForm(false);
            }
        };
        getOnBackPressedDispatcher().addCallback(this, backFromRegistration);
        render(auth.currentState());
        auth.states().observe(this, this::render);
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        outState.putBoolean(CREATING_ACCOUNT, creatingAccount);
        super.onSaveInstanceState(outState);
    }

    private void changeForm(boolean register) {
        if (auth.currentState().busy) {
            return;
        }

        hideKeyboard();
        creatingAccount = register;
        auth.clearMessage();
        render(auth.currentState());
    }

    private void render(AuthViewModel.State state) {
        backFromRegistration.setEnabled(state.user == null && creatingAccount);
        if (state.user != null) {
            creatingAccount = false;
            if (currentLayout != R.layout.activity_inicio) {
                showHome(state.user);
            }
            if (state.message != 0) {
                Toast.makeText(this, state.message, Toast.LENGTH_LONG).show();
                auth.clearMessage();
            }
            return;
        }

        int formLayout = creatingAccount ? R.layout.activity_criar_conta : R.layout.activity_main;
        if (currentLayout != formLayout) {
            showForm(formLayout);
        }

        if (creatingAccount) {
            nameField.setEnabled(!state.busy);
        }
        emailField.setEnabled(!state.busy);
        passwordField.setEnabled(!state.busy);
        submitButton.setEnabled(!state.busy);
        switchForm.setEnabled(!state.busy);
        if (creatingAccount) {
            submitButton.setText(state.busy ? R.string.auth_creating_account : R.string.cnr_criar_conta);
        } else {
            submitButton.setText(state.busy ? R.string.auth_signing_in : R.string.cnr_entrar);
        }
        if (state.message != 0) {
            feedback.setText(state.message);
            feedback.setVisibility(View.VISIBLE);
        } else {
            feedback.setVisibility(View.GONE);
        }
    }

    private void showForm(@LayoutRes int formLayout) {
        showScreen(formLayout, creatingAccount ? R.id.criar_conta : R.id.main);
        nameField = creatingAccount ? findViewById(R.id.cadastro_nome) : null;
        emailField = findViewById(creatingAccount ? R.id.cadastro_email : R.id.login_email);
        passwordField = findViewById(creatingAccount ? R.id.cadastro_senha : R.id.login_senha);
        submitButton = findViewById(creatingAccount ? R.id.criar_conta_botao : R.id.entrar);
        switchForm = findViewById(creatingAccount ? R.id.voltar_entrar : R.id.abrir_cadastro);
        feedback = findViewById(R.id.auth_feedback);

        switchForm.setOnClickListener(view -> changeForm(!creatingAccount));
        submitButton.setOnClickListener(view -> submitForm());
        passwordField.setOnEditorActionListener((view, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                submitForm();
                return true;
            }
            return false;
        });
        Button visibility = findViewById(creatingAccount
                ? R.id.cadastro_senha_mostrar : R.id.login_senha_mostrar);
        visibility.setOnClickListener(view -> {
            boolean hidden = passwordField.getTransformationMethod() instanceof PasswordTransformationMethod;
            passwordField.setTransformationMethod(hidden ? null : PasswordTransformationMethod.getInstance());
            passwordField.setSelection(passwordField.length());
            visibility.setText(hidden ? R.string.auth_hide_password : R.string.cnr_mostrar);
        });
    }

    private void submitForm() {
        if (auth.currentState().busy) {
            return;
        }

        auth.clearMessage();
        String name = creatingAccount ? nameField.getText().toString().trim() : null;
        String email = emailField.getText().toString().trim();
        String password = passwordField.getText().toString();

        if (creatingAccount && name.isEmpty()) {
            nameField.requestFocus();
            nameField.setError(getString(R.string.auth_enter_name));
            return;
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            emailField.requestFocus();
            emailField.setError(getString(R.string.auth_email_invalid));
            return;
        }
        if (password.isEmpty() || (creatingAccount && password.length() < 6)) {
            passwordField.requestFocus();
            passwordField.setError(getString(password.isEmpty()
                    ? R.string.auth_enter_password : R.string.auth_weak_password));
            return;
        }

        hideKeyboard();
        if (creatingAccount) {
            auth.createAccount(name, email, password);
        } else {
            auth.signIn(email, password);
        }
    }

    private void showHome(FirebaseUser user) {
        showScreen(R.layout.activity_inicio, R.id.inicio);
        String name = user.getDisplayName();
        TextView greeting = findViewById(R.id.saudacao_cliente);
        TextView avatar = findViewById(R.id.avatar_cliente);

        if (name != null && !name.trim().isEmpty()) {
            String firstName = name.trim().split("\\s+", 2)[0];
            greeting.setText(getString(R.string.auth_greeting, firstName));
            avatar.setText(firstName.substring(0, firstName.offsetByCodePoints(0, 1)));
            avatar.setContentDescription(name);
        } else {
            greeting.setText(R.string.auth_greeting_generic);
            avatar.setVisibility(View.GONE);
        }
        findViewById(R.id.sair).setOnClickListener(view -> auth.signOut());
    }

    private void showScreen(@LayoutRes int layout, @IdRes int root) {
        currentLayout = layout;
        setContentView(layout);
        View screen = findViewById(root);
        ViewCompat.setOnApplyWindowInsetsListener(screen, (view, insets) -> {
            Insets safeArea = insets.getInsets(WindowInsetsCompat.Type.systemBars()
                    | WindowInsetsCompat.Type.displayCutout() | WindowInsetsCompat.Type.ime());
            view.setPadding(safeArea.left, safeArea.top, safeArea.right, safeArea.bottom);
            return insets;
        });
        ViewCompat.requestApplyInsets(screen);
    }

    private void hideKeyboard() {
        WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView())
                .hide(WindowInsetsCompat.Type.ime());
    }
}
