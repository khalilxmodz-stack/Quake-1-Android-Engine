package com.fteqw;

import android.app.Activity;
import android.content.Intent;
import android.database.Cursor;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.provider.OpenableColumns;
import android.provider.DocumentsContract;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Locale;

public class QuakeLauncherActivity extends Activity {
    private static final int REQUEST_PAK_FILES = 4101;
    private static final int REQUEST_TOOLCHAIN_FOLDER = 4102;

    private File gameRoot;
    private File id1Directory;
    private TextView statusView;
    private Button runButton;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);

        File externalRoot = getExternalFilesDir(null);
        gameRoot = externalRoot != null ? externalRoot : getFilesDir();
        id1Directory = new File(gameRoot, "id1");
        if (!id1Directory.exists() && !id1Directory.mkdirs()) {
            Toast.makeText(this, "Could not create the game folder", Toast.LENGTH_LONG).show();
        }

        copyDefaultFile("fte.cfg", new File(gameRoot, "fte.cfg"));
        copyDefaultFile("default.fmf", new File(gameRoot, "default.fmf"));
        copyDefaultFile("configs/touch.cfg", new File(gameRoot, "touch.cfg"));
        copyTouchImages();

        buildScreen();
        refreshStatus();
        new Thread(this::installCodeProjectAssets, "quake-code-project-copy").start();
    }

    private void buildScreen() {
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(Color.rgb(12, 15, 21));

        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(24), dp(34), dp(24), dp(28));
        page.setGravity(Gravity.CENTER_HORIZONTAL);
        scroll.addView(page);

        TextView eyebrow = new TextView(this);
        eyebrow.setText("OPEN-SOURCE QUAKE ENGINE");
        eyebrow.setTextColor(Color.rgb(222, 112, 75));
        eyebrow.setTextSize(12);
        eyebrow.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        page.addView(eyebrow);

        TextView title = new TextView(this);
        title.setText("QUAKE 1");
        title.setTextColor(Color.WHITE);
        title.setTextSize(34);
        title.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        title.setGravity(Gravity.CENTER);
        title.setPadding(0, dp(10), 0, dp(4));
        page.addView(title);

        TextView subtitle = new TextView(this);
        subtitle.setText("Android ARM • OpenGL ES • Touch controls");
        subtitle.setTextColor(Color.rgb(166, 176, 190));
        subtitle.setTextSize(13);
        subtitle.setGravity(Gravity.CENTER);
        subtitle.setPadding(0, 0, 0, dp(26));
        page.addView(subtitle);

        TextView section = new TextView(this);
        section.setText("GAME DATA");
        section.setTextColor(Color.rgb(222, 112, 75));
        section.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        section.setTextSize(12);
        section.setPadding(0, 0, 0, dp(8));
        page.addView(section);

        statusView = new TextView(this);
        statusView.setTextColor(Color.rgb(220, 226, 235));
        statusView.setTextSize(14);
        statusView.setPadding(dp(16), dp(16), dp(16), dp(16));
        statusView.setBackground(panelBackground());
        page.addView(statusView, matchWidth());

        Button importButton = makeButton("Import Quake PAK files");
        importButton.setOnClickListener(v -> choosePakFiles());
        LinearLayout.LayoutParams importParams = matchWidth();
        importParams.topMargin = dp(18);
        page.addView(importButton, importParams);

        runButton = makeButton("Run Quake");
        runButton.setEnabled(false);
        runButton.setOnClickListener(v -> launchEngine());
        LinearLayout.LayoutParams runParams = matchWidth();
        runParams.topMargin = dp(10);
        page.addView(runButton, runParams);

        Button importToolchainButton = makeButton("Import Clang NDK");
        importToolchainButton.setOnClickListener(v -> chooseToolchainFolder());
        LinearLayout.LayoutParams toolchainParams = matchWidth();
        toolchainParams.topMargin = dp(10);
        page.addView(importToolchainButton, toolchainParams);

        Button editorButton = makeButton("Open Code Editor");
        editorButton.setOnClickListener(v -> openCodeEditor());
        LinearLayout.LayoutParams editorParams = matchWidth();
        editorParams.topMargin = dp(10);
        page.addView(editorButton, editorParams);

        TextView note = new TextView(this);
        note.setText("You must provide your own legally obtained Quake game data. The engine source is included separately; commercial PAK files are not bundled.");
        note.setTextColor(Color.rgb(142, 153, 169));
        note.setTextSize(12);
        note.setPadding(dp(4), dp(22), dp(4), 0);
        page.addView(note);

        setContentView(scroll);
    }

    private Button makeButton(String label) {
        Button button = new Button(this);
        button.setText(label);
        button.setAllCaps(false);
        button.setTextColor(Color.WHITE);
        button.setTextSize(15);
        button.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        button.setPadding(dp(12), dp(8), dp(12), dp(8));
        button.setBackground(panelBackground());
        return button;
    }

    private GradientDrawable panelBackground() {
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(Color.rgb(29, 35, 45));
        shape.setCornerRadius(dp(14));
        shape.setStroke(dp(1), Color.rgb(56, 66, 82));
        return shape;
    }

    private LinearLayout.LayoutParams matchWidth() {
        return new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private void choosePakFiles() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("*/*");
        intent.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
        startActivityForResult(intent, REQUEST_PAK_FILES);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQUEST_TOOLCHAIN_FOLDER) {
            if (resultCode == RESULT_OK && data != null && data.getData() != null) {
                Uri treeUri = data.getData();
                try {
                    getContentResolver().takePersistableUriPermission(treeUri,
                            data.getFlags() & (Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION));
                } catch (SecurityException ignored) { }
                Toast.makeText(this, "Importing Clang NDK...", Toast.LENGTH_SHORT).show();
                new Thread(() -> importToolchain(treeUri), "quake-toolchain-import").start();
            }
            return;
        }
        if (requestCode != REQUEST_PAK_FILES || resultCode != RESULT_OK || data == null) {
            return;
        }

        ArrayList<Uri> selected = new ArrayList<>();
        if (data.getClipData() != null) {
            for (int i = 0; i < data.getClipData().getItemCount(); i++) {
                selected.add(data.getClipData().getItemAt(i).getUri());
            }
        } else if (data.getData() != null) {
            selected.add(data.getData());
        }

        int copied = 0;
        for (Uri uri : selected) {
            try {
                String name = queryDisplayName(uri);
                if (name == null) {
                    continue;
                }
                String safeName = name.toLowerCase(Locale.ROOT);
                if (!safeName.matches("pak[0-9]+\\.pak")) {
                    continue;
                }
                copyUri(uri, new File(id1Directory, safeName));
                copied++;
            } catch (IOException error) {
                Toast.makeText(this, "Import failed: " + error.getMessage(), Toast.LENGTH_LONG).show();
            }
        }

        refreshStatus();
        Toast.makeText(this, copied + " PAK file(s) imported", Toast.LENGTH_SHORT).show();
    }

    private void chooseToolchainFolder() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
        startActivityForResult(intent, REQUEST_TOOLCHAIN_FOLDER);
    }

    private void openCodeEditor() {
        File sourceRoot = new File(gameRoot, "code_q");
        if (!new File(sourceRoot, "CMakeLists.txt").isFile()) {
            Toast.makeText(this, "Source files are still being copied. Open the editor again in a moment.", Toast.LENGTH_LONG).show();
            return;
        }
        startActivity(new Intent(this, CodeEditorActivity.class));
    }

    private void importToolchain(Uri treeUri) {
        File destination = new File(getFilesDir(), "clang-ndk");
        deleteRecursively(destination);
        if (!destination.mkdirs() && !destination.isDirectory()) {
            runOnUiThread(() -> Toast.makeText(this, "Cannot create toolchain folder", Toast.LENGTH_LONG).show());
            return;
        }
        try {
            String treeId = DocumentsContract.getTreeDocumentId(treeUri);
            copyDocumentChildren(treeUri, treeId, destination);
            File clang = findFile(destination, "clang");
            File clangxx = findFile(destination, "clang++");
            File properties = new File(destination, "toolchain.properties");
            if (clang != null) clang.setExecutable(true, true);
            if (clangxx != null) clangxx.setExecutable(true, true);
            boolean ready = clang != null && clangxx != null;
            final String message = ready
                    ? "Clang NDK imported successfully"
                    : "Folder copied, but clang/clang++ were not found. Select the extracted toolchain root.";
            runOnUiThread(() -> {
                Toast.makeText(this, message, Toast.LENGTH_LONG).show();
                refreshStatus();
            });
        } catch (Exception error) {
            runOnUiThread(() -> Toast.makeText(this, "Toolchain import failed: " + error.getMessage(), Toast.LENGTH_LONG).show());
        }
    }

    private void copyDocumentChildren(Uri treeUri, String parentDocumentId, File destination) throws IOException {
        Uri childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentDocumentId);
        String[] columns = {
                DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                DocumentsContract.Document.COLUMN_MIME_TYPE
        };
        try (Cursor cursor = getContentResolver().query(childrenUri, columns, null, null, null)) {
            if (cursor == null) throw new IOException("Cannot read selected folder");
            while (cursor.moveToNext()) {
                String documentId = cursor.getString(0);
                String name = cursor.getString(1);
                String mime = cursor.getString(2);
                if (name == null || name.equals(".") || name.equals("..") || name.contains("/") || name.contains("\\\\")) continue;
                File output = new File(destination, name);
                if (DocumentsContract.Document.MIME_TYPE_DIR.equals(mime)) {
                    if (!output.exists() && !output.mkdirs()) throw new IOException("Cannot create " + name);
                    copyDocumentChildren(treeUri, documentId, output);
                } else {
                    Uri documentUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, documentId);
                    try (InputStream input = getContentResolver().openInputStream(documentUri);
                         FileOutputStream stream = new FileOutputStream(output)) {
                        if (input == null) throw new IOException("Cannot open " + name);
                        byte[] buffer = new byte[64 * 1024];
                        int read;
                        while ((read = input.read(buffer)) != -1) stream.write(buffer, 0, read);
                        stream.getFD().sync();
                    }
                    String path = output.getAbsolutePath();
                    if (path.contains(File.separator + "bin" + File.separator)) output.setExecutable(true, true);
                }
            }
        }
    }

    private File findFile(File root, String name) {
        File[] children = root.listFiles();
        if (children == null) return null;
        for (File child : children) {
            if (child.isFile() && child.getName().equals(name)) return child;
            if (child.isDirectory()) {
                File found = findFile(child, name);
                if (found != null) return found;
            }
        }
        return null;
    }

    private void deleteRecursively(File file) {
        if (file == null || !file.exists()) return;
        if (file.isDirectory()) {
            File[] children = file.listFiles();
            if (children != null) for (File child : children) deleteRecursively(child);
        }
        file.delete();
    }

    private void installCodeProjectAssets() {
        File codeRoot = new File(gameRoot, "code_q");
        try {
            copyAssetFolder("code_q", codeRoot);
        } catch (IOException error) {
            android.util.Log.e("QuakeLauncher", "Source project copy failed", error);
        }
    }

    private void copyAssetFolder(String assetPath, File destination) throws IOException {
        String[] children = getAssets().list(assetPath);
        if (children == null || children.length == 0) return;
        if (!destination.exists() && !destination.mkdirs()) throw new IOException("Cannot create " + destination);
        for (String child : children) {
            String nextAsset = assetPath + "/" + child;
            File nextFile = new File(destination, child);
            String[] nested = getAssets().list(nextAsset);
            if (nested != null && nested.length > 0) {
                copyAssetFolder(nextAsset, nextFile);
            } else if (!nextFile.exists()) {
                try (InputStream input = getAssets().open(nextAsset);
                     FileOutputStream output = new FileOutputStream(nextFile)) {
                    byte[] buffer = new byte[16 * 1024];
                    int read;
                    while ((read = input.read(buffer)) != -1) output.write(buffer, 0, read);
                }
            }
        }
    }

    private String queryDisplayName(Uri uri) {
        try (Cursor cursor = getContentResolver().query(
                uri, new String[]{OpenableColumns.DISPLAY_NAME}, null, null, null)) {
            if (cursor != null && cursor.moveToFirst()) {
                int index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                if (index >= 0) {
                    return cursor.getString(index);
                }
            }
        }
        return null;
    }

    private void copyUri(Uri uri, File destination) throws IOException {
        File temporary = new File(destination.getParentFile(), destination.getName() + ".tmp");
        try (InputStream input = getContentResolver().openInputStream(uri);
             FileOutputStream output = new FileOutputStream(temporary)) {
            if (input == null) {
                throw new IOException("The selected file could not be opened");
            }
            byte[] buffer = new byte[64 * 1024];
            int read;
            while ((read = input.read(buffer)) != -1) {
                output.write(buffer, 0, read);
            }
            output.getFD().sync();
        } catch (IOException error) {
            temporary.delete();
            throw error;
        }

        if (temporary.length() == 0 || !temporary.renameTo(destination)) {
            temporary.delete();
            throw new IOException("Could not save " + destination.getName());
        }
    }

    private void copyDefaultFile(String assetName, File destination) {
        if (destination.exists()) {
            return;
        }
        try {
            File parent = destination.getParentFile();
            if (parent != null && !parent.exists() && !parent.mkdirs()) {
                return;
            }
            try (InputStream input = getAssets().open(assetName);
                 FileOutputStream output = new FileOutputStream(destination)) {
                byte[] buffer = new byte[8192];
                int read;
                while ((read = input.read(buffer)) != -1) {
                    output.write(buffer, 0, read);
                }
            }
        } catch (IOException ignored) {
            // The engine can still start with its built-in defaults.
        }
    }

    private void copyTouchImages() {
        String[] names;
        try {
            names = getAssets().list("res/drawable");
        } catch (IOException error) {
            return;
        }
        if (names == null) {
            return;
        }
        File drawable = new File(gameRoot, "res/drawable");
        if (!drawable.exists() && !drawable.mkdirs()) {
            return;
        }
        for (String name : names) {
            if (!name.toLowerCase(Locale.ROOT).endsWith(".tga")) {
                continue;
            }
            copyDefaultFile("res/drawable/" + name, new File(drawable, name));
        }
    }

    private void refreshStatus() {
        File pak0 = new File(id1Directory, "pak0.pak");
        File pak1 = new File(id1Directory, "pak1.pak");
        boolean ready = pak0.isFile() && pak0.length() > 0;

        if (statusView != null) {
            String text = ready
                    ? "pak0.pak: ready (" + readableSize(pak0.length()) + ")\n"
                    : "pak0.pak: missing\n";
            text += pak1.isFile()
                    ? "pak1.pak: ready (" + readableSize(pak1.length()) + ")"
                    : "pak1.pak: optional";
            File importedClang = new File(getFilesDir(), "clang-ndk/usr/bin/clang");
            File fallbackClang = new File(getFilesDir(), "clang-ndk/bin/clang");
            text += "\\nClang NDK: " + ((importedClang.isFile() || fallbackClang.isFile()) ? "imported" : "not imported");
            statusView.setText(text);
        }
        if (runButton != null) {
            runButton.setEnabled(ready);
            runButton.setAlpha(ready ? 1.0f : 0.45f);
        }
    }

    private String readableSize(long bytes) {
        return String.format(Locale.US, "%.1f MB", bytes / (1024.0 * 1024.0));
    }

    private void launchEngine() {
        if (!new File(id1Directory, "pak0.pak").isFile()) {
            refreshStatus();
            Toast.makeText(this, "Import pak0.pak first", Toast.LENGTH_LONG).show();
            return;
        }
        startActivity(new Intent(this, FTENativeActivity.class));
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshStatus();
    }
}
