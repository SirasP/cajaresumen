package com.resumencaja;

import java.net.HttpURLConnection;
import java.net.URLEncoder;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.control.Alert;
import javafx.scene.control.ComboBox;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.AnchorPane;
import javafx.stage.Stage;

import java.net.URI;
import java.net.URL;
import java.io.OutputStream;

import javafx.collections.FXCollections;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.util.Callback;
import javafx.scene.control.TableCell;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import java.lang.reflect.Type;
import java.util.List;

public class CrearUsuarioController {

    @FXML
    private TableView<Usuario> tablaUsuarios;
    @FXML
    private TableColumn<Usuario, Integer> colId;
    @FXML
    private TableColumn<Usuario, String> colUsuario;
    @FXML
    private TableColumn<Usuario, String> colRol;
    @FXML
    private TableColumn<Usuario, Void> colAccion;
    @FXML
    private TextField nombreUsuarioField;
    @FXML
    private PasswordField passwordField;
    @FXML
    private ComboBox<String> rolBox;
    String usuario;
    String rol;

    @FXML
    public void initialize() {

        rolBox.getItems().addAll("admin", "usuario");
        colId.setCellValueFactory(new PropertyValueFactory<>("id"));
        colUsuario.setCellValueFactory(new PropertyValueFactory<>("nombre"));
        colRol.setCellValueFactory(new PropertyValueFactory<>("rol"));
        cargarUsuarios();
        tablaUsuarios.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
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
        try {
            URL url = URI.create("http://localhost/PHP/ResumCaja/resumencaja/src/php/obtener_usuarios_listado.php")
                    .toURL();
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

            // ✅ Deserialización directa
            Gson gson = new Gson();
            Type tipoLista = new TypeToken<List<Usuario>>() {
            }.getType();
            List<Usuario> listaJson = gson.fromJson(json.toString(), tipoLista);

            tablaUsuarios.setItems(FXCollections.observableArrayList(listaJson));

            agregarBotonEliminar();

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void agregarBotonEliminar() {
        colAccion.setCellFactory(new Callback<>() {
            @Override
            public TableCell<Usuario, Void> call(final TableColumn<Usuario, Void> param) {
                return new TableCell<>() {
                    private final Button btn = new Button("🗑 Eliminar");

                    {
                        btn.setStyle("-fx-background-color: #e53935; " +
                                "-fx-text-fill: white; " +
                                "-fx-background-radius: 6; " +
                                "-fx-font-weight: bold; " +
                                "-fx-padding: 4 10;");

                        btn.setOnAction(event -> {
                            Usuario u = getTableView().getItems().get(getIndex());

                            // 🔔 Confirmación antes de eliminar
                            Alert confirmacion = new Alert(Alert.AlertType.CONFIRMATION);
                            confirmacion.setTitle("Confirmar eliminación");
                            confirmacion.setHeaderText(null);
                            confirmacion.setContentText(
                                    "¿Estás seguro de que deseas eliminar al usuario: " + u.getNombre() + "?");

                            confirmacion.showAndWait().ifPresent(respuesta -> {
                                if (respuesta == ButtonType.OK) {
                                    eliminarUsuario(u.getId());
                                }
                            });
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

    private void eliminarUsuario(int id) {
        try {
            URL url = URI.create("http://localhost/PHP/ResumCaja/resumencaja/src/php/eliminar_usuario.php?id=" + id)
                    .toURL();
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("GET");

            if (conn.getResponseCode() == 200) {
                cargarUsuarios();
            }

            conn.disconnect();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @FXML
    private void guardarUsuario() {
        String nombre = nombreUsuarioField.getText().trim();
        String pass = passwordField.getText().trim();
        String rol = rolBox.getValue();

        if (nombre.isEmpty() || pass.isEmpty() || rol == null) {
            mostrarAlerta("Campos incompletos", "Por favor completa todos los campos.");
            return;
        }

        try {
            URL url = URI.create("http://localhost/PHP/ResumCaja/resumencaja/src/php/insertar_usuario.php").toURL(); // Ajusta
                                                                                                                     // esta
                                                                                                                     // URL
                                                                                                                     // si
            // es necesario
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("POST");
            conn.setDoOutput(true);
            conn.setRequestProperty("Content-Type", "application/x-www-form-urlencoded");

            String datos = "usuario=" + URLEncoder.encode(nombre, "UTF-8") +
                    "&password=" + URLEncoder.encode(pass, "UTF-8") +
                    "&rol=" + URLEncoder.encode(rol, "UTF-8");

            try (OutputStream os = conn.getOutputStream()) {
                os.write(datos.getBytes());
            }

            int responseCode = conn.getResponseCode();
            if (responseCode == 200) {
                mostrarAlerta("Éxito", "Usuario creado correctamente.");
                nombreUsuarioField.clear();
                passwordField.clear();
                rolBox.setValue(null);
                cargarUsuarios(); // Esto recarga la tabla automáticamente
            } else {
                mostrarAlerta("Error", "No se pudo guardar el usuario. Código: " + responseCode);
            }

            conn.disconnect();

        } catch (Exception e) {
            e.printStackTrace();
            mostrarAlerta("Error", "Hubo un problema al guardar el usuario.");
        }
    }

    private void mostrarAlerta(String titulo, String mensaje) {
        Alert alerta = new Alert(Alert.AlertType.INFORMATION);
        alerta.setTitle(titulo);
        alerta.setHeaderText(null);
        alerta.setContentText(mensaje);
        alerta.showAndWait();
    }

    @FXML
    private void volverMenu(ActionEvent event) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/resumencaja/menu.fxml"));
            AnchorPane root = loader.load();

            MenuController controller = loader.getController();
            controller.setUsuario(usuario);
            controller.setRol(rol);

            Stage stage = (Stage) nombreUsuarioField.getScene().getWindow();
            stage.getScene().setRoot(root);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

}
