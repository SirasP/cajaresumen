package com.resumencaja;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.stage.Stage;

import javafx.scene.control.TableView;
import javafx.scene.control.TableColumn;
import java.net.URI;
import java.net.URL;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;

import java.net.URLEncoder;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import javafx.scene.control.TableCell;
import javafx.util.Callback;
import com.itextpdf.text.*;
import com.itextpdf.text.pdf.*;
import java.io.File;
import java.io.FileOutputStream;
import java.time.LocalDateTime;
import javafx.stage.FileChooser;

public class ResumenDiarioController {
    private List<Movimiento> movimientosOriginales = new ArrayList<>();
    @FXML
    private Label ingresosLabel;
    @FXML
    private Label egresosLabel;
    @FXML
    private Label saldoLabel;
    @FXML
    private DatePicker selectorFecha;

    @FXML
    private ComboBox<String> comboTipo;
    @FXML
    private TextField campoBusqueda;

    @FXML
    private TableView<Movimiento> tablaMovimientos;
    @FXML
    private TableColumn<Movimiento, String> colHora;
    @FXML
    private TableColumn<Movimiento, String> colTipo;
    @FXML
    private TableColumn<Movimiento, String> colMotivo;
    @FXML
    private TableColumn<Movimiento, Double> colMonto;
    @FXML
    private TableColumn<Movimiento, String> colUsuario;
    @FXML
    private TableColumn<Movimiento, String> colTipoDoc;
    @FXML
    private TableColumn<Movimiento, String> colNroDoc;
    @FXML
    private ComboBox<String> usuarioBox;
    @FXML
    private TableColumn<Movimiento, Void> colAcciones;
    @FXML
    private TableColumn<MovimientoCaja, String> colMetodoPago;
    String usuario;
    String rol;

    @FXML
    public void initialize() {

        cargarUsuarios(); // ⬅️ llama a la nueva función
        if (usuarioBox != null) {
            usuarioBox.setOnAction(e -> {
                if (selectorFecha.getValue() != null) {
                    // Siempre pasar el valor correcto según selección
                    cargarResumen(selectorFecha.getValue(), usuarioBox.getValue());
                }
            });
        }

        comboTipo.getItems().addAll("Todos", "Ingreso", "Egreso");
        comboTipo.setValue("Todos"); // Valor por defecto
        comboTipo.setOnAction(e -> aplicarFiltros());

        campoBusqueda.textProperty().addListener((observable, oldValue, newValue) -> aplicarFiltros());

        colHora.setCellValueFactory(new PropertyValueFactory<>("hora"));
        colTipo.setCellValueFactory(new PropertyValueFactory<>("tipo"));
        colMotivo.setCellValueFactory(new PropertyValueFactory<>("descripcion"));
        colMonto.setCellValueFactory(new PropertyValueFactory<>("monto"));
        colUsuario.setCellValueFactory(new PropertyValueFactory<>("usuario"));
        colTipoDoc.setCellValueFactory(new PropertyValueFactory<>("tipoDocumento"));
        colNroDoc.setCellValueFactory(new PropertyValueFactory<>("numeroDocumento"));
        colMetodoPago.setCellValueFactory(new PropertyValueFactory<>("metodoPago"));

        tablaMovimientos.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);

        selectorFecha.setValue(LocalDate.now());
        selectorFecha.valueProperty().addListener((obs, oldDate, newDate) -> {
            if (newDate != null && usuarioBox != null && usuarioBox.getValue() != null) {
                cargarResumen(newDate, usuarioBox.getValue());
            } else if (newDate != null) {
                cargarResumen(newDate, usuario); // fallback al usuario actual
            }
        });

        colAcciones.setCellFactory(new Callback<TableColumn<Movimiento, Void>, TableCell<Movimiento, Void>>() {
            @Override
            public TableCell<Movimiento, Void> call(final TableColumn<Movimiento, Void> param) {
                return new TableCell<Movimiento, Void>() {
                    private final Button btn = new Button("🗑 Eliminar");

                    {
                        btn.setStyle("-fx-background-color: #e74c3c; -fx-text-fill: white;");
                        btn.setOnAction(e -> {
                            Movimiento movimiento = getTableView().getItems().get(getIndex());
                            eliminarMovimiento(movimiento);
                        });
                    }

                    @Override
                    protected void updateItem(Void item, boolean empty) {
                        super.updateItem(item, empty);
                        setGraphic(empty ? null : btn);
                    }
                };
            }
        });

    }

    private void eliminarMovimiento(Movimiento movimiento) {
        Alert confirmacion = new Alert(Alert.AlertType.CONFIRMATION);
        confirmacion.setTitle("Confirmar eliminación");
        confirmacion.setHeaderText("¿Estás seguro de eliminar este movimiento?");
        confirmacion.setContentText("Descripción: " + movimiento.getDescripcion());

        confirmacion.showAndWait().ifPresent(respuesta -> {
            if (respuesta == ButtonType.OK) {
                try {
                    String urlStr = "http://localhost/PHP/ResumCaja/resumencaja/src/php/eliminar_movimiento.php?id="
                            + movimiento.getId();
                    URI uri = URI.create(urlStr);
                    HttpURLConnection conn = (HttpURLConnection) uri.toURL().openConnection();
                    conn.setRequestMethod("GET");
                    System.out.println("Eliminando ID: " + movimiento.getId());
                    if (conn.getResponseCode() == 200) {
                        tablaMovimientos.getItems().remove(movimiento);
                        movimientosOriginales.remove(movimiento);
                        aplicarFiltros();
                        mostrarAlerta("✅ Eliminado", "Movimiento eliminado correctamente.");
                    } else {
                        mostrarAlerta("❌ Error", "No se pudo eliminar el movimiento.");
                    }
                } catch (Exception e) {
                    e.printStackTrace();
                    mostrarAlerta("❌ Error", "Excepción al eliminar: " + e.getMessage());
                }
            }
        });
    }

    public void inicializarResumen() {
        if (selectorFecha.getValue() != null && usuario != null && rol != null) {
            cargarUsuarios(); // ✅ aquí ya tienes usuario y rol seteados
            cargarResumen(selectorFecha.getValue(), usuarioBox != null ? usuarioBox.getValue() : usuario);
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

    private void cargarUsuarios() {
        String usuarioSafe = (usuario != null) ? usuario : "";
        String rolSafe = (rol != null) ? rol : "";

        try {
            String urlStr = "http://localhost/PHP/ResumCaja/resumencaja/src/php/obtener_usuarios.php"
                    + "?usuario=" + URLEncoder.encode(usuarioSafe, "UTF-8")
                    + "&rol=" + URLEncoder.encode(rolSafe, "UTF-8");
            URL url = URI.create(urlStr).toURL();

            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("GET");

            BufferedReader in = new BufferedReader(new InputStreamReader(conn.getInputStream()));
            StringBuilder response = new StringBuilder();
            String inputLine;
            while ((inputLine = in.readLine()) != null) {
                response.append(inputLine);
            }
            in.close();

            JsonArray array = JsonParser.parseString(response.toString()).getAsJsonArray();
            System.out.println("Rol: " + rol);
            System.out.println("Usuarios recibidos: " + array.size());
            System.out.println("Respuesta cruda del servidor: " + response);
            // Agregar "Todos" solo si es admin
            if ("admin".equalsIgnoreCase(rol)) {
                usuarioBox.getItems().add("Todos");
            }

            for (JsonElement el : array) {
                usuarioBox.getItems().add(el.getAsString());
            }

            // Valor por defecto
            if ("admin".equalsIgnoreCase(rol)) {
                usuarioBox.setValue("Todos");
            } else if (array.size() > 0) {
                usuarioBox.setValue(array.get(0).getAsString());
                usuarioBox.setDisable(true); // opcional: bloquear cambios para usuarios normales
            }

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @FXML
    private void exportarPDF() {
        try {
            FileChooser fileChooser = new FileChooser();
            fileChooser.setTitle("Guardar reporte PDF");
            fileChooser.setInitialFileName("ResumenCaja_" +
                    LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmm")) + ".pdf");
            fileChooser.getExtensionFilters().add(
                    new FileChooser.ExtensionFilter("Archivos PDF (*.pdf)", "*.pdf"));

            File archivo = fileChooser.showSaveDialog(null);

            if (archivo != null) {
                Document documento = new Document(PageSize.A4, 40, 40, 50, 50);
                PdfWriter.getInstance(documento, new FileOutputStream(archivo));
                documento.open();

                // Título centrado
                Paragraph titulo = new Paragraph("Resumen Diario de Caja",
                        FontFactory.getFont(FontFactory.HELVETICA_BOLD, 22));
                titulo.setAlignment(Element.ALIGN_CENTER);
                documento.add(titulo);

                Paragraph fecha = new Paragraph("Fecha: " + selectorFecha.getValue(),
                        FontFactory.getFont(FontFactory.HELVETICA, 12));
                fecha.setAlignment(Element.ALIGN_CENTER);
                documento.add(fecha);

                documento.add(Chunk.NEWLINE);

                // Tabla de movimientos
                PdfPTable tabla = new PdfPTable(7);
                tabla.setWidthPercentage(100);
                tabla.setWidths(new int[] { 2, 2, 4, 2, 2 });

                String[] headers = { "Hora", "Tipo", "Descripción", "Monto", "Usuario", "Tipo Doc", "N° Doc" };
                for (String header : headers) {
                    PdfPCell celda = new PdfPCell(new Phrase(header,
                            FontFactory.getFont(FontFactory.HELVETICA_BOLD, 14, BaseColor.WHITE)));
                    celda.setBackgroundColor(new BaseColor(80, 80, 80)); // gris oscuro
                    celda.setHorizontalAlignment(Element.ALIGN_CENTER);
                    celda.setVerticalAlignment(Element.ALIGN_MIDDLE);
                    celda.setPadding(7);
                    tabla.addCell(celda);
                }

                boolean alternar = false;
                double totalIngresos = 0;
                double totalEgresos = 0;

                for (Movimiento mov : tablaMovimientos.getItems()) {
                    BaseColor fondo = alternar ? new BaseColor(245, 245, 245) : BaseColor.WHITE;
                    alternar = !alternar;

                    String tipo = mov.getTipo();
                    double monto = mov.getMonto();

                    if ("ingreso".equalsIgnoreCase(tipo)) {
                        totalIngresos += monto;
                    } else if ("egreso".equalsIgnoreCase(tipo)) {
                        totalEgresos += monto;
                    }

                    tabla.addCell(crearCelda(mov.getHora(), fondo, Element.ALIGN_CENTER));
                    tabla.addCell(crearCelda(tipo, fondo, Element.ALIGN_CENTER));
                    tabla.addCell(crearCelda(mov.getDescripcion(), fondo, Element.ALIGN_LEFT));
                    tabla.addCell(crearCelda(String.format("$%,.0f", monto), fondo, Element.ALIGN_RIGHT));
                    tabla.addCell(
                            crearCelda(mov.getUsuario() != null ? mov.getUsuario() : "–", fondo, Element.ALIGN_CENTER));
                }

                documento.add(tabla);

                // Espacio
                documento.add(Chunk.NEWLINE);

                // Segunda tabla: Totales
                PdfPTable resumen = new PdfPTable(2);
                resumen.setWidthPercentage(50);
                resumen.setHorizontalAlignment(Element.ALIGN_RIGHT);
                resumen.setWidths(new int[] { 3, 2 });

                PdfPCell celda1 = new PdfPCell(new Phrase("Total Ingresos:",
                        FontFactory.getFont(FontFactory.HELVETICA_BOLD, 12)));
                celda1.setBackgroundColor(new BaseColor(220, 255, 220));
                celda1.setPadding(6);

                PdfPCell celda2 = new PdfPCell(new Phrase(String.format("$%,.0f", totalIngresos),
                        FontFactory.getFont(FontFactory.HELVETICA_BOLD, 12)));
                celda2.setHorizontalAlignment(Element.ALIGN_RIGHT);
                celda2.setBackgroundColor(new BaseColor(220, 255, 220));
                celda2.setPadding(6);

                PdfPCell celda3 = new PdfPCell(new Phrase("Total Egresos:",
                        FontFactory.getFont(FontFactory.HELVETICA_BOLD, 12)));
                celda3.setBackgroundColor(new BaseColor(255, 230, 230));
                celda3.setPadding(6);

                PdfPCell celda4 = new PdfPCell(new Phrase(String.format("$%,.0f", totalEgresos),
                        FontFactory.getFont(FontFactory.HELVETICA_BOLD, 12)));
                celda4.setHorizontalAlignment(Element.ALIGN_RIGHT);
                celda4.setBackgroundColor(new BaseColor(255, 230, 230));
                celda4.setPadding(6);

                resumen.addCell(celda1);
                resumen.addCell(celda2);
                resumen.addCell(celda3);
                resumen.addCell(celda4);

                documento.add(resumen);

                documento.add(Chunk.NEWLINE);
                documento.add(new Paragraph("Reporte generado el " +
                        LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm")),
                        FontFactory.getFont(FontFactory.HELVETICA_OBLIQUE, 9)));

                documento.close();

                mostrarAlerta("✅ Éxito", "PDF guardado en:\n" + archivo.getAbsolutePath());
            }

        } catch (Exception e) {
            e.printStackTrace();
            mostrarAlerta("❌ Error", "Ocurrió un error al generar el PDF:\n" + e.getMessage());
        }
    }

    // Función auxiliar
    private PdfPCell crearCelda(String texto, BaseColor fondo, int alineacion) {
        PdfPCell celda = new PdfPCell(new Phrase(texto != null ? texto : "–",
                FontFactory.getFont(FontFactory.HELVETICA, 11)));
        celda.setBackgroundColor(fondo);
        celda.setHorizontalAlignment(alineacion);
        celda.setVerticalAlignment(Element.ALIGN_MIDDLE);
        celda.setPadding(5);
        return celda;
    }

    @FXML
    private void exportarExcel() {
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Guardar reporte Excel");
        fileChooser.setInitialFileName("ResumenCaja_" +
                LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmm")) + ".xlsx");
        fileChooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter("Archivos Excel (*.xlsx)", "*.xlsx"));

        File archivo = fileChooser.showSaveDialog(null);
        if (archivo == null)
            return;

        try (Workbook workbook = new XSSFWorkbook()) {
            Sheet hoja = workbook.createSheet("Resumen Diario");

            // Estilos
            CellStyle estiloTitulo = workbook.createCellStyle();
            org.apache.poi.ss.usermodel.Font fontTitulo = workbook.createFont();
            fontTitulo.setFontHeightInPoints((short) 14);
            fontTitulo.setBold(true);
            estiloTitulo.setFont(fontTitulo);

            CellStyle estiloEncabezado = workbook.createCellStyle();
            org.apache.poi.ss.usermodel.Font fontEncabezado = workbook.createFont();
            fontEncabezado.setBold(true);
            estiloEncabezado.setFont(fontEncabezado);
            estiloEncabezado.setFillForegroundColor(IndexedColors.GREY_25_PERCENT.getIndex());
            estiloEncabezado.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            estiloEncabezado.setAlignment(HorizontalAlignment.CENTER);

            CellStyle estiloAlternado = workbook.createCellStyle();
            estiloAlternado.setFillForegroundColor(IndexedColors.LIGHT_TURQUOISE.getIndex());
            estiloAlternado.setFillPattern(FillPatternType.SOLID_FOREGROUND);

            CellStyle estiloMoneda = workbook.createCellStyle();
            estiloMoneda.setDataFormat(workbook.createDataFormat().getFormat("$#,##0"));

            // Título
            Row titulo = hoja.createRow(0);
            Cell celdaTitulo = titulo.createCell(0);
            celdaTitulo.setCellValue("Resumen Diario de Caja - Fecha: " + selectorFecha.getValue());
            celdaTitulo.setCellStyle(estiloTitulo);

            // Encabezado
            Row encabezado = hoja.createRow(2);
            String[] columnas = { "Hora", "Tipo", "Descripción", "Monto", "Usuario", "Tipo Doc", "N° Doc" };
            for (int i = 0; i < columnas.length; i++) {
                Cell celda = encabezado.createCell(i);
                celda.setCellValue(columnas[i]);
                celda.setCellStyle(estiloEncabezado);
            }

            // Datos
            int fila = 3;
            boolean alternar = false;
            double totalIngresos = 0;
            double totalEgresos = 0;

            for (Movimiento mov : tablaMovimientos.getItems()) {
                Row row = hoja.createRow(fila++);
                CellStyle estiloFila = alternar ? estiloAlternado : null;
                alternar = !alternar;

                row.createCell(0).setCellValue(mov.getHora());
                row.createCell(1).setCellValue(mov.getTipo());
                row.createCell(2).setCellValue(mov.getDescripcion());

                Cell montoCell = row.createCell(3);
                montoCell.setCellValue(mov.getMonto());
                montoCell.setCellStyle(estiloMoneda);
                if (mov.getTipo().equalsIgnoreCase("ingreso"))
                    totalIngresos += mov.getMonto();
                else if (mov.getTipo().equalsIgnoreCase("egreso"))
                    totalEgresos += mov.getMonto();

                row.createCell(4).setCellValue(mov.getUsuario() != null ? mov.getUsuario() : "–");

                if (estiloFila != null) {
                    for (int c = 0; c <= 4; c++) {
                        row.getCell(c).setCellStyle(estiloFila);
                    }
                }
            }

            // Totales en fila aparte
            Row resumen = hoja.createRow(fila + 1);
            resumen.createCell(2).setCellValue("Total Ingresos:");
            Cell ingresoCell = resumen.createCell(3);
            ingresoCell.setCellValue(totalIngresos);
            ingresoCell.setCellStyle(estiloMoneda);

            Row resumen2 = hoja.createRow(fila + 2);
            resumen2.createCell(2).setCellValue("Total Egresos:");
            Cell egresoCell = resumen2.createCell(3);
            egresoCell.setCellValue(totalEgresos);
            egresoCell.setCellStyle(estiloMoneda);

            // Autoajustar columnas
            for (int i = 0; i <= 4; i++)
                hoja.autoSizeColumn(i);

            try (FileOutputStream out = new FileOutputStream(archivo)) {
                workbook.write(out);
            }

            mostrarAlerta("✅ Éxito", "Archivo Excel generado:\n" + archivo.getAbsolutePath());

        } catch (Exception e) {
            e.printStackTrace();
            mostrarAlerta("❌ Error", "Ocurrió un error al generar el Excel.");
        }
    }

    private void mostrarAlerta(String titulo, String mensaje) {
        Alert alerta = new Alert(Alert.AlertType.INFORMATION);
        alerta.setTitle(titulo);
        alerta.setHeaderText(null);
        alerta.setContentText(mensaje);
        alerta.showAndWait();
    }

    private void aplicarFiltros() {
        String filtroTipo = (comboTipo.getValue() != null) ? comboTipo.getValue() : "Todos";
        String textoBusqueda = (campoBusqueda.getText() != null) ? campoBusqueda.getText().toLowerCase() : "";

        tablaMovimientos.getItems().clear();

        for (Movimiento mov : movimientosOriginales) {
            String tipo = (mov.getTipo() != null) ? mov.getTipo() : "";
            String descripcion = (mov.getDescripcion() != null) ? mov.getDescripcion() : "";
            String usuarioMov = (mov.getUsuario() != null) ? mov.getUsuario() : "";

            boolean coincideTipo = filtroTipo.equals("Todos") || tipo.equalsIgnoreCase(filtroTipo);
            boolean coincideTexto = descripcion.toLowerCase().contains(textoBusqueda)
                    || usuarioMov.toLowerCase().contains(textoBusqueda);

            if (coincideTipo && coincideTexto) {
                tablaMovimientos.getItems().add(mov);
            }
        }
    }

    private void cargarResumen(LocalDate fecha, String usuarioSeleccionado) {
        String fechaFormateada = fecha.format(DateTimeFormatter.ofPattern("yyyy-MM-dd"));
        // 👇 Interpreta "Todos" como cadena vacía

        try {
            String urlStr = "http://localhost/PHP/ResumCaja/resumencaja/src/php/obtener_resumen_diario.php"
                    + "?fecha=" + fechaFormateada
                    + "&usuario=" + URLEncoder.encode(
                            (usuarioBox != null && usuarioBox.getValue() != null
                                    && !usuarioBox.getValue().equals("Todos"))
                                            ? usuarioBox.getValue()
                                            : "", // <--- cadena vacía real para "Todos"
                            "UTF-8")
                    + "&rol=" + URLEncoder.encode(rol, "UTF-8");
            URL url = URI.create(urlStr).toURL();
            System.out.println("URL que se usará: " + urlStr);

            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("GET");

            if (conn.getResponseCode() == 200) {
                BufferedReader in = new BufferedReader(new InputStreamReader(conn.getInputStream()));
                StringBuilder response = new StringBuilder();
                String inputLine;

                while ((inputLine = in.readLine()) != null) {
                    response.append(inputLine);
                }
                in.close();

                JsonObject json = JsonParser.parseString(response.toString()).getAsJsonObject();

                double ingresos = json.get("ingresos").getAsDouble();
                double egresos = json.get("egresos").getAsDouble();
                double saldo = json.get("saldo").getAsDouble();

                saldoLabel.setText(formatoMoneda(saldo));

                ingresosLabel.setText(formatoMoneda(ingresos));
                egresosLabel.setText(formatoMoneda(egresos));
                saldoLabel.setText(formatoMoneda(saldo));

                tablaMovimientos.getItems().clear();
                JsonArray lista = json.getAsJsonArray("movimientos");
                movimientosOriginales.clear(); // limpia la lista original

                for (JsonElement elemento : lista) {
                    JsonObject mov = elemento.getAsJsonObject();

                    String hora = mov.has("hora") && !mov.get("hora").isJsonNull() ? mov.get("hora").getAsString() : "";
                    String tipo = mov.has("tipo") && !mov.get("tipo").isJsonNull() ? mov.get("tipo").getAsString() : "";
                    String descripcion = mov.has("descripcion") && !mov.get("descripcion").isJsonNull()
                            ? mov.get("descripcion").getAsString()
                            : "";
                    double monto = mov.has("monto") && !mov.get("monto").isJsonNull() ? mov.get("monto").getAsDouble()
                            : 0.0;
                    String usuario = mov.has("usuario") && !mov.get("usuario").isJsonNull()
                            ? mov.get("usuario").getAsString()
                            : "Sin registrar";
                    String tipoDocumento = mov.has("tipo_documento") && !mov.get("tipo_documento").isJsonNull()
                            ? mov.get("tipo_documento").getAsString()
                            : "";

                    String numeroDocumento = mov.has("numero_documento") && !mov.get("numero_documento").isJsonNull()
                            ? mov.get("numero_documento").getAsString()
                            : "";

                    int id = mov.has("id") && !mov.get("id").isJsonNull() ? mov.get("id").getAsInt() : -1;

                    String metodoPago = mov.has("metodo_pago") && !mov.get("metodo_pago").isJsonNull()
                            ? mov.get("metodo_pago").getAsString()
                            : "";

                    Movimiento m = new Movimiento(id, hora, tipo, descripcion, monto, usuario, tipoDocumento,
                            numeroDocumento, metodoPago);

                    movimientosOriginales.add(m); // ✅ guarda en lista original
                }
                campoBusqueda.setText(""); // ✅ limpia búsqueda
                comboTipo.setValue("Todos"); // ✅ fuerza mostrar todo
                aplicarFiltros(); // ✅ actualiza tabla

            } else {
                ingresosLabel.setText("Error HTTP");
                egresosLabel.setText("Error HTTP");
                saldoLabel.setText("Error HTTP");
            }

        } catch (Exception e) {
            ingresosLabel.setText("Error");
            egresosLabel.setText("Error");
            saldoLabel.setText("Error");
            e.printStackTrace();
        }
    }

    private String formatoMoneda(double valor) {
        return "$" + String.format("%,.0f", valor);
    }

    @FXML
    private void volverMenu() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/resumencaja/menu.fxml"));
            Parent root = loader.load();

            MenuController controller = loader.getController();
            controller.setUsuario(usuario); // ✅ Pasa el usuario
            controller.setRol(rol); // ✅ Pasa el usuario

            Stage stage = new Stage();
            stage.setTitle("Menú Principal");
            stage.setScene(new Scene(root));
            stage.show();

            // Cerrar la ventana actual
            Stage thisStage = (Stage) selectorFecha.getScene().getWindow();
            thisStage.close();

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

}
