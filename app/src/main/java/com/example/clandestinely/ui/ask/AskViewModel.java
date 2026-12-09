package com.example.clandestinely.ui.ask;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.clandestinely.ask.AskContext;
import com.example.clandestinely.ask.AskPrompt;
import com.example.clandestinely.ask.AskRepository;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Ask CuacaUM (M3b): the chat for the AI Chat tab. Kept for as long as the app is open
 * (scoped to MainActivity), so switching tabs doesn't lose it. Never saved anywhere.
 */
public class AskViewModel extends AndroidViewModel {

    /** One bubble: a question, or the answer to it. */
    public static final class Message {
        public final String question;                         // always set
        @Nullable public final AskRepository.Answer answer;   // null while waiting

        Message(String question, @Nullable AskRepository.Answer answer) {
            this.question = question;
            this.answer = answer;
        }
    }

    private final MutableLiveData<List<Message>> messages =
            new MutableLiveData<>(Collections.<Message>emptyList());
    private final MutableLiveData<Boolean> busy = new MutableLiveData<>(false);

    public AskViewModel(@NonNull Application application) {
        super(application);
    }

    public LiveData<List<Message>> getMessages() {
        return messages;
    }

    public LiveData<Boolean> isBusy() {
        return busy;
    }

    /** Sends a question. Returns false if it's too short or too long (nothing is sent). */
    public boolean send(@Nullable String typed) {
        String question = AskPrompt.cleanQuestion(typed);
        if (question == null || Boolean.TRUE.equals(busy.getValue())) return false;

        List<Message> before = new ArrayList<>(current());
        List<AskContext.Turn> earlier = new ArrayList<>();
        for (Message m : before) {
            if (m.answer != null) {
                earlier.add(new AskContext.Turn(m.question, AskFormatter.body(getApplication(), m.answer)));
            }
        }
        List<Message> withQuestion = new ArrayList<>(before);
        withQuestion.add(new Message(question, null));
        messages.setValue(withQuestion);
        busy.setValue(true);

        AskRepository.get(getApplication()).ask(question, earlier, (answer, stillWaiting) -> {
            // A slow AI answer arrives twice: the summary first, then the answer that replaces it.
            List<Message> updated = new ArrayList<>(before);
            updated.add(new Message(question, answer));
            messages.postValue(updated);
            busy.postValue(stillWaiting);   // no new question until this one is finished
        });
        return true;
    }

    private List<Message> current() {
        List<Message> list = messages.getValue();
        return list == null ? Collections.<Message>emptyList() : list;
    }
}