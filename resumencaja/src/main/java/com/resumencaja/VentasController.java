package com.resumencaja;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.control.*;
import javafx.scene.layout.AnchorPane;
import javafx.scene.layout.HBox;
import javafx.stage.Stage;

import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URL;
import java.net.URLEncoder;
import java.io.OutputStream;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;


public class VentasController {

    @FXML
    private TextField descripcionField;

    @FXML
    private TextField montoField;

    @FXML
    private ComboBox<String> metodoPagoBox;

    @FXML
    private TextField recibidoField;

    @FXML
    private Label vueltoLabel;

    @FXML
    private HBox recibidoHBox; // ✅ nuevo contenedor completo
    @FXML
    private ComboBox<String> tipoDocumentoBox;
    private String usuario;
    // private String fecha;
    private String rol;

    @FXML
    public void initialize() {
        // Métodos de pago
        metodoPagoBox.getItems().addAll(
                "Seleccionar método",
                "Efectivo",
                "Transferencia",
                "Tarjeta Débito",
                "Tarjeta Crédito",
                "Crédito");
        metodoPagoBox.getSelectionModel().selectFirst();

        aplicarFormatterNumericoConSeparador(montoField);
        aplicarFormatterNumericoConSeparador(recibidoField);

        // Tipo de documento
        tipoDocumentoBox.getItems().addAll("Factura", "Boleta", "Crédito", "Transferencia");
        tipoDocumentoBox.getSelectionModel().selectFirst();

        tipoDocumentoBox.valueProperty().addListener((obs, oldVal, newVal) -> {
            boolean mostrarDescripcion = !"Transferencia".equals(newVal);
            descripcionField.setVisible(mostrarDescripcion);
        });
    }

    private void aplicarFormatterNumericoConSeparador(TextField campo) {
        DecimalFormatSymbols symbols = new DecimalFormatSymbols();
        symbols.setGroupingSeparator('.');
        symbols.setDecimalSeparator(',');

        DecimalFormat df = new DecimalFormat("#,###", symbols);
        df.setGroupingUsed(true);

        campo.setTextFormatter(new TextFormatter<>(change -> {
            if (change.isContentChange()) {
                String textoSinPuntos = change.getControlNewText().replace(".", "").trim();

                if (!textoSinPuntos.matches("\\d*")) {
                    return null; // Rechazar si no es número
                }

                try {
                    if (!textoSinPuntos.isEmpty()) {
                        long valor = Long.parseLong(textoSinPuntos);
                        String formateado = df.format(valor);

                        change.setText(formateado);
                        change.setRange(0, change.getControlText().length());
                        change.selectRange(formateado.length(), formateado.length());
                        return change;
                    }
                } catch (NumberFormatException e) {
                    return null;
                }
            }
            return change;
        }));
    }

    @FXML
    private void actualizarVisibilidadRecibido() {
        boolean esEfectivo = "Efectivo".equals(metodoPagoBox.getValue());
        recibidoField.setVisible(esEfectivo);
        recibidoHBox.setVisible(esEfectivo);
        vueltoLabel.setText("$0");
    }

    @FXML
    private void calcularVuelto() {
        try {
            long monto = Long.parseLong(montoField.getText().replace(".", "").trim());
            long recibido = Long.parseLong(recibidoField.getText().replace(".", "").trim());
            long vuelto = recibido - monto;
            vueltoLabel.setText("$" + String.format("%,d", Math.max(vuelto, 0))); // Esto muestra $8.000
        } catch (NumberFormatException e) {
            vueltoLabel.setText("$0");
        }
    }

    public void setUsuario(String usuario) {
        this.usuario = usuario;
        System.out.println("✅ Usuario recibido: " + usuario);
    }

    public void setRol(String rol) {
        this.rol = rol;
        System.out.println("✅ ROL recibido: " + rol);
    }

    @FXML
    private void registrarVenta() {
        try {
            String montoTexto = montoField.getText().replace(".", "").replace(",", ".").trim();
            double monto = Double.parseDouble(montoTexto);

            String descripcion = descripcionField.getText().trim();

            String metodo = metodoPagoBox.getSelectionModel().getSelectedItem();

            String tipoDocumento = tipoDocumentoBox.getValue();
            String numeroDocumento = descripcionField.getText(); // o como hayas llamado el campo

            String vueltoTexto = vueltoLabel.getText().replace("$", "").replace(".", "").replace(",", ".").trim();
            double vuelto = Double.parseDouble(vueltoTexto);

            if (descripcion.isEmpty() || metodo == null || metodo.equals("Seleccione...")) {
                throw new IllegalArgumentException("Debe completar todos los campos obligatorios.");
            }

            URL url = URI.create("http://localhost/PHP/ResumCaja/resumencaja/src/php/registrar_venta.php").toURL();
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("POST");
            conn.setDoOutput(true);
            conn.setRequestProperty("Content-Type", "application/x-www-form-urlencoded");

            String datos = "descripcion=" + URLEncoder.encode(descripcion, "UTF-8") +
                    "&monto=" + URLEncoder.encode(String.valueOf(monto), "UTF-8") +
                    "&metodo=" + URLEncoder.encode(metodo, "UTF-8") +
                    "&vuelto=" + URLEncoder.encode(String.valueOf(vuelto), "UTF-8") +
                    "&usuario=" + URLEncoder.encode(usuario, "UTF-8") +
                    "&tipo_documento=" + URLEncoder.encode(tipoDocumento, "UTF-8") +
                    "&numero_documento=" + URLEncoder.encode(numeroDocumento, "UTF-8");

            OutputStream os = conn.getOutputStream();
            os.write(datos.getBytes());
            os.flush();
            os.close();

            if (conn.getResponseCode() == 200) {
                Alert alert = new Alert(Alert.AlertType.INFORMATION);
                alert.setTitle("Venta registrada");
                alert.setHeaderText(null);
                alert.setContentText("✅ La venta ha sido registrada correctamente.");
                alert.showAndWait();

                limpiarFormulario();

            } else {
                throw new Exception("Error al registrar");
            }
            if (descripcion.isEmpty() || metodo == null || metodo.equals("Seleccione...")) {
                throw new IllegalArgumentException("Debe completar todos los campos obligatorios.");
            }
        } catch (IllegalArgumentException e) {
            Alert alert = new Alert(Alert.AlertType.WARNING);
            alert.setTitle("Campos incompletos");
            alert.setHeaderText(null);
            alert.setContentText("⚠️ " + e.getMessage());
            alert.showAndWait();

        } catch (Exception e) {
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle("Error crítico");
            alert.setHeaderText(null);
            alert.setContentText("❌ Error al registrar la venta. Intente nuevamente.");
            alert.showAndWait();
            e.printStackTrace();
        }
    }

    @FXML
    private void volverMenu(ActionEvent event) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/resumencaja/menu.fxml"));
            AnchorPane root = loader.load();

            MenuController controller = loader.getController();
            controller.setUsuario(usuario); // ✅ Aquí pasas el usuario correctamente
            controller.setRol(rol); // ✅ PASAR usuario

            Stage stage = (Stage) descripcionField.getScene().getWindow();
            stage.getScene().setRoot(root);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void limpiarFormulario() {
        descripcionField.clear();
        montoField.clear();
        recibidoField.clear();
        vueltoLabel.setText("$0");
        metodoPagoBox.getSelectionModel().selectFirst();
        recibidoField.setVisible(false);
        recibidoHBox.setVisible(false);
    }
}
