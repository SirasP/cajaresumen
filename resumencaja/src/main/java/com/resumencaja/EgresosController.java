// EgresosController.java
package com.resumencaja;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.control.*;
import javafx.scene.layout.AnchorPane;
import javafx.scene.layout.HBox;
import javafx.stage.Stage;
import javafx.event.ActionEvent;

import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URL;
import java.net.URLEncoder;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
public class EgresosController {

    @FXML
    private ComboBox<String> tipoDocumentoBox;

    @FXML
    private TextField numeroDocumentoField;

    @FXML
    private TextField montoField;

    @FXML
    private Button registrarEgresoBtn;

    @FXML
    private Label numeroDocumentoLabel;

    @FXML
    private HBox numeroDocumentoHBox;

    private String usuario;
    private String rol;

    @FXML
    public void initialize() {

        aplicarFormatoMiles(montoField);

        tipoDocumentoBox.getItems().addAll("Factura", "Boleta", "Crédito", "Transferencia");
        tipoDocumentoBox.getSelectionModel().selectFirst();

        tipoDocumentoBox.valueProperty().addListener((observable, oldValue, newValue) -> {
            boolean mostrar = !"Transferencia".equals(newValue);
            numeroDocumentoHBox.setVisible(mostrar);
            numeroDocumentoHBox.setManaged(mostrar); // oculta el espacio
            numeroDocumentoField.setVisible(mostrar);
            numeroDocumentoField.setManaged(mostrar); // oculta el espacio
        });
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

    public void setUsuario(String usuario) {
        this.usuario = usuario;
    }

    public void setRol(String rol) {
        this.rol = rol;
    }

    @FXML
    private void registrarEgreso() {
        try {
            String tipo = tipoDocumentoBox.getValue();
            String numero = numeroDocumentoField.getText();
            String descripcion = "Transferencia".equals(tipo) ? tipo : tipo + " " + numero;
            String montoStr = montoField.getText().replace(".", "").trim();
            if (montoStr.isEmpty()) {
                throw new NumberFormatException("El campo monto está vacío.");
            }
            double monto = Double.parseDouble(montoStr);

            URL url = URI.create("http://localhost/PHP/ResumCaja/resumencaja/src/php/registrar_egreso.php").toURL();
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("POST");
            conn.setDoOutput(true);
            conn.setRequestProperty("Content-Type", "application/x-www-form-urlencoded");

            String datos = "tipo=egreso"
                    + "&descripcion=" + URLEncoder.encode(descripcion, "UTF-8")
                    + "&monto=" + monto
                    + "&usuario=" + URLEncoder.encode(usuario, "UTF-8");
            OutputStream os = conn.getOutputStream();
            os.write(datos.getBytes());
            os.flush();
            os.close();

            if (conn.getResponseCode() == 200) {
                Alert alert = new Alert(Alert.AlertType.INFORMATION);
                alert.setTitle("Registro exitoso");
                alert.setHeaderText(null);
                alert.setContentText("✅ Egreso registrado correctamente.");
                alert.showAndWait();
                numeroDocumentoField.clear();
                montoField.clear();
            } else {
                throw new Exception("Error al registrar egreso");
            }
        } catch (Exception e) {
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle("Error");
            alert.setHeaderText(null);
            alert.setContentText("❌ No se pudo registrar el egreso.");
            alert.showAndWait();
            e.printStackTrace();
        }
    }

    @FXML
    private void volverMenu(ActionEvent event) {
        try {
            URL fxmlUrl = getClass().getResource("/com/resumencaja/menu.fxml");

            if (fxmlUrl == null) {
                throw new RuntimeException("No se encontró menu.fxml");
            }

            FXMLLoader loader = new FXMLLoader(fxmlUrl);
            AnchorPane root = loader.load();

            MenuController controller = loader.getController();
            controller.setUsuario(usuario);
            controller.setRol(rol);

            Stage stage = (Stage) registrarEgresoBtn.getScene().getWindow();
            stage.getScene().setRoot(root);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

}
