package com.resumencaja;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.itextpdf.text.BaseColor;
import com.itextpdf.text.Paragraph;
import com.itextpdf.text.Phrase;
import com.itextpdf.text.pdf.PdfPCell;
import com.itextpdf.text.pdf.PdfPTable;
import com.itextpdf.text.pdf.PdfWriter;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.control.*;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.scene.layout.AnchorPane;
import javafx.stage.FileChooser;
import javafx.stage.Stage;

import java.io.FileOutputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.lang.reflect.Type;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URL;
import java.net.URLEncoder;
import java.time.LocalDate;
import java.util.List;

import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.HorizontalAlignment;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

public class CajaGeneralController {

    @FXML
    private DatePicker fechaInicio;
    @FXML
    private DatePicker fechaFin;
    @FXML
    private ComboBox<String> tipoFiltro;
    @FXML
    private TextField montoFiltro;
    @FXML
    private TableView<MovimientoCaja> tablaMovimientos;
    @FXML
    private TableColumn<MovimientoCaja, String> colFecha;
    @FXML
    private TableColumn<MovimientoCaja, String> colTipo;
    @FXML
    private TableColumn<MovimientoCaja, Double> colMonto;
    @FXML
    private TableColumn<MovimientoCaja, String> colDescripcion;
    @FXML
    private TableColumn<MovimientoCaja, String> colUsuario;

    private final ObservableList<MovimientoCaja> listaMovimientos = FXCollections.observableArrayList();
    private ObservableList<Movimiento> movimientos = FXCollections.observableArrayList();
    String usuario;
    String rol;

    @FXML
    public void initialize() {

        colFecha.setCellValueFactory(cell -> cell.getValue().fechaProperty());
        colTipo.setCellValueFactory(cell -> cell.getValue().tipoProperty());
        colMonto.setCellValueFactory(cell -> cell.getValue().montoProperty().asObject());
        colDescripcion.setCellValueFactory(cell -> cell.getValue().descripcionProperty());
        colUsuario.setCellValueFactory(cell -> cell.getValue().usuarioProperty());
        tablaMovimientos.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);

        tipoFiltro.setItems(FXCollections.observableArrayList("Todos", "Ingreso", "Egreso"));
        tipoFiltro.getSelectionModel().selectFirst();

    }

    @FXML
    public void intentarCargar() {
        if (usuario != null && rol != null) {
            System.out.println("📡 Intentando cargar movimientos con:");
            System.out.println("🔑 Usuario: " + usuario);
            System.out.println("🎭 Rol: " + rol);
            cargarMovimientos();
        } else {
            System.out.println("⚠️ Esperando datos: usuario o rol es null");
        }
    }

    @FXML
    private void exportarExcel(ActionEvent event) {
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Guardar como Excel");
        fileChooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Archivo Excel", "*.xlsx"));
        fileChooser.setInitialFileName("caja_general.xlsx");
        Stage stage = (Stage) ((Button) event.getSource()).getScene().getWindow();
        var file = fileChooser.showSaveDialog(stage);

        if (file != null) {
            try (Workbook workbook = new XSSFWorkbook()) {
                var sheet = workbook.createSheet("Caja General");

                // Estilos
                CellStyle headerStyle = workbook.createCellStyle();
                org.apache.poi.ss.usermodel.Font headerFont = workbook.createFont();

                headerFont.setBold(true);
                headerStyle.setFont(headerFont);
                headerStyle.setFillForegroundColor(IndexedColors.GREY_25_PERCENT.getIndex());
                headerStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);
                headerStyle.setAlignment(HorizontalAlignment.CENTER);

                CellStyle monedaStyle = workbook.createCellStyle();
                monedaStyle.setDataFormat(workbook.createDataFormat().getFormat("$#,##0"));

                CellStyle alternadoStyle = workbook.createCellStyle();
                alternadoStyle.setFillForegroundColor(IndexedColors.LIGHT_TURQUOISE.getIndex());
                alternadoStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);

                // Encabezado
                var header = sheet.createRow(0);
                String[] columnas = { "Fecha", "Tipo", "Monto", "Descripción", "Usuario" };
                for (int i = 0; i < columnas.length; i++) {
                    var cell = header.createCell(i);
                    cell.setCellValue(columnas[i]);
                    cell.setCellStyle(headerStyle);
                }

                // Datos y totales
                double totalIngresos = 0;
                double totalEgresos = 0;
                boolean alternar = false;
                int fila = 1;

                for (Movimiento m : movimientos) {
                    var row = sheet.createRow(fila++);
                    if ("ingreso".equalsIgnoreCase(m.getTipo()))
                        totalIngresos += m.getMonto();
                    else if ("egreso".equalsIgnoreCase(m.getTipo()))
                        totalEgresos += m.getMonto();

                    CellStyle estiloFila = alternar ? alternadoStyle : null;
                    alternar = !alternar;

                    row.createCell(0).setCellValue(m.getHora());
                    row.createCell(1).setCellValue(m.getTipo());

                    var montoCell = row.createCell(2);
                    montoCell.setCellValue(m.getMonto());
                    montoCell.setCellStyle(monedaStyle);

                    row.createCell(3).setCellValue(m.getDescripcion());
                    row.createCell(4).setCellValue(m.getUsuario());

                    if (estiloFila != null) {
                        for (int c = 0; c <= 4; c++) {
                            if (row.getCell(c) != null)
                                row.getCell(c).setCellStyle(estiloFila);
                        }
                    }
                }

                // Totales
                int resumenInicio = fila + 1;

                sheet.createRow(resumenInicio).createCell(1).setCellValue("Total Ingresos:");
                var ingresosCell = sheet.getRow(resumenInicio).createCell(2);
                ingresosCell.setCellValue(totalIngresos);
                ingresosCell.setCellStyle(monedaStyle);

                sheet.createRow(resumenInicio + 1).createCell(1).setCellValue("Total Egresos:");
                var egresosCell = sheet.getRow(resumenInicio + 1).createCell(2);
                egresosCell.setCellValue(totalEgresos);
                egresosCell.setCellStyle(monedaStyle);

                sheet.createRow(resumenInicio + 2).createCell(1).setCellValue("Saldo Final:");
                var saldoCell = sheet.getRow(resumenInicio + 2).createCell(2);
                saldoCell.setCellValue(totalIngresos - totalEgresos);
                saldoCell.setCellStyle(monedaStyle);

                // Autoajustar columnas
                for (int i = 0; i <= 4; i++) {
                    sheet.autoSizeColumn(i);
                }

                try (var fileOut = new FileOutputStream(file)) {
                    workbook.write(fileOut);
                }

                mostrarAlerta("Exportado correctamente a Excel.");
            } catch (Exception e) {
                mostrarAlerta("❌ Error al exportar Excel.");
                e.printStackTrace();
            }
        }
    }

    private void mostrarAlerta(String mensaje) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Exportar");
        alert.setHeaderText(null);
        alert.setContentText(mensaje);
        alert.showAndWait();
    }

    @FXML
    private void exportarPDF(ActionEvent event) {
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Guardar como PDF");
        fileChooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Archivo PDF", "*.pdf"));
        fileChooser.setInitialFileName("caja_general.pdf");
        Stage stage = (Stage) ((Button) event.getSource()).getScene().getWindow();
        var file = fileChooser.showSaveDialog(stage);

        if (file != null) {
            try (var output = new FileOutputStream(file)) {
                var document = new com.itextpdf.text.Document();
                PdfWriter.getInstance(document, output);
                document.open();

                // Título estilizado
                Paragraph titulo = new Paragraph("📋 Movimientos de Caja General",
                        new com.itextpdf.text.Font(com.itextpdf.text.Font.FontFamily.HELVETICA, 18,
                                com.itextpdf.text.Font.BOLD));
                titulo.setAlignment(Paragraph.ALIGN_CENTER);
                document.add(titulo);

                document.add(new Paragraph("\n"));

                // Tabla principal
                PdfPTable table = new PdfPTable(5);
                table.setWidthPercentage(100);
                table.setWidths(new float[] { 2, 2, 2, 4, 3 });

                String[] headers = { "Fecha", "Tipo", "Monto", "Descripción", "Usuario" };
                for (String header : headers) {
                    PdfPCell cell = new PdfPCell(new Phrase(header,
                            new com.itextpdf.text.Font(com.itextpdf.text.Font.FontFamily.HELVETICA, 12,
                                    com.itextpdf.text.Font.BOLD, BaseColor.WHITE)));
                    cell.setBackgroundColor(new BaseColor(80, 80, 80));
                    cell.setHorizontalAlignment(PdfPCell.ALIGN_CENTER);
                    cell.setPadding(5);
                    table.addCell(cell);
                }

                double totalIngresos = 0;
                double totalEgresos = 0;
                boolean alternar = false;

                for (Movimiento m : movimientos) {
                    BaseColor fondo = alternar ? new BaseColor(245, 245, 245) : BaseColor.WHITE;
                    alternar = !alternar;

                    if ("ingreso".equalsIgnoreCase(m.getTipo()))
                        totalIngresos += m.getMonto();
                    if ("egreso".equalsIgnoreCase(m.getTipo()))
                        totalEgresos += m.getMonto();

                    table.addCell(crearCelda(m.getHora(), fondo, PdfPCell.ALIGN_CENTER));
                    table.addCell(crearCelda(m.getTipo(), fondo, PdfPCell.ALIGN_CENTER));
                    table.addCell(crearCelda(String.format("$%,.0f", m.getMonto()), fondo, PdfPCell.ALIGN_RIGHT));
                    table.addCell(crearCelda(m.getDescripcion(), fondo, PdfPCell.ALIGN_LEFT));
                    table.addCell(
                            crearCelda(m.getUsuario() != null ? m.getUsuario() : "–", fondo, PdfPCell.ALIGN_CENTER));
                }

                document.add(table);
                document.add(new Paragraph("\n"));

                // Totales
                PdfPTable resumen = new PdfPTable(2);
                resumen.setWidthPercentage(50);
                resumen.setHorizontalAlignment(Paragraph.ALIGN_RIGHT);
                resumen.setWidths(new float[] { 3, 2 });

                PdfPCell ingresosLabel = new PdfPCell(new Phrase("Total Ingresos:",
                        new com.itextpdf.text.Font(com.itextpdf.text.Font.FontFamily.HELVETICA, 12,
                                com.itextpdf.text.Font.BOLD)));
                ingresosLabel.setBackgroundColor(new BaseColor(220, 255, 220));
                ingresosLabel.setPadding(5);

                PdfPCell ingresosValor = new PdfPCell(new Phrase(String.format("$%,.0f", totalIngresos)));
                ingresosValor.setHorizontalAlignment(PdfPCell.ALIGN_RIGHT);
                ingresosValor.setBackgroundColor(new BaseColor(220, 255, 220));
                ingresosValor.setPadding(5);

                PdfPCell egresosLabel = new PdfPCell(new Phrase("Total Egresos:",
                        new com.itextpdf.text.Font(com.itextpdf.text.Font.FontFamily.HELVETICA, 12,
                                com.itextpdf.text.Font.BOLD)));
                egresosLabel.setBackgroundColor(new BaseColor(255, 230, 230));
                egresosLabel.setPadding(5);

                PdfPCell egresosValor = new PdfPCell(new Phrase(String.format("$%,.0f", totalEgresos)));
                egresosValor.setHorizontalAlignment(PdfPCell.ALIGN_RIGHT);
                egresosValor.setBackgroundColor(new BaseColor(255, 230, 230));
                egresosValor.setPadding(5);

                resumen.addCell(ingresosLabel);
                resumen.addCell(ingresosValor);
                resumen.addCell(egresosLabel);
                resumen.addCell(egresosValor);

                document.add(resumen);

                document.close();

                mostrarAlerta("Exportado correctamente a PDF.");
            } catch (Exception e) {
                mostrarAlerta("❌ Error al exportar PDF.");
                e.printStackTrace();
            }
        }
    }

    private PdfPCell crearCelda(String texto, BaseColor fondo, int alineacion) {
        PdfPCell celda = new PdfPCell(new Phrase(texto != null ? texto : "–",
                new com.itextpdf.text.Font(com.itextpdf.text.Font.FontFamily.HELVETICA, 11)));
        celda.setBackgroundColor(fondo);
        celda.setHorizontalAlignment(alineacion);
        celda.setVerticalAlignment(PdfPCell.ALIGN_MIDDLE);
        celda.setPadding(5);
        return celda;
    }

    @FXML
    private void cargarMovimientos() {
        try {
            URL url = URI.create("http://localhost/PHP/ResumCaja/resumencaja/src/php/getCajaGeneral.php"
                    + "?usuario=" + URLEncoder.encode(usuario, "UTF-8")
                    + "&rol=" + URLEncoder.encode(rol, "UTF-8")).toURL();
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("GET");

            System.out.println("🌐 URL solicitada: " + url);

            Reader reader = new InputStreamReader(conn.getInputStream(), "UTF-8");

            Type listType = new TypeToken<List<Movimiento>>() {
            }.getType();
            List<Movimiento> movimientosDTO = new Gson().fromJson(reader, listType);

            // Convertimos Movimiento (DTO) a MovimientoCaja (JavaFX)
            this.movimientos = FXCollections.observableArrayList(movimientosDTO); // ← actualiza la lista usada por
                                                                                  // exportar
            List<MovimientoCaja> listaCaja = movimientosDTO.stream()
                    .map(dto -> new MovimientoCaja(
                            dto.getHora(),
                            dto.getTipo(),
                            dto.getMonto(),
                            dto.getDescripcion(),
                            dto.getUsuario() != null ? dto.getUsuario() : "Sin usuario"))
                    .toList();

            listaMovimientos.setAll(listaCaja);
            tablaMovimientos.setItems(listaMovimientos);

            if (!movimientos.isEmpty()) {
                System.out.println("Primer movimiento: " + movimientos.get(0).getDescripcion());
            }

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @FXML
    private void filtrarMovimientos() {
        ObservableList<MovimientoCaja> filtrados = FXCollections.observableArrayList();

        for (MovimientoCaja m : listaMovimientos) {
            boolean coincide = true;

            LocalDate fechaMov = LocalDate.parse(m.getFecha().split(" ")[0]);
            if (fechaInicio.getValue() != null && fechaMov.isBefore(fechaInicio.getValue()))
                coincide = false;
            if (fechaFin.getValue() != null && fechaMov.isAfter(fechaFin.getValue()))
                coincide = false;
            if (!tipoFiltro.getValue().equals("Todos") && !m.getTipo().equalsIgnoreCase(tipoFiltro.getValue()))
                coincide = false;
            if (!montoFiltro.getText().isEmpty()) {
                try {
                    double min = Double.parseDouble(montoFiltro.getText());
                    if (m.getMonto() < min)
                        coincide = false;
                } catch (NumberFormatException e) {
                    System.out.println("Monto inválido.");
                }
            }

            if (coincide)
                filtrados.add(m);
        }

        tablaMovimientos.setItems(filtrados);
    }

    @FXML
    private void limpiarFiltros() {
        fechaInicio.setValue(null);
        fechaFin.setValue(null);
        tipoFiltro.getSelectionModel().selectFirst();
        montoFiltro.clear();
        tablaMovimientos.setItems(listaMovimientos);
    }

    public void setRol(String rol) {
        this.rol = rol;
        System.out.println("✅ ROL recibido: " + rol);
    }

    public void setUsuario(String usuario) {
        this.usuario = usuario;
        System.out.println("✅ Usuario recibido: " + usuario);
    }

    @FXML
    private void volverMenu(ActionEvent event) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/resumencaja/menu.fxml"));
            AnchorPane root = loader.load(); // ⬅️ ¡Carga el FXML!

            MenuController controller = loader.getController();
            controller.setUsuario(usuario); // ✅ Pasa el usuario
            controller.setRol(rol); // ✅ PASAR usuario
            Stage stage = (Stage) tablaMovimientos.getScene().getWindow();
            stage.getScene().setRoot(root);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

}
