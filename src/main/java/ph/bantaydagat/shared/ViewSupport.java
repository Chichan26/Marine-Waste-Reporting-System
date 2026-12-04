package ph.bantaydagat.shared;

import java.io.File;
import java.nio.file.Path;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.function.Function;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Window;
import ph.bantaydagat.Report;
import ph.bantaydagat.Severity;

// Shared UI factory methods, table builders, theme helpers, and file pickers
public final class ViewSupport {
    private ViewSupport() {}

    public static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("MMM d, yyyy  h:mm a", Locale.ENGLISH);

    public static VBox page(Node... children) {
        VBox box = new VBox(18, children);
        box.setPadding(new Insets(24, 28, 28, 28));
        box.getStyleClass().add("page");
        return box;
    }

    public static Label title(String text) {
        return styled(new Label(text), "page-title");
    }

    public static VBox header(String title, String subtitle) {
        Label sub = styled(new Label(subtitle), "page-subtitle");
        sub.setWrapText(true);
        return new VBox(4, title(title), sub);
    }

    public static Label sectionTitle(String text) {
        return styled(new Label(text), "section-title");
    }

    public static HBox sectionStep(int number, String text) {
        Label badge = styled(new Label(String.valueOf(number)), "step-badge");
        HBox row = new HBox(10, badge, sectionTitle(text));
        row.setAlignment(Pos.CENTER_LEFT);
        return row;
    }

    public static VBox card(Node... children) {
        VBox box = new VBox(12, children);
        box.setPadding(new Insets(20));
        box.getStyleClass().add("card");
        return box;
    }

    public static VBox field(String label, Node control) {
        return new VBox(6, styled(new Label(label.toUpperCase(Locale.ROOT)), "field-label"), control);
    }

    public static Button primaryButton(String text) {
        Button button = styled(new Button(text), "btn-primary");
        Motion.pressable(button);
        return button;
    }

    public static Button ghostButton(String text) {
        return styled(new Button(text), "btn-ghost");
    }

    // Light/dark theme toggle button synced with the shared darkMode property
    public static Button themeToggle(BooleanProperty darkMode) {
        Button toggle = styled(new Button(), "theme-toggle");
        Runnable sync = () -> {
            boolean dark = darkMode.get();
            toggle.setText(dark ? "Light" : "Dark");
            toggle.setGraphic(Icons.of(dark ? Icons.SUN : Icons.MOON, 14, "icon-accent"));
            toggle.setTooltip(new Tooltip(dark ? "Switch to light Ocean theme" : "Switch to dark Abyss theme"));
        };
        sync.run();
        darkMode.addListener((obs, old, now) -> sync.run());
        toggle.setOnAction(event -> darkMode.set(!darkMode.get()));
        Motion.pressable(toggle);
        return toggle;
    }

    public static void applyTheme(Parent root, boolean dark) {
        if (dark) {
            if (!root.getStyleClass().contains("dark")) {
                root.getStyleClass().add("dark");
            }
        } else {
            root.getStyleClass().remove("dark");
        }
    }

    // Copies the main scene's stylesheets and dark mode state onto a modal dialog
    public static void applyDialogTheme(Dialog<?> dialog, Scene ownerScene) {
        if (ownerScene == null) {
            return;
        }
        dialog.getDialogPane().getStylesheets().addAll(ownerScene.getStylesheets());
        applyTheme(dialog.getDialogPane(), ownerScene.getRoot().getStyleClass().contains("dark"));
    }

    // Styled status banner (info, success, warning, or danger)
    public static HBox banner(String kind, String text) {
        String iconPath = switch (kind) {
            case "success" -> Icons.CHECK_CIRCLE;
            case "warning", "danger" -> Icons.ALERT;
            default -> Icons.INFO;
        };
        StackPane icon = Icons.of(iconPath, 16, "icon-" + kind);
        Label message = new Label(text);
        message.setWrapText(true);
        HBox box = new HBox(10, icon, message);
        box.setAlignment(Pos.CENTER_LEFT);
        box.getStyleClass().addAll("banner", "banner-" + kind);
        Motion.enter(box);
        return box;
    }

    public static VBox emptyState(String iconPath, String title, String subtitle) {
        StackPane iconWrap = styled(new StackPane(Icons.of(iconPath, 22, "icon-primary")), "empty-state-icon-wrap");
        Label heading = styled(new Label(title), "empty-state-title");
        Label sub = styled(new Label(subtitle), "empty-state");
        sub.setWrapText(true);
        VBox box = new VBox(8, iconWrap, heading, sub);
        box.getStyleClass().add("empty-state-box");
        return box;
    }

    // Colored pill badge for a severity or status enum
    public static Label badge(Object value) {
        Label label = new Label(String.valueOf(value));
        label.getStyleClass().add("badge");
        if (value instanceof Enum<?> e) {
            String prefix = value instanceof Severity ? "severity-" : "status-";
            label.getStyleClass().add(prefix + e.name().toLowerCase(Locale.ROOT).replace('_', '-'));
        }
        return label;
    }

    public static <T extends Node> T styled(T node, String styleClass) {
        node.getStyleClass().add(styleClass);
        return node;
    }

    public static void error(String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR, message);
        alert.setHeaderText(null);
        alert.showAndWait();
    }

    // Builds the standard reports table used by both admin and citizen views
    public static TableView<Report> reportTable() {
        TableView<Report> table = new TableView<>();
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        table.setPlaceholder(styled(new Label("No matching reports yet."), "empty-state"));
        TableColumn<Report, String> id = column("REPORT ID", report -> "#" + report.getReportID().substring(0, 8));
        id.getStyleClass().add("mono");
        table.getColumns().add(id);
        table.getColumns().add(column("SUBMITTED", report -> DATE.format(report.getTimestamp())));
        table.getColumns().add(column("CATEGORY", Report::getCategory));
        table.getColumns().add(badgeColumn("SEVERITY", Report::getSeverityLevel));
        table.getColumns().add(badgeColumn("STATUS", Report::getStatus));
        table.getColumns().add(column("LOCATION", Report::getLocation));
        return table;
    }

    private static <T> TableColumn<Report, T> column(String name, Function<Report, T> getter) {
        TableColumn<Report, T> column = new TableColumn<>(name);
        column.setCellValueFactory(cell -> new ReadOnlyObjectWrapper<>(getter.apply(cell.getValue())));
        return column;
    }

    private static <T> TableColumn<Report, T> badgeColumn(String name, Function<Report, T> getter) {
        TableColumn<Report, T> column = column(name, getter);
        column.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(T item, boolean empty) {
                super.updateItem(item, empty);
                setText(null);
                setGraphic(empty || item == null ? null : badge(item));
            }
        });
        return column;
    }

    // Opens the system file picker filtered to supported photos (and optionally videos)
    public static Path chooseFile(Window owner, boolean photoOnly) {
        FileChooser picker = new FileChooser();
        picker.setTitle(photoOnly ? "Choose a cleanup photo" : "Choose a report attachment");
        picker.getExtensionFilters().add(new FileChooser.ExtensionFilter("Photos",
                "*.jpg", "*.jpeg", "*.png", "*.gif", "*.webp"));
        if (!photoOnly) {
            picker.getExtensionFilters().add(new FileChooser.ExtensionFilter("Videos",
                    "*.mp4", "*.mov", "*.m4v", "*.webm"));
        }
        File selected = picker.showOpenDialog(owner);
        return selected == null ? null : selected.toPath();
    }

    public static boolean isPreviewableImage(String path) {
        String lower = path == null ? "" : path.toLowerCase(Locale.ROOT);
        return lower.endsWith(".png") || lower.endsWith(".jpg") || lower.endsWith(".jpeg")
                || lower.endsWith(".gif");
    }
}
