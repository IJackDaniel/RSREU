package ru.rsreu.vigenere.controller;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.chart.*;
import ru.rsreu.vigenere.model.*;
import ru.rsreu.vigenere.analysis.VigenereAnalyzer;
import ru.rsreu.vigenere.util.TextUtils;
import static ru.rsreu.vigenere.controller.ViewSupport.*;
public final class ShiftController {
    @FXML private VBox root;
    private AnalysisSession session;
    private final Label summary=label("");
    private final TableView<RelativeShift> groups=table(null);
    private final BarChart<String,Number> chart=chart("MIC для 33 обратных сдвигов выбранной группы");
    private final TextArea details=area(false);
    private final Spinner<Integer> shift=new Spinner<>(0,32,0);
    private final TextArea coefficients=area(false);
    private Button nextButton;
    void connect(AnalysisSession session,VigenereAnalyzer analyzer,Runnable next,Runnable changed) {
        this.session=session;
        column(groups,"Группа",r->""+r.groupNumber()); column(groups,"Размер",r->""+r.groupSize()); column(groups,"Относительный сдвиг",r->""+r.shift()); column(groups,"MIC",r->decimal(r.coefficient()));
        groups.getSelectionModel().selectedItemProperty().addListener((o,a,b)->{ if(b!=null) show(b); });
        nextButton=button("Далее: дешифровка",next);
        details.setPrefRowCount(4); coefficients.setPrefRowCount(5);
        root.getChildren().addAll(summary,button("Вычислить MIC",()->{session.setShifts(analyzer.recoverRelativeShifts(session.ciphertext(),session.period()));changed.run();}),label("Опорная группа — первая. Выберите строку, чтобы увидеть её символы и все 33 коэффициента."),groups,chart,coefficients,details,row(label("Относительный сдвиг:"),shift,button("Применить вручную",()->{var selected=groups.getSelectionModel().getSelectedItem(); if(selected==null||selected.groupNumber()==1) throw new IllegalArgumentException("Выберите группу, отличную от первой"); var values=new java.util.ArrayList<>(session.shifts());values.set(selected.groupNumber()-1,selected.withShift(shift.getValue()));session.setShifts(values);changed.run();})),nextButton);
    }
    private void show(RelativeShift r) { shift.getValueFactory().setValue(r.shift()); plot(chart,r.coefficients(),0); StringBuilder b=new StringBuilder(); for(int i=0;i<r.coefficients().size();i++) b.append(i).append(": ").append(decimal(r.coefficients().get(i))).append("\n"); coefficients.setText(b.toString()); details.setText("S"+r.groupNumber()+" = (S1 + "+r.shift()+") mod 33\n"+TextUtils.splitIntoGroups(session.ciphertext(),session.period()).get(r.groupNumber()-1)); }
    void refresh() { summary.setText("Выбранный период: "+session.period());groups.getSelectionModel().clearSelection();chart.getData().clear();details.clear();coefficients.clear();groups.getItems().setAll(session.shifts());nextButton.setDisable(session.shifts().isEmpty()); if(!session.shifts().isEmpty()) groups.getSelectionModel().select(Math.min(1,session.shifts().size()-1)); }
}
