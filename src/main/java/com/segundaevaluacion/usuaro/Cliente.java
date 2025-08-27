package com.segundaevaluacion.usuaro;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;

/**
 * Clase principal que inicia la aplicación cliente del chat.
 * Maneja el flujo de ventanas (login -> ventana principal) y la inicialización básica.
 */
public class Cliente extends Application {

    public static void main(String[] args) {
        launch(args);
    }

    @Override
    public void start(Stage primaryStage) throws Exception {
        System.out.println("Iniciando cliente...");
        // Cargar la ventana de login
        FXMLLoader loginLoader = new FXMLLoader(getClass().getResource("Login.fxml"));
        Scene loginScene = new Scene(loginLoader.load(), 300, 200);

        // Obtener el controlador de la ventana de login
        LoginController loginController = loginLoader.getController();

        // Configuración de la ventana de login
        Stage loginStage = new Stage();
        loginStage.setTitle("Login");
        loginStage.setScene(loginScene);
        loginController.setStage(loginStage);

        // Mostrar la ventana de login y esperar a que el usuario ingrese el nick
        loginStage.showAndWait();

        // Obtener el nick ingresado
        String nick = loginController.getNick();
        if (nick != null && !nick.isEmpty()) {
            // Cargar la ventana principal del cliente
            FXMLLoader clienteLoader = new FXMLLoader(getClass().getResource("Cliente.fxml"));
            Scene clienteScene = new Scene(clienteLoader.load(), 400, 300);

            // Obtener el controlador de la ventana principal y pasar el nick
            ClienteController clienteController = clienteLoader.getController();
            clienteController.inicializar(nick);

            // Configurar la ventana principal
            primaryStage.setTitle("Cliente de Chat - " + nick);
            primaryStage.setScene(clienteScene);
            primaryStage.show();
        } else {
            System.out.println("No se ingresó un nick válido. La aplicación se cerrará.");
            Platform.exit(); // Cerrar la aplicación si no se ingresó un nick válido
        }
    }

    @Override
    public void stop() {
        System.out.println("Aplicación cerrada.");
    }
}