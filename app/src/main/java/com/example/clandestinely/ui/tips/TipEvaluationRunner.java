package com.example.clandestinely.ui.tips;

import android.os.Handler;
import android.os.Looper;

import androidx.annotation.NonNull;

import com.example.clandestinely.tips.ai.AiTipPrompt;
import com.example.clandestinely.tips.ai.AiTipRepository;
import com.example.clandestinely.tips.ai.TipEvaluation;
import com.example.clandestinely.tips.ai.TipGuardrail;
import com.google.common.util.concurrent.FutureCallback;
import com.google.common.util.concurrent.Futures;
import com.google.common.util.concurrent.MoreExecutors;
import com.google.firebase.ai.type.GenerateContentResponse;

import java.util.ArrayList;
import java.util.List;

/**
 * Week 9 (debug builds only): runs the 30 evaluation scenarios through Gemini one by one and
 * collects each tip with its guardrail result, for the team to rate (docs/ai_tip_evaluation.md).
 *
 * Requests are spaced out so the free Gemini quota isn't hit (about 13 a minute), so a full run
 * takes about 2–3 minutes. All callbacks run on the main thread.
 */
final class TipEvaluationRunner {

    interface Listener {
        void onProgress(int done, int total);

        void onFinished(@NonNull String csv, int passed, int total);
    }

    /** Gap between requests, to stay under the free tier's requests-per-minute limit. */
    private static final long GAP_MS = 4500;

    private final Handler main = new Handler(Looper.getMainLooper());
    private final List<TipEvaluation.Scenario> scenarios = TipEvaluation.scenarios();
    private final List<TipEvaluation.Result> results = new ArrayList<>();
    private final Listener listener;
    private boolean running;

    TipEvaluationRunner(@NonNull Listener listener) {
        this.listener = listener;
    }

    boolean isRunning() {
        return running;
    }

    void start() {
        if (running) return;
        running = true;
        results.clear();
        runNext();
    }

    private void runNext() {
        int index = results.size();
        if (index >= scenarios.size()) {
            running = false;
            int passed = 0;
            for (TipEvaluation.Result r : results) if (r.passedGuardrail) passed++;
            listener.onFinished(TipEvaluation.toCsv(results), passed, results.size());
            return;
        }
        listener.onProgress(index, scenarios.size());
        TipEvaluation.Scenario scenario = scenarios.get(index);
        long started = System.currentTimeMillis();
        try {
            Futures.addCallback(AiTipRepository.get().generateForEvaluation(scenario.request),
                    new FutureCallback<GenerateContentResponse>() {
                        @Override
                        public void onSuccess(GenerateContentResponse response) {
                            String tip;
                            try {
                                tip = AiTipPrompt.parseTip(response.getText());
                            } catch (RuntimeException e) {
                                tip = null;
                            }
                            TipGuardrail.Result check = TipGuardrail.check(tip, scenario.request.states);
                            record(new TipEvaluation.Result(scenario, tip, check.ok,
                                    check.ok ? "" : check.reason, System.currentTimeMillis() - started));
                        }

                        @Override
                        public void onFailure(@NonNull Throwable t) {
                            record(new TipEvaluation.Result(scenario, null, false,
                                    "error: " + t.getClass().getSimpleName() + ": " + t.getMessage(),
                                    System.currentTimeMillis() - started));
                        }
                    }, MoreExecutors.directExecutor());
        } catch (RuntimeException e) {
            record(new TipEvaluation.Result(scenario, null, false,
                    "error: " + e.getClass().getSimpleName(), 0));
        }
    }

    private void record(TipEvaluation.Result result) {
        main.post(() -> {
            results.add(result);
            main.postDelayed(this::runNext, GAP_MS);
        });
    }
}