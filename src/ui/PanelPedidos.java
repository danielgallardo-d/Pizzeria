package ui;

import java.sql.SQLException;
import java.time.LocalDateTime;

import javafx.event.ActionEvent;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.Spinner;
import javafx.scene.control.SpinnerValueFactory;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.TitledPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import models.Cliente;
import models.LineaPedido;
import models.Pedido;
import models.Pizza;
import models.Repartidor;
import servicio.Repositorio;

public class PanelPedidos extends VBox {

    private static final class OpcionCliente {

        private final Cliente cliente;
        private final boolean nuevo;

        private OpcionCliente(Cliente cliente, boolean nuevo) {
            this.cliente = cliente;
            this.nuevo = nuevo;
        }

        static OpcionCliente cliente(Cliente cliente) {
            return new OpcionCliente(cliente, false);
        }

        static OpcionCliente nuevo() {
            return new OpcionCliente(null, true);
        }

        boolean esNuevo() {
            return nuevo;
        }

        Cliente getCliente() {
            return cliente;
        }

        @Override
        public String toString() {
            return nuevo ? "+ Añadir cliente nuevo" : cliente.toString();
        }
    }

    private final Repositorio repositorio;

    private final ComboBox<OpcionCliente> comboCliente = new ComboBox<>();
    private final ComboBox<Pizza> comboPizza = new ComboBox<>();
    private final ComboBox<Repartidor> comboRepartidor = new ComboBox<>();
    private final Spinner<Integer> spinnerCantidad = new Spinner<>(1, Pedido.MAX_PIZZAS, 1);

    private final TableView<Pedido> tablaPedidos = new TableView<>();
    private final TableView<LineaPedido> tablaLineas = new TableView<>();
    private final TableView<LineaPedido> tablaBorrador = new TableView<>();

    private final Button btnEmpezar = new Button("Empezar pedido");
    private final Label lblTotalBorrador = new Label("Total: 0,00 €");

    private Pedido borrador;
    private boolean actualizandoClientes;

    public PanelPedidos(Repositorio repositorio) {
        this.repositorio = repositorio;
        setSpacing(10);
        setPadding(new Insets(10));

        configurarTablas();
        configurarComboCliente();
        comboPizza.valueProperty().addListener((obs, anterior, actual) -> actualizarMaximoCantidad());

        getChildren().addAll(crearFormulario(), crearCentro());
        VBox.setVgrow(getChildren().get(1), Priority.ALWAYS);
        refrescar();
        actualizarMaximoCantidad();
    }

    private void configurarComboCliente() {
        comboCliente.valueProperty().addListener((obs, anterior, actual) -> {
            if (actualizandoClientes) {
                return;
            }
            if (actual != null && actual.esNuevo()) {
                Cliente nuevo = dialogoNuevoCliente();
                if (nuevo != null) {
                    refrescar();
                    seleccionarCliente(nuevo);
                } else {
                    comboCliente.getSelectionModel().select(anterior);
                }
            }
        });
    }

    private void configurarTablas() {
        tablaPedidos.getColumns().add(Utilidades.columna("Número", p -> String.valueOf(p.getNumero()), 70));
        tablaPedidos.getColumns().add(Utilidades.columna("Cliente", p -> p.getCliente().getNombre(), 170));
        tablaPedidos.getColumns().add(Utilidades.columna("Fecha", p -> Utilidades.fechaHora(p.getFechaHora()), 135));
        tablaPedidos.getColumns().add(Utilidades.columna("Estado", p -> p.getEstado().getEtiqueta(), 115));
        tablaPedidos.getColumns().add(Utilidades.columna("Repartidor",
                p -> p.getRepartidor() == null ? "Sin asignar" : p.getRepartidor().getNombre(), 150));
        tablaPedidos.getColumns().add(Utilidades.columna("Pizzas", p -> String.valueOf(p.getTotalPizzas()), 60));
        tablaPedidos.getColumns().add(Utilidades.columna("Total", p -> Utilidades.dinero(p.getImporte()), 90));
        tablaPedidos.getColumns().add(Utilidades.columna("Descuento", p -> Utilidades.dinero(p.getDescuento()), 90));
        tablaPedidos.getColumns().add(Utilidades.columna("Total final", p -> Utilidades.dinero(p.getImporteFinal()), 100));
        tablaPedidos.setPlaceholder(new Label("Todavía no hay pedidos."));
        tablaPedidos.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);

        configurarTablaLineas(tablaLineas);
        configurarTablaLineas(tablaBorrador);

        tablaPedidos.getSelectionModel().selectedItemProperty().addListener((obs, anterior, actual) -> {
            if (actual == null) {
                tablaLineas.getItems().clear();
            } else {
                Utilidades.llenarTabla(tablaLineas, actual.getLineas());
            }
        });
    }

    private void configurarTablaLineas(TableView<LineaPedido> tabla) {
        tabla.getColumns().add(Utilidades.columna("Pizza",
                l -> l.getPizza().getNombre() + " (" + l.getPizza().getTamano().getEtiqueta() + ")", 260));
        tabla.getColumns().add(Utilidades.columna("Cantidad", l -> String.valueOf(l.getCantidad()), 90));
        tabla.getColumns().add(Utilidades.columna("Subtotal", l -> Utilidades.dinero(l.getSubtotal()), 110));
        tabla.setPlaceholder(new Label("Sin líneas."));
        tabla.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
    }

    private TitledPane crearFormulario() {
        comboCliente.setPromptText("Seleccione un cliente");
        comboPizza.setPromptText("Seleccione una pizza");
        comboCliente.setPrefWidth(260);
        comboPizza.setPrefWidth(220);

        btnEmpezar.setOnAction(e -> empezarPedido());

        Button btnAgregar = new Button("Añadir línea");
        btnAgregar.setOnAction(e -> agregarLinea());

        Button btnQuitar = new Button("Quitar línea");
        btnQuitar.setOnAction(e -> quitarLinea());

        Button btnGuardar = new Button("Guardar pedido");
        btnGuardar.setDefaultButton(true);
        btnGuardar.setOnAction(e -> guardarPedido());

        Button btnCancelar = new Button("Cancelar");
        btnCancelar.setOnAction(e -> cancelarPedido());

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(8);
        grid.setPadding(new Insets(10));

        grid.add(new Label("Cliente:"), 0, 0);
        grid.add(comboCliente, 1, 0);
        grid.add(btnEmpezar, 2, 0);

        grid.add(new Label("Pizza:"), 0, 1);
        grid.add(comboPizza, 1, 1);

        HBox cantidad = new HBox(8, new Label("Cantidad:"), spinnerCantidad, btnAgregar);
        cantidad.setAlignment(Pos.CENTER_LEFT);
        grid.add(cantidad, 2, 1);

        grid.add(new Label("Líneas del nuevo pedido:"), 0, 2, 3, 1);
        tablaBorrador.setPrefHeight(120);
        grid.add(tablaBorrador, 0, 3, 3, 1);

        Region separador = new Region();
        HBox.setHgrow(separador, Priority.ALWAYS);
        HBox pie = new HBox(10, lblTotalBorrador, separador, btnQuitar, btnCancelar, btnGuardar);
        pie.setAlignment(Pos.CENTER_LEFT);
        grid.add(pie, 0, 4, 3, 1);

        TitledPane panel = new TitledPane("Nuevo pedido", grid);
        panel.setCollapsible(false);
        return panel;
    }

    private VBox crearCentro() {
        Label titulo = new Label("Pedidos registrados");
        titulo.setStyle("-fx-font-size: 15px; -fx-font-weight: bold;");

        Button btnActualizar = new Button("Actualizar");
        btnActualizar.setOnAction(e -> refrescar());

        Button btnAsignar = new Button("Asignar repartidor");
        btnAsignar.setOnAction(e -> asignarRepartidor());

        comboRepartidor.setPromptText("Repartidor");
        comboRepartidor.setPrefWidth(190);

        HBox acciones = new HBox(8,
                new Label("Repartidor:"), comboRepartidor, btnAsignar, btnActualizar);
        acciones.setAlignment(Pos.CENTER_LEFT);

        Label tituloLineas = new Label("Líneas del pedido seleccionado");
        tituloLineas.setStyle("-fx-font-weight: bold;");
        tablaLineas.setPrefHeight(140);
        tablaLineas.setMinHeight(110);

        VBox centro = new VBox(8, titulo, acciones, tablaPedidos, tituloLineas, tablaLineas);
        VBox.setVgrow(tablaPedidos, Priority.ALWAYS);
        return centro;
    }

    public void refrescar() {
        Cliente clienteSeleccionado = null;
        OpcionCliente opcionCliente = comboCliente.getValue();
        if (opcionCliente != null && !opcionCliente.esNuevo()) {
            clienteSeleccionado = opcionCliente.getCliente();
        }
        Pizza pizzaSeleccionada = comboPizza.getValue();
        Repartidor repartidorSeleccionado = comboRepartidor.getValue();
        Pedido pedidoSeleccionado = tablaPedidos.getSelectionModel().getSelectedItem();

        actualizandoClientes = true;
        comboCliente.getItems().clear();
        comboCliente.getItems().add(OpcionCliente.nuevo());
        for (int i = 0; i < repositorio.getClientes().size(); i++) {
            comboCliente.getItems().add(OpcionCliente.cliente(repositorio.getClientes().get(i)));
        }
        if (clienteSeleccionado != null) {
            seleccionarCliente(clienteSeleccionado);
        } else {
            comboCliente.getSelectionModel().clearSelection();
        }
        actualizandoClientes = false;

        Utilidades.llenarCombo(comboPizza, repositorio.getPizzas());
        if (pizzaSeleccionada != null) {
            comboPizza.getSelectionModel().select(pizzaSeleccionada);
        }
        Utilidades.llenarCombo(comboRepartidor, repositorio.getRepartidores());
        if (repartidorSeleccionado != null) {
            comboRepartidor.getSelectionModel().select(repartidorSeleccionado);
        }

        Utilidades.llenarTabla(tablaPedidos, repositorio.getPedidos());
        if (pedidoSeleccionado != null) {
            int indice = repositorio.getPedidos().indexOf(pedidoSeleccionado);
            if (indice >= 0) {
                tablaPedidos.getSelectionModel().select(indice);
            }
        }
    }

    private void seleccionarCliente(Cliente cliente) {
        for (int i = 0; i < comboCliente.getItems().size(); i++) {
            OpcionCliente opcion = comboCliente.getItems().get(i);
            if (!opcion.esNuevo() && opcion.getCliente().equals(cliente)) {
                comboCliente.getSelectionModel().select(i);
                return;
            }
        }
    }

    private void empezarPedido() {
        OpcionCliente opcion = comboCliente.getValue();
        if (opcion == null || opcion.esNuevo()) {
            Utilidades.error("Seleccione un cliente para empezar el pedido.");
            return;
        }
        borrador = new Pedido(0, opcion.getCliente(), LocalDateTime.now());
        mostrarBorrador();
    }

    private void mostrarBorrador() {
        boolean empezado = borrador != null;
        comboCliente.setDisable(empezado);
        btnEmpezar.setDisable(empezado);
        tablaBorrador.getItems().clear();
        if (empezado) {
            Utilidades.llenarTabla(tablaBorrador, borrador.getLineas());
        }
        actualizarTotal();
        actualizarMaximoCantidad();
    }

    private void agregarLinea() {
        if (borrador == null) {
            empezarPedido();
            if (borrador == null) {
                return;
            }
        }
        Pizza pizza = comboPizza.getValue();
        if (pizza == null) {
            Utilidades.error("Seleccione una pizza.");
            return;
        }
        int cantidad = spinnerCantidad.getValue();
        LineaPedido existente = borrador.buscarLinea(pizza);
        try {
            if (existente != null) {
                borrador.modificarCantidad(existente, existente.getCantidad() + cantidad);
            } else {
                borrador.agregarLinea(pizza, cantidad);
            }
        } catch (IllegalArgumentException | IllegalStateException e) {
            Utilidades.error(e);
            return;
        }
        mostrarBorrador();
    }

    private void quitarLinea() {
        LineaPedido linea = tablaBorrador.getSelectionModel().getSelectedItem();
        if (linea == null) {
            Utilidades.error("Seleccione en la tabla la línea que quiere quitar.");
            return;
        }
        borrador.quitarLinea(linea);
        mostrarBorrador();
    }

    private void actualizarMaximoCantidad() {
        int maximo = Pedido.MAX_PIZZAS;
        if (borrador != null) {
            maximo = Pedido.MAX_PIZZAS - borrador.getTotalPizzas();
        }
        if (maximo <= 0) {
            spinnerCantidad.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(1, 1, 1));
            spinnerCantidad.setDisable(true);
        } else {
            spinnerCantidad.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(1, maximo, 1));
            spinnerCantidad.setDisable(false);
        }
    }

    private void actualizarTotal() {
        double total = borrador == null ? 0 : borrador.getImporte();
        lblTotalBorrador.setText("Total: " + Utilidades.dinero(total));
    }

    private void guardarPedido() {
        if (borrador == null || borrador.getLineas().length == 0) {
            Utilidades.error("El pedido debe tener al menos una línea.");
            return;
        }
        try {
            repositorio.guardarPedido(borrador);
            int numero = borrador.getNumero();
            borrador = null;
            mostrarBorrador();
            refrescar();
            seleccionarPedido(numero);
            Utilidades.info("Pedido " + numero + " guardado correctamente.");
        } catch (SQLException | IllegalArgumentException | IllegalStateException e) {
            Utilidades.error(e);
        }
    }

    private void seleccionarPedido(int numero) {
        for (int i = 0; i < tablaPedidos.getItems().size(); i++) {
            if (tablaPedidos.getItems().get(i).getNumero() == numero) {
                tablaPedidos.getSelectionModel().select(i);
                tablaPedidos.scrollTo(i);
                break;
            }
        }
    }

    private void cancelarPedido() {
        if (borrador != null && borrador.getLineas().length > 0
                && !Utilidades.confirmar("¿Descartar el pedido de " + borrador.getCliente().getNombre() + "?")) {
            return;
        }
        borrador = null;
        mostrarBorrador();
    }

    private void asignarRepartidor() {
        Pedido pedido = tablaPedidos.getSelectionModel().getSelectedItem();
        Repartidor repartidor = comboRepartidor.getValue();
        if (pedido == null) {
            Utilidades.error("Seleccione un pedido en la tabla.");
            return;
        }
        if (repartidor == null) {
            Utilidades.error("Seleccione un repartidor.");
            return;
        }
        try {
            repositorio.asignarRepartidor(pedido, repartidor);
            refrescar();
            Utilidades.info("Repartidor asignado al pedido " + pedido.getNumero() + ".");
        } catch (SQLException | IllegalArgumentException | IllegalStateException e) {
            Utilidades.error(e);
        }
    }

    private Cliente dialogoNuevoCliente() {
        Dialog<ButtonType> dialogo = new Dialog<>();
        dialogo.setTitle("Nuevo cliente");
        dialogo.setHeaderText("Añadir un cliente nuevo");
        ButtonType btnAceptar = new ButtonType("Añadir", ButtonBar.ButtonData.OK_DONE);
        dialogo.getDialogPane().getButtonTypes().addAll(btnAceptar, ButtonType.CANCEL);

        TextField nombre = new TextField();
        nombre.setPromptText("Nombre y apellidos");
        TextField telefono = new TextField();
        telefono.setPromptText("De 6 a 15 dígitos");
        Utilidades.soloDigitos(telefono, 15);
        TextField direccion = new TextField();
        direccion.setPromptText("Dirección de entrega");

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(8);
        grid.setPadding(new Insets(10));
        grid.add(new Label("Nombre:"), 0, 0);
        grid.add(nombre, 1, 0);
        grid.add(new Label("Teléfono:"), 0, 1);
        grid.add(telefono, 1, 1);
        grid.add(new Label("Dirección:"), 0, 2);
        grid.add(direccion, 1, 2);
        dialogo.getDialogPane().setContent(grid);

        Cliente[] resultado = new Cliente[1];
        Button botonAceptar = (Button) dialogo.getDialogPane().lookupButton(btnAceptar);
        botonAceptar.addEventFilter(ActionEvent.ACTION, evento -> {
            try {
                resultado[0] = repositorio.agregarCliente(nombre.getText(), telefono.getText(), direccion.getText());
            } catch (SQLException | IllegalArgumentException e) {
                Utilidades.error(e);
                evento.consume();
            }
        });

        var respuesta = dialogo.showAndWait();
        if (respuesta.isEmpty() || respuesta.get() != btnAceptar) {
            return null;
        }
        return resultado[0];
    }
}
