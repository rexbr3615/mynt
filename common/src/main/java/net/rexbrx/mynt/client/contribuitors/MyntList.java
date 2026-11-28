package net.rexbrx.mynt.client.contribuitors;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

public class MyntList {
    private static Set<String> names = null;

    public static boolean has(String playerName) {
        if (names == null) load();
        return names.contains(playerName.toLowerCase(Locale.ROOT));
    }

    public static synchronized void load() {
        Set<String> set = new HashSet<>();
        try (InputStream in = MyntList.class.getResourceAsStream("/mynt.txt")) {
            if (in != null) {
                try (BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
                    String line;
                    while ((line = r.readLine()) != null) {
                        line = line.trim();
                        if (line.isEmpty() || line.startsWith("#")) continue;
                        set.add(line.toLowerCase(Locale.ROOT));
                    }
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        names = set;
    }
}
