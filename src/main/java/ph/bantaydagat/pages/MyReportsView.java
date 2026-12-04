package ph.bantaydagat.pages;

import java.util.Comparator;
import java.util.List;
import javafx.scene.control.Label;
import javafx.scene.control.SplitPane;
import javafx.scene.control.TableView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import ph.bantaydagat.IncidentManager;
import ph.bantaydagat.Report;
import ph.bantaydagat.Status;
import ph.bantaydagat.shared.ReportDetailsCard;
import ph.bantaydagat.shared.ViewSupport;

// Read-only history of reports submitted by the signed-in citizen
public final class MyReportsView extends VBox {
    private final IncidentManager manager;
    private final String citizenId;
    private final TableView<Report> table = ViewSupport.reportTable();
    private final ReportDetailsCard details;
    private final Label totalCount = ViewSupport.styled(new Label("0"), "stat-chip-value");
    private final Label activeCount = ViewSupport.styled(new Label("0"), "stat-chip-value");
    private final Label resolvedCount = ViewSupport.styled(new Label("0"), "stat-chip-value");

    public MyReportsView(IncidentManager manager, String citizenId) {
        this.manager = manager;
        this.citizenId = citizenId;
        this.details = new ReportDetailsCard(manager);
        table.getSelectionModel().selectedItemProperty().addListener((obs, previous, current) ->
                details.show(current));
        HBox stats = new HBox(12,
                statChip("SUBMITTED", totalCount),
                statChip("IN PROGRESS", activeCount),
                statChip("RESOLVED", resolvedCount));
        SplitPane split = new SplitPane(table, details);
        split.setDividerPositions(0.58);
        VBox page = ViewSupport.page(ViewSupport.header("My reports",
                "Track the status and cleanup progress of everything you have reported."), stats, split);
        VBox.setVgrow(split, Priority.ALWAYS);
        VBox.setVgrow(page, Priority.ALWAYS);
        getChildren().add(page);
        refresh();
    }

    private HBox statChip(String label, Label value) {
        VBox content = new VBox(2, ViewSupport.styled(new Label(label), "stat-chip-label"), value);
        HBox chip = ViewSupport.styled(new HBox(content), "stat-chip");
        chip.setMinWidth(130);
        return chip;
    }

    // Reloads the citizen's reports (newest first) and updates summary counts
    public void refresh() {
        List<Report> mine = manager.reportsByReporter(citizenId).stream()
                .sorted(Comparator.comparing(Report::getTimestamp).reversed()).toList();
        long resolved = mine.stream().filter(report -> report.getStatus() == Status.RESOLVED).count();
        totalCount.setText(String.valueOf(mine.size()));
        activeCount.setText(String.valueOf(mine.size() - resolved));
        resolvedCount.setText(String.valueOf(resolved));
        table.getItems().setAll(mine);
    }
}
