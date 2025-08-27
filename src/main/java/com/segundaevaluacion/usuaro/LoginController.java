package com.segundaevaluacion.usuaro;

import javafx.fxml.FXML;
import javafx.scene.control.TextField;
import javafx.stage.Stage;

/**
 * Controlador para la ventana de login.
 * Maneja la entrada del nickname y la transición a la ventana principal.
 */
public class LoginController {

    @FXML
    private TextField nickField; // Campo de texto para ingresar el nick

    private Stage stage; // Referencia a la ventana de login
    private String nick; // Nick ingresado por el usuario

    /**
     * Maneja el evento de clic en el botón "Ingresar".
     * Valida que se haya ingresado un nick y cierra la ventana.
     */
    @FXML
    private void handleIngresar() {
        nick = nickField.getText().trim();
        if (!nick.isEmpty()) {
            // Cerrar la ventana de login
            stage.close();
        }
    }

    /**
     * Obtiene el nick ingresado por el usuario.
     *
     * @return El nick ingresado o null si está vacío
     */
    public String getNick() {
        return nick;
    }

    /**
     * Establece la referencia a la ventana de login.
     *
     * @param stage La ventana de login para poder cerrarla posteriormente
     */
    public void setStage(Stage stage) {
        this.stage = stage;
    }
}