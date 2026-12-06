package ui;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import lists.Lista;
import models.Entrega;
import models.EstadoPedido;
import models.Pedido;
import servicio.Repositorio;

public class PanelEntregas extends VBox {

    private final Repositorio repositorio;
    private final TableView<Pedido> tabla = new TableView<>();

    public PanelEntregas(Repositorio repositorio) {
        this.repositorio = repositorio;
        setSpacing(10);
        setPadding(new Insets(10));

        configurarTabla();

        Button btnEntregar = new Button("Registrar entrega del pedido seleccionado");
        btnEntregar.setOnAction(e -> registrarEntrega());

        Button btnActualizar = new Button("Actualizar");
        btnActualizar.setOnAction(e -> refrescar());

        HBox acciones = new HBox(8, btnEntregar, btnActualizar);
        acciones.setAlignment(Pos.CENTER_LEFT);

        Label ayuda = new Label("El descuento del 10 % se aplica cuando la entrega tarda más de 60 minutos desde la salida.");
        ayuda.setStyle("-fx-text-fill: #555555;");

        getChildren().addAll(acciones, ayuda, tabla);
        VBox.setVgrow(tabla, Priority.ALWAYS);
        refrescar();
    }

    private void configurarTabla() {
        tabla.getColumns().add(Utilidades.columna("Pedido", p -> String.valueOf(p.getNumero()), 70));
        tabla.getColumns().add(Utilidades.columna("Cliente", p -> p.getCliente().getNombre(), 160));
        tabla.getColumns().add(Utilidades.columna("Repartidor",
                p -> p.getEntrega() == null ? "—" : p.getEntrega().getRepartidor().getNombre(), 160));
        tabla.getColumns().add(Utilidades.columna("Salida",
                p -> p.getEntrega() == null ? "—" : Utilidades.fechaHora(p.getEntrega().getHoraSalida()), 135));
        tabla.getColumns().add(Utilidades.columna("Entrega",
                p -> p.getEntrega() == null ? "—" : Utilidades.fechaHora(p.getEntrega().getHoraEntrega()), 135));
        tabla.getColumns().add(Utilidades.columna("Duración", p -> {
            Entrega entrega = p.getEntrega();
            if (entrega == null) {
                return "—";
            }
            return entrega.estaEntregada() ? entrega.getDuracionMinutos() + " min" : "En reparto";
        }, 100));
        tabla.getColumns().add(Utilidades.columna("Descuento", p -> Utilidades.dinero(p.getDescuento()), 100));
        tabla.getColumns().add(Utilidades.columna("Total final", p -> Utilidades.dinero(p.getImporteFinal()), 110));
        tabla.setPlaceholder(new Label("No hay pedidos en camino ni entregados."));
        tabla.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
    }

    public void refrescar() {
        Pedido seleccionado = tabla.getSelectionModel().getSelectedItem();
        Lista<Pedido> entregas = new Lista<>();
        for (int i = 0; i < repositorio.getPedidos().size(); i++) {
            Pedido pedido = repositorio.getPedidos().get(i);
            if (pedido.getEntrega() != null
                    && (pedido.getEstado() == EstadoPedido.EN_CAMINO || pedido.getEstado() == EstadoPedido.ENTREGADO)) {
                entregas.add(pedido);
            }
        }
        Utilidades.llenarTabla(tabla, entregas);
        if (seleccionado != null) {
            int indice = entregas.indexOf(seleccionado);
            if (indice >= 0) {
                tabla.getSelectionModel().select(indice);
            }
        }
    }

    private void registrarEntrega() {
        Pedido pedido = tabla.getSelectionModel().getSelectedItem();
        if (pedido == null) {
            Utilidades.error("Seleccione un pedido en la tabla.");
            return;
        }
        if (pedido.getEstado() != EstadoPedido.EN_CAMINO) {
            Utilidades.error("El pedido seleccionado no está en camino.");
            return;
        }
        if (!Utilidades.confirmar("¿Registrar ahora la entrega del pedido " + pedido.getNumero() + " a "
                + pedido.getCliente().getNombre() + "?\nNo se podrá deshacer.")) {
            return;
        }
        try {
            Entrega entrega = repositorio.registrarEntrega(pedido);
            refrescar();
            String mensaje = "Entrega registrada. Duración: " + entrega.getDuracionMinutos() + " min.";
            if (entrega.tieneDescuento()) {
                mensaje += "\nEl pedido tardó más de 60 minutos: descuento del 10 % ("
                        + Utilidades.dinero(entrega.getDescuento()) + ").";
            }
            Utilidades.info(mensaje);
        } catch (Exception e) {
            Utilidades.error(e);
        }
    }
}
