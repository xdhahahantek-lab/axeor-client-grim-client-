package pl.simplecheat;

import com.google.gson.JsonObject;
import java.io.RandomAccessFile;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;

public class DiscordRP {

    private static final String APP_ID = "1580648494786683081";
    private RandomAccessFile pipe;
    private long startTimestamp;
    private boolean connected = false;

    public void start() {
        this.startTimestamp = System.currentTimeMillis() / 1000L;
        new Thread(() -> {
            for (int i = 0; i < 10; i++) {
                try {
                    pipe = new RandomAccessFile("\\\\.\\pipe\\discord-ipc-" + i, "rw");
                    JsonObject handshake = new JsonObject();
                    handshake.addProperty("v", 1);
                    handshake.addProperty("client_id", APP_ID);
                    sendPacket(0, handshake.toString());
                    readPacket();
                    connected = true;
                    update("W menu głównym", "Axeor Client");
                    break;
                } catch (Exception ignored) {
                }
            }
        }, "Discord-IPC").start();
    }

    public void update(String details, String state) {
        if (!connected || pipe == null) return;
        try {
            JsonObject assets = new JsonObject();
            assets.addProperty("large_image", "logo");
            assets.addProperty("large_text", "Axeor Client");

            JsonObject timestamps = new JsonObject();
            timestamps.addProperty("start", startTimestamp);

            JsonObject activity = new JsonObject();
            activity.addProperty("details", details);
            activity.addProperty("state", state);
            activity.add("assets", assets);
            activity.add("timestamps", timestamps);

            JsonObject args = new JsonObject();
            args.addProperty("pid", ProcessHandle.current().pid());
            args.add("activity", activity);

            JsonObject payload = new JsonObject();
            payload.addProperty("cmd", "SET_ACTIVITY");
            payload.add("args", args);
            payload.addProperty("nonce", String.valueOf(System.nanoTime()));

            sendPacket(1, payload.toString());
        } catch (Exception ignored) {
        }
    }

    public void shutdown() {
        connected = false;
        try {
            if (pipe != null) pipe.close();
        } catch (Exception ignored) {
        }
    }

    private synchronized void sendPacket(int opcode, String json) throws Exception {
        byte[] data = json.getBytes(StandardCharsets.UTF_8);
        ByteBuffer header = ByteBuffer.allocate(8).order(ByteOrder.LITTLE_ENDIAN);
        header.putInt(opcode);
        header.putInt(data.length);
        pipe.write(header.array());
        pipe.write(data);
    }

    private void readPacket() throws Exception {
        byte[] headerBytes = new byte[8];
        pipe.readFully(headerBytes);
        int length = ByteBuffer.wrap(headerBytes).order(ByteOrder.LITTLE_ENDIAN).getInt(4);
        byte[] body = new byte[length];
        pipe.readFully(body);
    }
}
