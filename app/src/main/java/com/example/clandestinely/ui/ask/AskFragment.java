package com.example.clandestinely.ui.ask;

import android.os.Bundle;
import android.view.KeyEvent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.example.clandestinely.R;
import com.example.clandestinely.ask.AskRepository;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.util.List;

/**
 * Ask CuacaUM (M3b, FR3.4–3.6): the AI Chat tab. The user types a weather question and gets
 * an answer based on the live forecast, or a rule-based forecast summary if the AI can't answer.
 */
public class AskFragment extends Fragment {

    private AskViewModel viewModel;
    private LinearLayout messageList;
    private ScrollView scroll;
    private View intro;
    private View progress;
    private TextInputLayout inputLayout;
    private TextInputEditText input;
    private View sendButton;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_ask, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        messageList = view.findViewById(R.id.ask_messages);
        scroll = view.findViewById(R.id.ask_scroll);
        intro = view.findViewById(R.id.ask_intro);
        progress = view.findViewById(R.id.ask_progress);
        inputLayout = view.findViewById(R.id.ask_input_layout);
        input = view.findViewById(R.id.ask_input);
        sendButton = view.findViewById(R.id.ask_send);

        keepAboveKeyboard(view);
        AskRepository.get(requireContext()).warmUp();   // get Gemini ready before the first question

        int[] examples = {R.string.ask_example_1, R.string.ask_example_2,
                R.string.ask_example_3, R.string.ask_example_4};
        ChipGroup exampleChips = view.findViewById(R.id.ask_examples);
        for (int id : examples) {
            Chip chip = new Chip(requireContext());
            chip.setText(id);
            chip.setOnClickListener(v -> send(getString(id)));
            exampleChips.addView(chip);
        }

        sendButton.setOnClickListener(v -> send(text()));
        input.setOnEditorActionListener((v, actionId, event) -> {
            boolean enter = event != null && event.getKeyCode() == KeyEvent.KEYCODE_ENTER
                    && event.getAction() == KeyEvent.ACTION_DOWN;
            if (actionId == EditorInfo.IME_ACTION_SEND || enter) {
                send(text());
                return true;
            }
            return false;
        });

        // Activity scope: the chat stays while the user switches tabs.
        viewModel = new ViewModelProvider(requireActivity()).get(AskViewModel.class);
        viewModel.getMessages().observe(getViewLifecycleOwner(), this::show);
        viewModel.isBusy().observe(getViewLifecycleOwner(), busy -> {
            progress.setVisibility(Boolean.TRUE.equals(busy) ? View.VISIBLE : View.GONE);
            sendButton.setEnabled(!Boolean.TRUE.equals(busy));
        });
    }

    private String text() {
        return input.getText() == null ? "" : input.getText().toString();
    }

    private void send(String question) {
        if (viewModel.send(question)) {
            input.setText("");
            inputLayout.setError(null);
        } else if (!Boolean.TRUE.equals(viewModel.isBusy().getValue())) {
            inputLayout.setError(getString(R.string.ask_too_short));
        }
    }

    private void show(List<AskViewModel.Message> messages) {
        intro.setVisibility(messages.isEmpty() ? View.VISIBLE : View.GONE);
        messageList.removeAllViews();
        LayoutInflater inflater = LayoutInflater.from(requireContext());
        for (AskViewModel.Message m : messages) {
            View q = inflater.inflate(R.layout.item_ask_question, messageList, false);
            ((TextView) q.findViewById(R.id.ask_question_text)).setText(m.question);
            messageList.addView(q);

            if (m.answer == null) continue;
            View a = inflater.inflate(R.layout.item_ask_answer, messageList, false);
            ((TextView) a.findViewById(R.id.ask_answer_text)).setText(AskFormatter.body(requireContext(), m.answer));

            TextView verdict = a.findViewById(R.id.ask_answer_verdict);
            String verdictText = AskFormatter.verdict(requireContext(), m.answer);
            verdict.setVisibility(verdictText == null ? View.GONE : View.VISIBLE);
            verdict.setText(verdictText);

            TextView meta = a.findViewById(R.id.ask_answer_meta);
            String metaText = AskFormatter.meta(requireContext(), m.answer);
            meta.setVisibility(metaText.isEmpty() ? View.GONE : View.VISIBLE);
            meta.setText(metaText);
            messageList.addView(a);
        }
        scroll.post(() -> scroll.fullScroll(View.FOCUS_DOWN));
    }

    /**
     * The app draws edge to edge, so the keyboard would cover the text box. Pad the bottom of this
     * screen by however much of the keyboard reaches above the bottom navigation bar.
     */
    private void keepAboveKeyboard(View root) {
        ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
            int keyboard = insets.getInsets(WindowInsetsCompat.Type.ime()).bottom;
            int[] location = new int[2];
            v.getLocationOnScreen(location);
            int belowThisScreen = v.getRootView().getHeight() - (location[1] + v.getHeight());
            v.setPadding(v.getPaddingLeft(), v.getPaddingTop(), v.getPaddingRight(),
                    Math.max(0, keyboard - belowThisScreen));
            return insets;
        });
    }
}