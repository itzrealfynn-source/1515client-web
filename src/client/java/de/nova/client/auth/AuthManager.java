package de.nova.client.auth;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import net.fabricmc.loader.api.FabricLoader;

import net.minecraft.client.Minecraft;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Properties;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

/**
 * Login gegen den Nova-Server. Ohne gueltigen Login bleiben alle Module aus.
 *
 * <p>Der Server wird beim ersten Start in {@code config/novaclient.properties} eingetragen
 * (Standard: http://localhost:3000). Wer sich dort nicht registrieren kann, kann den Client
 * mit "Ohne Login weiterspielen" im Offline-Modus starten.</p>
 */
public final class AuthManager {
    private static final HttpClient HTTP = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(8)).build();
    private static final long PING_INTERVAL_MS = 10 * 1000L;

    private static volatile String token;
    private static String serverUrl = "http://localhost:3000";
    private static long lastPing;
    /** Nachricht vom Betreiber (z. B. "Account gesperrt ab ..."), einmal pro Login anzeigen. */
    private static volatile String pendingMessage;

    private AuthManager() {}

    public static void init() {
        Path file = FabricLoader.getInstance().getConfigDir().resolve("1515client.properties");
        Properties p = new Properties();
        try {
            if (Files.exists(file)) {
                try (var in = Files.newInputStream(file)) { p.load(in); }
            } else {
                p.setProperty("server_url", serverUrl);
                try (var out = Files.newOutputStream(file)) {
                    p.store(out, "Nova Client - Adresse deines Nova-Servers (ohne / am Ende)");
                }
            }
        } catch (Exception ignored) {}
        serverUrl = p.getProperty("server_url", serverUrl).trim().replaceAll("/+$", "");
    }

    public static boolean isLoggedIn() { return token != null; }
    public static String getServerUrl() { return serverUrl; }

    /** Volle Webseite (Registrierung + Online-Liste). */
    public static String getWebUrl() { return serverUrl + "/"; }

    /** Admin-Bereich: wer ist online, Zugaenge anlegen, sperren. */
    public static String getAdminUrl() { return serverUrl + "/admin"; }

    /** Adresse des Servers in einer Datei aendern (nur wirksam nach Neustart). */
    public static void setServerUrl(String url) {
        serverUrl = url.trim().replaceAll("/+$", "");
        try {
            Path file = FabricLoader.getInstance().getConfigDir().resolve("1515client.properties");
            Properties p = new Properties();
            p.setProperty("server_url", serverUrl);
            try (var out = Files.newOutputStream(file)) {
                p.store(out, "Nova Client - Adresse deines Nova-Servers (ohne / am Ende)");
            }
        } catch (Exception ignored) {}
    }

    /** Nimmt die Betreiber-Nachricht (falls vorhanden) und gibt sie zurueck. */
    public static String takeMessage() {
        String m = pendingMessage;
        pendingMessage = null;
        return m;
    }

    /** callback: (erfolgreich, Meldung) - wird im Minecraft-Thread aufgerufen. */
    public static void login(String user, String pass, BiConsumer<Boolean, String> callback) {
        JsonObject o = new JsonObject();
        o.addProperty("username", user);
        o.addProperty("password", pass);
        o.addProperty("mcName", Minecraft.getInstance().getUser().getName());
        o.addProperty("device", deviceId());
        post("/api/login", o, null, (status, json) -> {
            if (status == 200 && json.has("token")) {
                token = json.get("token").getAsString();
                lastPing = System.currentTimeMillis();
                // Start-Slot laden: beim Anmelden automatisch das gespeicherte Profil aktivieren
                try { de.nova.client.config.Profiles.applyStartSlot(); } catch (Exception ignored) {}
                pendingMessage = json.has("message") && !json.get("message").isJsonNull()
                        ? json.get("message").getAsString() : null;
                callback.accept(true, "Angemeldet!");
            } else {
                callback.accept(false, message(status, json));
            }
        });
    }

    /**
     * Geraete-ID des Rechners: dient der Server-Pruefung "ein Zugang = ein Geraet".
     * Gleiche Datei = gleiches Geraet, auch nach einem Neustart.
     */
    public static String deviceId() {
        try {
            var f = net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir().resolve("1515client-device.txt");
            if (java.nio.file.Files.exists(f)) return java.nio.file.Files.readString(f).trim();
            String id = java.util.UUID.randomUUID().toString();
            java.nio.file.Files.writeString(f, id);
            return id;
        } catch (Exception e) {
            return "unknown";
        }
    }

    public static void register(String user, String pass, BiConsumer<Boolean, String> callback) {
        JsonObject o = new JsonObject();
        o.addProperty("username", user);
        o.addProperty("password", pass);
        post("/api/register", o, null, (status, json) ->
                callback.accept(status == 200, status == 200
                        ? "Registriert! Jetzt auf Login klicken." : message(status, json)));
    }

    public static void logout() {
        if (token != null) {
            // Server informieren, damit "online" auch dort aktuell ist
            post("/api/logout", new JsonObject(), token, (s, j) -> {});
        }
        token = null;
        for (var m : de.nova.client.module.ModuleManager.all()) m.setEnabled(false);
    }

    /**
     * Meldet die Sitzung beim Schliessen des Spiels ab, damit der Zugang sofort
     * wieder frei ist (kein Warten auf die 3-Minuten-Spanne).
     */
    public static void shutdown() {
        if (token == null) return;
        try {
            JsonObject o = new JsonObject();
            HttpRequest req = HttpRequest.newBuilder(URI.create(serverUrl + "/api/logout"))
                    .timeout(Duration.ofSeconds(2))
                    .header("Content-Type", "application/json")
                    .header("Authorization", "Bearer " + token)
                    .POST(HttpRequest.BodyPublishers.ofString(o.toString()))
                    .build();
            HTTP.send(req, HttpResponse.BodyHandlers.discarding());
        } catch (Exception ignored) {
        }
        token = null;
    }

    private static String lastStatus = "";

    /** Kurzer Fingerabdruck des Spielzustands, damit Aenderungen sofort gemeldet werden. */
    private static String statusKey() {
        try {
            var mc = net.minecraft.client.Minecraft.getInstance();
            if (mc.level == null || mc.player == null) return "menu";
            if (mc.getCurrentServer() != null) return "mp:" + mc.getCurrentServer().ip;
            return "sp";
        } catch (Exception e) {
            return "menu";
        }
    }

    /** Alle paar Minuten pruefen, ob der Account noch gueltig ist (z. B. nicht gesperrt). */
    public static void tick() {
        if (token == null) return;
        long t = System.currentTimeMillis();
        // Status (Server/Welt) schneller melden als der reine Login-Check
        String st = statusKey();
        boolean changed = !st.equals(lastStatus);
        if (!changed && t - lastPing < PING_INTERVAL_MS) return;
        if (changed && t - lastPing < 4000) return;
        lastStatus = st;
        lastPing = t;
        // Spielzustand mitsenden: Singleplayer / Multiplayer (welcher Server) / Menue
        JsonObject body = new JsonObject();
        try {
            var mc = net.minecraft.client.Minecraft.getInstance();
            String mode = "menu", server = "", welt = "";
            if (mc.level != null && mc.player != null) {
                if (mc.getCurrentServer() != null) {
                    mode = "multiplayer";
                    server = mc.getCurrentServer().ip;
                } else if (mc.getSingleplayerServer() != null || mc.hasSingleplayerServer()) {
                    mode = "singleplayer";
                    welt = mc.getSingleplayerServer() != null
                            ? mc.getSingleplayerServer().getWorldData().getLevelName() : "";
                } else {
                    mode = "multiplayer";
                    server = "unbekannt";
                }
            }
            body.addProperty("mode", mode);
            body.addProperty("server", server);
            body.addProperty("world", welt);
            body.addProperty("version", net.fabricmc.loader.api.FabricLoader.getInstance()
                    .getModContainer("client1515").map(c -> c.getMetadata().getVersion().getFriendlyString()).orElse("?"));
        } catch (Exception ignored) {
        }
        post("/api/ping", body, token, (status, json) -> {
            if (status == 401 || status == 403) {
                String why = message(status, json);
                logout();
                pendingMessage = "Abgemeldet: " + why;
            }
        });
    }

    private static String message(int status, JsonObject json) {
        if (status <= 0) return "Server nicht erreichbar (" + serverUrl + ")";
        return json.has("error") ? json.get("error").getAsString() : "Fehler " + status;
    }

    private static void post(String path, JsonObject body, String bearer,
                             java.util.function.BiConsumer<Integer, JsonObject> done) {
        HttpRequest.Builder rb;
        try {
            rb = HttpRequest.newBuilder(URI.create(serverUrl + path))
                    .timeout(Duration.ofSeconds(10))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(body.toString()));
        } catch (Exception e) {
            Minecraft.getInstance().execute(() -> done.accept(-1, new JsonObject()));
            return;
        }
        if (bearer != null) rb.header("Authorization", "Bearer " + bearer);
        HTTP.sendAsync(rb.build(), HttpResponse.BodyHandlers.ofString()).whenComplete((res, err) -> {
            int status = -1;
            JsonObject json = new JsonObject();
            if (err == null) {
                status = res.statusCode();
                try { json = JsonParser.parseString(res.body()).getAsJsonObject(); } catch (Exception ignored) {}
            }
            final int s = status;
            final JsonObject j = json;
            Minecraft.getInstance().execute(() -> done.accept(s, j));
        });
    }

    /** Oeffnet eine Webseite im Standardbrowser (Registrierung / Admin). */
    public static void openWeb(String url, Consumer<String> onError) {
        try {
            String os = System.getProperty("os.name", "").toLowerCase();
            ProcessBuilder pb;
            if (os.contains("win")) {
                pb = new ProcessBuilder("rundll32", "url.dll,FileProtocolHandler", url);
            } else if (os.contains("mac")) {
                pb = new ProcessBuilder("open", url);
            } else {
                pb = new ProcessBuilder("xdg-open", url);
            }
            pb.redirectErrorStream(true);
            pb.start();
        } catch (Exception e) {
            onError.accept(url);
        }
    }

    /** Nur fuer die Anzeige: kodierter Link, falls der Browser nicht startet. */
    public static String prettyUrl(String url) {
        return URLEncoder.encode(url, StandardCharsets.UTF_8).replace("%3A", ":").replace("%2F", "/");
    }
}
