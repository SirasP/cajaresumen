package com.resumencaja;

import javafx.collections.FXCollections;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;

import javafx.scene.control.*;
import javafx.scene.layout.AnchorPane;
import javafx.stage.FileChooser;
import javafx.stage.Stage;

import java.io.BufferedReader;
import java.io.FileOutputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URL;
import java.net.URLEncoder;
import java.time.LocalDate;
import java.util.List;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import java.util.Map;
import java.io.File;
import javafx.beans.property.SimpleStringProperty;
import com.itextpdf.text.*;
import com.itextpdf.text.pdf.*;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import java.lang.reflect.Type;

public class HistorialCierresController {

    @FXML
    private TableView<Map<String, String>> tablaCierres;
    @FXML
    private ComboBox<String> usuarioBox;
    @FXML
    private DatePicker selectorFecha;

    @FXML
    private TableColumn<Map<String, String>, String> colId;
    @FXML
    private TableColumn<Map<String, String>, String> colUsuario;
    @FXML
    private TableColumn<Map<String, String>, String> colContado;
    @FXML
    private TableColumn<Map<String, String>, String> colSistema;
    @FXML
    private TableColumn<Map<String, String>, String> colDiferencia;
    @FXML
    private TableColumn<Map<String, String>, String> colFecha;

    private String usuario;
    private String rol;

    @FXML
    public void initialize() {

        colUsuario.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().get("usuario")));
        colContado.setCellValueFactory(data -> new SimpleStringProperty("$" + data.getValue().get("efectivo_contado")));
        colSistema.setCellValueFactory(data -> new SimpleStringProperty("$" + data.getValue().get("saldo_sistema")));
        colDiferencia.setCellValueFactory(data -> new SimpleStringProperty("$" + data.getValue().get("diferencia")));
        colFecha.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().get("fecha")));

        tablaCierres.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);

    }

    public void inicializarHistorial() {
        if (usuario != null && rol != null) {
            if (!"admin".equals(rol)) {
                // Si no es admin, mostrar solo su nombre y desactivar el ComboBox
                usuarioBox.getItems().clear();
                usuarioBox.getItems().add(usuario);
                usuarioBox.setValue(usuario);
                usuarioBox.setDisable(true);

                cargarDatos(usuario, null); // ✅ solo sus datos
            } else {
                // Si es admin, cargar todos los usuarios y mostrar todo
                cargarUsuarios();
                cargarDatos("Todos", null); // ✅ todos los datos
            }
        }
    }

    @FXML
    private void exportarPDF() {
        try {
            List<Map<String, String>> datos = tablaCierres.getItems();

            Document document = new Document(PageSize.A4, 36, 36, 54, 36);
            FileChooser fileChooser = new FileChooser();
            fileChooser.setTitle("Guardar PDF");
            fileChooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Archivos PDF", "*.pdf"));
            File archivo = fileChooser.showSaveDialog(null);

            if (archivo == null)
                return;

            PdfWriter.getInstance(document, new FileOutputStream(archivo));
            document.open();

            // Título
            Font tituloFont = new Font(Font.FontFamily.HELVETICA, 16, Font.BOLD);
            Paragraph titulo = new Paragraph("Historial de Cierres de Caja", tituloFont);
            titulo.setAlignment(Element.ALIGN_CENTER);
            titulo.setSpacingAfter(20f);
            document.add(titulo);

            // Tabla con columnas
            PdfPTable tabla = new PdfPTable(5); // 5 columnas
            tabla.setWidths(new float[] { 3, 3, 3, 3, 3 });
            tabla.setWidthPercentage(100);

            // Encabezados
            Font headerFont = new Font(Font.FontFamily.HELVETICA, 12, Font.BOLD, BaseColor.WHITE);
            BaseColor headerBg = new BaseColor(63, 81, 181); // Azul suave

            String[] headers = { "Usuario", "Contado", "Sistema", "Diferencia", "Fecha" };
            for (String h : headers) {
                PdfPCell celda = new PdfPCell(new Phrase(h, headerFont));
                celda.setBackgroundColor(headerBg);
                celda.setHorizontalAlignment(Element.ALIGN_CENTER);
                celda.setPadding(8);
                tabla.addCell(celda);
            }

            // Datos
            Font cellFont = new Font(Font.FontFamily.HELVETICA, 10);
            for (Map<String, String> row : datos) {
                tabla.addCell(new Phrase(row.get("usuario"), cellFont));
                tabla.addCell(new Phrase("$" + row.get("efectivo_contado"), cellFont));
                tabla.addCell(new Phrase("$" + row.get("saldo_sistema"), cellFont));
                tabla.addCell(new Phrase("$" + row.get("diferencia"), cellFont));
                tabla.addCell(new Phrase(row.get("fecha"), cellFont));
            }

            document.add(tabla);
            document.close();

            mostrarAlerta("Éxito", "PDF exportado correctamente.");

        } catch (Exception e) {
            e.printStackTrace();
            mostrarAlerta("Error", "No se pudo exportar a PDF.");
        }
    }

    @FXML
    private void exportarExcel() {
        try {
            List<Map<String, String>> datos = tablaCierres.getItems();

            Workbook workbook = new XSSFWorkbook();
            Sheet sheet = workbook.createSheet("Historial Cierres");

            Row header = sheet.createRow(0);
            String[] columnas = { "Usuario", "Efectivo Contado", "Saldo Sistema", "Diferencia", "Fecha" };

            for (int i = 0; i < columnas.length; i++) {
                header.createCell(i).setCellValue(columnas[i]);
            }

            int fila = 1;
            for (Map<String, String> row : datos) {
                Row r = sheet.createRow(fila++);
                r.createCell(0).setCellValue(row.get("usuario"));
                r.createCell(1).setCellValue(row.get("efectivo_contado"));
                r.createCell(2).setCellValue(row.get("saldo_sistema"));
                r.createCell(3).setCellValue(row.get("diferencia"));
                r.createCell(4).setCellValue(row.get("fecha"));
            }

            FileChooser fileChooser = new FileChooser();
            fileChooser.setTitle("Guardar Excel");
            fileChooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Archivos Excel", "*.xlsx"));
            File archivo = fileChooser.showSaveDialog(null);

            if (archivo != null) {
                FileOutputStream out = new FileOutputStream(archivo);
                workbook.write(out);
                workbook.close();
                out.close();
                mostrarAlerta("Éxito", "Excel exportado correctamente.");
            }

        } catch (Exception e) {
            e.printStackTrace();
            mostrarAlerta("Error", "No se pudo exportar a Excel.");
        }
    }

    private void mostrarAlerta(String titulo, String mensaje) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(titulo);
        alert.setHeaderText(null);
        alert.setContentText(mensaje);
        alert.showAndWait();
    }

    private void cargarUsuarios() {
        try {
            String urlStr = "http://localhost/PHP/ResumCaja/resumencaja/src/php/obtener_usuarios.php"
                    + "?usuario=" + URLEncoder.encode(usuario, "UTF-8")
                    + "&rol=" + URLEncoder.encode(rol, "UTF-8");
            URL url = URI.create(urlStr).toURL();

            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("GET");

            BufferedReader reader = new BufferedReader(new InputStreamReader(conn.getInputStream()));
            StringBuilder respuesta = new StringBuilder();
            String linea;
            while ((linea = reader.readLine()) != null) {
                respuesta.append(linea);
            }
            reader.close();

            Gson gson = new Gson();
            Type listType = new TypeToken<List<String>>() {
            }.getType();
            List<String> listaUsuarios = gson.fromJson(respuesta.toString(), listType);

            usuarioBox.getItems().clear();
            usuarioBox.getItems().add("Todos");
            usuarioBox.getItems().addAll(listaUsuarios);
            usuarioBox.getSelectionModel().selectFirst();

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @FXML
    private void filtrar() {
        String usuarioSeleccionado = usuarioBox.getValue();
        LocalDate fechaSeleccionada = selectorFecha.getValue();
        cargarDatos(usuarioSeleccionado, fechaSeleccionada);
    }

    private void cargarDatos(String usuarioFiltro, LocalDate fechaFiltro) {
        try {
            String urlStr = "http://localhost/PHP/ResumCaja/resumencaja/src/php/obtener_historial_cierres.php";

            if (usuarioFiltro != null && !usuarioFiltro.equals("Todos")) {
                urlStr += "?usuario=" + URLEncoder.encode(usuarioFiltro, "UTF-8");
            }

            if (fechaFiltro != null) {
                String separador = urlStr.contains("?") ? "&" : "?";
                urlStr += separador + "fecha=" + fechaFiltro;
            }

            URL url = URI.create(urlStr).toURL();
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("GET");
            System.err.println("url: " + urlStr);
            BufferedReader reader = new BufferedReader(new InputStreamReader(conn.getInputStream()));
            StringBuilder respuesta = new StringBuilder();
            String linea;
            while ((linea = reader.readLine()) != null) {
                respuesta.append(linea);
            }
            reader.close();

            Gson gson = new Gson();
            Type listType = new TypeToken<List<Map<String, String>>>() {
            }.getType();
            List<Map<String, String>> datos = gson.fromJson(respuesta.toString(), listType);
            tablaCierres.setItems(FXCollections.observableArrayList(datos));

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public void setUsuario(String usuario) {
        this.usuario = usuario;
    }

    public void setRol(String rol) {
        this.rol = rol;
    }

    @FXML
    private void volverMenu() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/resumencaja/menu.fxml"));
            AnchorPane root = loader.load();

            MenuController controller = loader.getController();
            controller.setUsuario(usuario);
            controller.setRol(rol);

            Stage stage = (Stage) tablaCierres.getScene().getWindow();
            stage.getScene().setRoot(root);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
