package com.example.nfc_read_01;

import android.nfc.NdefMessage;
import android.nfc.NdefRecord;
import android.nfc.NfcAdapter;
import android.nfc.Tag;
import android.nfc.tech.MifareUltralight;
import android.nfc.tech.Ndef;
import android.nfc.tech.NfcA;
import android.os.Bundle;
import android.util.Log;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

public class MainActivity extends AppCompatActivity implements NfcAdapter.ReaderCallback{

    private static final String TAG = "NFC_SAMPLE";
    private NfcAdapter nfcAdapter;

    private TextView textView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });


        textView = findViewById(R.id.textView);
        textView.setText("NFCタグをかざしてください");

        nfcAdapter = NfcAdapter.getDefaultAdapter(this);

        if (nfcAdapter == null) {
            textView.setText("この端末はNFC非対応です");
        }
    }

    @Override
    protected void onResume() {
        super.onResume();

        if (nfcAdapter != null) {
            nfcAdapter.enableReaderMode(
                    this,
                    this,
                    NfcAdapter.FLAG_READER_NFC_A |
                            NfcAdapter.FLAG_READER_NFC_B |
                            NfcAdapter.FLAG_READER_NFC_F |
                            NfcAdapter.FLAG_READER_NFC_V,
                    null
            );
        }
    }

    @Override
    protected void onPause() {
        super.onPause();

        if (nfcAdapter != null) {
            nfcAdapter.disableReaderMode(this);
        }
    }


    @Override
    public void onTagDiscovered(Tag tag) {

        /**
         * DEBUG用途
         * ZEBRA Printerは以下規格のNFCタグが一般的には利用されている
         * android.nfc.tech.NfcA
         * android.nfc.tech.MifareUltralight
         * android.nfc.tech.Ndef
         */
        String[] techList = tag.getTechList();
        for (String tech : techList) {
            Log.d(TAG, "Detected Tech: " + tech);
        }

        /**
         * DEBUG用途
         * TAGIDを取得
         * 運用用途として、特に重要ではないが、上書きできない値のため、
         * セキュリティ性向上には活用可能
         */
        StringBuilder hex = new StringBuilder();
        for (byte b : tag.getId()) {
            hex.append(String.format("%02X", b));
        }
        Log.d(TAG, "Tag ID: " + String.valueOf(hex));

        /**
         * DEBUG用途
         * Mifareのタイプを取得
         * 運用用途として、特に重要ではないが、上書きできない値のため、
         * セキュリティ性向上には活用可能
         */
        MifareUltralight mfu = MifareUltralight.get(tag);
        if (mfu != null) {
            int type = mfu.getType();

            switch (type) {
                case MifareUltralight.TYPE_ULTRALIGHT:
                    Log.d(TAG, "Ultralight");
                    break;
                case MifareUltralight.TYPE_ULTRALIGHT_C:
                    Log.d(TAG, "Ultralight C");
                    break;
            }
        }


        /**
         * onTagDiscoveredは別スレッドとして呼び出される
         * よって、UIスレッドではない
         * UIを処理するばあいは runOnUiThreadを利用
         * runOnUiThread(() -> {
         *     // UI更新
         * });
         */
        Ndef ndef = Ndef.get(tag);

        if (ndef != null) {
            try {
                ndef.connect();
                NdefMessage message = ndef.getNdefMessage();

                if (message != null) {
                    NdefRecord record = message.getRecords()[0];
                    byte[] payload = record.getPayload();

                    String ndefText = new String(payload, "UTF-8");

                    //runOnUiThread(() -> textView.setText(text));

                    // DUBUG LOG
                    Log.d(TAG, "NDEF Record :" + ndefText);

                    Map<String, String> map = new HashMap<>();
                    for (String pair : ndefText.split("[&?]")) {
                        String[] kv = pair.split("=", 2);
                        map.put(kv[0], kv.length > 1 ? kv[1] : "N/A");
                    }

                    // DEBUG LOG
                    for (String str: map.keySet()){
                        Log.d(TAG, str + " = " + map.get(str));
                    }

                    // 各TextViewに出力


                }

                ndef.close();
            } catch (Exception e) {
                Log.e(TAG, "NDEF read error", e);
            }
        }
    }
}