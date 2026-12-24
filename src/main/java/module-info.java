module com.mamadanes {
    requires javafx.controls;
    requires javafx.fxml;
    requires transitive javafx.graphics;

    opens com.mamadanes to javafx.fxml;
    exports com.mamadanes;
}
