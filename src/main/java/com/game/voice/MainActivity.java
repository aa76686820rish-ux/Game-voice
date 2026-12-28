package com.game.voice;

import android.app.Activity;
import android.content.*;
import android.os.Bundle;
import android.speech.RecognizerIntent;
import android.speech.tts.TextToSpeech;
import android.widget.*;
import com.google.mlkit.nl.translate.*;
import java.util.*;

public class MainActivity extends Activity {
    Spinner speak, send, voice;
    EditText box;
    TextToSpeech tts;
    Translator translator;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(40, 80, 40, 40);
        speak = choice(root, "मैं किस भाषा में बोलूँगा", "हिंदी", "Indian English", "English");
        send = choice(root, "क्या लिखकर भेजना है", "जो बोला वही", "English में बदलो");
        voice = choice(root, "पढ़ने वाली आवाज़", "लड़की जैसी", "लड़के जैसी");
        button(root, "🎤 बोलो", this::listen);
        box = new EditText(this);
        box.setHint("आपका मैसेज (यहाँ सुधार भी सकते हैं)");
        root.addView(box);
        button(root, "📋 कॉपी करो", () -> {
            clip().setPrimaryClip(ClipData.newPlainText("msg", box.getText()));
            toast("कॉपी हो गया, गेम चैट में पेस्ट करें");
        });
        button(root, "🔊 कॉपी की हुई चैट सुनाओ", this::readCopied);
        ScrollView scroll = new ScrollView(this);
        scroll.addView(root);
        setContentView(scroll);
        tts = new TextToSpeech(this, status -> {});
        translator = Translation.getClient(new TranslatorOptions.Builder()
                .setSourceLanguage(TranslateLanguage.HINDI)
                .setTargetLanguage(TranslateLanguage.ENGLISH).build());
    }

    Spinner choice(LinearLayout root, String title, String... items) {
        TextView t = new TextView(this);
        t.setText(title);
        root.addView(t);
        Spinner s = new Spinner(this);
        s.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, items));
        root.addView(s);
        return s;
    }

    void button(LinearLayout root, String label, Runnable action) {
        Button btn = new Button(this);
        btn.setText(label);
        btn.setOnClickListener(v -> action.run());
        root.addView(btn);
    }

    void listen() {
        String[] codes = {"hi-IN", "en-IN", "en-US"};
        Intent i = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE, codes[speak.getSelectedItemPosition()]);
        try {
            startActivityForResult(i, 1);
        } catch (ActivityNotFoundException e) {
            toast("फ़ोन में Google ऐप चालू करें");
        }
    }

    @Override
    protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req != 1 || res != RESULT_OK || data == null) return;
        ArrayList<String> list = data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
        if (list == null || list.isEmpty()) return;
        String text = list.get(0);
        box.setText(text);
        if (send.getSelectedItemPosition() == 1 && speak.getSelectedItemPosition() == 0) {
            toast("English में बदल रहा है...");
            translator.downloadModelIfNeeded()
                    .onSuccessTask(x -> translator.translate(text))
                    .addOnSuccessListener(box::setText)
                    .addOnFailureListener(e -> toast("अनुवाद नहीं हुआ, इंटरनेट देखें"));
        }
    }

    void readCopied() {
        ClipData c = clip().getPrimaryClip();
        if (c == null || c.getItemCount() == 0) {
            toast("पहले चैट कॉपी करें");
            return;
        }
        String text = c.getItemAt(0).coerceToText(this).toString();
        boolean hindi = text.matches("(?s).*[\\u0900-\\u097F].*");
        tts.setLanguage(new Locale(hindi ? "hi" : "en", "IN"));
        tts.setPitch(voice.getSelectedItemPosition() == 0 ? 1.2f : 0.8f);
        tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "chat");
    }

    ClipboardManager clip() {
        return (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
    }

    void toast(String s) {
        Toast.makeText(this, s, Toast.LENGTH_LONG).show();
    }

    @Override
    protected void onDestroy() {
        tts.shutdown();
        translator.close();
        super.onDestroy();
    }
}
