package com.bg8lng.cwtrainer.ui;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.util.TypedValue;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.bg8lng.cwtrainer.R;
import com.bg8lng.cwtrainer.core.MorseTable;
import com.bg8lng.cwtrainer.data.SettingsStore;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.textfield.TextInputEditText;

import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Shared input-method controller for copy screens. It offers either a set of
 * character candidates from the current listening text or the normal keyboard.
 */
public final class CopyInputController {

    private final AppCompatActivity activity;
    private final SettingsStore settings;
    private final TextInputEditText answerInput;
    private final TextView inputHelper;
    private final TextView candidatesLabel;
    private final ChipGroup candidates;
    private final ChipGroup methodChips;
    private final String defaultHelper;
    private final Set<Character> candidateChars = new LinkedHashSet<>();
    private final InputMethodManager imm;
    private boolean suppressModeCallback;

    public CopyInputController(AppCompatActivity activity) {
        this.activity = activity;
        this.settings = new SettingsStore(activity);
        answerInput = activity.findViewById(R.id.answerInput);
        inputHelper = activity.findViewById(R.id.inputHelper);
        candidatesLabel = activity.findViewById(R.id.copyCandidatesLabel);
        candidates = activity.findViewById(R.id.copyCandidates);
        methodChips = activity.findViewById(R.id.inputMethodChips);
        View methodContainer = activity.findViewById(R.id.inputMethodContainer);
        defaultHelper = inputHelper == null || inputHelper.getText() == null
                ? "" : inputHelper.getText().toString();
        imm = (InputMethodManager) activity.getSystemService(Context.INPUT_METHOD_SERVICE);

        if (methodContainer != null && methodChips != null) {
            methodContainer.setVisibility(View.VISIBLE);
            suppressModeCallback = true;
            methodChips.check(settings.isCopyCandidatesEnabled()
                    ? R.id.chipInputCandidates : R.id.chipInputKeyboard);
            suppressModeCallback = false;
            methodChips.setOnCheckedStateChangeListener((group, checkedIds) -> {
                if (suppressModeCallback || checkedIds.isEmpty()) return;
                boolean useCandidates = checkedIds.get(0) == R.id.chipInputCandidates;
                settings.setCopyCandidatesEnabled(useCandidates);
                applyMode(useCandidates, true);
            });
        }
        applyMode(settings.isCopyCandidatesEnabled(), false);
    }

    /** Rebuilds the candidate chips for the current listening session. */
    public void setCandidates(String text) {
        candidateChars.clear();
        if (text != null) {
            String normalized = MorseTable.normalizeText(text);
            for (int i = 0; i < normalized.length(); i++) {
                char c = normalized.charAt(i);
                if (!Character.isWhitespace(c) && MorseTable.isSupported(c)) {
                    candidateChars.add(Character.toUpperCase(c));
                }
            }
        }
        if (candidates == null) return;
        candidates.removeAllViews();
        int bg = ContextCompat.getColor(activity, R.color.md_primary_container);
        int fg = ContextCompat.getColor(activity, R.color.md_on_primary_container);
        int altBg = ContextCompat.getColor(activity, R.color.md_secondary_container);
        int altFg = ContextCompat.getColor(activity, R.color.md_on_secondary_container);
        float minHeight = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, 40,
                activity.getResources().getDisplayMetrics());
        for (char c : candidateChars) {
            Chip chip = new Chip(activity);
            chip.setText(String.valueOf(c));
            chip.setCheckable(false);
            chip.setClickable(true);
            chip.setFocusable(true);
            chip.setCloseIconVisible(false);
            chip.setChipIconVisible(false);
            chip.setEnsureMinTouchTargetSize(false);
            chip.setChipMinHeight(minHeight);
            chip.setChipBackgroundColor(ColorStateList.valueOf(bg));
            chip.setTextColor(fg);
            chip.setTextSize(TypedValue.COMPLEX_UNIT_SP, 19);
            chip.setTypeface(Typeface.MONOSPACE);
            chip.setChipStrokeWidth(0f);
            chip.setContentDescription(String.valueOf(c));
            chip.setOnClickListener(v -> appendChar(c));
            candidates.addView(chip);
        }
        if (!candidateChars.isEmpty()) {
            Chip backspace = new Chip(activity);
            backspace.setText(R.string.copy_backspace);
            backspace.setCheckable(false);
            backspace.setClickable(true);
            backspace.setFocusable(true);
            backspace.setCloseIconVisible(false);
            backspace.setChipIconVisible(false);
            backspace.setEnsureMinTouchTargetSize(false);
            backspace.setChipMinHeight(minHeight);
            backspace.setChipBackgroundColor(ColorStateList.valueOf(altBg));
            backspace.setTextColor(altFg);
            backspace.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
            backspace.setChipStrokeWidth(0f);
            backspace.setContentDescription(activity.getString(R.string.copy_backspace));
            backspace.setOnClickListener(v -> removeLastChar());
            candidates.addView(backspace);
        }
        applyMode(settings.isCopyCandidatesEnabled(), false);
    }

    public boolean isCandidatesMode() {
        return settings.isCopyCandidatesEnabled();
    }

    private void applyMode(boolean candidatesMode, boolean userInitiated) {
        if (methodChips != null) {
            int wanted = candidatesMode ? R.id.chipInputCandidates : R.id.chipInputKeyboard;
            if (methodChips.getCheckedChipId() != wanted) {
                suppressModeCallback = true;
                methodChips.check(wanted);
                suppressModeCallback = false;
            }
        }
        boolean showCandidates = candidatesMode && !candidateChars.isEmpty();
        if (candidatesLabel != null) {
            candidatesLabel.setVisibility(showCandidates ? View.VISIBLE : View.GONE);
        }
        if (candidates != null) {
            candidates.setVisibility(showCandidates ? View.VISIBLE : View.GONE);
        }
        if (inputHelper != null) {
            inputHelper.setText(showCandidates
                    ? activity.getString(R.string.copy_candidates_helper) : defaultHelper);
        }
        if (answerInput != null) {
            answerInput.setFocusable(!candidatesMode);
            answerInput.setFocusableInTouchMode(!candidatesMode);
            answerInput.setClickable(!candidatesMode);
            answerInput.setCursorVisible(!candidatesMode);
            answerInput.setShowSoftInputOnFocus(!candidatesMode);
            if (candidatesMode) {
                answerInput.clearFocus();
                hideKeyboard();
            } else if (userInitiated && answerInput.isEnabled()) {
                answerInput.post(() -> {
                    answerInput.requestFocus();
                    if (imm != null) imm.showSoftInput(answerInput, InputMethodManager.SHOW_IMPLICIT);
                });
            }
        }
    }

    private void appendChar(char c) {
        if (answerInput == null || !answerInput.isEnabled()) return;
        String current = answerInput.getText() == null ? "" : answerInput.getText().toString();
        answerInput.setText(current + c);
        answerInput.setSelection(answerInput.getText() == null ? 0 : answerInput.getText().length());
    }

    private void removeLastChar() {
        if (answerInput == null || !answerInput.isEnabled()) return;
        String current = answerInput.getText() == null ? "" : answerInput.getText().toString();
        if (current.isEmpty()) return;
        answerInput.setText(current.substring(0, current.length() - 1));
        answerInput.setSelection(answerInput.getText() == null ? 0 : answerInput.getText().length());
    }

    private void hideKeyboard() {
        if (imm == null || answerInput == null || answerInput.getWindowToken() == null) return;
        imm.hideSoftInputFromWindow(answerInput.getWindowToken(), 0);
    }
}
