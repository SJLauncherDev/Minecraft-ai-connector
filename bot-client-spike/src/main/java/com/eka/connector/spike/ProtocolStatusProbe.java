package com.eka.connector.spike;

import net.kyori.adventure.text.Component;
import org.geysermc.mcprotocollib.network.ClientSession;
import org.geysermc.mcprotocollib.network.event.session.DisconnectedEvent;
import org.geysermc.mcprotocollib.network.event.session.SessionAdapter;
import org.geysermc.mcprotocollib.network.factory.ClientNetworkSessionFactory;
import org.geysermc.mcprotocollib.protocol.MinecraftConstants;
import org.geysermc.mcprotocollib.protocol.MinecraftProtocol;
import org.geysermc.mcprotocollib.protocol.codec.MinecraftCodec;
import org.geysermc.mcprotocollib.protocol.data.status.ServerStatusInfo;

import java.net.InetSocketAddress;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Credential-free status probe for the Minecraft 1.21.11 bot-client spike.
 *
 * This utility only performs the server status handshake. It does not log in,
 * create a player, or attempt to bypass server authentication.
 */
public final class ProtocolStatusProbe {
    private static final int EXPECTED_PROTOCOL = 774;
    private static final String EXPECTED_VERSION = "1.21.11";

    private ProtocolStatusProbe() {
    }

    public static void main(String[] args) throws InterruptedException {
        if (args.length < 1 || args.length > 2) {
            System.err.println("Usage: gradle :bot-client-spike:run --args=\"<host> [port]\"");
            System.exit(64);
        }

        String host = args[0].trim();
        int port = args.length == 2 ? parsePort(args[1]) : 25565;
        if (host.isEmpty() || host.length() > 253 || host.contains("/") || host.contains(" ")) {
            throw new IllegalArgumentException("A valid server host is required.");
        }

        CountDownLatch responseReceived = new CountDownLatch(1);
        AtomicReference<ServerStatusInfo> statusResult = new AtomicReference<>();
        AtomicReference<Throwable> failure = new AtomicReference<>();

        ClientSession session = ClientNetworkSessionFactory.factory()
            .setRemoteSocketAddress(new InetSocketAddress(host, port))
            .setProtocol(new MinecraftProtocol(MinecraftCodec.CODEC))
            .create();

        session.setFlag(MinecraftConstants.SERVER_INFO_HANDLER_KEY, (connectedSession, info) -> {
            statusResult.set(info);
            responseReceived.countDown();
            connectedSession.disconnect(Component.text("Status probe complete"));
        });

        session.addListener(new SessionAdapter() {
            @Override
            public void disconnected(DisconnectedEvent event) {
                if (statusResult.get() == null && event.getCause() != null) {
                    failure.set(event.getCause());
                }
                responseReceived.countDown();
            }
        });

        System.out.println("Probing " + host + ":" + port);
        System.out.println("Client codec: " + MinecraftCodec.CODEC.getMinecraftVersion()
            + " (protocol " + MinecraftCodec.CODEC.getProtocolVersion() + ")");

        try {
            session.connect();
            if (!responseReceived.await(12, TimeUnit.SECONDS)) {
                session.disconnect(Component.text("Status probe timed out"));
                throw new IllegalStateException("Timed out waiting for server status.");
            }

            ServerStatusInfo status = statusResult.get();
            if (status == null) {
                Throwable cause = failure.get();
                throw new IllegalStateException("Server did not return a status response.",
                    cause);
            }

            String version = status.getVersionInfo().getVersionName();
            int protocol = status.getVersionInfo().getProtocolVersion();
            System.out.println("Server version: " + version);
            System.out.println("Server protocol: " + protocol);
            System.out.println("Players: " + status.getPlayerInfo().getOnlinePlayers()
                + "/" + status.getPlayerInfo().getMaxPlayers());
            System.out.println("Description: " + status.getDescription());

            if (EXPECTED_PROTOCOL == protocol && EXPECTED_VERSION.equals(version)) {
                System.out.println("RESULT: MATCH - Minecraft 1.21.11 / protocol 774");
            } else {
                System.out.println("RESULT: VERSION MISMATCH - expected "
                    + EXPECTED_VERSION + " / protocol " + EXPECTED_PROTOCOL);
                System.exit(2);
            }
        } finally {
            if (session.isConnected()) {
                session.disconnect(Component.text("Status probe finished"));
            }
        }
    }

    private static int parsePort(String value) {
        try {
            int port = Integer.parseInt(value);
            if (port < 1 || port > 65535) {
                throw new IllegalArgumentException("Port must be between 1 and 65535.");
            }
            return port;
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException("Port must be a number.", exception);
        }
    }
}
