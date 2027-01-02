package com.gta.launcher.util;

import android.content.Context;
import android.util.Log;

import java.io.File;
import java.io.IOException;
import java.io.RandomAccessFile;

public final class SampSettings {

    private static final String TAG = "SampSettings";

    private static String settingsPath(Context context) {
        return new File(CacheManager.activeGtaDir(context),
                "SAMP/settings.ini").getAbsolutePath();
    }

    private static final String TEMPLATE =
            "[client]\n"
            + "name = Player\n"
            + "host = 91.206.169.39\n"
            + "port = 7819\n"
            + "version = 0.3.7\n"
            + "autologin = 0\n"
            + "server = 0\n"
            + "debug = 0\n"
            + "headmove = 0\n"
            + "dl = 1\n"
            + "timestamp = 0\n"
            + "\n[gui]\n"
            + "hparmourtext = 0\n"
            + "damageinformer = 1\n"
            + "text3dinveh = 1\n"
            + "Font = arial_bold.ttf\n"
            + "FontSize = 30.000000\n"
            + "FontOutline = 2\n"
            + "fps = 144\n"
            + "ChatFontSize = 35\n"
            + "MaxMessages = 8\n"
            + "androidKeyboard = 0\n"
            + "outfit = 1\n"
            + "cutout = 0\n";

    private SampSettings() {
    }

    public static boolean setNickname(Context context, String nickname) {

        File file = new File(settingsPath(context));

        if (!file.exists()) {
            try {
                File parent = file.getParentFile();
                if (parent != null && !parent.exists()) parent.mkdirs();
                java.io.FileOutputStream fos =
                        new java.io.FileOutputStream(file);
                fos.write(TEMPLATE.getBytes());
                fos.close();
            } catch (IOException e) {
                Log.e(TAG, "Could not create settings.ini", e);
                return false;
            }
        }

        try {

            RandomAccessFile raf =
                    new RandomAccessFile(file, "rw");

            byte[] data = new byte[(int) raf.length()];
            raf.readFully(data);
            raf.close();

            String content = new String(data);

            String[] lines = content.split("\\r?\\n", -1);

            boolean inClientSection = false;
            boolean replaced = false;

            for (int i = 0; i < lines.length; i++) {

                String trimmed = lines[i].trim();

                if (trimmed.startsWith("[") &&
                        trimmed.endsWith("]")) {

                    inClientSection =
                            trimmed.equalsIgnoreCase("[client]");
                }

                if (inClientSection &&
                        trimmed.toLowerCase().startsWith("name")) {

                    int equalIndex = lines[i].indexOf('=');

                    if (equalIndex >= 0) {

                        String prefix =
                                lines[i].substring(0, equalIndex + 1);

                        lines[i] =
                                prefix + " " + nickname;

                        replaced = true;
                        break;
                    }
                }
            }

            if (!replaced) {

                Log.e(TAG,
                        "[client] name entry not found");

                return false;
            }

            String updated =
                    String.join("\n", lines);

            RandomAccessFile out =
                    new RandomAccessFile(file, "rw");

            out.setLength(0);
            out.write(updated.getBytes());
            out.close();

            Log.d(TAG,
                    "Nickname saved: " + nickname);

            return true;

        } catch (IOException e) {

            Log.e(TAG,
                    "Failed writing settings.ini",
                    e);

            return false;
        }
    }
}
