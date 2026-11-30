package ru.rsreu.vigenere.controller;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.scene.chart.*;
import java.util.*;
import java.util.function.Function;
final class ViewSupport {
    private ViewSupport() {}
    static Label label(String text) { Label l = new Label(text); l.setWrapText(true); return l; }
    static Button button(String text, Runnable action) { Button b = new Button(text); b.setOnAction(e -> { try { action.run(); } catch (Exception ex) { new Alert(Alert.AlertType.ERROR, ex.getMessage()).showAndWait(); } }); return b; }
    static TextArea area(boolean editable) { TextArea a = new TextArea(); a.setWrapText(true); a.setEditable(editable); return a; }
    static String decimal(double v) { return String.format(Locale.ROOT, "%.5f", v); }
    static <T> TableView<T> table(T unused) { TableView<T> t = new TableView<>(); t.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN); t.setPrefHeight(180); return t; }
    static <T> void column(TableView<T> t, String name, Function<T,String> getter) { TableColumn<T,String> c = new TableColumn<>(name); c.setCellValueFactory(v -> new ReadOnlyStringWrapper(getter.apply(v.getValue()))); t.getColumns().add(c); }
    static BarChart<String,Number> chart(String name) { CategoryAxis x = new CategoryAxis(); NumberAxis y = new NumberAxis(); BarChart<String,Number> c = new BarChart<>(x,y); c.setTitle(name); c.setLegendVisible(false); c.setAnimated(false); c.setPrefHeight(220); return c; }
    static void plot(BarChart<String,Number> c, List<? extends Number> values, int start) { XYChart.Series<String,Number> s = new XYChart.Series<>(); for (int i=0;i<values.size();i++) s.getData().add(new XYChart.Data<>(Integer.toString(i+start),values.get(i))); c.getData().setAll(List.of(s)); }
    static HBox row(javafx.scene.Node... nodes) { HBox h = new HBox(10,nodes); h.setAlignment(javafx.geometry.Pos.CENTER_LEFT); return h; }
}
