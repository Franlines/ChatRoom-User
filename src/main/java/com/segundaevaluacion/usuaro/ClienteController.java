package com.segundaevaluacion.usuaro;

import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.ListView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.stage.FileChooser;
import javafx.stage.Stage;

import java.io.File;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.net.SocketException;
import java.nio.file.Files;

/**
 * Controlador principal de la aplicación cliente.
 * Maneja toda la lógica de comunicación: envío/recepción de mensajes,
 * gestión de conexiones y envío de archivos.
 */
public class ClienteController {
    @FXML
    private TextArea mensajesArea;    // Área para mostrar mensajes del chat
    @FXML
    private TextField mensajeField;   // Campo para escribir mensajes
    @FXML
    private ListView<String> clientesConectadosList; // Lista de clientes conectados

    // Configuración de red
    final private String IP = "192.168.1.33";
    final private int puertoRecepcion = 6010;
    final private int puertoEnvio = 5010;

    private volatile boolean escuchando = true; // Bandera para controlar el hilo de escucha
    private DatagramSocket socketCliente;      // Socket para comunicación UDP
    private String nick;                       // Nickname del usuario

    /**
     * Inicializa el componente principal del cliente.
     * @param nick Nickname del usuario obtenido del login
     */
    public void inicializar(String nick) {
        this.nick = nick;
        try {
            socketCliente = new DatagramSocket(puertoRecepcion);
        } catch (SocketException e) {
            Platform.runLater(() -> mensajesArea.appendText("Puerto 6010 está en uso.\n"));
            return;
        }
        enviarNickAlServidor(nick);
        new Thread(this::escucharMensajes).start();

        // Configurar el cierre limpio al cerrar la ventana
        Platform.runLater(() -> {
            Stage stage = (Stage) mensajesArea.getScene().getWindow();
            stage.setOnCloseRequest(event -> cerrarCliente());
        });
    }

    /**
     * Envía el nickname al servidor para registrar al usuario.
     * @param nick Nickname a registrar
     */
    private void enviarNickAlServidor(String nick) {
        try {
            String mensaje = "NICK:" + nick;
            byte[] buffer = mensaje.getBytes();
            InetAddress direccionServidor = InetAddress.getByName(IP);
            int puertoServidor = 5010;
            DatagramPacket paquete = new DatagramPacket(buffer, buffer.length, direccionServidor, puertoServidor);
            socketCliente.send(paquete);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    /**
     * Envía un mensaje de texto al servidor.
     * Maneja el comando especial "FIN" para cerrar la conexión.
     */
    @FXML
    private void enviarMensaje() {
        try {
            String mensaje = mensajeField.getText().trim();
            if (!mensaje.isEmpty()) {
                byte[] buffer = mensaje.getBytes();
                InetAddress direccionServidor = InetAddress.getByName(IP);
                DatagramPacket paquete = new DatagramPacket(buffer, buffer.length, direccionServidor, puertoEnvio);
                socketCliente.send(paquete);
                mensajeField.clear();

                if (mensaje.equalsIgnoreCase("FIN")) {
                    cerrarCliente();
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    /**
     * Abre un diálogo para seleccionar y enviar una imagen.
     * El envío se hace en un hilo separado para no bloquear la UI.
     */
    @FXML
    private void enviarImagen() {
        FileChooser fileChooser = new FileChooser();
        fileChooser.getExtensionFilters().add(new FileChooser.
                ExtensionFilter("Imágenes", "*.png", "*.jpg", "*.jpeg", "*.gif"));
        File file = fileChooser.showOpenDialog(mensajesArea.getScene().getWindow());
        if (file != null) {
            new Thread(() -> enviarArchivo(file)).start();
        }
    }

    /**
     * Envía un archivo al servidor en fragmentos de 1024 bytes.
     * @param file Archivo a enviar
     */
    private void enviarArchivo(File file) {
        try {
            // Convierte el archivo en pequeños 'paquetes'
            byte[] fileBytes = Files.readAllBytes(file.toPath());
            int chunkSize = 1024; // Tamaño de cada trozo
            InetAddress direccionServidor = InetAddress.getByName(IP);

            // Enviar encabezado con metadatos
            String header = "IMAGE:" + file.getName();
            byte[] headerBuffer = header.getBytes();
            DatagramPacket headerPacket = new DatagramPacket(headerBuffer, headerBuffer.length, direccionServidor, puertoEnvio);
            socketCliente.send(headerPacket);

            // Fragmentación y envío de los datos fragmentados
            int offset = 0;
            while (offset < fileBytes.length) {
                int length = Math.min(chunkSize, fileBytes.length - offset);
                byte[] chunk = new byte[length];
                System.arraycopy(fileBytes, offset, chunk, 0, length);
                DatagramPacket dataPacket = new DatagramPacket(chunk, chunk.length, direccionServidor, puertoEnvio);
                socketCliente.send(dataPacket);
                offset += length;
            }

            // Enviar señal de fin de transmisión
            byte[] endSignal = new byte[0];
            DatagramPacket endPacket = new DatagramPacket(endSignal, endSignal.length, direccionServidor, puertoEnvio);
            socketCliente.send(endPacket);

            Platform.runLater(() ->
                    mensajesArea.appendText("Imagen enviada: " + file.getName() + "\n")
            );
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    /**
     * Hilo de escucha permanente para mensajes entrantes del servidor.
     * Maneja diferentes tipos de mensajes: errores, lista de clientes, mensajes normales.
     */
    private void escucharMensajes() {
        byte[] buffer = new byte[2048];
        try {
            while (escuchando) {
                DatagramPacket paquete = new DatagramPacket(buffer, buffer.length);
                socketCliente.receive(paquete);
                String mensaje = new String(paquete.getData(), 0, paquete.getLength());

                if (mensaje.startsWith("ERROR:NICK_EN_USO")) {
                    Platform.runLater(() ->
                            mensajesArea.appendText("Error: El nick ya está en uso. Por favor, elige otro.\n")
                    );
                    cerrarCliente();
                    return;
                } else if (mensaje.startsWith("CLIENTES:")) {
                    // Actualizar lista de clientes conectados
                    String[] clientes = mensaje.substring(9).split(",");
                    Platform.runLater(() -> clientesConectadosList.getItems().setAll(clientes));
                } else {
                    // Mostrar mensaje normal en el chat
                    Platform.runLater(() -> mensajesArea.appendText(mensaje + "\n"));
                }
            }
        } catch (Exception e) {
            if (!(e instanceof SocketException && e.getMessage().equals("Socket closed"))) {
                e.printStackTrace();
            }
        } finally {
            if (socketCliente != null && !socketCliente.isClosed()) {
                socketCliente.close();
            }
        }
    }

    /**
     * Realiza el cierre limpio de la aplicación:
     * 1. Notifica al servidor de la desconexión
     * 2. Cierra el socket
     * 3. Finaliza la aplicación
     */
    private void cerrarCliente() {
        escuchando = false;
        try {
            // Notificar desconexión al servidor
            String mensaje = "DESCONEXION:" + nick;
            byte[] buffer = mensaje.getBytes();
            InetAddress direccionServidor = InetAddress.getByName(IP);
            int puertoServidor = 5010;
            DatagramPacket paquete = new DatagramPacket(buffer, buffer.length, direccionServidor, puertoServidor);
            DatagramSocket socket = new DatagramSocket();
            socket.send(paquete);
            socket.close();
        } catch (Exception e) {
            e.printStackTrace();
        }
        if (socketCliente != null && !socketCliente.isClosed()) {
            socketCliente.close();
        }
        Platform.runLater(() -> {
            mensajesArea.appendText("Cliente cerrado.\n");
            Platform.exit();
        });
    }
}