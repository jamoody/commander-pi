package forge.neo.peripheral;

import javafx.beans.value.ChangeListener;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.scene.text.Font;
import javafx.stage.Stage;
import javafx.stage.Window;

/** Desktop preview of the exact character rows destined for the peripheral. */
public final class Lcd1602Preview {
    private Lcd1602Preview() { }

    public static void show(final Window owner) {
        final Lcd1602.Frame initial = Lcd1602.currentFrame();
        final Label rows = new Label(initial.firstRow() + "\n" + initial.secondRow());
        rows.setFont(Font.font("Monospaced", 24));
        rows.setStyle("-fx-text-fill: #172518;");
        final StackPane display = new StackPane(rows);
        display.setPadding(new Insets(18, 24, 18, 24));
        display.setStyle("-fx-background-color: #a8bd72;");
        final Stage preview = new Stage();
        preview.initOwner(owner);
        preview.setTitle("1602A LCD preview");
        preview.setScene(new Scene(display, 300, 100));
        preview.setResizable(false);
        final ChangeListener<Lcd1602.Frame> listener =
                (observable, before, after) -> rows.setText(after.firstRow() + "\n" + after.secondRow());
        Lcd1602.frameProperty().addListener(listener);
        preview.setOnHidden(event -> Lcd1602.frameProperty().removeListener(listener));
        preview.show();
    }
}
