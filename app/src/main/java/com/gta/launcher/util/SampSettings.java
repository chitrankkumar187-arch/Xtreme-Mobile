package com.gta.launcher.util;

import android.util.Log;

import java.io.File;
import java.io.IOException;
import java.io.RandomAccessFile;

public final class SampSettings {

    private static final String TAG = "SampSettings";

    private static final String SETTINGS_PATH =
            "/storage/emulated/0/GTA/SAMP/settings.ini";

    private SampSettings() {
    }

    public static boolean setNickname(String nickname) {

        File file = new File(SETTINGS_PATH);

        if (!file.exists()) {
            Log.e(TAG, "settings.ini not found: " + SETTINGS_PATH);
            return false;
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
