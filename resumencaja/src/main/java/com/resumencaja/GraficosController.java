package com.resumencaja;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.chart.PieChart;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.scene.layout.AnchorPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import javafx.scene.control.Alert;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Tooltip;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URL;
import java.net.URLEncoder;
import java.time.LocalDate;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import java.lang.reflect.Type;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class GraficosController {

    @FXML
    private PieChart graficoMetodoPago;
    @FXML
    private StackPane contenedorGrafico;
    String usuario;
    String rol;

    @FXML
    private DatePicker fechaInicio;
    @FXML
    private DatePicker fechaFin;
    @FXML
    private GridPane contenedorGraficos;

    @FXML
    public void initialize() {
        LocalDate hoy = LocalDate.now();
        fechaInicio.setValue(hoy);
        fechaFin.setValue(hoy);
        Platform.runLater(() -> {
            if (usuario != null && rol != null) {
                cargarGraficoMetodoPago();
            }
        });
    }

    public void setUsuario(String usuario) {
        this.usuario = usuario;
        System.out.println("✅ Usuario recibido: " + usuario);
        // Intenta cargar solo si ambos datos están listos
        intentarCargar();
    }

    public void setRol(String rol) {
        this.rol = rol;
        System.out.println("✅ ROL recibido: " + rol);
        // Intenta cargar solo si ambos datos están listos
        intentarCargar();
    }

    private void intentarCargar() {
        if (usuario != null && rol != null) {
            cargarGraficoMetodoPago();
        }
    }

    @FXML
    private void cargarGraficoMetodoPago() {
        try {
            String fechaIni = fechaInicio.getValue() != null ? fechaInicio.getValue().toString() : "";
            String fechaFinStr = fechaFin.getValue() != null ? fechaFin.getValue().toString() : "";

            String urlString = "http://localhost/PHP/ResumCaja/resumencaja/src/php/obtener_metodos_pago.php"
                    + "?usuario=" + URLEncoder.encode(usuario, "UTF-8")
                    + "&rol=" + URLEncoder.encode(rol, "UTF-8")
                    + "&fechaInicio=" + URLEncoder.encode(fechaIni, "UTF-8")
                    + "&fechaFin=" + URLEncoder.encode(fechaFinStr, "UTF-8");
            URL url = URI.create(urlString).toURL();
            
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("GET");

            BufferedReader reader = new BufferedReader(new InputStreamReader(conn.getInputStream()));
            StringBuilder json = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                json.append(line);
            }
            reader.close();
            conn.disconnect();

            Gson gson = new Gson();
            Type listType = new TypeToken<List<Map<String, Object>>>() {
            }.getType();
            List<Map<String, Object>> lista = gson.fromJson(json.toString(), listType);

            Map<String, ObservableList<PieChart.Data>> datosPorUsuario = new HashMap<>();
            Map<String, Double> totalPorUsuario = new HashMap<>();

            for (Map<String, Object> item : lista) {
                String usuarioDato = (String) item.get("usuario");
                if (usuarioDato == null || usuarioDato.equals("null"))
                    usuarioDato = "Desconocido";

                String metodo = (String) item.get("metodo");
                double total = ((Number) item.get("total")).doubleValue();

                datosPorUsuario.putIfAbsent(usuarioDato, FXCollections.observableArrayList());
                datosPorUsuario.get(usuarioDato).add(new PieChart.Data(metodo, total));
                totalPorUsuario.put(usuarioDato, totalPorUsuario.getOrDefault(usuarioDato, 0.0) + total);
            }

            contenedorGraficos.getChildren().clear();

            int columnas = 3;
            int fila = 0;
            int columna = 0;

            for (String usuarioKey : datosPorUsuario.keySet()) {
                PieChart grafico = new PieChart(datosPorUsuario.get(usuarioKey));
                grafico.setTitle("Métodos de pago - " + usuarioKey);
                grafico.setLabelsVisible(true);
                grafico.setLegendVisible(true);
                grafico.setLegendSide(javafx.geometry.Side.BOTTOM); // ✅ Leyenda abajo
                grafico.setPrefSize(380, 340); // Más grande

                double total = totalPorUsuario.get(usuarioKey);

                for (PieChart.Data data : grafico.getData()) {
                    double valor = data.getPieValue();
                    String textoTooltip = data.getName() + ": $" + (int) valor + " (" +
                            String.format("%.1f", (valor / total) * 100) + "%)";
                    Tooltip tooltip = new Tooltip(textoTooltip);
                    Platform.runLater(() -> Tooltip.install(data.getNode(), tooltip));
                }

                VBox caja = new VBox(grafico);
                caja.setAlignment(Pos.CENTER);
                caja.setSpacing(10);
                caja.setStyle(
                        "-fx-background-color: #ffffff; -fx-padding: 12; -fx-border-color: #ccc; -fx-border-radius: 8;");
                caja.setPrefSize(400, 380); // Espacio cómodo para leyenda

                contenedorGraficos.add(caja, columna, fila);

                columna++;
                if (columna >= columnas) {
                    columna = 0;
                    fila++;
                }
            }

        } catch (Exception e) {
            e.printStackTrace();
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setContentText("❌ No se pudieron cargar los gráficos.");
            alert.show();
        }
    }

    @FXML
    private void volverMenu() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/resumencaja/menu.fxml"));
            AnchorPane root = loader.load();

            // Obtener y setear el usuario en el controlador de destino
            MenuController controller = loader.getController();
            controller.setUsuario(usuario);
            controller.setRol(rol);

            Stage stage = (Stage) contenedorGraficos.getScene().getWindow();

            // Establecer nueva escena con tamaño fijo
            Scene scene = new Scene(root, 1000, 700);
            stage.setScene(scene);

            // ✅ Centrar ventana en pantalla
            stage.centerOnScreen();

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

}
