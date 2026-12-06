package ui;

import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

import dao.ErrorBD;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.TextFormatter;
import javafx.scene.layout.GridPane;
import lists.Lista;

public final class Utilidades {

    @FunctionalInterface
    public interface Transformador<T> {
        String aplicar(T valor);
    }

    private static final DateTimeFormatter FECHA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("HH:mm");

    private Utilidades() {
    }

    public static void error(String mensaje) {
        Alert alerta = new Alert(Alert.AlertType.ERROR);
        alerta.setTitle("Error");
        alerta.setHeaderText(null);
        alerta.setContentText(mensaje);
        alerta.showAndWait();
    }

    public static void error(Exception causa) {
        error(explicar(causa));
    }

    public static String explicar(Exception causa) {
        if (causa instanceof SQLException deBase) {
            return ErrorBD.explicar(deBase);
        }
        if (causa instanceof IllegalArgumentException || causa instanceof IllegalStateException) {
            return causa.getMessage();
        }
        return "Ocurrió un problema inesperado (" + causa.getClass().getSimpleName() + "). Reinicie la aplicación.";
    }

    public static void soloDigitos(TextField campo, int maximo) {
        campo.setTextFormatter(new TextFormatter<String>(cambio -> {
            String escrito = cambio.getText();
            String digitos = escrito.replaceAll("[^0-9]", "");
            if (!digitos.equals(escrito)) {
                cambio.setText(digitos);
                int cursor = cambio.getRangeStart() + digitos.length();
                cambio.selectRange(cursor, cursor);
            }
            return cambio.getControlNewText().length() <= maximo ? cambio : null;
        }));
    }

    public static void info(String mensaje) {
        Alert alerta = new Alert(Alert.AlertType.INFORMATION);
        alerta.setTitle("Información");
        alerta.setHeaderText(null);
        alerta.setContentText(mensaje);
        alerta.showAndWait();
    }

    public static boolean confirmar(String mensaje) {
        Alert alerta = new Alert(Alert.AlertType.CONFIRMATION);
        alerta.setTitle("Confirmar");
        alerta.setHeaderText(null);
        alerta.setContentText(mensaje);
        var respuesta = alerta.showAndWait();
        return respuesta.isPresent() && respuesta.get() == ButtonType.OK;
    }

    public static String dinero(double valor) {
        long centimos = Math.round(valor * 100);
        String signo = centimos < 0 ? "-" : "";
        long absoluto = Math.abs(centimos);
        long enteros = absoluto / 100;
        long decimales = absoluto % 100;
        return signo + enteros + "," + (decimales < 10 ? "0" : "") + decimales + " €";
    }

    public static String fechaHora(LocalDateTime valor) {
        return valor == null ? "—" : valor.format(FECHA_HORA);
    }

    public static String hora(LocalDateTime valor) {
        return valor == null ? "—" : valor.format(HORA);
    }

    public static <T> TableColumn<T, String> columna(String titulo, Transformador<T> valor, double ancho) {
        TableColumn<T, String> columna = new TableColumn<>(titulo);
        columna.setCellValueFactory(celda -> new ReadOnlyStringWrapper(valor.aplicar(celda.getValue())));
        columna.setPrefWidth(ancho);
        return columna;
    }

    public static <T> void llenarTabla(TableView<T> tabla, Lista<T> lista) {
        tabla.getItems().clear();
        for (int i = 0; i < lista.size(); i++) {
            tabla.getItems().add(lista.get(i));
        }
    }

    public static <T> void llenarTabla(TableView<T> tabla, T[] arreglo) {
        tabla.getItems().clear();
        for (T elemento : arreglo) {
            tabla.getItems().add(elemento);
        }
    }

    public static <T> void llenarCombo(ComboBox<T> combo, Lista<T> lista) {
        combo.getItems().clear();
        for (int i = 0; i < lista.size(); i++) {
            combo.getItems().add(lista.get(i));
        }
    }

    public static <T> T elegir(String titulo, String cabecera, String etiqueta, Lista<T> opciones) {
        if (opciones == null || opciones.isEmpty()) {
            return null;
        }
        Dialog<T> dialogo = new Dialog<>();
        dialogo.setTitle(titulo);
        dialogo.setHeaderText(cabecera);
        ButtonType btnAceptar = new ButtonType("Aceptar", ButtonBar.ButtonData.OK_DONE);
        dialogo.getDialogPane().getButtonTypes().addAll(btnAceptar, ButtonType.CANCEL);

        ComboBox<T> combo = new ComboBox<>();
        llenarCombo(combo, opciones);
        combo.getSelectionModel().selectFirst();

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(8);
        grid.add(new Label(etiqueta), 0, 0);
        grid.add(combo, 1, 0);
        dialogo.getDialogPane().setContent(grid);

        dialogo.setResultConverter(boton -> boton == btnAceptar ? combo.getValue() : null);
        var resultado = dialogo.showAndWait();
        return resultado.isPresent() ? resultado.get() : null;
    }
}
