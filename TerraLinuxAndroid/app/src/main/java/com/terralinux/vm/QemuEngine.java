package com.terralinux.vm;

import android.content.Context;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

public class QemuEngine {
    private final Context context;
    private Process qemuProcess;

    public QemuEngine(Context context) {
        this.context = context;
    }

    private void copyAssetFolder(String assetPath, File destDir) throws Exception {
        String[] entries = context.getAssets().list(assetPath);
        if (entries == null || entries.length == 0) {
            if (!destDir.exists()) {
                try (InputStream in = context.getAssets().open(assetPath);
                     FileOutputStream out = new FileOutputStream(destDir)) {
                    byte[] buf = new byte[8192];
                    int len;
                    while ((len = in.read(buf)) > 0) {
                        out.write(buf, 0, len);
                    }
                }
            }
        } else {
            if (!destDir.exists()) {
                destDir.mkdirs();
            }
            for (String entry : entries) {
                copyAssetFolder(assetPath + "/" + entry, new File(destDir, entry));
            }
        }
    }

    public File prepareBiosFiles() throws Exception {
        File biosDir = new File(context.getFilesDir(), "qemu_bios");
        copyAssetFolder("qemu", biosDir);
        return biosDir;
    }

    public Process startVm(String isoPath, int ramMb) throws Exception {
        String nativeDir = context.getApplicationInfo().nativeLibraryDir;
        String qemuBin = nativeDir + "/libqemu-system-i386.so";
        File biosDir = prepareBiosFiles();

        List<String> cmd = new ArrayList<>();
        cmd.add(qemuBin);
        cmd.add("-L");
        cmd.add(biosDir.getAbsolutePath());
        cmd.add("-M");
        cmd.add("pc");
        cmd.add("-cpu");
        cmd.add("qemu32");
        cmd.add("-m");
        cmd.add(String.valueOf(ramMb));
        cmd.add("-smp");
        cmd.add("2");
        cmd.add("-vga");
        cmd.add("std");
        cmd.add("-vnc");
        cmd.add("127.0.0.1:0");

        if (isoPath != null && !isoPath.isEmpty()) {
            cmd.add("-cdrom");
            cmd.add(isoPath);
            cmd.add("-boot");
            cmd.add("d");
        }

        ProcessBuilder pb = new ProcessBuilder(cmd);
        pb.environment().put("LD_LIBRARY_PATH", nativeDir);
        pb.environment().put("LD_PRELOAD", nativeDir + "/libandroid_shim.so");
        pb.environment().put("TMPDIR", context.getCacheDir().getAbsolutePath());
        pb.redirectErrorStream(true);

        qemuProcess = pb.start();
        return qemuProcess;
    }

    public void stopVm() {
        if (qemuProcess != null) {
            qemuProcess.destroy();
            qemuProcess = null;
        }
    }
}
