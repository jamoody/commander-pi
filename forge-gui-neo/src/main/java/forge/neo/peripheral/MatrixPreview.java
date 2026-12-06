package forge.neo.peripheral;

import javafx.beans.value.ChangeListener;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.stage.Stage;
import javafx.stage.Window;

/** Live desktop view of the actual pixel frames, with a seat and color legend. */
public final class MatrixPreview {
    private MatrixPreview() { }

    public static void show(final Window owner) {
        final Canvas unicorn = new Canvas(17 * 25, 7 * 25);
        final Canvas sense = new Canvas(8 * 25, 8 * 25);
        final Label totals = new Label();
        final Label tracks = new Label();
        final VBox lifeBox = new VBox(12, new Label("Unicorn Mini - four life meters"), unicorn,
                new Label("Left to right: Opponent 1 | Opponent 2 | You | Opponent 3"),
                new Label("28 points per layer: green, blue, gold, purple, cyan, orange, pink, white"), totals);
        final VBox damageBox = new VBox(12, new Label("Sense HAT - commander damage"), sense,
                new Label("Red: to you   Blue: from you   Purple: both"),
                new Label("21 LEDs per opponent, row by row from top left"), tracks);
        final HBox content = new HBox(26, lifeBox, damageBox);
        content.setPadding(new Insets(22));
        content.setStyle("-fx-background-color: #171c25; -fx-font-size: 12px;");
        content.getChildren().forEach(node -> ((VBox) node).getChildren().stream()
                .filter(child -> child instanceof Label)
                .forEach(child -> child.setStyle("-fx-text-fill: #e5eaf3;")));
        final Stage stage = new Stage();
        stage.initOwner(owner);
        stage.setTitle("Life and commander damage matrices");
        stage.setScene(new Scene(content));
        stage.setResizable(false);
        final ChangeListener<MatrixDisplays.Frame> listener = (observable, before, after) ->
                draw(after, unicorn, sense, totals, tracks);
        MatrixDisplays.frameProperty().addListener(listener);
        stage.setOnHidden(event -> MatrixDisplays.frameProperty().removeListener(listener));
        draw(MatrixDisplays.currentFrame(), unicorn, sense, totals, tracks);
        stage.show();
    }

    private static void draw(final MatrixDisplays.Frame frame, final Canvas unicorn, final Canvas sense,
                             final Label totals, final Label tracks) {
        drawMatrix(unicorn, frame.unicorn());
        drawMatrix(sense, frame.sense());
        final StringBuilder life = new StringBuilder(frame.state()).append('\n');
        final StringBuilder damage = new StringBuilder();
        for (int i = 0; i < frame.seats().size(); i++) {
            final MatrixDisplays.Seat seat = frame.seats().get(i);
            final String label = seat.local() ? "You" : "Opponent " + i + " (" + seat.name() + ")";
            life.append(label).append(": ").append(seat.life()).append(seat.lost() ? " - eliminated" : "").append('\n');
            if (!seat.local()) {
                damage.append("Opponent ").append(i).append(": ")
                        .append(seat.incoming()).append(" to you / ")
                        .append(seat.outgoing()).append(" from you\n");
            }
        }
        totals.setText(life.toString());
        tracks.setText(damage.toString());
    }

    private static void drawMatrix(final Canvas canvas, final MatrixDisplays.Matrix matrix) {
        final GraphicsContext graphics = canvas.getGraphicsContext2D();
        graphics.setFill(Color.web("#090d13"));
        graphics.fillRect(0, 0, canvas.getWidth(), canvas.getHeight());
        for (int y = 0; y < matrix.height(); y++) {
            for (int x = 0; x < matrix.width(); x++) {
                final int rgb = matrix.pixels().get(y * matrix.width() + x);
                graphics.setFill(rgb == 0 ? Color.web("#242c39")
                        : Color.rgb((rgb >> 16) & 255, (rgb >> 8) & 255, rgb & 255));
                graphics.fillOval(x * 25 + 3, y * 25 + 3, 19, 19);
            }
        }
    }
}
