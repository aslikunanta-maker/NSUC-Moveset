package com.shiden.editor;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.widget.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

public class MainActivity extends Activity {
    private static final int OPEN = 1, SAVE = 2;
    private byte[] data;
    private EditText from, to;
    private TextView status, list;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(20), dp(28), dp(20), dp(28));

        text(root, "Shiden Moveset Editor", 26, Color.WHITE);
        text(root, "Editor .xfbin offline untuk Storm Connections. File asli tidak diubah.", 14, 0xFF9AA3B5);
        button(root, "Open XFBIN", 0xFF8B5CF6, () -> {
            Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            i.addCategory(Intent.CATEGORY_OPENABLE);
            i.setType("*/*");
            startActivityForResult(i, OPEN);
        });
        status = text(root, "Siap", 14, 0xFF38BDF8);
        from = input(root, "Kode moveset A (contoh: kode di daftar)");
        to = input(root, "Kode moveset B (panjang harus sama)");
        button(root, "Ganti A menjadi B", 0xFF1F2638, () -> edit(false));
        button(root, "Tukar A dengan B", 0xFF1F2638, () -> edit(true));
        button(root, "Simpan sebagai file baru", 0xFF0E7490, () -> {
            if (data == null) { status.setText("Buka file XFBIN dulu."); return; }
            Intent i = new Intent(Intent.ACTION_CREATE_DOCUMENT);
            i.addCategory(Intent.CATEGORY_OPENABLE);
            i.setType("application/octet-stream");
            i.putExtra(Intent.EXTRA_TITLE, "moveset_edit.xfbin");
            startActivityForResult(i, SAVE);
        });
        text(root, "Teks di dalam file:", 14, Color.WHITE);
        list = text(root, "", 13, 0xFF9AA3B5);
        list.setTextIsSelectable(true);

        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(0xFF0B0E17);
        scroll.setFitsSystemWindows(true);
        scroll.addView(root);
        setContentView(scroll);
    }

    @Override protected void onActivityResult(int req, int res, Intent in) {
        if (res != RESULT_OK || in == null) return;
        Uri uri = in.getData();
        if (req == OPEN) load(uri); else save(uri);
    }

    private void load(Uri uri) {
        status.setText("Membaca file...");
        new Thread(() -> {
            try (InputStream s = getContentResolver().openInputStream(uri)) {
                ByteArrayOutputStream out = new ByteArrayOutputStream();
                byte[] buf = new byte[65536];
                for (int n; (n = s.read(buf)) > 0; ) {
                    out.write(buf, 0, n);
                    if (out.size() > 50_000_000) throw new IOException("file lebih dari 50 MB");
                }
                byte[] b = out.toByteArray();
                if (b.length < 4 || !new String(b, 0, 4, StandardCharsets.US_ASCII).equals("NUCC"))
                    throw new IOException("bukan file XFBIN (header NUCC tidak ada)");
                String names = strings(b);
                runOnUiThread(() -> {
                    data = b;
                    list.setText(names);
                    status.setText("Terbuka: " + b.length + " byte");
                });
            } catch (Exception e) {
                runOnUiThread(() -> status.setText("Gagal membuka: " + e.getMessage()));
            }
        }).start();
    }

    private static String strings(byte[] b) {
        Set<String> found = new LinkedHashSet<>();
        int start = 0;
        for (int i = 0; i <= b.length && found.size() < 1500; i++) {
            if (i < b.length && b[i] >= 32 && b[i] < 127) continue;
            if (i - start >= 4) found.add(new String(b, start, i - start, StandardCharsets.US_ASCII));
            start = i + 1;
        }
        return String.join("\n", found);
    }

    private void edit(boolean swap) {
        byte[] a = from.getText().toString().trim().getBytes(StandardCharsets.UTF_8);
        byte[] b = to.getText().toString().trim().getBytes(StandardCharsets.UTF_8);
        if (data == null) { status.setText("Buka file XFBIN dulu."); return; }
        if (a.length < 3 || a.length != b.length) {
            status.setText("Kedua kode minimal 3 huruf dan sama panjang."); return;
        }
        byte[] result = data.clone();
        int countA = 0, countB = 0;
        for (int i = 0; i <= data.length - a.length; ) {
            if (matches(i, a)) {
                System.arraycopy(b, 0, result, i, b.length); countA++; i += a.length;
            } else if (swap && matches(i, b)) {
                System.arraycopy(a, 0, result, i, a.length); countB++; i += b.length;
            } else i++;
        }
        data = result;
        list.setText(strings(data));
        status.setText("Diubah: A " + countA + " tempat, B " + countB + " tempat. Belum disimpan.");
    }

    private boolean matches(int at, byte[] key) {
        for (int k = 0; k < key.length; k++) if (data[at + k] != key[k]) return false;
        return true;
    }

    private void save(Uri uri) {
        if (data == null) { status.setText("Data hilang, buka ulang file."); return; }
        try (OutputStream s = getContentResolver().openOutputStream(uri, "wt")) {
            s.write(data);
            status.setText("Tersimpan.");
        } catch (Exception e) {
            status.setText("Gagal menyimpan: " + e.getMessage());
        }
    }

    private int dp(int v) { return Math.round(v * getResources().getDisplayMetrics().density); }

    private void add(LinearLayout parent, android.view.View v) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.topMargin = dp(12);
        parent.addView(v, p);
    }

    private TextView text(LinearLayout parent, String s, int size, int color) {
        TextView t = new TextView(this);
        t.setText(s); t.setTextSize(size); t.setTextColor(color);
        add(parent, t);
        return t;
    }

    private EditText input(LinearLayout parent, String hint) {
        EditText e = new EditText(this);
        e.setHint(hint); e.setTextColor(Color.WHITE); e.setHintTextColor(0xFF6B7280);
        e.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        add(parent, e);
        return e;
    }

    private void button(LinearLayout parent, String label, int color, Runnable action) {
        Button b = new Button(this);
        b.setText(label); b.setAllCaps(false); b.setTextColor(Color.WHITE);
        b.setGravity(Gravity.CENTER); b.setPadding(0, dp(16), 0, dp(16));
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(color); bg.setCornerRadius(dp(16));
        b.setBackground(bg);
        b.setOnClickListener(v -> action.run());
        add(parent, b);
    }
}
