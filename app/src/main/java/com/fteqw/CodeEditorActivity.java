package com.fteqw;

import android.app.Activity;
import android.app.AlertDialog;
import android.os.Bundle;
import android.graphics.Color;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.Executors;
import java.util.concurrent.ExecutorService;

public class CodeEditorActivity extends Activity {
    private File projectRoot;
    private File toolchainRoot;
    private File selectedFile;
    private TextView fileLabel;
    private TextView statusView;
    private TextView buildLogView;
    private EditText editor;
    private Button buildButton;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    private static final int BG = Color.rgb(12, 15, 21);
    private static final int PANEL = Color.rgb(29, 35, 45);
    private static final int ACCENT = Color.rgb(224, 120, 79);

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        File external = getExternalFilesDir(null);
        if (external == null) external = getFilesDir();
        projectRoot = new File(external, "code_q");
        toolchainRoot = new File(getFilesDir(), "clang-ndk");
        buildUi();
        openInitialFile();
        refreshStatus();
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private LinearLayout.LayoutParams rowParams() {
        return new LinearLayout.LayoutParams(0, dp(46), 1);
    }

    private Button button(String label) {
        Button b = new Button(this);
        b.setText(label);
        b.setAllCaps(false);
        b.setTextSize(12);
        b.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        b.setTextColor(Color.WHITE);
        b.setBackgroundColor(PANEL);
        return b;
    }

    private void buildUi() {
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(10), dp(10), dp(10), dp(10));
        page.setBackgroundColor(BG);

        TextView heading = new TextView(this);
        heading.setText("QUAKE SOURCE EDITOR");
        heading.setTextColor(ACCENT);
        heading.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        heading.setTextSize(17);
        heading.setPadding(dp(5), dp(5), dp(5), dp(8));
        page.addView(heading);

        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        actions.setGravity(Gravity.CENTER_VERTICAL);
        Button open = button("FILES");
        Button save = button("SAVE");
        buildButton = button("BUILD");
        actions.addView(open, rowParams());
        LinearLayout.LayoutParams middle = rowParams();
        middle.leftMargin = dp(5);
        actions.addView(save, middle);
        LinearLayout.LayoutParams right = rowParams();
        right.leftMargin = dp(5);
        actions.addView(buildButton, right);
        page.addView(actions);

        open.setOnClickListener(v -> showFiles());
        save.setOnClickListener(v -> saveFile());
        buildButton.setOnClickListener(v -> startBuild());

        fileLabel = new TextView(this);
        fileLabel.setTextColor(Color.LTGRAY);
        fileLabel.setTextSize(11);
        fileLabel.setPadding(dp(4), dp(9), dp(4), dp(6));
        page.addView(fileLabel);

        editor = new EditText(this);
        editor.setGravity(Gravity.TOP | Gravity.LEFT);
        editor.setTextColor(Color.rgb(225, 230, 238));
        editor.setHintTextColor(Color.GRAY);
        editor.setHint("Choose a source file from FILES");
        editor.setTextSize(12);
        editor.setTypeface(Typeface.MONOSPACE);
        editor.setSingleLine(false);
        editor.setHorizontallyScrolling(true);
        editor.setInputType( editor.getInputType()
                | android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE
                | android.text.InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        editor.setPadding(dp(10), dp(10), dp(10), dp(10));
        editor.setBackgroundColor(Color.rgb(19, 24, 32));
        page.addView(editor, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1));

        statusView = new TextView(this);
        statusView.setTextColor(Color.rgb(166, 176, 190));
        statusView.setTextSize(10);
        statusView.setPadding(dp(4), dp(6), dp(4), dp(3));
        page.addView(statusView);

        ScrollView logScroll = new ScrollView(this);
        logScroll.setBackgroundColor(Color.rgb(7, 10, 14));
        buildLogView = new TextView(this);
        buildLogView.setTextColor(Color.rgb(190, 205, 190));
        buildLogView.setTextSize(10);
        buildLogView.setTypeface(Typeface.MONOSPACE);
        buildLogView.setPadding(dp(8), dp(7), dp(8), dp(7));
        buildLogView.setText("Build output appears here.");
        logScroll.addView(buildLogView);
        page.addView(logScroll, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(118)));

        setContentView(page);
    }

    private void refreshStatus() {
        File clang = new File(toolchainRoot, "usr/bin/clang");
        File clangAlt = new File(toolchainRoot, "bin/clang");
        boolean imported = clang.isFile() || clangAlt.isFile();
        statusView.setText("Workspace: " + projectRoot.getAbsolutePath()
                + "\nClang NDK: " + (imported ? "imported" : "not imported"));
    }

    private void openInitialFile() {
        if (!projectRoot.isDirectory()) return;
        String[] preferred = {
                "engine/client/cl_input.c",
                "engine/client/cl_main.c",
                "quakec/basemod/weapons.qc"
        };
        for (String path : preferred) {
            File candidate = new File(projectRoot, path);
            if (candidate.isFile()) {
                loadFile(candidate);
                return;
            }
        }
        List<File> all = collectSourceFiles();
        if (!all.isEmpty()) loadFile(all.get(0));
    }

    private boolean isSource(File file) {
        String n = file.getName().toLowerCase(Locale.ROOT);
        return n.endsWith(".c") || n.endsWith(".h") || n.endsWith(".cpp")
                || n.endsWith(".cc") || n.endsWith(".cxx") || n.endsWith(".qc")
                || n.endsWith(".src") || n.endsWith(".asm") || n.endsWith(".s")
                || n.endsWith(".inc") || n.equals("cmakelists.txt");
    }

    private void collect(File dir, List<File> out) {
        File[] files = dir.listFiles();
        if (files == null) return;
        java.util.Arrays.sort(files, (a, b) -> a.getName().compareToIgnoreCase(b.getName()));
        for (File f : files) {
            if (f.isDirectory()) {
                String name = f.getName();
                if (!name.equals(".git") && !name.equals("build") && !name.equals("build-android")
                        && !name.equals("CMakeFiles")) collect(f, out);
            } else if (isSource(f)) {
                out.add(f);
            }
        }
    }

    private List<File> collectSourceFiles() {
        List<File> files = new ArrayList<>();
        collect(projectRoot, files);
        return files;
    }

    private void showFiles() {
        List<File> files = collectSourceFiles();
        if (files.isEmpty()) {
            Toast.makeText(this, "The code_q source folder is empty.", Toast.LENGTH_LONG).show();
            return;
        }
        final List<File> shown = files;
        List<String> labels = new ArrayList<>();
        for (File f : files) {
            String rel = projectRoot.toURI().relativize(f.toURI()).getPath();
            labels.add(rel);
        }
        new AlertDialog.Builder(this)
                .setTitle("Open source file (" + files.size() + ")")
                .setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, labels),
                        (dialog, which) -> loadFile(shown.get(which)))
                .setNegativeButton("Close", null)
                .show();
    }

    private void loadFile(File file) {
        if (selectedFile != null) saveFile();
        try (InputStream input = new FileInputStream(file);
             java.io.ByteArrayOutputStream output = new java.io.ByteArrayOutputStream()) {
            byte[] buffer = new byte[8192];
            int n;
            while ((n = input.read(buffer)) >= 0) output.write(buffer, 0, n);
            editor.setText(new String(output.toByteArray(), "UTF-8"));
            selectedFile = file;
            fileLabel.setText(projectRoot.toURI().relativize(file.toURI()).getPath());
            editor.setSelection(0);
        } catch (Exception e) {
            Toast.makeText(this, "Open failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private void saveFile() {
        if (selectedFile == null) return;
        File temp = new File(selectedFile.getParentFile(), selectedFile.getName() + ".tmp");
        try (FileOutputStream output = new FileOutputStream(temp)) {
            output.write(editor.getText().toString().getBytes("UTF-8"));
            output.getFD().sync();
        } catch (Exception e) {
            temp.delete();
            Toast.makeText(this, "Save failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
            return;
        }
        if (selectedFile.exists() && !selectedFile.delete()) {
            temp.delete();
            Toast.makeText(this, "Cannot replace source file.", Toast.LENGTH_LONG).show();
            return;
        }
        if (!temp.renameTo(selectedFile)) {
            temp.delete();
            Toast.makeText(this, "Cannot finish saving source file.", Toast.LENGTH_LONG).show();
            return;
        }
        Toast.makeText(this, "Saved: " + selectedFile.getName(), Toast.LENGTH_SHORT).show();
    }

    private void appendLog(String line) {
        runOnUiThread(() -> {
            String existing = buildLogView.getText().toString();
            buildLogView.setText((existing + "\n" + line));
            if (buildLogView.length() > 12000) {
                buildLogView.setText(buildLogView.getText().subSequence(
                        buildLogView.length() - 10000, buildLogView.length()));
            }
        });
    }

    private boolean isQuakeCFile(File file) {
        if (file == null) return false;
        String name = file.getName().toLowerCase(Locale.ROOT);
        return name.endsWith(".qc") || name.endsWith(".src");
    }

    private void startBuild() {
        saveFile();
        if (projectRoot == null || !new File(projectRoot, "CMakeLists.txt").isFile()) {
            Toast.makeText(this, "code_q source project is missing.", Toast.LENGTH_LONG).show();
            return;
        }
        if (selectedFile == null) {
            Toast.makeText(this, "Choose a .qc, .src, .c or .cpp source file first.", Toast.LENGTH_LONG).show();
            return;
        }
        buildButton.setEnabled(false);
        buildLogView.setText("Starting build...");
        executor.execute(() -> {
            try {
                if (isQuakeCFile(selectedFile)) {
                    buildQuakeC();
                } else {
                    buildFullEngine();
                }
            } catch (Exception e) {
                appendLog("BUILD ERROR: " + e.getMessage());
            } finally {
                runOnUiThread(() -> buildButton.setEnabled(true));
            }
        });
    }

    private File extractFteqcc() throws Exception {
        File binDirectory = new File(getFilesDir(), "bin");
        if (!binDirectory.exists() && !binDirectory.mkdirs()) {
            throw new Exception("Cannot create private compiler folder.");
        }
        File compiler = new File(binDirectory, "fteqcc");
        if (!compiler.isFile() || compiler.length() == 0) {
            appendLog("Installing bundled ARMv7 FTEQCC compiler...");
            File temporary = new File(binDirectory, "fteqcc.tmp");
            try (InputStream input = getAssets().open("bin/armeabi-v7a/fteqcc");
                 FileOutputStream output = new FileOutputStream(temporary)) {
                byte[] buffer = new byte[64 * 1024];
                int count;
                while ((count = input.read(buffer)) != -1) output.write(buffer, 0, count);
                output.getFD().sync();
            } catch (Exception error) {
                temporary.delete();
                throw new Exception("The APK does not contain the ARMv7 FTEQCC compiler. Install the latest build.", error);
            }
            if (compiler.exists() && !compiler.delete()) {
                temporary.delete();
                throw new Exception("Cannot replace the old FTEQCC compiler.");
            }
            if (!temporary.renameTo(compiler)) {
                temporary.delete();
                throw new Exception("Cannot install FTEQCC compiler.");
            }
        }
        if (!compiler.canExecute() && !compiler.setExecutable(true, true)) {
            throw new Exception("Android refused execute permission for FTEQCC.");
        }
        return compiler;
    }

    private File findQuakeCSourceDefinition() {
        if (selectedFile == null) return null;
        String selectedName = selectedFile.getName().toLowerCase(Locale.ROOT);
        if (selectedName.endsWith(".src")) return selectedFile;

        String rootPath = projectRoot.getAbsolutePath();
        File directory = selectedFile.getParentFile();
        String[] definitions = {"progs.src", "csprogs.src", "ssqc.src", "menu.src"};
        while (directory != null && directory.getAbsolutePath().startsWith(rootPath)) {
            for (String definition : definitions) {
                File candidate = new File(directory, definition);
                if (candidate.isFile()) return candidate;
            }
            if (directory.equals(projectRoot)) break;
            directory = directory.getParentFile();
        }
        File defaultProject = new File(projectRoot, "quakec/basemod/progs.src");
        return defaultProject.isFile() ? defaultProject : null;
    }

    private void buildQuakeC() throws Exception {
        File sourceDefinition = findQuakeCSourceDefinition();
        if (sourceDefinition == null) {
            throw new Exception("No progs.src/csprogs.src manifest was found above the selected QuakeC file.");
        }
        File compiler = extractFteqcc();
        File outputDirectory = new File(projectRoot,
                "build-output/" + sourceDefinition.getParentFile().getName());
        if (!outputDirectory.exists() && !outputDirectory.mkdirs()) {
            throw new Exception("Cannot create QuakeC output folder.");
        }

        String manifestName = sourceDefinition.getName().toLowerCase(Locale.ROOT);
        String outputName = manifestName.equals("csprogs.src") ? "csprogs.dat"
                : manifestName.equals("menu.src") ? "menu.dat" : "progs.dat";
        File compiled = new File(outputDirectory, outputName);
        List<String> command = new ArrayList<>();
        command.add(compiler.getAbsolutePath());
        command.add("-srcfile");
        command.add(sourceDefinition.getName());
        command.add("-o");
        command.add(compiled.getAbsolutePath());

        appendLog("QuakeC source: " + projectRoot.toURI().relativize(sourceDefinition.toURI()).getPath());
        appendLog("Compiler: ARMv7 FTEQCC");
        runCommandAt(command, toolchainRoot, "Compile QuakeC", sourceDefinition.getParentFile());
        if (!compiled.isFile() || compiled.length() == 0) {
            throw new Exception("FTEQCC returned success but did not create " + outputName);
        }

        String sourcePath = sourceDefinition.getAbsolutePath().replace(File.separatorChar, '/');
        if (sourcePath.contains("/quakec/basemod/") && outputName.equals("progs.dat")) {
            File external = getExternalFilesDir(null);
            if (external == null) external = getFilesDir();
            File id1 = new File(external, "id1");
            if (!id1.exists() && !id1.mkdirs()) throw new Exception("Cannot create the game id1 folder.");
            File liveProgs = new File(id1, "progs.dat");
            copyFile(compiled, liveProgs);
            appendLog("GAME DATA UPDATED: " + liveProgs.getAbsolutePath());
            appendLog("The edited QuakeC gameplay code will be used the next time Quake starts.");
        } else {
            appendLog("COMPILE SUCCESS: " + compiled.getAbsolutePath());
            appendLog("This source target was compiled in code_q; it was not copied into the base id1 game folder.");
        }
    }

    private File findNamed(File root, String name) {
        if (root == null || !root.isDirectory()) return null;
        File[] entries = root.listFiles();
        if (entries == null) return null;
        for (File f : entries) {
            if (f.isFile() && f.getName().equals(name)) return f;
            if (f.isDirectory()) {
                File found = findNamed(f, name);
                if (found != null) return found;
            }
        }
        return null;
    }

    private void makeExecutable(File file) {
        if (file != null && file.isFile() && !file.canExecute()) file.setExecutable(true, true);
    }

    private void buildFullEngine() throws Exception {
        File cmake = findNamed(toolchainRoot, "cmake");
        File clang = findNamed(toolchainRoot, "clang");
        File clangxx = findNamed(toolchainRoot, "clang++");
        File androidToolchain = findNamed(toolchainRoot, "android.toolchain.cmake");

        if (clang == null || clangxx == null) {
            appendLog("Clang NDK not imported. Use IMPORT CLANG NDK on the launcher.");
            return;
        }
        makeExecutable(clang);
        makeExecutable(clangxx);
        if (cmake == null || androidToolchain == null) {
            appendLog("Full engine build needs executable CMake and android.toolchain.cmake.");
            appendLog("Trying a single-file Clang build check for the selected C/C++ source instead.");
            compileSelectedSource(clang, clangxx);
            return;
        }
        makeExecutable(cmake);
        File buildDir = new File(projectRoot, "build-android-armv7");
        if (!buildDir.exists() && !buildDir.mkdirs()) throw new Exception("Cannot create build folder");

        List<String> configure = new ArrayList<>();
        configure.add(cmake.getAbsolutePath());
        configure.add("-S"); configure.add(projectRoot.getAbsolutePath());
        configure.add("-B"); configure.add(buildDir.getAbsolutePath());
        configure.add("-DCMAKE_TOOLCHAIN_FILE=" + androidToolchain.getAbsolutePath());
        configure.add("-DANDROID_ABI=armeabi-v7a");
        configure.add("-DANDROID_PLATFORM=android-23");
        configure.add("-DFTE_ENGINE_FTEDROID=ON");
        configure.add("-DFTE_TOOL_QCC=OFF");
        configure.add("-DFTE_TOOL_QCCGUI=OFF");
        runCommand(configure, toolchainRoot, "CMake configure");

        List<String> build = new ArrayList<>();
        build.add(cmake.getAbsolutePath());
        build.add("--build"); build.add(buildDir.getAbsolutePath());
        build.add("--target"); build.add("ftedroid");
        build.add("--parallel"); build.add("2");
        runCommand(build, toolchainRoot, "Build ftedroid");

        File library = findNamed(buildDir, "libftedroid.so");
        if (library == null) throw new Exception("Build finished but libftedroid.so was not found.");
        File outputDir = new File(getFilesDir(), "compiled_engine");
        if (!outputDir.exists() && !outputDir.mkdirs()) throw new Exception("Cannot create compiled engine folder");
        File output = new File(outputDir, "libftedroid.so");
        copyFile(library, output);
        appendLog("SUCCESS: custom engine saved to " + output.getAbsolutePath());
        appendLog("Restart Quake to load the rebuilt engine.");
    }

    private void compileSelectedSource(File clang, File clangxx) throws Exception {
        if (selectedFile == null) throw new Exception("Choose a C or C++ source file first.");
        String name = selectedFile.getName().toLowerCase(Locale.ROOT);
        boolean cpp = name.endsWith(".cpp") || name.endsWith(".cc") || name.endsWith(".cxx");
        if (!cpp && !name.endsWith(".c")) {
            if (name.endsWith(".qc")) throw new Exception("QuakeC gameplay scripts need FTEQCC; this is not a C/C++ translation unit.");
            throw new Exception("Select a .c, .cpp, .cc or .cxx file for a Clang object build.");
        }
        File compiler = cpp ? clangxx : clang;
        File objectDir = new File(projectRoot, "build-objects");
        if (!objectDir.exists() && !objectDir.mkdirs()) throw new Exception("Cannot create object output folder.");
        String relative = projectRoot.toURI().relativize(selectedFile.toURI()).getPath().replace('/', '_');
        File output = new File(objectDir, relative + ".o");
        List<String> command = new ArrayList<>();
        command.add(compiler.getAbsolutePath());
        command.add("-target"); command.add("armv7a-linux-androideabi23");
        File sysroot = new File(toolchainRoot, "usr/arm-linux-androideabi");
        if (sysroot.isDirectory()) command.add("--sysroot=" + sysroot.getAbsolutePath());
        command.add("-DANDROID=1");
        command.add("-fPIC");
        command.add("-c");
        File engineRoot = new File(projectRoot, "engine");
        addIncludeDirectories(engineRoot, command);
        command.add("-I"); command.add(projectRoot.getAbsolutePath());
        command.add(selectedFile.getAbsolutePath());
        command.add("-o"); command.add(output.getAbsolutePath());
        runCommand(command, toolchainRoot, "Compile selected source file");
        appendLog("OBJECT SUCCESS: " + output.getAbsolutePath());
        appendLog("This .o validates one translation unit; it is not a rebuilt Quake engine APK/library.");
    }

    private void addIncludeDirectories(File directory, List<String> command) {
        if (directory == null || !directory.isDirectory()) return;
        command.add("-I"); command.add(directory.getAbsolutePath());
        File[] children = directory.listFiles();
        if (children == null) return;
        for (File child : children) if (child.isDirectory()) addIncludeDirectories(child, command);
    }

    private void runCommand(List<String> command, File toolchain, String label) throws Exception {
        runCommandAt(command, toolchain, label, projectRoot);
    }

    private void runCommandAt(List<String> command, File toolchain, String label, File workingDirectory) throws Exception {
        appendLog("== " + label + " ==");
        StringBuilder cmd = new StringBuilder();
        for (String part : command) cmd.append(part).append(' ');
        appendLog(cmd.toString());

        ProcessBuilder builder = new ProcessBuilder(command);
        builder.directory(workingDirectory != null ? workingDirectory : projectRoot);
        String oldPath = builder.environment().get("PATH");
        File bin = new File(toolchain, "usr/bin");
        builder.environment().put("PATH", bin.getAbsolutePath() + File.pathSeparator
                + new File(toolchain, "bin").getAbsolutePath() + File.pathSeparator + oldPath);
        builder.environment().put("LD_LIBRARY_PATH", new File(toolchain, "usr/lib").getAbsolutePath()
                + File.pathSeparator + new File(toolchain, "lib").getAbsolutePath());
        builder.redirectErrorStream(true);
        Process process = builder.start();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()))) {
            String line;
            while ((line = reader.readLine()) != null) appendLog(line);
        }
        int result = process.waitFor();
        if (result != 0) throw new Exception(label + " failed with exit code " + result);
    }

    private void copyFile(File source, File destination) throws Exception {
        File temp = new File(destination.getParentFile(), destination.getName() + ".tmp");
        try (InputStream in = new FileInputStream(source);
             FileOutputStream out = new FileOutputStream(temp)) {
            byte[] buffer = new byte[64 * 1024];
            int n;
            while ((n = in.read(buffer)) >= 0) out.write(buffer, 0, n);
            out.getFD().sync();
        }
        if (destination.exists() && !destination.delete()) throw new Exception("Cannot replace old engine library");
        if (!temp.renameTo(destination)) throw new Exception("Cannot save new engine library");
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        executor.shutdownNow();
    }
}
