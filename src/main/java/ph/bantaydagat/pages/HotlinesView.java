package ph.bantaydagat.pages;

import java.util.function.Consumer;
import javafx.animation.PauseTransition;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.util.Duration;
import ph.bantaydagat.HotlinesDirectory;
import ph.bantaydagat.shared.Icons;
import ph.bantaydagat.shared.Motion;
import ph.bantaydagat.shared.ViewSupport;

// Displays official emergency and marine response hotline cards
public final class HotlinesView extends ScrollPane {
    public HotlinesView(HotlinesDirectory directory, Consumer<String> openSource) {
        VBox page = ViewSupport.page(ViewSupport.header("Emergency hotlines",
                        "Official contacts for marine pollution, rescue and local response."),
                ViewSupport.banner("danger", "In immediate danger? Call 911 or the nearest hotline below directly."),
                createGrid(directory, openSource));
        setContent(page);
        setFitToWidth(true);
        getStyleClass().add("transparent-scroll");
    }

    private FlowPane createGrid(HotlinesDirectory directory, Consumer<String> openSource) {
        FlowPane grid = new FlowPane(16, 16);
        for (HotlinesDirectory.Hotline hotline : directory.getHotlines()) {
            boolean emergency = "911".equals(hotline.number().trim());
            Label name = ViewSupport.styled(new Label(hotline.service()), "hotline-name");
            name.setWrapText(true);
            Label number = ViewSupport.styled(new Label(hotline.number()), "hotline-number");

            Hyperlink source = new Hyperlink("Official source ↗");
            source.setOnAction(event -> openSource.accept(hotline.source()));

            Button copy = copyButton(hotline.number());
            Region spacer = new Region();
            HBox.setHgrow(spacer, Priority.ALWAYS);
            HBox footer = new HBox(8, source, spacer, copy);
            footer.setAlignment(Pos.CENTER_LEFT);

            VBox card = ViewSupport.card(name, number, footer);
            card.setSpacing(10);
            card.setPrefWidth(300);
            card.getStyleClass().addAll("hotline-card", "card-interactive");
            if (emergency) {
                card.getStyleClass().add("hotline-emergency");
            }
            Motion.hoverLift(card);
            grid.getChildren().add(card);
        }
        return grid;
    }

    // Copies the hotline number to the clipboard and briefly shows "Copied"
    private Button copyButton(String phoneNumber) {
        Button copy = ViewSupport.ghostButton("Copy");
        copy.getStyleClass().add("btn-sm");
        copy.setGraphic(Icons.of(Icons.COPY, 13, "icon-accent"));
        copy.setOnAction(event -> {
            ClipboardContent content = new ClipboardContent();
            content.putString(phoneNumber);
            Clipboard.getSystemClipboard().setContent(content);
            copy.setText("Copied");
            copy.setGraphic(Icons.of(Icons.CHECK, 13, "icon-success"));
            PauseTransition reset = new PauseTransition(Duration.seconds(1.6));
            reset.setOnFinished(e -> {
                copy.setText("Copy");
                copy.setGraphic(Icons.of(Icons.COPY, 13, "icon-accent"));
            });
            reset.play();
        });
        return copy;
    }
}
