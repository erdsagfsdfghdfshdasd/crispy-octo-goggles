package com.balancehud;

import javax.net.ssl.SSLSocket;
import javax.net.ssl.SSLSocketFactory;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.Random;

/** Read-only anonymous Twitch chat connection (no login or token needed). */
public final class TwitchClient {
    public static volatile String status = "Disconnected";
    private static volatile boolean run = false;
    private static volatile Socket socket;
    private static volatile Thread thread;

    private TwitchClient() {}

    public static boolean isRunning() {
        return run;
    }

    public static synchronized void connect(String channel) {
        disconnect();
        final String ch = channel.trim().toLowerCase().replace("#", "");
        if (ch.isEmpty()) return;
        run = true;
        status = "Connecting to #" + ch + "...";
        thread = new Thread(() -> loop(ch), "BalanceHud-Twitch");
        thread.setDaemon(true);
        thread.start();
    }

    public static synchronized void disconnect() {
        run = false;
        try {
            Socket s = socket;
            if (s != null) s.close();
        } catch (Exception ignored) {
        }
        status = "Disconnected";
    }

    private static void send(OutputStream out, String line) throws Exception {
        out.write((line + "\r\n").getBytes(StandardCharsets.UTF_8));
        out.flush();
    }

    private static void loop(String ch) {
        while (run) {
            try (SSLSocket s = (SSLSocket) SSLSocketFactory.getDefault().createSocket("irc.chat.twitch.tv", 6697)) {
                socket = s;
                OutputStream out = s.getOutputStream();
                BufferedReader in = new BufferedReader(new InputStreamReader(s.getInputStream(), StandardCharsets.UTF_8));
                send(out, "PASS SCHMOOPIIE");
                send(out, "NICK justinfan" + (10000 + new Random().nextInt(80000)));
                send(out, "JOIN #" + ch);
                status = "Connected to #" + ch;
                String line;
                while (run && (line = in.readLine()) != null) {
                    if (line.startsWith("PING")) {
                        send(out, "PONG" + line.substring(4));
                        continue;
                    }
                    int pm = line.indexOf(" PRIVMSG #");
                    if (pm > 0 && line.startsWith(":")) {
                        int bang = line.indexOf('!');
                        String user = bang > 1 ? line.substring(1, bang) : "?";
                        int colon = line.indexOf(" :", pm);
                        if (colon > 0) Giveaway.onTwitch(user, line.substring(colon + 2));
                    }
                }
            } catch (Exception e) {
                if (run) status = "Error: " + e.getClass().getSimpleName();
            }
            if (!run) break;
            status = "Reconnecting...";
            try {
                Thread.sleep(5000);
            } catch (InterruptedException ignored) {
                break;
            }
        }
        status = "Disconnected";
    }
}
