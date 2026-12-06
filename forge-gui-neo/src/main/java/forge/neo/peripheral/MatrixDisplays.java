package forge.neo.peripheral;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import forge.game.GameView;
import forge.game.card.CardView;
import forge.game.player.PlayerView;
import forge.neo.match.PlayerName;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javafx.beans.property.ReadOnlyObjectProperty;
import javafx.beans.property.ReadOnlyObjectWrapper;

/** Transport-independent RGB frames. Update and subscribe on the JavaFX thread. */
public final class MatrixDisplays {
    public static final int OFF = 0x000000;
    public static final int INCOMING = 0xff3636;
    public static final int OUTGOING = 0x3284ff;
    public static final int BOTH = 0xc05bff;
    private static final List<Integer> LIFE_COLORS = List.of(
            0x36d66b, 0x3284ff, 0xffcc33, 0xc05bff,
            0x33e0dc, 0xff8533, 0xff75be, 0xffffff);

    /** Seats: you, then opponents in the same order as the table's fields. */
    public record Seat(int playerId, String name, boolean local, int life,
                       int incoming, int outgoing, boolean lost) { }

    public record Matrix(int width, int height, List<Integer> pixels) {
        public Matrix {
            pixels = List.copyOf(pixels);
            if (pixels.size() != width * height) {
                throw new IllegalArgumentException("Wrong matrix pixel count");
            }
        }
    }

    public record Frame(String state, List<Seat> seats, Matrix unicorn, Matrix sense) {
        public Frame { seats = List.copyOf(seats); }

        /** One JSON line; RGB pixels are row-major packed 0xRRGGBB integers. */
        public String json() {
            final JsonObject root = new JsonObject();
            root.addProperty("version", 1);
            root.addProperty("state", state);
            final JsonArray players = new JsonArray();
            for (final Seat seat : seats) {
                final JsonObject player = new JsonObject();
                player.addProperty("id", seat.playerId());
                player.addProperty("name", seat.name());
                player.addProperty("local", seat.local());
                player.addProperty("life", seat.life());
                player.addProperty("incoming", seat.incoming());
                player.addProperty("outgoing", seat.outgoing());
                player.addProperty("lost", seat.lost());
                players.add(player);
            }
            root.add("seats", players);
            root.add("unicorn", matrixJson(unicorn));
            root.add("sense", matrixJson(sense));
            return root.toString();
        }
    }

    private static final ReadOnlyObjectWrapper<Frame> CURRENT =
            new ReadOnlyObjectWrapper<>(render("ready", List.of()));
    private static final Map<Integer, PlayerView> PLAYERS = new LinkedHashMap<>();
    private static final List<Integer> OPPONENTS = new ArrayList<>();
    private static Integer gameId;
    private static Integer localId;

    private MatrixDisplays() { }

    public static Frame currentFrame() { return CURRENT.get(); }
    public static ReadOnlyObjectProperty<Frame> frameProperty() { return CURRENT.getReadOnlyProperty(); }

    public static void ready() {
        gameId = null;
        localId = null;
        PLAYERS.clear();
        OPPONENTS.clear();
        publish(render("ready", List.of()));
    }

    /** Preserve final totals for inspection until the application returns to a menu. */
    public static void gameOver() {
        final Frame before = currentFrame();
        publish(new Frame("gameOver", before.seats(), before.unicorn(), before.sense()));
    }

    public static void update(final GameView game, final PlayerView local) {
        if (game == null || local == null) {
            ready();
            return;
        }
        if (!Integer.valueOf(game.getId()).equals(gameId)
                || !Integer.valueOf(local.getId()).equals(localId)) {
            ready();
            gameId = game.getId();
            localId = local.getId();
        }
        PLAYERS.put(local.getId(), local);
        if (game.getPlayers() != null) {
            for (final PlayerView player : game.getPlayers()) {
                PLAYERS.put(player.getId(), player);
                if (player.getId() != local.getId() && !OPPONENTS.contains(player.getId())
                        && OPPONENTS.size() < 3) {
                    OPPONENTS.add(player.getId());
                }
            }
        }
        final PlayerView me = PLAYERS.get(local.getId());
        final List<Seat> seats = new ArrayList<>();
        seats.add(new Seat(me.getId(), "You", true, me.getLife(), 0, 0, me.getHasLost()));
        for (final int id : OPPONENTS) {
            final PlayerView opponent = PLAYERS.get(id);
            seats.add(new Seat(id, PlayerName.of(opponent), false, opponent.getLife(),
                    damage(me, opponent), damage(opponent, me), opponent.getHasLost()));
        }
        publish(render(game.isGameOver() ? "gameOver" : "playing", seats));
    }

    /** Highest individual commander's total; partner damage must never be added together. */
    private static int damage(final PlayerView recipient, final PlayerView owner) {
        int total = 0;
        if (owner.getCommanders() != null) {
            for (final CardView commander : owner.getCommanders()) {
                total = Math.max(total, recipient.getCommanderDamage(commander));
            }
        }
        return total;
    }

    /** Kept separate from game access so layouts and colors can change independently. */
    public static Frame render(final String state, final List<Seat> seats) {
        final List<Integer> life = new ArrayList<>(Collections.nCopies(119, OFF));
        final List<Integer> damage = new ArrayList<>(Collections.nCopies(64, OFF));
        // Four vertical 4x7 meters, left to right: opponents 1, 2, you, opponent 3.
        final int[] seatOrder = {1, 2, 0, 3};
        final int[] startX = {0, 4, 9, 13};
        for (int meter = 0; meter < 4; meter++) {
            if (seatOrder[meter] >= seats.size()) { continue; }
            final int total = Math.max(0, seats.get(seatOrder[meter]).life());
            for (int point = 0; point < 28; point++) {
                if (total <= point) { continue; }
                final int layer = (total - 1 - point) / 28;
                final int color = LIFE_COLORS.get(Math.min(layer, LIFE_COLORS.size() - 1));
                final int x = startX[meter] + point % 4;
                final int y = 6 - point / 4;
                life.set(y * 17 + x, color);
            }
            // Beyond eight layers, retain exact totals in metadata and flag saturation.
            if (total > 28 * LIFE_COLORS.size()) { life.set(meter * 17 + 8, 0xffffff); }
        }
        // Three consecutive 21-pixel tracks; bottom-right LED is spare.
        for (int opponent = 0; opponent < 3 && opponent + 1 < seats.size(); opponent++) {
            final Seat seat = seats.get(opponent + 1);
            for (int point = 0; point < 21; point++) {
                final boolean in = point < seat.incoming();
                final boolean out = point < seat.outgoing();
                damage.set(opponent * 21 + point, in && out ? BOTH : in ? INCOMING : out ? OUTGOING : OFF);
            }
        }
        return new Frame(state, seats, new Matrix(17, 7, life), new Matrix(8, 8, damage));
    }

    private static JsonObject matrixJson(final Matrix matrix) {
        final JsonObject result = new JsonObject();
        result.addProperty("width", matrix.width());
        result.addProperty("height", matrix.height());
        final JsonArray pixels = new JsonArray();
        matrix.pixels().forEach(pixels::add);
        result.add("pixels", pixels);
        return result;
    }

    private static void publish(final Frame frame) {
        if (!frame.equals(CURRENT.get())) { CURRENT.set(frame); }
    }
}
