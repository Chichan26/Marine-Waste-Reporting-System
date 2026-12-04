package ph.bantaydagat.pages;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import ph.bantaydagat.IncidentManager;
import ph.bantaydagat.InvalidReportException;
import ph.bantaydagat.Location;
import ph.bantaydagat.Report;
import ph.bantaydagat.Severity;
import ph.bantaydagat.WasteCategory;
import ph.bantaydagat.shared.Icons;
import ph.bantaydagat.shared.Motion;
import ph.bantaydagat.shared.ViewSupport;

// Form for submitting a new marine waste report (signed-in or anonymous)
public final class ReportFormView extends ScrollPane {
    private final IncidentManager manager;
    private final String reporterId;
    private final Runnable onSaved;

    private final ComboBox<WasteCategory> category = new ComboBox<>();
    private final ComboBox<Severity> severity = new ComboBox<>();
    private final TextArea description = new TextArea();
    private final Label charCount = ViewSupport.styled(new Label("0 characters"), "kpi-caption");
    private final TextField latitude = new TextField();
    private final TextField longitude = new TextField();
    private final Label attachmentName = ViewSupport.styled(new Label("No file selected"), "muted");
    private final Button removeAttachment = ViewSupport.ghostButton("Remove");
    private final VBox previewBox = new VBox();
    private final VBox feedback = new VBox();
    private Path attachment;

    public ReportFormView(IncidentManager manager, String reporterId, Runnable onSaved) {
        this.manager = manager;
        this.reporterId = reporterId;
        this.onSaved = onSaved;
        configureFields();
        setFitToWidth(true);
        getStyleClass().add("transparent-scroll");
        StackPane wrapper = new StackPane(createForm());
        wrapper.setAlignment(Pos.TOP_CENTER);
        wrapper.getStyleClass().add("page");
        setContent(wrapper);
    }

    private void configureFields() {
        category.getItems().setAll(WasteCategory.values());
        severity.getItems().setAll(Severity.values());
        category.setPromptText("Select category");
        severity.setPromptText("Select severity");
        category.setMaxWidth(Double.MAX_VALUE);
        severity.setMaxWidth(Double.MAX_VALUE);
        latitude.setPromptText("e.g. 13.7500");
        longitude.setPromptText("e.g. 121.0400");
        description.setPromptText("What did you see? Include landmarks, size of the spill or amount of waste.");
        description.setWrapText(true);
        description.setPrefRowCount(5);
        description.textProperty().addListener((obs, old, text) -> {
            int len = text == null ? 0 : text.trim().length();
            charCount.setText(len + (len == 1 ? " character" : " characters"));
        });
    }

    // Builds the three-step report form cards
    private VBox createForm() {
        String privacy = reporterId == null
                ? "You are reporting anonymously. Keep names and identifying details out of the text and"
                        + " attachments, including file metadata."
                : "This report will be saved to My Reports so you can follow its progress.";
        HBox countRow = new HBox(charCount);
        countRow.setAlignment(Pos.CENTER_RIGHT);
        VBox descField = ViewSupport.field("Description", new VBox(4, description, countRow));
        VBox what = ViewSupport.card(ViewSupport.sectionStep(1, "What did you find?"),
                row(ViewSupport.field("Waste category", category), ViewSupport.field("Severity", severity)),
                descField);
        VBox where = ViewSupport.card(ViewSupport.sectionStep(2, "Where is it?"),
                row(ViewSupport.field("Latitude (-90 to 90)", latitude),
                        ViewSupport.field("Longitude (-180 to 180)", longitude)));
        VBox evidence = ViewSupport.card(ViewSupport.sectionStep(3, "Evidence (optional)"),
                createAttachmentRow(), previewBox);
        Button submit = ViewSupport.primaryButton("Submit report");
        submit.setOnAction(event -> submit());
        HBox actions = new HBox(submit);
        actions.setAlignment(Pos.CENTER_RIGHT);
        VBox page = ViewSupport.page(ViewSupport.header("Report marine waste",
                        "Tell us what you saw and where. Responders use this to plan the cleanup."),
                ViewSupport.banner("info", privacy), feedback, what, where, evidence, actions);
        page.setMaxWidth(840);
        return page;
    }

    private HBox row(Node left, Node right) {
        HBox.setHgrow(left, Priority.ALWAYS);
        HBox.setHgrow(right, Priority.ALWAYS);
        HBox box = new HBox(16, left, right);
        box.getChildren().forEach(child -> ((VBox) child).setMaxWidth(Double.MAX_VALUE));
        return box;
    }

    private HBox createAttachmentRow() {
        Button choose = new Button("Choose photo or video");
        choose.setGraphic(Icons.of(Icons.PAPERCLIP, 14, "icon-primary"));
        choose.setOnAction(event -> {
            Path selected = ViewSupport.chooseFile(getScene().getWindow(), false);
            if (selected != null) {
                attachment = selected;
                attachmentName.setText(selected.getFileName().toString());
                removeAttachment.setVisible(true);
                updatePreview(selected);
            }
        });
        removeAttachment.setOnAction(event -> clearAttachment());
        removeAttachment.setVisible(false);
        HBox box = new HBox(12, choose, attachmentName, removeAttachment);
        box.setAlignment(Pos.CENTER_LEFT);
        return box;
    }

    private void updatePreview(Path file) {
        previewBox.getChildren().clear();
        if (file != null && ViewSupport.isPreviewableImage(file.toString()) && Files.isRegularFile(file)) {
            ImageView img = new ImageView(new Image(file.toUri().toString(), 260, 170, true, true, true));
            img.setPreserveRatio(true);
            VBox frame = ViewSupport.styled(new VBox(6,
                    ViewSupport.styled(new Label("PREVIEW"), "field-label"), img), "thumbnail");
            frame.setMaxWidth(VBox.USE_PREF_SIZE);
            previewBox.getChildren().add(frame);
            Motion.enter(frame);
        }
    }

    // Validates and saves the report, then resets the form and scrolls to the banner
    private void submit() {
        try {
            Location location = parseLocation();
            Report report = manager.submitReport(location, severity.getValue(), reporterId,
                    category.getValue(), description.getText().strip(), attachment);
            clearForm();
            feedback.getChildren().setAll(ViewSupport.banner("success", "Thank you! Your report was submitted."
                    + "  Reference: #" + report.getReportID().substring(0, 8)));
            setVvalue(0);
            onSaved.run();
        } catch (InvalidReportException | IOException e) {
            feedback.getChildren().setAll(ViewSupport.banner("danger", e.getMessage()));
            setVvalue(0);
        }
    }

    private Location parseLocation() throws InvalidReportException {
        try {
            return new Location(Double.parseDouble(latitude.getText().strip()),
                    Double.parseDouble(longitude.getText().strip()));
        } catch (NumberFormatException e) {
            throw new InvalidReportException("Enter numeric latitude and longitude using a decimal point.");
        }
    }

    private void clearForm() {
        category.getSelectionModel().clearSelection();
        severity.getSelectionModel().clearSelection();
        latitude.clear();
        longitude.clear();
        description.clear();
        clearAttachment();
    }

    private void clearAttachment() {
        attachment = null;
        attachmentName.setText("No file selected");
        removeAttachment.setVisible(false);
        previewBox.getChildren().clear();
    }
}
