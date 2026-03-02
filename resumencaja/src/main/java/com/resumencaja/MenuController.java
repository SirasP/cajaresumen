package com.resumencaja;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.layout.AnchorPane;
import javafx.stage.Stage;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.Parent;
import javafx.scene.image.Image;
import org.controlsfx.control.Notifications;
import org.kordamp.ikonli.javafx.FontIcon;

import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URL;
import java.util.Scanner;

public class MenuController {
    @FXML
    private Button botonCerrarSesion;

    private String usuario;

    private String rol;
    
    @FXML
    private Button btnCrearUsuario;

    @FXML
    public void initialize() {
        javafx.application.Platform.runLater(() -> {
            if (rol != null && !"admin".equalsIgnoreCase(rol)) {
                btnCrearUsuario.setVisible(false);
                btnCrearUsuario.setManaged(false);
            }
        });
    }

    @FXML
    private void cerrarSesion() {
        Alert confirmacion = new Alert(Alert.AlertType.CONFIRMATION);
        confirmacion.setTitle("Confirmar cierre de sesión");
        confirmacion.setHeaderText(null);
        confirmacion.setContentText("¿Estás seguro de que deseas cerrar sesión?");

        ButtonType botonSi = new ButtonType("Sí");
        ButtonType botonNo = new ButtonType("No", ButtonBar.ButtonData.CANCEL_CLOSE);

        confirmacion.getButtonTypes().setAll(botonSi, botonNo);

        confirmacion.showAndWait().ifPresent(respuesta -> {
            if (respuesta == botonSi) {
                try {
                    FXMLLoader loader = new FXMLLoader(getClass().getResource("/login.fxml"));
                    Parent root = loader.load();

                    Stage stage = new Stage();
                    stage.setTitle("Login Caja Resumen");
                    stage.setScene(new Scene(root, 450, 520));
                    stage.getIcons().add(new Image(getClass().getResourceAsStream("/raspy.png"))); // opcional
                    stage.show();

                    // Cerrar ventana actual
                    Stage actual = (Stage) botonCerrarSesion.getScene().getWindow();
                    actual.close();

                } catch (Exception e) {
                    Alert alertaError = new Alert(Alert.AlertType.ERROR);
                    alertaError.setContentText("⚠ Error al cerrar sesión.");
                    alertaError.show();
                    e.printStackTrace();
                }
            }
        });
    }

    public void setUsuario(String usuario) {
        this.usuario = usuario;
    }

    public void setRol(String rol) {
        this.rol = rol;

        if (!"admin".equalsIgnoreCase(rol) && btnCrearUsuario != null) {
            btnCrearUsuario.setVisible(false);
            btnCrearUsuario.setManaged(false);
        }
    }

    @FXML
    private void irAResumenDiario(ActionEvent event) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/resumencaja/resumen_diario.fxml"));
            Parent root = loader.load();

            ResumenDiarioController controller = loader.getController();
            controller.setUsuario(usuario);
            controller.setRol(rol);
            controller.inicializarResumen(); // ✅ fuerza la carga inicial una vez que todo está seteado
            Scene scene = new Scene(root, 1000, 700); // ✅ usa el `root` ya cargado
            Stage stage = new Stage();
            stage.setTitle("Resumen Diario");
            stage.setScene(scene); // ✅ usa `scene` con tamaño personalizado
            stage.show();

            // Cerrar ventana actual
            Stage currentStage = (Stage) ((javafx.scene.Node) event.getSource()).getScene().getWindow();
            currentStage.close();

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @FXML
    private void irACierreCaja(ActionEvent event) {
        try {
            // 🔎 Primero verificar si ya cerró hoy
            URL url = URI.create(
                    "http://localhost/PHP/ResumCaja/resumencaja/src/php/verificar_cierre.php?usuario=" + usuario)
                    .toURL();
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("GET");

            Scanner scanner = new Scanner(conn.getInputStream());
            String respuesta = scanner.nextLine().trim();
            scanner.close();

            if ("1".equals(respuesta)) {
                Notifications.create()
                        .title("🛑 Operación inválida")
                        .text("Ya realizaste el cierre de caja hoy.\nPuedes consultar el historial si lo necesitas.")
                        .position(Pos.CENTER)
                        .hideAfter(javafx.util.Duration.seconds(6))
                        .graphic(new FontIcon("fas-info-circle"))
                        .showWarning();

                return; // ⛔ No continuar, ya cerró
            }

            // ✅ Si no cerró, abrir el FXML como siempre
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/resumencaja/cierre_caja.fxml"));
            AnchorPane root = loader.load();

            CierreCajaController controller = loader.getController();
            controller.setUsuario(usuario);
            controller.setRol(rol);

            Stage stage = new Stage();
            stage.setTitle("Cierre de Caja");
            stage.setScene(new Scene(root));
            stage.show();

            // Cerrar la ventana anterior
            Stage currentStage = (Stage) ((Button) event.getSource()).getScene().getWindow();
            currentStage.close();

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @FXML
    private void irACajaGeneral(ActionEvent event) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/resumencaja/caja_general.fxml"));
            Parent root = loader.load();

            CajaGeneralController controller = loader.getController();
            controller.setUsuario(usuario); // ✅ Pasa el usuario
            controller.setRol(rol); // ✅ PASAR EL ROL
            controller.intentarCargar(); // ✅ Llama manualmente luego de setear usuario y rol

            Stage stage = new Stage();
            stage.setTitle("Caja General");
            stage.setScene(new Scene(root, 1000, 700));
            stage.show();

            // Cerrar la ventana actual
            Stage actual = (Stage) ((Button) event.getSource()).getScene().getWindow();
            actual.close();

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @FXML
    private void irAVentas(ActionEvent event) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/resumencaja/ventas.fxml"));
            AnchorPane root = loader.load();

            // Obtener el controlador de la vista cargada
            VentasController ventasController = loader.getController();
            ventasController.setUsuario(usuario); // Pasa el usuario
            ventasController.setRol(rol); // ✅ PASAR EL ROL
            // Obtener la ventana y cambiar toda la escena con tamaño nuevo
            Stage stage = (Stage) ((Button) event.getSource()).getScene().getWindow();
            stage.setScene(new Scene(root));
            stage.sizeToScene();

        } catch (Exception e) {
            e.printStackTrace();
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle("Error");
            alert.setHeaderText(null);
            alert.setContentText("❌ No se pudo cargar la pantalla de ventas.");
            alert.showAndWait();
        }
    }

    @FXML
    private void irAGraficos(ActionEvent event) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/resumencaja/graficos.fxml"));
            AnchorPane root = loader.load();

            GraficosController controller = loader.getController();
            controller.setUsuario(usuario); // ✅ Pasa el usuario
            controller.setRol(rol); // ✅ Pasa el rol

            Stage stage = (Stage) ((Button) event.getSource()).getScene().getWindow();
            stage.getScene().setRoot(root);

            // ✅ Hacer que la ventana sea pantalla completa o maximizada
            // stage.setFullScreen(true); // Opción pantalla completa (oculta todo)
            stage.setMaximized(true); // Recomendado: ocupa toda la pantalla sin ocultar barra de tareas

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @FXML
    private void irAEgresos(ActionEvent event) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/resumencaja/egresos.fxml"));
            AnchorPane root = loader.load();

            EgresosController controller = loader.getController();
            controller.setUsuario(usuario); // ✅ Pasa el usuario si corresponde
            controller.setRol(rol); // ✅ Pasa el rol si lo estás usando

            Stage stage = new Stage();
            stage.setTitle("Registro de Egresos");
            stage.setScene(new Scene(root, 1000, 700));
            stage.show();

            // Cerrar ventana actual (opcional)
            Stage currentStage = (Stage) ((Button) event.getSource()).getScene().getWindow();
            currentStage.close();

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @FXML
    private void irAHistorialCierres(ActionEvent event) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/resumencaja/historial_cierres.fxml"));
            AnchorPane root = loader.load();

            HistorialCierresController controller = loader.getController();
            controller.setUsuario(usuario); // ✅ Pasa el usuario si lo necesitas
            controller.setRol(rol); // ✅ Pasa el rol si lo necesitas
            controller.inicializarHistorial(); // ✅ Aquí se carga todo correctamente

            Stage stage = (Stage) ((Button) event.getSource()).getScene().getWindow();

            stage.setScene(new Scene(root, 1000, 700));
            stage.show();

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @FXML
    private void irACrearUsuario(ActionEvent event) {
        // Seguridad: bloquear si no es admin
        if (!"admin".equalsIgnoreCase(rol)) {
            System.out.println("Acceso denegado. Solo admin puede crear usuarios.");
            return; // ❌ No sigue si no es admin
        }

        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/resumencaja/crear_usuario.fxml"));
            AnchorPane root = loader.load();

            CrearUsuarioController controller = loader.getController();
            controller.setUsuario(usuario);
            controller.setRol(rol);

            Stage stage = (Stage) ((Button) event.getSource()).getScene().getWindow();
            stage.getScene().setRoot(root);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

}
