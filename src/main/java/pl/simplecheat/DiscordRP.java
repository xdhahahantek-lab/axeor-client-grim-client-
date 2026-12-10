package pl.simplecheat;

import club.minnced.discord.rpc.DiscordEventHandlers;
import club.minnced.discord.rpc.DiscordRPC;
import club.minnced.discord.rpc.DiscordRichPresence;

public class DiscordRP {

    private boolean running = true;
    private long created = 0;

    public void start() {
        this.created = System.currentTimeMillis();
        DiscordRPC lib = DiscordRPC.INSTANCE;
        String applicationId = "TWOJE_APPLICATION_ID"; // Wklej tutaj swoje ID z Discord Developer Portal
        String steamId = "";

        DiscordEventHandlers handlers = new DiscordEventHandlers();
        lib.Discord_Initialize(applicationId, handlers, true, steamId);

        Thread rpcThread = new Thread(() -> {
            while (running && !Thread.currentThread().isInterrupted()) {
                lib.Discord_RunCallbacks();
                try {
                    Thread.sleep(2000);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
        }, "Discord-RPC-Callback");
        rpcThread.setDaemon(true);
        rpcThread.start();
    }

    public void shutdown() {
        running = false;
        DiscordRPC.INSTANCE.Discord_Shutdown();
    }

    public void update(String details, String state) {
        DiscordRichPresence presence = new DiscordRichPresence();
        presence.startTimestamp = created / 1000L;
        presence.details = details;
        presence.state = state;
        presence.largeImageKey = "logo"; // Nazwa obrazka wgranego w Rich Presence -> Art Assets
        presence.largeImageText = "Axeor Client";

        DiscordRPC.INSTANCE.Discord_UpdatePresence(presence);
    }
}
