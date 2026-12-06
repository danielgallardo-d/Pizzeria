package ui;

import java.sql.SQLException;

import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.TitledPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import models.Cliente;
import servicio.Repositorio;

public class PanelCatalogo extends VBox {

    private final Repositorio repositorio;

    private final Label lblCodigo = new Label("—");
    private final Label lblNombre = new Label("—");
    private final TextField campoTelefono = new TextField();
    private final TextField campoDireccion = new TextField();
    private final TableView<Cliente> tablaClientes = new TableView<>();
    private final Button btnModificar = new Button("Modificar cliente");

    public PanelCatalogo(Repositorio repositorio) {
        this.repositorio = repositorio;
        setSpacing(10);
        setPadding(new Insets(10));

        configurarTabla();
        getChildren().addAll(crearFormulario(), tablaClientes);
        VBox.setVgrow(tablaClientes, Priority.ALWAYS);
        refrescar();
    }

    private void configurarTabla() {
        tablaClientes.getColumns().add(Utilidades.columna("Código", c -> String.valueOf(c.getCodigo()), 70));
        tablaClientes.getColumns().add(Utilidades.columna("Nombre", Cliente::getNombre, 170));
        tablaClientes.getColumns().add(Utilidades.columna("Teléfono", Cliente::getTelefono, 110));
        tablaClientes.getColumns().add(Utilidades.columna("Dirección", Cliente::getDireccion, 230));
        tablaClientes.setPlaceholder(new Label("Todavía no hay clientes."));
        tablaClientes.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        tablaClientes.getSelectionModel().selectedItemProperty()
                .addListener((obs, anterior, actual) -> mostrarCliente(actual));
    }

    private TitledPane crearFormulario() {
        campoTelefono.setPromptText("De 6 a 15 dígitos");
        Utilidades.soloDigitos(campoTelefono, 15);
        campoDireccion.setPromptText("Dirección de entrega");
        lblNombre.setWrapText(true);
        btnModificar.setOnAction(e -> modificarCliente());
        btnModificar.setDisable(true);

        GridPane grid = new GridPane();
        grid.setHgap(8);
        grid.setVgap(8);
        grid.setPadding(new Insets(10));
        grid.add(new Label("Código:"), 0, 0);
        grid.add(lblCodigo, 1, 0);
        grid.add(new Label("Nombre:"), 0, 1);
        grid.add(lblNombre, 1, 1);
        grid.add(new Label("Teléfono:"), 0, 2);
        grid.add(campoTelefono, 1, 2);
        grid.add(new Label("Dirección:"), 0, 3);
        grid.add(campoDireccion, 1, 3);
        grid.add(btnModificar, 1, 4);

        TitledPane formulario = new TitledPane("Modificar cliente", grid);
        formulario.setCollapsible(false);
        return formulario;
    }

    public void refrescar() {
        Cliente seleccionado = tablaClientes.getSelectionModel().getSelectedItem();
        Utilidades.llenarTabla(tablaClientes, repositorio.getClientes());
        if (seleccionado != null) {
            int indice = repositorio.getClientes().indexOf(seleccionado);
            if (indice >= 0) {
                tablaClientes.getSelectionModel().select(indice);
            }
        }
        if (tablaClientes.getSelectionModel().getSelectedItem() == null) {
            mostrarCliente(null);
        }
    }

    private void mostrarCliente(Cliente cliente) {
        if (cliente == null) {
            lblCodigo.setText("—");
            lblNombre.setText("—");
            campoTelefono.clear();
            campoDireccion.clear();
            campoTelefono.setDisable(true);
            campoDireccion.setDisable(true);
            btnModificar.setDisable(true);
        } else {
            lblCodigo.setText(String.valueOf(cliente.getCodigo()));
            lblNombre.setText(cliente.getNombre());
            campoTelefono.setText(cliente.getTelefono());
            campoDireccion.setText(cliente.getDireccion());
            campoTelefono.setDisable(false);
            campoDireccion.setDisable(false);
            btnModificar.setDisable(false);
        }
    }

    private void modificarCliente() {
        Cliente seleccionado = tablaClientes.getSelectionModel().getSelectedItem();
        if (seleccionado == null) {
            Utilidades.error("Seleccione un cliente en la tabla.");
            return;
        }
        try {
            Cliente validado = new Cliente(seleccionado.getCodigo(), seleccionado.getNombre(),
                    campoTelefono.getText(), campoDireccion.getText());
            repositorio.actualizarCliente(validado);
            seleccionado.setTelefono(validado.getTelefono());
            seleccionado.setDireccion(validado.getDireccion());
            refrescar();
            Utilidades.info("Cliente " + seleccionado.getNombre() + " modificado correctamente.");
        } catch (SQLException | IllegalArgumentException e) {
            Utilidades.error(e);
        }
    }
}
