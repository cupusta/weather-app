module com.example.weatherapp {
    requires javafx.controls;
    requires javafx.fxml;
    requires com.fasterxml.jackson.databind;
    requires java.sql;
    requires org.xerial.sqlitejdbc;
    requires org.slf4j;
    requires java.net.http;

    opens com.example.weatherapp to javafx.fxml;
    exports com.example.weatherapp;
}