module com.segundaevaluacion.usuaro {
    requires javafx.controls;
    requires javafx.fxml;


    opens com.segundaevaluacion.usuaro to javafx.fxml;
    exports com.segundaevaluacion.usuaro;
}