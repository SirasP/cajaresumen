module com.resumencaja {
    requires javafx.controls;
    requires javafx.fxml;
    requires transitive javafx.base; // ✅ AÑADIDO
    requires java.sql;
    requires com.google.gson;
    requires itextpdf;
    requires org.apache.poi.ooxml;
    requires org.apache.poi.poi;
    requires org.kordamp.ikonli.javafx;
    requires org.kordamp.ikonli.core;
    requires org.kordamp.ikonli.fontawesome5;
    requires org.controlsfx.controls;
    requires transitive javafx.graphics;

    opens com.resumencaja to javafx.fxml, com.google.gson; // ✅ necesario para FXML y Gson

    exports com.resumencaja;
}
