// CierreCajaController.java
package com.resumencaja;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.control.*;
import javafx.scene.layout.AnchorPane;
import javafx.stage.Stage;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URL;
import java.net.URLEncoder;
import java.util.Scanner;
import java.io.OutputStream;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;

public class CierreCajaController {

    @FXML
    private TextField efectivoContadoField;

    @FXML
    private Label saldoSistemaLabel;

    @FXML
    private Label diferenciaLabel;

    @FXML
    private Button registrarBtn;

    private double saldoSistema;
    private String usuario; // ← aquí se guardará el usuario que viene desde el login
    private String rol; // ← aquí se guardará el rol que viene desde el login

    @FXML
    public void initialize() {
        aplicarFormatoMiles(efectivoContadoField);
    }

    private void verificarCierrePrevio() {
        try {
            URL url = URI.create(
                    "http://localhost/PHP/ResumCaja/resumencaja/src/php/verificar_cierre.php?usuario=" + usuario)
                    .toURL();
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("GET");

            Scanner scanner = new Scanner(conn.getInputStream());
            String respuesta = scanner.nextLine().trim();
            scanner.close();

            if ("1".equals(respuesta)) {
                // Mostrar alerta visual
                Alert alerta = new Alert(Alert.AlertType.INFORMATION);
                alerta.setTitle("Cierre ya realizado");
                alerta.setHeaderText(null);
                alerta.setContentText("✅ Ya has registrado el cierre de caja hoy.");
                alerta.showAndWait();

                // Deshabilitar campos
                efectivoContadoField.setDisable(true);
                registrarBtn.setDisable(true);
                diferenciaLabel.setText("✅ Ya registrado hoy");
                diferenciaLabel.setStyle("-fx-text-fill: #43a047; -fx-font-size: 24px; -fx-font-weight: bold;");
            }

        } catch (Exception e) {
            System.err.println("Error al verificar cierre previo");
            e.printStackTrace();
        }
    }

    private void aplicarFormatoMiles(TextField campo) {
        DecimalFormatSymbols symbols = new DecimalFormatSymbols();
        symbols.setGroupingSeparator('.');
        symbols.setDecimalSeparator(','); // Opcional, por si luego agregas decimales

        DecimalFormat formato = new DecimalFormat("#,###", symbols);
        formato.setGroupingUsed(true);
        formato.setMaximumFractionDigits(0);
        formato.setParseIntegerOnly(true);

        campo.textProperty().addListener((obs, oldVal, newVal) -> {
            String limpio = newVal.replace(".", "");
            if (!limpio.matches("\\d*")) {
                campo.setText(oldVal);
                return;
            }

            if (!limpio.isEmpty()) {
                try {
                    long valor = Long.parseLong(limpio);
                    String formateado = formato.format(valor);

                    if (!campo.getText().equals(formateado)) {
                        int caretPos = campo.getCaretPosition();
                        campo.setText(formateado);
                        campo.positionCaret(
                                Math.min(caretPos + (formateado.length() - newVal.length()), campo.getText().length()));
                    }

                } catch (NumberFormatException e) {
                    campo.setText(oldVal);
                }
            }
        });
    }

    private void obtenerSaldoSistema() {
        try {
            if (usuario == null || usuario.isEmpty()) {
                System.err.println("⚠️ Usuario no especificado. No se puede obtener saldo.");
                saldoSistemaLabel.setText("Usuario no definido");
                return;
            }

            String usuarioEncoded = URLEncoder.encode(usuario, "UTF-8");
            System.err.println(usuarioEncoded);
            URL url = URI.create(
                    "http://localhost/PHP/ResumCaja/resumencaja/src/php/obtener_saldo.php?usuario=" + usuarioEncoded)
                    .toURL();
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("GET");

            if (conn.getResponseCode() == 200) {
                Scanner scanner = new Scanner(conn.getInputStream());
                String respuesta = "";
                while (scanner.hasNextLine()) {
                    respuesta += scanner.nextLine();
                }
                scanner.close();

                System.out.println("🟡 Respuesta cruda del servidor: " + respuesta);

                try {
                    saldoSistema = Double.parseDouble(respuesta.trim());
                    DecimalFormatSymbols symbols = new DecimalFormatSymbols();
                    symbols.setGroupingSeparator('.');
                    symbols.setDecimalSeparator(',');

                    DecimalFormat formatoCL = new DecimalFormat("#,###", symbols);
                    String saldoFormateado = "$" + formatoCL.format(saldoSistema);

                    saldoSistemaLabel.setText(saldoFormateado);
                } catch (NumberFormatException e) {
                    saldoSistemaLabel.setText("Respuesta no numérica");
                    System.err.println("❌ No se pudo convertir a número: " + respuesta);
                }
            } else {
                saldoSistemaLabel.setText("Error al cargar saldo");
                System.err.println("❌ Código HTTP: " + conn.getResponseCode());
            }
        } catch (Exception e) {
            saldoSistemaLabel.setText("Error de conexión");
            e.printStackTrace();
        }
    }

    public void setUsuario(String usuario) {
        this.usuario = usuario;
        System.out.println("✅ usuario recibido: " + usuario);
        verificarCierrePrevio(); // ✅ Se ejecuta recién cuando el usuario ya fue asignado
        obtenerSaldoSistema(); // ← obtener saldo real desde PHP
    }

    public void setRol(String rol) {
        this.rol = rol;
        System.out.println("✅ ROL recibido: " + rol);
    }

    @FXML
    private void calcularDiferencia() {
        try {
            double contado = Double.parseDouble(efectivoContadoField.getText().replace(".", ""));

            double diferencia = contado - saldoSistema;

            DecimalFormatSymbols symbols = new DecimalFormatSymbols();
            symbols.setGroupingSeparator('.');
            symbols.setDecimalSeparator(',');

            DecimalFormat formato = new DecimalFormat("#,###", symbols);
            formato.setGroupingUsed(true);
            formato.setMaximumFractionDigits(0); // sin decimales

            String diferenciaFormateada = "$" + formato.format(diferencia);
            diferenciaLabel.setText(diferenciaFormateada);

            if (diferencia < 0) {
                diferenciaLabel.setStyle("-fx-text-fill: #e53935;-fx-font-size: 24px; -fx-font-weight: bold;");
            } else {
                diferenciaLabel.setStyle("-fx-text-fill: #43a047;-fx-font-size: 24px; -fx-font-weight: bold;");
            }

        } catch (NumberFormatException e) {
            diferenciaLabel.setText("Error en monto");
            diferenciaLabel.setStyle("-fx-text-fill: orange; -fx-font-weight: bold;");
        }
    }

    @FXML
    private void registrarCierre() {
        try {
            double contado = Double.parseDouble(efectivoContadoField.getText().replace(".", ""));
            double diferencia = contado - saldoSistema;

            // Mostrar la diferencia en pantalla también (como si hubieras presionado el
            // botón)
            DecimalFormatSymbols symbols = new DecimalFormatSymbols();
            symbols.setGroupingSeparator('.');
            symbols.setDecimalSeparator(',');

            DecimalFormat formatoCL = new DecimalFormat("#,###", symbols);
            String diferenciaFormateada = "$" + formatoCL.format(diferencia);

            diferenciaLabel.setText(diferenciaFormateada);
            if (diferencia < 0) {
                diferenciaLabel.setStyle("-fx-text-fill: #e53935;-fx-font-size: 24px; -fx-font-weight: bold;");
            } else {
                diferenciaLabel.setStyle("-fx-text-fill: #43a047;-fx-font-size: 24px; -fx-font-weight: bold;");
            }

            // Registrar en el backend
            URL url = URI.create("http://localhost/PHP/ResumCaja/resumencaja/src/php/registrar_cierre.php").toURL();
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("POST");
            conn.setDoOutput(true);
            conn.setRequestProperty("Content-Type", "application/x-www-form-urlencoded");

            String datos = "usuario=" + usuario +
                    "&efectivo_contado=" + contado +
                    "&saldo_sistema=" + saldoSistema +
                    "&diferencia=" + diferencia;

            OutputStream os = conn.getOutputStream();
            os.write(datos.getBytes());
            os.flush();
            os.close();

            if (conn.getResponseCode() == 200) {
                Alert alert = new Alert(Alert.AlertType.INFORMATION);
                alert.setHeaderText(null);
                alert.setContentText("✅ Cierre registrado con éxito.");
                alert.show();
                efectivoContadoField.setDisable(true);
            } else {
                throw new Exception("Error al registrar");
            }

        } catch (Exception e) {
            diferenciaLabel.setText("Error en monto");
            diferenciaLabel.setStyle("-fx-text-fill: orange; -fx-font-weight: bold;");

            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setHeaderText(null);
            alert.setContentText("❌ Error al registrar cierre.");
            alert.show();
            e.printStackTrace();
        }
    }

    @FXML
    private void volverMenu(ActionEvent event) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/resumencaja/menu.fxml"));
            AnchorPane root = loader.load();

            // Pasa el usuario al nuevo controlador
            MenuController controller = loader.getController();
            controller.setUsuario(usuario); // ✅ PASAR usuario
            controller.setRol(rol); // ✅ PASAR ROL

            Stage stage = (Stage) efectivoContadoField.getScene().getWindow();
            stage.getScene().setRoot(root);

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

}
