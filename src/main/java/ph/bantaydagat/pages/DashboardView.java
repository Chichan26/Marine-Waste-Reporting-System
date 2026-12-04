package ph.bantaydagat.pages;

import java.util.List;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.CategoryAxis;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.PieChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.util.Duration;
import ph.bantaydagat.IncidentManager;
import ph.bantaydagat.Report;
import ph.bantaydagat.Severity;
import ph.bantaydagat.Status;
import ph.bantaydagat.WasteCategory;
import ph.bantaydagat.shared.Motion;
import ph.bantaydagat.shared.ViewSupport;

// Admin overview with KPI summary cards, active/resolved pie chart, and category bar chart
public final class DashboardView extends ScrollPane {
    private final IncidentManager manager;
    private final Label total = kpiValue();
    private final Label active = kpiValue();
    private final Label critical = kpiValue();
    private final Label resolvedRate = kpiValue();
    private final long[] kpiShown = new long[4];
    private final long[] kpiTarget = new long[4];
    private boolean noReports;
    private final PieChart statusChart = new PieChart();
    private final BarChart<String, Number> categoryChart = new BarChart<>(new CategoryAxis(), new NumberAxis());

    public DashboardView(IncidentManager manager) {
        this.manager = manager;
        configureCharts();
        HBox kpis = new HBox(16,
                kpiCard("TOTAL REPORTS", "All incidents logged", total, "ocean"),
                kpiCard("ACTIVE INCIDENTS", "Awaiting resolution", active, "amber"),
                kpiCard("CRITICAL OPEN", "Requires urgent dispatch", critical, "red"),
                kpiCard("RESOLUTION RATE", "Share of reports closed", resolvedRate, "green"));
        VBox pieCard = chartCard("Active vs. resolved", "Current workload split across all incidents.", statusChart);
        VBox barCard = chartCard("Reports by waste category", "Distribution of reported marine waste types.",
                categoryChart);
        HBox charts = new HBox(16, pieCard, barCard);
        HBox.setHgrow(pieCard, Priority.ALWAYS);
        HBox.setHgrow(barCard, Priority.ALWAYS);
        pieCard.setPrefWidth(380);
        barCard.setPrefWidth(560);
        setContent(ViewSupport.page(ViewSupport.header("Incident dashboard",
                "A live overview of marine waste reports across all areas."), kpis, charts));
        setFitToWidth(true);
        getStyleClass().add("transparent-scroll");
        refresh();
        // Replay the KPI count-up whenever the dashboard becomes visible
        sceneProperty().addListener((obs, old, scene) -> {
            if (scene != null) {
                animateKpis(true);
            }
        });
    }

    private void configureCharts() {
        statusChart.setAnimated(false);
        statusChart.setLabelsVisible(false);
        statusChart.setMinWidth(250);
        statusChart.setPrefHeight(310);
        categoryChart.getYAxis().setLabel("Reports");
        categoryChart.getXAxis().setTickLabelRotation(-32);
        categoryChart.setAnimated(false);
        categoryChart.setLegendVisible(false);
        categoryChart.setMinWidth(380);
        categoryChart.setPrefHeight(310);
    }

    private VBox chartCard(String title, String subtitle, Node chart) {
        Label sub = ViewSupport.styled(new Label(subtitle), "kpi-caption");
        VBox header = new VBox(2, ViewSupport.sectionTitle(title), sub);
        VBox card = ViewSupport.card(header, chart);
        card.setSpacing(10);
        return card;
    }

    private VBox kpiCard(String label, String caption, Label value, String accent) {
        Region dot = ViewSupport.styled(new Region(), "kpi-dot");
        dot.getStyleClass().add("kpi-dot-" + accent);
        HBox topRow = new HBox(7, dot, ViewSupport.styled(new Label(label), "kpi-label"));
        topRow.setAlignment(Pos.CENTER_LEFT);
        Label note = ViewSupport.styled(new Label(caption), "kpi-caption");
        VBox card = ViewSupport.card(topRow, value, note);
        card.setSpacing(5);
        card.getStyleClass().addAll("kpi-card", "card-interactive", "kpi-accent-" + accent);
        Motion.hoverLift(card);
        card.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(card, Priority.ALWAYS);
        return card;
    }

    private static Label kpiValue() {
        return ViewSupport.styled(new Label("0"), "kpi-value");
    }

    // Recomputes all KPIs and charts from the latest report snapshot
    public void refresh() {
        List<Report> reports = manager.getReports();
        updateKpis(reports);
        updateStatusChart(reports);
        updateCategoryChart(reports);
    }

    private void updateKpis(List<Report> reports) {
        long resolved = reports.stream().filter(report -> report.getStatus() == Status.RESOLVED).count();
        long criticalOpen = reports.stream().filter(report -> report.getStatus() != Status.RESOLVED
                && report.getSeverityLevel() == Severity.CRITICAL).count();
        kpiTarget[0] = reports.size();
        kpiTarget[1] = reports.size() - resolved;
        kpiTarget[2] = criticalOpen;
        kpiTarget[3] = reports.isEmpty() ? 0 : Math.round(100.0 * resolved / reports.size());
        noReports = reports.isEmpty();
        animateKpis(false);
    }

    private void animateKpis(boolean fromZero) {
        Label[] labels = {total, active, critical, resolvedRate};
        for (int i = 0; i < labels.length; i++) {
            long from = fromZero ? 0 : kpiShown[i];
            kpiShown[i] = kpiTarget[i];
            if (i == 3 && noReports) {
                Motion.countUp(labels[i], 0, 0, value -> "—");
            } else {
                Motion.countUp(labels[i], from, kpiTarget[i], i == 3 ? value -> value + "%" : String::valueOf);
            }
        }
    }

    private void updateStatusChart(List<Report> reports) {
        long resolved = reports.stream().filter(report -> report.getStatus() == Status.RESOLVED).count();
        long open = reports.size() - resolved;
        int totalCount = reports.size();
        PieChart.Data activeSlice = new PieChart.Data("Active (" + open + ")", open);
        PieChart.Data resolvedSlice = new PieChart.Data("Resolved (" + resolved + ")", resolved);
        statusChart.getData().setAll(activeSlice, resolvedSlice);
        installTooltip(activeSlice.getNode(), formatSlice("Active", open, totalCount));
        installTooltip(resolvedSlice.getNode(), formatSlice("Resolved", resolved, totalCount));
    }

    private static String formatSlice(String label, long count, int total) {
        long pct = total == 0 ? 0 : Math.round(100.0 * count / total);
        return label + ": " + count + " (" + pct + "%)";
    }

    private void updateCategoryChart(List<Report> reports) {
        XYChart.Series<String, Number> series = new XYChart.Series<>();
        for (WasteCategory category : WasteCategory.values()) {
            long count = reports.stream().filter(report -> report.getCategory() == category).count();
            XYChart.Data<String, Number> point = new XYChart.Data<>(category.toString(), count);
            point.nodeProperty().addListener((obs, old, node) ->
                    installTooltip(node, category + ": " + count + (count == 1 ? " report" : " reports")));
            series.getData().add(point);
        }
        categoryChart.getData().clear();
        categoryChart.getData().add(series);
        for (XYChart.Data<String, Number> point : series.getData()) {
            long count = point.getYValue().longValue();
            installTooltip(point.getNode(), point.getXValue() + ": " + count + (count == 1 ? " report" : " reports"));
        }
    }

    private static void installTooltip(Node node, String text) {
        if (node == null) {
            return;
        }
        Tooltip tip = new Tooltip(text);
        tip.setShowDelay(Duration.millis(120));
        Tooltip.install(node, tip);
    }
}
