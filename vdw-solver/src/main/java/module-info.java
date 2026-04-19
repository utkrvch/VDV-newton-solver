module uz.vdw {
    requires javafx.controls;
    requires javafx.fxml;

    opens uz.vdw.ui to javafx.fxml;
    exports uz.vdw;
    exports uz.vdw.ui;
}
