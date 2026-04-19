package uz.vdw.ui;
import javafx.geometry.VPos;
import javafx.scene.Cursor;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.input.MouseEvent;
import javafx.scene.input.ScrollEvent;
import javafx.scene.layout.Pane;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.TextAlignment;

import java.util.ArrayList;
import java.util.List;
public class InteractiveChart extends Pane {
    private double viewMinX = -1;
    private double viewMaxX =  10;
    private double viewMinY = -1;
    private double viewMaxY =  10;
    private double dragStartX, dragStartY;
    private double dragViewMinX, dragViewMaxX, dragViewMinY, dragViewMaxY;
    private boolean dragging = false;
    private final Canvas canvas = new Canvas();
    public static class Series {
        public final String name;
        public final List<double[]> points;
        public final Color color;
        public final double strokeWidth;
        public Series(String name, List<double[]> points, Color color, double strokeWidth) {
            this.name        = name;
            this.points      = points;
            this.color       = color;
            this.strokeWidth = strokeWidth;
        }
    }
    private final List<Series> seriesList = new ArrayList<>();
    private String xLabel = "X";
    private String yLabel = "Y";
    private String chartTitle = "";
    public InteractiveChart() {
        canvas.widthProperty().bind(widthProperty());
        canvas.heightProperty().bind(heightProperty());
        getChildren().add(canvas);
        canvas.widthProperty().addListener(e -> redraw());
        canvas.heightProperty().addListener(e -> redraw());
        canvas.setOnMousePressed(this::onMousePressed);
        canvas.setOnMouseDragged(this::onMouseDragged);
        canvas.setOnMouseReleased(e -> dragging = false);
        canvas.setOnScroll(this::onScroll);
        canvas.setOnMouseEntered(e -> canvas.setCursor(Cursor.CROSSHAIR));
    }
    public void setLabels(String xLabel, String yLabel, String title) {
        this.xLabel     = xLabel;
        this.yLabel     = yLabel;
        this.chartTitle = title;
        redraw();
    }
    public void clearSeries() {
        seriesList.clear();
    }
    public void addSeries(Series s) {
        seriesList.add(s);
    }
    public void autoFit() {
        if (seriesList.isEmpty()) return;
        double minX = Double.MAX_VALUE, maxX = -Double.MAX_VALUE;
        double minY = Double.MAX_VALUE, maxY = -Double.MAX_VALUE;
        for (Series s : seriesList) {
            for (double[] pt : s.points) {
                if (Double.isFinite(pt[0]) && Double.isFinite(pt[1])) {
                    minX = Math.min(minX, pt[0]);
                    maxX = Math.max(maxX, pt[0]);
                    minY = Math.min(minY, pt[1]);
                    maxY = Math.max(maxY, pt[1]);
                }
            }
        }
        if (minX == Double.MAX_VALUE) return;
        double padX = (maxX - minX) * 0.08 + 1e-6;
        double padY = (maxY - minY) * 0.10 + 1e-6;
        viewMinX = minX - padX;
        viewMaxX = maxX + padX;
        viewMinY = minY - padY;
        viewMaxY = maxY + padY;
        redraw();
    }
    private double toScreenX(double mathX) {
        double w = canvas.getWidth();
        return (mathX - viewMinX) / (viewMaxX - viewMinX) * w;
    }
    private double toScreenY(double mathY) {
        double h = canvas.getHeight();
        return h - (mathY - viewMinY) / (viewMaxY - viewMinY) * h;
    }
    private double toMathX(double screenX) {
        return viewMinX + screenX / canvas.getWidth() * (viewMaxX - viewMinX);
    }
    private double toMathY(double screenY) {
        double h = canvas.getHeight();
        return viewMinY + (h - screenY) / h * (viewMaxY - viewMinY);
    }
    public void redraw() {
        double w = canvas.getWidth();
        double h = canvas.getHeight();
        if (w <= 0 || h <= 0) return;
        GraphicsContext gc = canvas.getGraphicsContext2D();
        gc.clearRect(0, 0, w, h);
        gc.setFill(Color.web("#0D1117"));
        gc.fillRect(0, 0, w, h);
        drawGrid(gc, w, h);
        drawAxes(gc, w, h);
        drawSeries(gc);
        drawLegend(gc, w, h);
        drawTitle(gc, w);
    }
    private void drawGrid(GraphicsContext gc, double w, double h) {
        double xStep = niceStep(viewMaxX - viewMinX, 8);
        double yStep = niceStep(viewMaxY - viewMinY, 6);
        gc.setStroke(Color.web("#1E2A38"));
        gc.setLineWidth(1);
        double xStart = Math.ceil(viewMinX / xStep) * xStep;
        for (double x = xStart; x <= viewMaxX + xStep * 0.01; x += xStep) {
            double sx = toScreenX(x);
            gc.strokeLine(sx, 0, sx, h);
        }
        double yStart = Math.ceil(viewMinY / yStep) * yStep;
        for (double y = yStart; y <= viewMaxY + yStep * 0.01; y += yStep) {
            double sy = toScreenY(y);
            gc.strokeLine(0, sy, w, sy);
        }
    }
    private void drawAxes(GraphicsContext gc, double w, double h) {
        double xStep = niceStep(viewMaxX - viewMinX, 8);
        double yStep = niceStep(viewMaxY - viewMinY, 6);
        double yZero = toScreenY(0);
        boolean xAxisVisible = yZero >= 0 && yZero <= h;
        if (xAxisVisible) {
            gc.setStroke(Color.web("#58A6FF", 0.7));
            gc.setLineWidth(1.5);
            gc.strokeLine(0, yZero, w, yZero);
        }
        double xZero = toScreenX(0);
        boolean yAxisVisible = xZero >= 0 && xZero <= w;
        if (yAxisVisible) {
            gc.setStroke(Color.web("#58A6FF", 0.7));
            gc.setLineWidth(1.5);
            gc.strokeLine(xZero, 0, xZero, h);
        }
        gc.setFill(Color.web("#8B949E"));
        gc.setFont(Font.font("Monospaced", 10));
        gc.setTextAlign(TextAlignment.CENTER);
        gc.setTextBaseline(VPos.TOP);
        double labelY = xAxisVisible ? Math.min(yZero + 4, h - 14) : h - 16;
        double xStart = Math.ceil(viewMinX / xStep) * xStep;
        for (double x = xStart; x <= viewMaxX + xStep * 0.01; x += xStep) {
            if (Math.abs(x) < xStep * 0.01) continue;
            double sx = toScreenX(x);
            if (sx < 20 || sx > w - 5) continue;
            gc.fillText(formatAxisLabel(x), sx, labelY);
            if (xAxisVisible) {
                gc.setStroke(Color.web("#58A6FF", 0.5));
                gc.setLineWidth(1);
                gc.strokeLine(sx, yZero - 3, sx, yZero + 3);
            }
        }
        gc.setTextAlign(TextAlignment.RIGHT);
        gc.setTextBaseline(VPos.CENTER);
        double labelX = yAxisVisible ? Math.max(xZero - 5, 38) : 38;
        double yStart = Math.ceil(viewMinY / yStep) * yStep;
        for (double y = yStart; y <= viewMaxY + yStep * 0.01; y += yStep) {
            if (Math.abs(y) < yStep * 0.01) continue;
            double sy = toScreenY(y);
            if (sy < 5 || sy > h - 5) continue;
            gc.setFill(Color.web("#8B949E"));
            gc.fillText(formatAxisLabel(y), labelX, sy);
            if (yAxisVisible) {
                gc.setStroke(Color.web("#58A6FF", 0.5));
                gc.setLineWidth(1);
                gc.strokeLine(xZero - 3, sy, xZero + 3, sy);
            }
        }
        gc.setFill(Color.web("#8B949E"));
        gc.setFont(Font.font("Monospaced", 11));
        gc.setTextAlign(TextAlignment.RIGHT);
        gc.setTextBaseline(VPos.BOTTOM);
        gc.fillText(xLabel, w - 4, yAxisVisible ? Math.max(yZero - 4, 12) : h - 2);
        gc.setTextAlign(TextAlignment.LEFT);
        gc.setTextBaseline(VPos.TOP);
        gc.fillText(yLabel, xAxisVisible ? Math.max(xZero + 4, 4) : 4, 4);
    }
    private void drawSeries(GraphicsContext gc) {
        double w = canvas.getWidth();
        double h = canvas.getHeight();
        for (Series s : seriesList) {
            if (s.points.isEmpty()) continue;
            gc.setStroke(s.color);
            gc.setLineWidth(s.strokeWidth);
            gc.setLineCap(javafx.scene.shape.StrokeLineCap.ROUND);
            gc.setLineJoin(javafx.scene.shape.StrokeLineJoin.ROUND);
            gc.beginPath();
            boolean moved = false;
            for (int i = 0; i < s.points.size(); i++) {
                double[] pt = s.points.get(i);
                if (!Double.isFinite(pt[0]) || !Double.isFinite(pt[1])) {
                    moved = false;
                    continue;
                }
                double sx = toScreenX(pt[0]);
                double sy = toScreenY(pt[1]);
                if (i > 0 && moved) {
                    double[] prev = s.points.get(i - 1);
                    double psx = toScreenX(prev[0]);
                    double psy = toScreenY(prev[1]);
                    double dist = Math.hypot(sx - psx, sy - psy);
                    if (dist > Math.max(w, h) * 1.5) {
                        gc.stroke();
                        gc.beginPath();
                        moved = false;
                    }
                }
                if (!moved) {
                    gc.moveTo(sx, sy);
                    moved = true;
                } else {
                    gc.lineTo(sx, sy);
                }
            }
            gc.stroke();
        }
    }
    private void drawLegend(GraphicsContext gc, double w, double h) {
        if (seriesList.isEmpty()) return;
        double x = w - 20;
        double y = 24;
        gc.setFont(Font.font("Monospaced", 11));
        double boxW = 0;
        for (Series s : seriesList) {
            boxW = Math.max(boxW, s.name.length() * 6.8 + 28);
        }
        double boxH = seriesList.size() * 18 + 10;
        double boxX = x - boxW - 4;
        double boxY = y - 6;
        gc.setFill(Color.web("#161B22", 0.88));
        gc.fillRoundRect(boxX, boxY, boxW + 4, boxH, 6, 6);
        gc.setStroke(Color.web("#30363D"));
        gc.setLineWidth(1);
        gc.strokeRoundRect(boxX, boxY, boxW + 4, boxH, 6, 6);
        for (Series s : seriesList) {
            gc.setStroke(s.color);
            gc.setLineWidth(2.2);
            gc.strokeLine(boxX + 8, y, boxX + 22, y);
            gc.setFill(s.color);
            gc.setTextAlign(TextAlignment.LEFT);
            gc.setTextBaseline(VPos.CENTER);
            gc.fillText(s.name, boxX + 26, y);
            y += 18;
        }
    }
    private void drawTitle(GraphicsContext gc, double w) {
        if (chartTitle.isEmpty()) return;
        gc.setFill(Color.web("#E6EDF3", 0.9));
        gc.setFont(Font.font("Monospaced", 13));
        gc.setTextAlign(TextAlignment.CENTER);
        gc.setTextBaseline(VPos.TOP);
        gc.fillText(chartTitle, w / 2, 6);
    }
    private void onMousePressed(MouseEvent e) {
        dragging    = true;
        dragStartX  = e.getX();
        dragStartY  = e.getY();
        dragViewMinX = viewMinX;
        dragViewMaxX = viewMaxX;
        dragViewMinY = viewMinY;
        dragViewMaxY = viewMaxY;
        canvas.setCursor(javafx.scene.Cursor.CLOSED_HAND);
    }
    private void onMouseDragged(MouseEvent e) {
        if (!dragging) return;
        double dx = e.getX() - dragStartX;
        double dy = e.getY() - dragStartY;
        double rangeX = dragViewMaxX - dragViewMinX;
        double rangeY = dragViewMaxY - dragViewMinY;
        double shiftX = -dx / canvas.getWidth()  * rangeX;
        double shiftY =  dy / canvas.getHeight() * rangeY;
        viewMinX = dragViewMinX + shiftX;
        viewMaxX = dragViewMaxX + shiftX;
        viewMinY = dragViewMinY + shiftY;
        viewMaxY = dragViewMaxY + shiftY;
        redraw();
    }
    private void onScroll(ScrollEvent e) {
        double factor = e.getDeltaY() > 0 ? 0.85 : 1.0 / 0.85;
        double mx = toMathX(e.getX());
        double my = toMathY(e.getY());
        viewMinX = mx + (viewMinX - mx) * factor;
        viewMaxX = mx + (viewMaxX - mx) * factor;
        viewMinY = my + (viewMinY - my) * factor;
        viewMaxY = my + (viewMaxY - my) * factor;
        redraw();
    }
    private double niceStep(double range, int targetCount) {
        double raw = range / targetCount;
        double mag = Math.pow(10, Math.floor(Math.log10(raw)));
        double norm = raw / mag;
        double nice;
        if      (norm < 1.5) nice = 1;
        else if (norm < 3.5) nice = 2;
        else if (norm < 7.5) nice = 5;
        else                  nice = 10;
        return nice * mag;
    }
    private String formatAxisLabel(double v) {
        if (Math.abs(v) >= 1000 || (Math.abs(v) < 0.01 && v != 0)) {
            return "%.1e".formatted(v);
        }
        if (v == Math.floor(v)) return "%d".formatted((long) v);
        return "%.3g".formatted(v);
    }
}