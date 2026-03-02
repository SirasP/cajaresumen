package com.resumencaja;

import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.input.KeyCode;
import javafx.scene.Scene;
import javafx.scene.Parent;
import javafx.stage.Stage;
import javafx.fxml.FXMLLoader;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URL;
import java.net.URLEncoder;

public class LoginController {

    @FXML
    private TextField usuarioField;
    @FXML
    private PasswordField contrasenaField;
    @FXML
    private Label mensajeLabel;

    @FXML
    private void handleLogin() {
        String usuario = usuarioField.getText().trim();
        String clave = contrasenaField.getText().trim();

        if (usuario.isEmpty() || clave.isEmpty()) {
            mensajeLabel.setText("⚠ Por favor ingrese usuario y contraseña.");
            return;
        }

        try {
            String urlStr = "http://localhost/PHP/ResumCaja/resumencaja/src/php/login.php?usuario="
                    + URLEncoder.encode(usuario, "UTF-8")
                    + "&clave=" + URLEncoder.encode(clave, "UTF-8");

            URL url = URI.create(urlStr).toURL();
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("GET");

            BufferedReader in = new BufferedReader(new InputStreamReader(conn.getInputStream()));
            StringBuilder respuesta = new StringBuilder();
            String inputLine;

            while ((inputLine = in.readLine()) != null) {
                respuesta.append(inputLine);
            }
            in.close();

            JsonObject json = JsonParser.parseString(respuesta.toString()).getAsJsonObject();

            if (json.get("success").getAsBoolean()) {
                String rol = json.has("rol") ? json.get("rol").getAsString() : "usuario"; // ← extrae el rol
                mensajeLabel.setText("✅ Bienvenido, " + usuario + " (" + rol + ")!");
                cargarMenu(usuario, rol);

            } else {
                String mensaje = json.has("message") ? json.get("message").getAsString()
                        : "Usuario o contraseña incorrectos";
                mensajeLabel.setText("❌ " + mensaje);
            }

        } catch (

        Exception e) {
            mensajeLabel.setText("⚠ Error al conectar con el servidor.");
            e.printStackTrace();
        }
    }

    @FXML
    private void manejarEnter(javafx.scene.input.KeyEvent event) {
        if (event.getCode() == KeyCode.ENTER) {
            handleLogin();
        }
    }

    private void cargarMenu(String usuario, String rol) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/resumencaja/menu.fxml"));
            Parent root = loader.load();

            MenuController controller = loader.getController();
            controller.setUsuario(usuario);
            controller.setRol(rol); // ✅ PASA el rol también

            root.getStylesheets().add(getClass().getResource("/style.css").toExternalForm());

            Stage stage = new Stage();
            stage.setTitle("Menú Principal");
            stage.setScene(new Scene(root));
            stage.show();

            Stage actual = (Stage) mensajeLabel.getScene().getWindow();
            actual.close();
        } catch (Exception e) {
            mensajeLabel.setText("⚠ Error al cargar el menú.");
            e.printStackTrace();
        }
    }

}
