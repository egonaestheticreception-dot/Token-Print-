package com.token.printer;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothSocket;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.*;

public class MainActivity extends Activity {
    static final int MAX = 200;
    SharedPreferences sp;
    EditText shop, name, phone;
    TextView tokenView, printerView;
    Button printBtn;
    LinearLayout box;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        sp = getSharedPreferences("data", MODE_PRIVATE);
        box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(40, 40, 40, 40);
        ScrollView scroll = new ScrollView(this);
        scroll.addView(box);
        setContentView(scroll);

        shop = field("Dukaan ka naam", InputType.TYPE_CLASS_TEXT);
        shop.setText(sp.getString("shop", ""));
        tokenView = new TextView(this);
        tokenView.setTextSize(40);
        tokenView.setGravity(Gravity.CENTER);
        box.addView(tokenView);
        name = field("Customer ka naam", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        phone = field("Customer ka number", InputType.TYPE_CLASS_PHONE);
        printBtn = button("PRINT TOKEN", v -> printNew());
        button("Pichla token dobara print", v -> reprint());
        button("Printer select karein", v -> choosePrinter());
        button("Token 1 se shuru karein", v -> new AlertDialog.Builder(this)
                .setMessage("Token wapas 1 par le jayein?")
                .setPositiveButton("Haan", (d, w) -> { sp.edit().putInt("next", 1).apply(); refresh(); })
                .setNegativeButton("Nahi", null).show());
        printerView = new TextView(this);
        box.addView(printerView);
        refresh();

        if (Build.VERSION.SDK_INT >= 31 && !allowed())
            requestPermissions(new String[]{Manifest.permission.BLUETOOTH_CONNECT}, 1);
    }

    EditText field(String hint, int type) {
        EditText e = new EditText(this);
        e.setHint(hint);
        e.setInputType(type);
        box.addView(e);
        return e;
    }

    Button button(String text, View.OnClickListener l) {
        Button btn = new Button(this);
        btn.setText(text);
        btn.setOnClickListener(l);
        box.addView(btn);
        return btn;
    }

    void refresh() {
        tokenView.setText("Token: " + sp.getInt("next", 1));
        printerView.setText("Printer: " + sp.getString("printerName", "select nahi hua"));
    }

    void toast(String s) { Toast.makeText(this, s, Toast.LENGTH_LONG).show(); }

    boolean allowed() {
        return Build.VERSION.SDK_INT < 31 || checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT)
                == PackageManager.PERMISSION_GRANTED;
    }

    void choosePrinter() {
        if (!allowed()) {
            requestPermissions(new String[]{Manifest.permission.BLUETOOTH_CONNECT}, 1);
            return;
        }
        BluetoothAdapter a = BluetoothAdapter.getDefaultAdapter();
        if (a == null || !a.isEnabled()) { toast("Bluetooth on karein"); return; }
        List<BluetoothDevice> list = new ArrayList<>(a.getBondedDevices());
        if (list.isEmpty()) { toast("Pehle phone ki Bluetooth settings mein printer pair karein"); return; }
        String[] names = new String[list.size()];
        for (int i = 0; i < names.length; i++) names[i] = list.get(i).getName();
        new AlertDialog.Builder(this).setTitle("Printer").setItems(names, (d, i) -> {
            sp.edit().putString("printer", list.get(i).getAddress()).putString("printerName", names[i]).apply();
            refresh();
        }).show();
    }

    void printNew() {
        String n = name.getText().toString().trim();
        String p = phone.getText().toString().trim();
        if (n.isEmpty() || p.isEmpty()) { toast("Naam aur number dono likhein"); return; }
        int t = sp.getInt("next", 1);
        String date = new SimpleDateFormat("dd-MM-yyyy hh:mm a", Locale.US).format(new Date());
        send(t, n, p, date, () -> {
            sp.edit().putInt("next", t >= MAX ? 1 : t + 1).putInt("lastToken", t)
                    .putString("lastName", n).putString("lastPhone", p).putString("lastDate", date).apply();
            name.setText("");
            phone.setText("");
            name.requestFocus();
            refresh();
        });
    }

    void reprint() {
        int t = sp.getInt("lastToken", 0);
        if (t == 0) { toast("Abhi koi token print nahi hua"); return; }
        send(t, sp.getString("lastName", ""), sp.getString("lastPhone", ""), sp.getString("lastDate", ""), () -> {});
    }

    void send(int token, String n, String p, String date, Runnable onSuccess) {
        String address = sp.getString("printer", null);
        if (address == null || !allowed()) { choosePrinter(); return; }
        String title = shop.getText().toString().trim();
        sp.edit().putString("shop", title).apply();
        printBtn.setEnabled(false);
        new Thread(() -> {
            String error = null;
            try (BluetoothSocket s = BluetoothAdapter.getDefaultAdapter().getRemoteDevice(address)
                    .createRfcommSocketToServiceRecord(UUID.fromString("00001101-0000-1000-8000-00805F9B34FB"))) {
                s.connect();
                OutputStream out = s.getOutputStream();
                out.write(receipt(title, token, n, p, date));
                out.flush();
                Thread.sleep(1500);
            } catch (Exception e) {
                error = e.getMessage();
            }
            String err = error;
            runOnUiThread(() -> {
                printBtn.setEnabled(true);
                if (err == null) onSuccess.run();
                else toast("Print nahi hua. Printer on karein. " + err);
            });
        }).start();
    }

    byte[] receipt(String title, int token, String n, String p, String date) throws IOException {
        ByteArrayOutputStream o = new ByteArrayOutputStream();
        o.write(new byte[]{0x1B, 0x40, 0x1B, 0x61, 1});
        if (!title.isEmpty()) text(o, 0x01, title);
        text(o, 0x00, "--------------------------------");
        text(o, 0x00, "TOKEN NO");
        text(o, 0x33, String.valueOf(token));
        text(o, 0x00, "--------------------------------");
        text(o, 0x01, n);
        text(o, 0x00, p);
        text(o, 0x00, date);
        o.write(new byte[]{0x1B, 0x64, 4, 0x1D, 0x56, 0x42, 0});
        return o.toByteArray();
    }

    void text(ByteArrayOutputStream o, int size, String s) throws IOException {
        o.write(new byte[]{0x1D, 0x21, (byte) size});
        o.write((s + "\n").getBytes("US-ASCII"));
    }
}
