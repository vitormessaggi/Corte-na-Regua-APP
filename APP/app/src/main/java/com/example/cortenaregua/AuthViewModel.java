package com.example.cortenaregua;

import androidx.annotation.StringRes;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.google.firebase.FirebaseNetworkException;
import com.google.firebase.FirebaseTooManyRequestsException;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException;
import com.google.firebase.auth.FirebaseAuthInvalidUserException;
import com.google.firebase.auth.FirebaseAuthWeakPasswordException;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.UserProfileChangeRequest;

public final class AuthViewModel extends ViewModel {
    private final FirebaseAuth auth = FirebaseAuth.getInstance();
    private final MutableLiveData<State> state =
            new MutableLiveData<>(new State(auth.getCurrentUser(), false, 0));

    LiveData<State> states() {
        return state;
    }

    State currentState() {
        return state.getValue();
    }

    void signIn(String email, String password) {
        if (!beginRequest()) {
            return;
        }
        auth.signInWithEmailAndPassword(email, password).addOnCompleteListener(task -> {
            if (task.isSuccessful()) {
                finishRequest(0);
            } else {
                finishRequest(errorMessage(task.getException(), false));
            }
        });
    }

    void createAccount(String name, String email, String password) {
        if (!beginRequest()) {
            return;
        }
        auth.createUserWithEmailAndPassword(email, password).addOnCompleteListener(task -> {
            if (!task.isSuccessful()) {
                finishRequest(errorMessage(task.getException(), true));
                return;
            }

            FirebaseUser user = task.getResult().getUser();
            if (user == null) {
                finishRequest(R.string.auth_create_failed);
                return;
            }

            UserProfileChangeRequest profile = new UserProfileChangeRequest.Builder()
                    .setDisplayName(name)
                    .build();
            user.updateProfile(profile).addOnCompleteListener(update ->
                    finishRequest(update.isSuccessful() ? 0 : R.string.auth_name_save_failed));
        });
    }

    void clearMessage() {
        State current = currentState();
        if (current.message != 0) {
            state.setValue(new State(current.user, current.busy, 0));
        }
    }

    void signOut() {
        auth.signOut();
        finishRequest(0);
    }

    private boolean beginRequest() {
        State current = currentState();
        if (current.busy || current.user != null) {
            return false;
        }
        state.setValue(new State(null, true, 0));
        return true;
    }

    private void finishRequest(@StringRes int message) {
        state.setValue(new State(auth.getCurrentUser(), false, message));
    }

    @StringRes
    private static int errorMessage(Exception error, boolean creatingAccount) {
        if (error instanceof FirebaseNetworkException) {
            return R.string.auth_network_failed;
        }
        if (error instanceof FirebaseTooManyRequestsException) {
            return R.string.auth_too_many_requests;
        }
        if (error instanceof FirebaseAuthWeakPasswordException) {
            return R.string.auth_weak_password;
        }
        if (!creatingAccount && (error instanceof FirebaseAuthInvalidCredentialsException
                || error instanceof FirebaseAuthInvalidUserException)) {
            return R.string.auth_invalid_credentials;
        }
        return creatingAccount ? R.string.auth_create_failed : R.string.auth_sign_in_failed;
    }

    static final class State {
        final FirebaseUser user;
        final boolean busy;
        @StringRes final int message;

        State(FirebaseUser user, boolean busy, @StringRes int message) {
            this.user = user;
            this.busy = busy;
            this.message = message;
        }
    }
}
