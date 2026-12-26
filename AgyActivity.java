package com.termux.agy;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import com.termux.app.TermuxActivity;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;

public class AgyActivity extends Activity {
    private static final String PREFIX = "/data/data/com.termux/files/usr";
    private static final String HOME = "/data/data/com.termux/files/home";
    private static final String AGY = HOME + "/.local/bin/agy";

    private WebView web;
    private volatile Process activeProcess;
    private final AtomicBoolean running = new AtomicBoolean(false);

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        web = new WebView(this);
        WebSettings settings = web.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setAllowFileAccess(true);
        settings.setAllowContentAccess(false);
        settings.setAllowFileAccessFromFileURLs(false);
        settings.setAllowUniversalAccessFromFileURLs(false);
        settings.setJavaScriptCanOpenWindowsAutomatically(false);
        settings.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        if (Build.VERSION.SDK_INT >= 26) settings.setSafeBrowsingEnabled(true);

        web.setWebChromeClient(new WebChromeClient());
        web.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                Uri uri = request.getUrl();
                if ("file".equals(uri.getScheme()) && uri.toString().startsWith("file:///android_asset/")) {
                    return false;
                }
                if ("https".equals(uri.getScheme())) {
                    startActivity(new Intent(Intent.ACTION_VIEW, uri));
                }
                return true;
            }
        });
        web.addJavascriptInterface(new Bridge(), "Agy");
        web.loadUrl("file:///android_asset/agy.html");
        setContentView(web);
    }

    @Override
    protected void onDestroy() {
        stop();
        if (web != null) {
            web.removeJavascriptInterface("Agy");
            web.destroy();
            web = null;
        }
        super.onDestroy();
    }

    private final class Bridge {
        @JavascriptInterface
        public String status() {
            File bash = new File(PREFIX, "bin/bash");
            if (!bash.exists()) return "nobash";
            copySetupScriptIfNeeded();
            File binary = new File(AGY);
            return binary.isFile() && binary.canExecute() ? "ok" : "noagy";
        }

        @JavascriptInterface
        public void terminal() {
            runOnUiThread(() -> startActivity(new Intent(AgyActivity.this, TermuxActivity.class)));
        }

        @JavascriptInterface
        public void copy(String value) {
            ClipboardManager clipboard = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
            if (clipboard != null) {
                clipboard.setPrimaryClip(ClipData.newPlainText("Antigravity", value));
            }
        }

        @JavascriptInterface
        public void stop() {
            AgyActivity.this.stop();
        }

        @JavascriptInterface
        public void storage(boolean clean) {
            new Thread(() -> {
                String command = clean
                        ? "apt-get clean; rm -rf \"$HOME/.cache\" \"$HOME/.npm/_cacache\" \"$HOME/.gemini/antigravity-cli/log\"; "
                          + "du -sh \"$PREFIX\" \"$HOME\" 2>/dev/null"
                        : "du -sh \"$PREFIX\" \"$HOME\" 2>/dev/null";
                String output;
                try {
                    ProcessBuilder builder = new ProcessBuilder(PREFIX + "/bin/bash", "-c", command);
                    configureEnvironment(builder.environment());
                    builder.redirectErrorStream(true);
                    Process process = builder.start();
                    output = readAll(process.getInputStream());
                    int code = process.waitFor();
                    if (code != 0 && output.trim().isEmpty()) output = "Perintah penyimpanan gagal (kode " + code + ").";
                } catch (Exception exception) {
                    output = "Gagal membaca penyimpanan: " + exception.getMessage();
                }
                final String result = output.replace(PREFIX, "Program").replace(HOME, "File kamu");
                runOnUiThread(() -> evaluate("agyStorageResult(" + JSONObject.quote(result) + "," + clean + ")"));
            }, "agy-storage").start();
        }

        @JavascriptInterface
        public void run(String chatId, String projectName, String prompt, String conversationId, String mode) {
            if (prompt == null || prompt.trim().isEmpty() || prompt.length() > 30000) {
                sendEvent(chatId, "done", "", "Prompt kosong atau terlalu panjang.", "", 2, "ERROR");
                return;
            }
            if (!running.compareAndSet(false, true)) {
                sendEvent(chatId, "done", "", "Agen lain masih berjalan.", "", 2, "ERROR");
                return;
            }
            Thread worker = new Thread(() -> execute(chatId, projectName, prompt, conversationId, mode), "agy-agent");
            worker.start();
        }
    }

    private void execute(String chatId, String projectName, String prompt, String conversationId, String mode) {
        String response = "";
        String error = "";
        String convId = conversationId == null ? "" : conversationId;
        String status = "ERROR";
        int exitCode = -1;
        Process process = null;
        File logFile = new File(getCacheDir(), "agy-stderr.log");
        try {
            String safeProject = projectName == null ? "utama" : projectName.replaceAll("[^A-Za-z0-9_-]", "_");
            if (safeProject.isEmpty()) safeProject = "utama";
            File workspace = new File(HOME, "proyek/" + safeProject);
            if (!workspace.exists() && !workspace.mkdirs()) {
                throw new IOException("Tidak bisa membuat folder proyek: " + workspace.getAbsolutePath());
            }

            String cli = AGY;
            if (!new File(cli).canExecute()) throw new IOException("Antigravity CLI belum terpasang. Buka Terminal dan jalankan pemasang.");

            if (logFile.exists()) logFile.delete();
            ProcessBuilder builder = new ProcessBuilder(PREFIX + "/bin/bash", cli,
                    "-p", prompt,
                    "--output-format", "stream-json",
                    "--print-timeout", "15m");
            if ("accept-edits".equals(mode)) {
                builder.command().add("--mode");
                builder.command().add("accept-edits");
            }
            if (convId.length() > 0) {
                builder.command().add("--conversation");
                builder.command().add(convId);
            }
            builder.directory(workspace);
            builder.redirectError(logFile);
            configureEnvironment(builder.environment());
            process = builder.start();
            activeProcess = process;

            StringBuilder streamed = new StringBuilder();
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    try {
                        JSONObject root = new JSONObject(line);
                        String event = root.optString("event", "");
                        if ("init".equals(event)) {
                            convId = root.optString("conversation_id", convId);
                            sendEvent(chatId, "status", "Antigravity siap. Memproses tugas…", "", convId, -1, "RUNNING");
                        } else if ("step_update".equals(event)) {
                            JSONObject step = root.optJSONObject("step_update");
                            if (step == null) continue;
                            String foundId = step.optString("conversation_id", "");
                            if (!foundId.isEmpty()) convId = foundId;
                            String delta = step.optString("text_delta", "");
                            if (!delta.isEmpty()) {
                                streamed.append(delta);
                                sendEvent(chatId, "delta", delta, "", convId, -1, "RUNNING");
                            } else if ("tool".equals(step.optString("step_type", ""))
                                    && "ACTIVE".equals(step.optString("state", ""))) {
                                String tool = step.optString("tool_name", "proses");
                                sendEvent(chatId, "status", "Menjalankan: " + tool, "", convId, -1, "RUNNING");
                            }
                        } else if ("result".equals(event)) {
                            JSONObject result = root.optJSONObject("result");
                            if (result != null) {
                                convId = result.optString("conversation_id", convId);
                                response = result.optString("response", "");
                                status = result.optString("status", "ERROR");
                                error = result.optString("error", "");
                            }
                        }
                    } catch (Exception ignored) {
                        // Lewati baris non-JSON agar satu event rusak tidak mematikan sesi.
                    }
                }
            }
            exitCode = process.waitFor();
            if (response.trim().isEmpty()) response = streamed.toString();
            String stderr = readTail(logFile, 7000);
            if ("SUCCESS".equals(status) && exitCode != 0) status = "ERROR";
            if (!"SUCCESS".equals(status) && error.trim().isEmpty()) error = stderr;
            if ("SUCCESS".equals(status) && response.trim().isEmpty()) {
                error = stderr.isEmpty() ? "CLI selesai tetapi tidak mengirim teks jawaban." : stderr;
                status = "ERROR";
            }
        } catch (Exception exception) {
            error = exception.getMessage() == null ? exception.toString() : exception.getMessage();
            status = "ERROR";
        } finally {
            activeProcess = null;
            running.set(false);
        }
        sendEvent(chatId, "done", response, error, convId, exitCode, status);
    }

    private void configureEnvironment(Map<String, String> env) {
        env.put("HOME", HOME);
        env.put("PREFIX", PREFIX);
        env.put("TMPDIR", PREFIX + "/tmp");
        env.put("TMP", PREFIX + "/tmp");
        env.put("TEMP", PREFIX + "/tmp");
        env.put("PATH", HOME + "/.local/bin:" + PREFIX + "/bin");
        env.put("LANG", "en_US.UTF-8");
        env.put("SSL_CERT_FILE", PREFIX + "/etc/tls/cert.pem");
        File preload = new File(PREFIX + "/lib/libtermux-exec.so");
        if (preload.isFile()) env.put("LD_PRELOAD", preload.getAbsolutePath());
        else env.remove("LD_PRELOAD");
    }

    private void stop() {
        Process process = activeProcess;
        if (process != null) process.destroy();
    }

    private synchronized void copySetupScriptIfNeeded() {
        final String marker = "# AGY_TERMUX_INSTALLER_VERSION=2";
        File destination = new File(HOME, "pasang-antigravity.sh");
        if (destination.isFile()) {
            try (BufferedReader existing = new BufferedReader(new InputStreamReader(
                    new FileInputStream(destination), StandardCharsets.UTF_8))) {
                existing.readLine();
                if (marker.equals(existing.readLine())) return;
            } catch (IOException ignored) { }
        }

        File temporary = new File(HOME, "pasang-antigravity.sh.new");
        try (InputStream input = getAssets().open("pasang-antigravity.sh");
             OutputStream output = new FileOutputStream(temporary)) {
            byte[] buffer = new byte[8192];
            int count;
            while ((count = input.read(buffer)) != -1) output.write(buffer, 0, count);
        } catch (IOException ignored) {
            temporary.delete();
            return;
        }

        if (destination.exists()) {
            File backup = new File(HOME, "pasang-antigravity.sh.previous");
            if (!backup.exists()) destination.renameTo(backup);
            else destination.delete();
        }
        if (!temporary.renameTo(destination)) {
            temporary.delete();
        }
    }

    private void sendEvent(String chatId, String kind, String text, String error,
                           String conversationId, int code, String status) {
        String script = "agyAgentEvent(" + JSONObject.quote(chatId == null ? "" : chatId) + ","
                + JSONObject.quote(kind) + ","
                + JSONObject.quote(text == null ? "" : text) + ","
                + JSONObject.quote(error == null ? "" : error) + ","
                + JSONObject.quote(conversationId == null ? "" : conversationId) + ","
                + code + "," + JSONObject.quote(status == null ? "ERROR" : status) + ")";
        runOnUiThread(() -> evaluate(script));
    }

    private void evaluate(String javascript) {
        if (web != null) web.evaluateJavascript(javascript, null);
    }

    private static String readAll(InputStream input) throws IOException {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        byte[] buffer = new byte[4096];
        int count;
        while ((count = input.read(buffer)) != -1) output.write(buffer, 0, count);
        return output.toString("UTF-8");
    }

    private static String readTail(File file, int maxBytes) {
        if (!file.isFile()) return "";
        try (FileInputStream input = new FileInputStream(file)) {
            long length = file.length();
            long skip = Math.max(0, length - maxBytes);
            while (skip > 0) {
                long count = input.skip(skip);
                if (count <= 0) break;
                skip -= count;
            }
            return readAll(input).trim();
        } catch (IOException ignored) {
            return "";
        }
    }
}
