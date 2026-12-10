package pl.simplecheat;

import com.jagrosh.discordipc.IPCClient;
import com.jagrosh.discordipc.IPCListener;
import com.jagrosh.discordipc.entities.RichPresence;
import java.time.OffsetDateTime;

public class DiscordRP {

    private IPCClient client;
    private OffsetDateTime startTime;
    private boolean connected = false;

    public void start() {
        this.startTime = OffsetDateTime.now();
        this.client = new IPCClient(1580648494786683081L);
        this.client.setListener(new IPCListener() {
            @Override
            public void onReady(IPCClient client) {
                connected = true;
                update("W menu głównym", "Axeor Client");
            }
        });

        new Thread(() -> {
            try {
                client.connect();
            } catch (Exception ignored) {
            }
        }, "Discord-IPC-Thread").start();
    }

    public void shutdown() {
        if (connected && client != null) {
            try {
                client.close();
            } catch (Exception ignored) {
            }
        }
    }

    public void update(String details, String state) {
        if (!connected || client == null) return;

        RichPresence.Builder builder = new RichPresence.Builder();
        builder.setDetails(details)
               .setState(state)
               .setStartTimestamp(startTime)
               .setLargeImage("logo", "Axeor Client");

        client.sendRichPresence(builder.build());
    }
}
