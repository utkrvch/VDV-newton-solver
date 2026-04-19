package uz.vdw.ui;
import javafx.application.Application;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.text.*;
import javafx.stage.Stage;
import javafx.beans.property.*;

import uz.vdw.context.EquationContext;
import uz.vdw.exception.MaxIterationsExceededException;
import uz.vdw.model.GasInfo;
import uz.vdw.service.NyutonSolverService;
import uz.vdw.service.NyutonSolverService.IterationStep;
import uz.vdw.service.NyutonSolverService.SolverResult;

import java.util.ArrayList;
import java.util.List;
public class MainApp extends Application {
    private static final String BG_DARK  = "#0D1117";
    private static final String BG_CARD  = "#161B22";
    private static final String BG_INPUT = "#21262D";
    private static final String ACCENT   = "#58A6FF";
    private static final String GREEN    = "#3FB950";
    private static final String RED      = "#F85149";
    private static final String TEXT_PRI = "#E6EDF3";
    private static final String TEXT_SEC = "#8B949E";
    private static final String BORDER   = "#30363D";
    private final NyutonSolverService solver = new NyutonSolverService();
    private ComboBox<GasInfo> gasCombo;
    private TextField tempField, pressField, molField;
    private Label resultLabel, iterCountLabel, idealLabel, deviationLabel;
    private TableView<IterRow> iterTable;
    private InteractiveChart errorChart;
    private InteractiveChart profileChart;
    private TextArea logArea;
    public static void main(String[] args) { launch(args); }
    @Override
    public void start(Stage stage) {
        stage.setTitle("Van der Waals — Newton-Raphson Yechuvchi  ·  uz.vdw");
        BorderPane root = new BorderPane();
        root.setStyle("-fx-background-color: " + BG_DARK + ";");
        root.setTop(buildHeader());
        root.setCenter(buildMainContent());
        Scene scene = new Scene(root, 1300, 840);
        stage.setScene(scene);
        stage.setMinWidth(900);
        stage.setMinHeight(600);
        stage.show();
    }
    private VBox buildHeader() {
        Label title = new Label("Van der Waals Tenglamasi — Newton-Raphson Yechuvchi");
        title.setFont(Font.font("Monospaced", FontWeight.BOLD, 18));
        title.setTextFill(Color.web(ACCENT));
        Label subtitle = new Label(
            "  (P + an²/V²)(V − nb) = nRT   →   f(V) = 0   [Newton-Raphson usuli]");
        subtitle.setFont(Font.font("Monospaced", 12));
        subtitle.setTextFill(Color.web(TEXT_SEC));
        VBox box = new VBox(4, title, subtitle);
        box.setPadding(new Insets(18, 24, 12, 24));
        box.setStyle("-fx-background-color:" + BG_CARD + ";-fx-border-color:" + BORDER + ";-fx-border-width:0 0 1 0;");
        return box;
    }
    private SplitPane buildMainContent() {
        SplitPane split = new SplitPane();
        split.setStyle("-fx-background-color:" + BG_DARK + ";");
        split.getItems().addAll(buildInputPanel(), buildResultPanel());
        split.setDividerPositions(0.25);
        return split;
    }
    private VBox buildInputPanel() {
        VBox panel = new VBox(12);
        panel.setPadding(new Insets(16));
        panel.setStyle("-fx-background-color:" + BG_CARD + ";");
        panel.setPrefWidth(310);
        Label gasLbl = sectionLabel("Gaz tanlang");
        gasCombo = new ComboBox<>(FXCollections.observableArrayList(GasInfo.allGases()));
        gasCombo.setValue(GasInfo.CO2);
        gasCombo.setMaxWidth(Double.MAX_VALUE);
        styleCombo(gasCombo);
        Label constCard = new Label();
        constCard.setFont(Font.font("Monospaced", 11));
        constCard.setTextFill(Color.web(TEXT_SEC));
        constCard.setWrapText(true);
        Runnable updateConst = () -> {
            GasInfo g = gasCombo.getValue();
            if (g != null)
                constCard.setText("a = %.5f Pa·m⁶/mol²\nb = %.3e m³/mol\nM = %.3f g/mol"
                        .formatted(g.a(), g.b(), g.molarMass()));
        };
        gasCombo.setOnAction(e -> updateConst.run());
        updateConst.run();
        Label tempLbl  = sectionLabel("Harorat (°C)");
        tempField  = styledField("25");
        Label pressLbl = sectionLabel("Bosim (atm)");
        pressField = styledField("1");
        Label molLbl   = sectionLabel("Mol miqdori (mol)");
        molField   = styledField("1");
        Button solveBtn = new Button("▶  Hisoblash");
        solveBtn.setMaxWidth(Double.MAX_VALUE);
        solveBtn.setFont(Font.font("Monospaced", FontWeight.BOLD, 13));
        solveBtn.setStyle("-fx-background-color:" + ACCENT + ";-fx-text-fill:#0D1117;"
                + "-fx-background-radius:6;-fx-cursor:hand;-fx-padding:10 0;");
        solveBtn.setOnAction(e -> onSolve());
        Button clearBtn = new Button("✕  Tozalash");
        clearBtn.setMaxWidth(Double.MAX_VALUE);
        clearBtn.setFont(Font.font("Monospaced", 12));
        clearBtn.setStyle("-fx-background-color:" + BG_INPUT + ";-fx-text-fill:" + TEXT_SEC
                + ";-fx-background-radius:6;-fx-cursor:hand;-fx-border-color:" + BORDER + ";-fx-border-radius:6;");
        clearBtn.setOnAction(e -> onClear());
        Label formula = new Label("f(V) = (P + an²/V²)(V−nb) − nRT");
        Label fderiv  = new Label("f'(V) = P − an²/V² + 2an³b/V³");
        for (Label l : new Label[]{formula, fderiv}) {
            l.setFont(Font.font("Monospaced", 10));
            l.setTextFill(Color.web(TEXT_SEC));
            l.setWrapText(true);
        }
        panel.getChildren().addAll(
                gasLbl, gasCombo, constCard, new Separator(),
                tempLbl, tempField, pressLbl, pressField, molLbl, molField,
                solveBtn, clearBtn, new Separator(), formula, fderiv);
        return panel;
    }
    private TabPane buildResultPanel() {
        TabPane tabs = new TabPane();
        tabs.setStyle("-fx-background-color:" + BG_DARK + ";");
        tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        tabs.getTabs().addAll(
                buildSummaryTab(),
                buildIterTableTab(),
                buildErrorChartTab(),
                buildProfileChartTab(),
                buildLogTab()
        );
        return tabs;
    }
    private Tab buildSummaryTab() {
        GridPane grid = new GridPane();
        grid.setHgap(16); grid.setVgap(12);
        grid.setPadding(new Insets(24));
        grid.setStyle("-fx-background-color:" + BG_DARK + ";");
        resultLabel    = bigLabel("—");
        iterCountLabel = infoLabel("—");
        idealLabel     = infoLabel("—");
        deviationLabel = infoLabel("—");
        grid.add(cardBox("Van der Waals hajm (litr)",   resultLabel),    0, 0);
        grid.add(cardBox("Iteratsiyalar soni",           iterCountLabel), 1, 0);
        grid.add(cardBox("Ideal gaz hajmi (litr)",       idealLabel),    0, 1);
        grid.add(cardBox("Og'ish (VdW − Ideal)",         deviationLabel),1, 1);
        ColumnConstraints cc = new ColumnConstraints();
        cc.setPercentWidth(50);
        grid.getColumnConstraints().addAll(cc, cc);
        return new Tab("📊  Xulosa", grid);
    }
    private Tab buildIterTableTab() {
        iterTable = new TableView<>();
        iterTable.setStyle("-fx-background-color:" + BG_DARK + ";-fx-border-color:" + BORDER + ";");
        iterTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        iterTable.getColumns().addAll(
                makeCol("№",        "iteration",  55),
                makeCol("V (m³)",   "volumeStr",  155),
                makeCol("f(V)",     "fValueStr",  155),
                makeCol("f'(V)",    "fPrimeStr",  155),
                makeCol("Δ = f/f'", "correction", 135),
                makeCol("|f(V)|",   "error",      125)
        );
        VBox box = new VBox(iterTable);
        VBox.setVgrow(iterTable, Priority.ALWAYS);
        box.setStyle("-fx-background-color:" + BG_DARK + ";");
        return new Tab("🔢  Iteratsiya jadvali", box);
    }
    private Tab buildErrorChartTab() {
        errorChart = new InteractiveChart();
        errorChart.setLabels("Iteratsiya №", "log₁₀(|f(V)|)", "Newton-Raphson yaqinlashuvi");
        Label hint = new Label("🖱  Sichqoncha: tortish = ko'chirish  |  Scroll = zoom");
        hint.setFont(Font.font("Monospaced", 10));
        hint.setTextFill(Color.web(TEXT_SEC));
        hint.setPadding(new Insets(3, 8, 3, 8));
        VBox box = new VBox(4, hint, errorChart);
        VBox.setVgrow(errorChart, Priority.ALWAYS);
        box.setStyle("-fx-background-color:" + BG_DARK + ";");
        return new Tab("📈  Yaqinlashuv grafigi", box);
    }
    private Tab buildProfileChartTab() {
        profileChart = new InteractiveChart();
        profileChart.setLabels("Harorat (K)", "Hajm (L)", "T–V profili (bosim doimiy)");
        Label hint = new Label("🖱  Sichqoncha: tortish = ko'chirish  |  Scroll = zoom");
        hint.setFont(Font.font("Monospaced", 10));
        hint.setTextFill(Color.web(TEXT_SEC));
        hint.setPadding(new Insets(3, 8, 3, 8));
        VBox box = new VBox(4, hint, profileChart);
        VBox.setVgrow(profileChart, Priority.ALWAYS);
        box.setStyle("-fx-background-color:" + BG_DARK + ";");
        return new Tab("🌡  T–V Profil", box);
    }
    private Tab buildLogTab() {
        logArea = new TextArea();
        logArea.setEditable(false);
        logArea.setFont(Font.font("Monospaced", 12));
        logArea.setStyle("-fx-background-color:" + BG_DARK + ";-fx-text-fill:" + GREEN
                + ";-fx-border-color:" + BORDER + ";");
        logArea.setText("═══════════════════════════════════════\n"
                      + "  Van der Waals — Newton-Raphson\n"
                      + "  Parametrlarni kiriting va hisoblang.\n"
                      + "═══════════════════════════════════════\n");
        VBox box = new VBox(logArea);
        VBox.setVgrow(logArea, Priority.ALWAYS);
        return new Tab("📋  Log", box);
    }
    private void onSolve() {
        try {
            double tempC   = Double.parseDouble(tempField.getText().trim());
            double presAtm = Double.parseDouble(pressField.getText().trim());
            double mols    = Double.parseDouble(molField.getText().trim());
            GasInfo gas    = gasCombo.getValue();
            if (gas == null) { showError("Gaz tanlanmagan!"); return; }
            EquationContext ctx = EquationContext.fromCelsius(tempC, presAtm * 101_325.0, mols);
            SolverResult result = solver.solve(gas, ctx);
            double idealVol  = solver.idealGasVolume(ctx) * 1000.0;
            double deviation = result.volumeLiters() - idealVol;
            resultLabel.setText("%.6f  L".formatted(result.volumeLiters()));
            iterCountLabel.setText("%d  qadam".formatted(result.iterations()));
            idealLabel.setText("%.6f  L".formatted(idealVol));
            deviationLabel.setText((deviation >= 0 ? "+" : "") + "%.6f  L".formatted(deviation));
            deviationLabel.setTextFill(deviation >= 0 ? Color.web(GREEN) : Color.web(RED));
            ObservableList<IterRow> rows = FXCollections.observableArrayList();
            for (IterationStep s : result.steps()) rows.add(new IterRow(s));
            iterTable.setItems(rows);
            List<double[]> errorPts = new ArrayList<>();
            for (IterationStep s : result.steps()) {
                if (s.error() > 0)
                    errorPts.add(new double[]{ s.iteration(), Math.log10(s.error()) });
            }
            errorChart.clearSeries();
            errorChart.addSeries(new InteractiveChart.Series(
                    gas.formula() + " |f(V)|",
                    errorPts,
                    Color.web(ACCENT),
                    2.2
            ));
            errorChart.autoFit();
            double tMin = Math.max(80, ctx.getTemperatureK() - 350);
            double tMax = ctx.getTemperatureK() + 350;
            List<double[]> vdwPts   = solver.computeTempVolumeProfile(gas, ctx, tMin, tMax, 120);
            List<double[]> idealPts = new ArrayList<>();
            for (double[] pt : vdwPts) {
                double T = pt[0];
                double Vi = (mols * EquationContext.R * T) / (presAtm * 101_325.0) * 1000.0;
                idealPts.add(new double[]{ T, Vi });
            }
            profileChart.clearSeries();
            profileChart.addSeries(new InteractiveChart.Series(
                    "Van der Waals — " + gas.formula(),
                    vdwPts,
                    Color.web(gas.color()),
                    2.5
            ));
            profileChart.addSeries(new InteractiveChart.Series(
                    "Ideal gaz",
                    idealPts,
                    Color.web("#8B949E"),
                    1.8
            ));
            List<double[]> curPt = List.of(new double[]{
                    ctx.getTemperatureK(), result.volumeLiters() });
            profileChart.addSeries(new InteractiveChart.Series(
                    "Joriy nuqta",
                    curPt,
                    Color.web("#F85149"),
                    6
            ));
            profileChart.autoFit();
            appendLog(ctx, gas, result, idealVol, deviation);
        } catch (NumberFormatException ex) {
            showError("Raqam kiritishda xato:\n" + ex.getMessage());
        } catch (MaxIterationsExceededException ex) {
            showError("Iteratsiya chegarasi oshdi:\n" + ex.getMessage());
            appendLogError(ex.getMessage());
        } catch (ArithmeticException ex) {
            showError("Arifmetik xato:\n" + ex.getMessage());
            appendLogError(ex.getMessage());
        } catch (IllegalArgumentException ex) {
            showError("Parametr xatosi:\n" + ex.getMessage());
            appendLogError(ex.getMessage());
        }
    }
    private void onClear() {
        tempField.setText("25"); pressField.setText("1"); molField.setText("1");
        resultLabel.setText("—"); iterCountLabel.setText("—");
        idealLabel.setText("—");  deviationLabel.setText("—");
        iterTable.getItems().clear();
        errorChart.clearSeries();   errorChart.redraw();
        profileChart.clearSeries(); profileChart.redraw();
        logArea.setText("Tozalandi.\n");
    }
    private void appendLog(EquationContext ctx, GasInfo gas,
                            SolverResult res, double idealVol, double dev) {
        logArea.appendText("""
═══════════════════════════════════════════════════
  GAZ            : %s (%s)
  a              : %.5f Pa·m⁶/mol²
  b              : %.3e m³/mol
───────────────────────────────────────────────────
  Harorat        : %.2f K  (%.2f °C)
  Bosim          : %.2f Pa  (%.6f atm)
  Mol miqdori    : %.4f mol
───────────────────────────────────────────────────
  VdW hajm       : %.8f m³  =  %.6f L
  Ideal hajm     : %.6f L
  Og'ish         : %+.6f L
  Iteratsiyalar  : %d
═══════════════════════════════════════════════════
""".formatted(gas.name(), gas.formula(), gas.a(), gas.b(),
              ctx.getTemperatureK(), ctx.getTemperatureC(),
              ctx.getPressurePa(), ctx.getPressureAtm(),
              ctx.getMolCount(), res.volumeM3(), res.volumeLiters(),
              idealVol, dev, res.iterations()));
    }
    private void appendLogError(String msg) {
        logArea.appendText("\n[XATO] " + msg + "\n");
    }
    private void showError(String msg) {
        Alert a = new Alert(Alert.AlertType.ERROR, msg, ButtonType.OK);
        a.setHeaderText("Xato yuz berdi");
        a.showAndWait();
    }
    private Label sectionLabel(String text) {
        Label l = new Label(text);
        l.setFont(Font.font("Monospaced", FontWeight.BOLD, 11));
        l.setTextFill(Color.web(TEXT_SEC));
        return l;
    }
    private TextField styledField(String def) {
        TextField tf = new TextField(def);
        tf.setFont(Font.font("Monospaced", 13));
        tf.setStyle("-fx-background-color:" + BG_INPUT + ";-fx-text-fill:" + TEXT_PRI
                + ";-fx-border-color:" + BORDER + ";-fx-border-radius:4;-fx-background-radius:4;");
        return tf;
    }
    private void styleCombo(ComboBox<?> cb) {
        cb.setStyle("-fx-background-color:" + BG_INPUT + ";-fx-text-fill:" + TEXT_PRI
                + ";-fx-border-color:" + BORDER + ";-fx-border-radius:4;");
    }
    private Label bigLabel(String t) {
        Label l = new Label(t);
        l.setFont(Font.font("Monospaced", FontWeight.BOLD, 22));
        l.setTextFill(Color.web(ACCENT));
        return l;
    }
    private Label infoLabel(String t) {
        Label l = new Label(t);
        l.setFont(Font.font("Monospaced", FontWeight.BOLD, 16));
        l.setTextFill(Color.web(TEXT_PRI));
        return l;
    }
    private VBox cardBox(String title, Label value) {
        Label t = new Label(title);
        t.setFont(Font.font("Monospaced", 11));
        t.setTextFill(Color.web(TEXT_SEC));
        VBox box = new VBox(6, t, value);
        box.setPadding(new Insets(16));
        box.setStyle("-fx-background-color:" + BG_CARD + ";-fx-background-radius:8;"
                + "-fx-border-color:" + BORDER + ";-fx-border-radius:8;");
        box.setMaxWidth(Double.MAX_VALUE);
        return box;
    }
    private <S> TableColumn<S, ?> makeCol(String title, String prop, double width) {
        TableColumn<S, String> col = new TableColumn<>(title);
        col.setCellValueFactory(new PropertyValueFactory<>(prop));
        col.setPrefWidth(width);
        col.setStyle("-fx-alignment:CENTER;");
        return col;
    }
    public static class IterRow {
        private final SimpleIntegerProperty iteration;
        private final SimpleStringProperty  volumeStr, fValueStr, fPrimeStr, correction, error;
        public IterRow(IterationStep s) {
            iteration  = new SimpleIntegerProperty(s.iteration());
            volumeStr  = new SimpleStringProperty("%.8e".formatted(s.volume()));
            fValueStr  = new SimpleStringProperty("%.6e".formatted(s.fValue()));
            fPrimeStr  = new SimpleStringProperty("%.6e".formatted(s.fPrime()));
            correction = new SimpleStringProperty("%.6e".formatted(s.correction()));
            error      = new SimpleStringProperty("%.4e".formatted(s.error()));
        }
        public int    getIteration()  { return iteration.get(); }
        public String getVolumeStr()  { return volumeStr.get(); }
        public String getFValueStr()  { return fValueStr.get(); }
        public String getFPrimeStr()  { return fPrimeStr.get(); }
        public String getCorrection() { return correction.get(); }
        public String getError()      { return error.get(); }
    }
}