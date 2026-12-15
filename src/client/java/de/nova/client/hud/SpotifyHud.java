package de.nova.client.hud;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.TimeUnit;

/**
 * Liest den aktuell laufenden Song aus Spotify (Windows, ohne Zusatz-Mod).
 *
 * <p>Nutzt die Windows-Session-API ueber PowerShell ({@code GlobalSystemMediaTransportControls}).
 * Abgefragt wird im Hintergrund-Thread alle 2 Sekunden, damit das Spiel nicht ruckelt.</p>
 */
public final class SpotifyHud {
    private SpotifyHud() {}

    /** Ein Song-Schnappschuss. */
    public record Track(String title, String artist, long positionMs, long lengthMs, boolean playing) {
        public static final Track NONE = new Track("", "", 0, 0, false);
        public boolean valid() { return !title.isEmpty(); }
    }

    private static volatile Track current = Track.NONE;
    private static volatile long lastPoll = 0;
    private static volatile boolean busy = false;
    private static boolean supported = true;

    /** Ersatzweg: Spotify-Fenstertext (funktioniert auch, wenn die Session-API nichts liefert). */
    private static final String PS_TITLE = """
            $ErrorActionPreference='SilentlyContinue';
            $p=Get-Process Spotify -ErrorAction SilentlyContinue | Where-Object { $_.MainWindowTitle -ne '' } | Select-Object -First 1;
            if($p -eq $null){'NONE'} else { $p.MainWindowTitle }
            """;

    private static final String PS = """
            $ErrorActionPreference='SilentlyContinue';
            [void][Windows.Media.Control.GlobalSystemMediaTransportControlsSessionManager,Windows.Media.Control,ContentType=WindowsRuntime];
            $m=[Windows.Media.Control.GlobalSystemMediaTransportControlsSessionManager]::RequestAsync().GetAwaiter().GetResult();
            $s=$m.GetCurrentSession();
            if($s -eq $null){'NONE';exit}
            $p=$s.TryGetMediaPropertiesAsync().GetAwaiter().GetResult();
            $t=$s.GetTimelineProperties();
            $i=$s.GetPlaybackInfo();
            '{0}|{1}|{2}|{3}|{4}' -f $p.Title,$p.Artist,[long]$t.Position.TotalMilliseconds,[long]$t.EndTime.TotalMilliseconds,$i.PlaybackStatus
            """;

    /** Sollte jeden Client-Tick aufgerufen werden; fragt hoechstens alle 2 s neu ab. */
    public static void tick() {
        if (!supported) return;
        long now = System.currentTimeMillis();
        if (busy || now - lastPoll < 2000) return;
        lastPoll = now;
        busy = true;
        Thread t = new Thread(SpotifyHud::poll, "1515-spotify");
        t.setDaemon(true);
        t.start();
    }

    private static void poll() {
        try {
            ProcessBuilder pb = new ProcessBuilder("powershell", "-NoProfile", "-NonInteractive",
                    "-ExecutionPolicy", "Bypass", "-Command", PS);
            pb.redirectErrorStream(true);
            Process p = pb.start();
            if (!p.waitFor(4, TimeUnit.SECONDS)) {
                p.destroyForcibly();
                current = Track.NONE;
                return;
            }
            StringBuilder out = new StringBuilder();
            try (BufferedReader r = new BufferedReader(new InputStreamReader(p.getInputStream(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = r.readLine()) != null) {
                    String s = line.trim();
                    if (!s.isEmpty()) out.append(s);
                }
            }
            String raw = out.toString();
            if (raw.isEmpty() || raw.contains("NONE")) { pollTitleFallback(); return; }
            String[] parts = raw.split("\\|");
            if (parts.length < 5) { current = Track.NONE; return; }
            long pos = parseLong(parts[2]);
            long len = parseLong(parts[3]);
            boolean playing = parts[4].contains("Playing");
            current = new Track(parts[0], parts[1], pos, len, playing);
        } catch (Exception e) {
            // PowerShell nicht verfuegbar (z. B. Linux) -> Feature still abschalten
            supported = false;
            current = Track.NONE;
        } finally {
            busy = false;
        }
    }

    /** Zweiter Weg: Fenstertitel von Spotify lesen ("Artist - Song" oder "Song"). */
    private static void pollTitleFallback() {
        try {
            ProcessBuilder pb = new ProcessBuilder("powershell", "-NoProfile", "-NonInteractive",
                    "-ExecutionPolicy", "Bypass", "-Command", PS_TITLE);
            pb.redirectErrorStream(true);
            Process p = pb.start();
            if (!p.waitFor(4, TimeUnit.SECONDS)) { p.destroyForcibly(); current = Track.NONE; return; }
            StringBuilder out = new StringBuilder();
            try (BufferedReader r = new BufferedReader(new InputStreamReader(p.getInputStream(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = r.readLine()) != null) if (!line.isBlank()) out.append(line.trim());
            }
            String raw = out.toString();
            String low = raw.toLowerCase();
            boolean nurAppName = low.equals("spotify") || low.equals("spotify free") || low.equals("spotify premium")
                    || low.equals("spotify - werbefrei") || raw.contains("NONE");
            if (raw.isEmpty() || nurAppName) { current = Track.NONE; return; }
            String title = raw, artist = "";
            int sep = raw.indexOf(" - ");
            if (sep > 0) { artist = raw.substring(0, sep).trim(); title = raw.substring(sep + 3).trim(); }
            // Dauer unbekannt -> nur Titel/Artist, Fortschritt bleibt leer
            current = new Track(title, artist, 0, 0, true);
        } catch (Exception e) {
            current = Track.NONE;
        }
    }

    private static long parseLong(String s) {
        try { return Long.parseLong(s.trim()); } catch (Exception e) { return 0; }
    }

    public static Track track() { return current; }

    /** "2:41" aus Millisekunden. */
    public static String time(long ms) {
        if (ms < 0) ms = 0;
        long total = ms / 1000;
        return String.format("%d:%02d", total / 60, total % 60);
    }
}
