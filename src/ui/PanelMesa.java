package ui;

import java.sql.SQLException;

import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Spinner;
import javafx.scene.control.SpinnerValueFactory;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.util.Duration;
import lists.Lista;
import models.Caja;
import models.EstadoPedido;
import models.LineaPedido;
import models.Pedido;
import models.Pizza;
import servicio.Movimiento;
import servicio.Repositorio;
import servicio.ServicioDespacho;

public class PanelMesa extends BorderPane {

    private final Repositorio repositorio;

    private final VBox pilaMesa = new VBox(6);
    private final VBox pilaAuxiliar = new VBox(6);
    private final VBox cajaEnMano = new VBox(6);

    private final Label lblEstadoMesa = new Label();
    private final Label lblPromedio = new Label();
    private final TableView<Caja> tablaAvisos = new TableView<>();

    private final Button btnAnadir = new Button("Añadir caja (pizza terminada)");
    private final Button btnReorganizar = new Button("Reorganizar pedido");
    private final Button btnEntregar = new Button("Entregar pedido");
    private final Button btnRetirarFria = new Button("Retirar caja fría");
    private final Button btnActualizar = new Button("Actualizar tiempos");

    private final ColoresPedido colores = new ColoresPedido();
    private boolean animando;

    public PanelMesa(Repositorio repositorio) {
        this.repositorio = repositorio;
        setPadding(new Insets(10));

        configurarTabla();
        configurarBotones();

        setTop(crearCabecera());
        setCenter(crearPilas());
        setBottom(crearAvisos());

        refrescar();
        Timeline tiempos = new Timeline(new KeyFrame(Duration.seconds(10), e -> refrescar()));
        tiempos.setCycleCount(Timeline.INDEFINITE);
        tiempos.play();
    }

    private void configurarBotones() {
        btnAnadir.setOnAction(e -> dialogoAnadirCaja());
        btnReorganizar.setOnAction(e -> dialogoReorganizar());
        btnEntregar.setOnAction(e -> dialogoEntregar());
        btnRetirarFria.setOnAction(e -> dialogoRetirarFria());
        btnActualizar.setOnAction(e -> refrescar());

        btnAnadir.setTooltip(new Tooltip("El cocinero marca una pizza terminada y su caja sube a la mesa."));
        btnReorganizar.setTooltip(new Tooltip("Agrupa las cajas de un pedido en la cima usando la pila auxiliar."));
        btnEntregar.setTooltip(new Tooltip("Entrega juntas todas las cajas de un pedido al repartidor."));
        btnRetirarFria.setTooltip(new Tooltip("Retira una caja con más de 25 minutos para rehacer la pizza."));
    }

    private VBox crearCabecera() {
        HBox botones = new HBox(8, btnAnadir, btnReorganizar, btnEntregar, btnRetirarFria, btnActualizar);
        botones.setAlignment(Pos.CENTER_LEFT);

        lblEstadoMesa.setStyle("-fx-font-weight: bold;");
        lblPromedio.setStyle("-fx-font-weight: bold;");
        Label nota = new Label("El color de cada caja identifica su pedido.");
        nota.setStyle("-fx-text-fill: #555555;");

        HBox informacion = new HBox(20, lblEstadoMesa, lblPromedio, nota);
        informacion.setAlignment(Pos.CENTER_LEFT);

        return new VBox(6, botones, informacion);
    }

    private HBox crearPilas() {
        VBox columnaMesa = crearColumna("Mesa de despacho", pilaMesa);
        VBox columnaAuxiliar = crearColumna("Pila auxiliar", pilaAuxiliar);
        VBox columnaMano = crearColumna("En mano", cajaEnMano);

        HBox pilas = new HBox(15, columnaMesa, columnaAuxiliar, columnaMano);
        pilas.setAlignment(Pos.TOP_CENTER);
        HBox.setHgrow(columnaMesa, Priority.ALWAYS);
        HBox.setHgrow(columnaAuxiliar, Priority.ALWAYS);
        HBox.setHgrow(columnaMano, Priority.ALWAYS);
        return pilas;
    }

    private VBox crearColumna(String titulo, VBox contenido) {
        Label etiqueta = new Label(titulo);
        etiqueta.setStyle("-fx-font-size: 14px; -fx-font-weight: bold;");

        contenido.setPadding(new Insets(8));
        contenido.setAlignment(Pos.TOP_CENTER);
        contenido.setMinHeight(300);

        ScrollPane scroll = new ScrollPane(contenido);
        scroll.setFitToWidth(true);
        scroll.setPrefViewportHeight(430);
        scroll.setMaxHeight(Double.MAX_VALUE);
        scroll.setStyle("-fx-background-color: #F7F7F7; -fx-border-color: #CCCCCC;");

        VBox columna = new VBox(6, etiqueta, scroll);
        columna.setMaxWidth(Double.MAX_VALUE);
        columna.setMaxHeight(Double.MAX_VALUE);
        VBox.setVgrow(scroll, Priority.ALWAYS);
        return columna;
    }

    private VBox crearAvisos() {
        Label titulo = new Label("Cajas con más de 15 minutos en la mesa");
        titulo.setStyle("-fx-font-weight: bold;");
        tablaAvisos.setPrefHeight(150);
        tablaAvisos.setMinHeight(120);
        return new VBox(6, titulo, tablaAvisos);
    }

    private void configurarTabla() {
        TableColumn<Caja, String> colCaja = Utilidades.columna("Caja", c -> String.valueOf(c.getCodigo()), 70);
        TableColumn<Caja, String> colPedido = Utilidades.columna("Pedido", c -> String.valueOf(c.getPedido().getNumero()), 80);
        TableColumn<Caja, String> colPizza = Utilidades.columna("Pizza", c -> c.getPizza().getNombre(), 200);
        TableColumn<Caja, String> colMinutos = Utilidades.columna("Espera", c -> repositorio.getMinutosEspera(c) + " min", 90);
        TableColumn<Caja, String> colEstado = Utilidades.columna("Estado",
                c -> repositorio.esperaMasDe(c, ServicioDespacho.MINUTOS_FRIO) ? "Fría: rehacer" : "Aviso", 130);

        tablaAvisos.getColumns().add(colCaja);
        tablaAvisos.getColumns().add(colPedido);
        tablaAvisos.getColumns().add(colPizza);
        tablaAvisos.getColumns().add(colMinutos);
        tablaAvisos.getColumns().add(colEstado);
        tablaAvisos.setPlaceholder(new Label("Ninguna caja supera los 15 minutos."));
        tablaAvisos.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
    }

    public void refrescar() {
        if (animando) {
            return;
        }
        colores.actualizar(repositorio.getPedidosEnMesa());
        dibujarLista(pilaMesa, repositorio.getCajasEnMesa());
        dibujarLista(pilaAuxiliar, repositorio.getCajasEnAuxiliar());
        dibujarMano(null);

        int tamano = repositorio.getCajasEnMesa().length;
        lblEstadoMesa.setText("Cajas en mesa: " + tamano + "/" + repositorio.getCapacidadMesa());
        lblPromedio.setText(String.format("Espera promedio: %.1f min", repositorio.getPromedioEsperaMinutos()));

        Caja[] avisos = repositorio.getCajasConEsperaMayor(ServicioDespacho.MINUTOS_AVISO);
        tablaAvisos.getItems().setAll(avisos);
        tablaAvisos.refresh();
    }

    private void dibujarLista(VBox contenedor, Caja[] cajas) {
        Lista<Caja> lista = new Lista<>();
        for (Caja caja : cajas) {
            lista.add(caja);
        }
        dibujarLista(contenedor, lista);
    }

    private void dibujarLista(VBox contenedor, Lista<Caja> cajas) {
        contenedor.getChildren().clear();
        if (cajas.isEmpty()) {
            Label vacia = new Label("Vacía");
            vacia.setStyle("-fx-text-fill: #888888;");
            contenedor.getChildren().add(vacia);
            return;
        }
        for (int i = cajas.size() - 1; i >= 0; i--) {
            contenedor.getChildren().add(crearCajaVisual(cajas.get(i)));
        }
    }

    private void dibujarMano(Caja caja) {
        cajaEnMano.getChildren().clear();
        if (caja == null) {
            Label vacia = new Label("—");
            vacia.setStyle("-fx-text-fill: #888888;");
            cajaEnMano.getChildren().add(vacia);
        } else {
            cajaEnMano.getChildren().add(crearCajaVisual(caja));
        }
    }

    private VBox crearCajaVisual(Caja caja) {
        long minutos = repositorio.getMinutosEspera(caja);

        Label titulo = new Label("Pedido " + caja.getPedido().getNumero() + " · " + minutos + " min");
        titulo.setStyle("-fx-font-weight: bold; -fx-text-fill: #222222;");

        Label pizza = new Label(caja.getPizza().getNombre() + " (" + caja.getPizza().getTamano().getEtiqueta() + ")");
        pizza.setStyle("-fx-text-fill: #333333; -fx-font-size: 11px;");

        VBox visual = new VBox(2, titulo, pizza);
        if (repositorio.esperaMasDe(caja, ServicioDespacho.MINUTOS_AVISO)) {
            boolean fria = repositorio.esperaMasDe(caja, ServicioDespacho.MINUTOS_FRIO);
            Label aviso = new Label(fria ? "FRÍA: rehacer" : "Más de 15 min");
            aviso.setPadding(new Insets(1, 6, 1, 6));
            aviso.setStyle("-fx-font-size: 10px; -fx-font-weight: bold; -fx-text-fill: white;"
                    + " -fx-background-radius: 4; -fx-background-color: " + (fria ? "#B00020" : "#8A4B00") + ";");
            visual.getChildren().add(aviso);
        }
        visual.setPadding(new Insets(6, 10, 6, 10));
        visual.setPrefWidth(250);
        visual.setMinHeight(52);
        visual.setStyle("-fx-background-color: " + colores.de(caja.getPedido())
                + "; -fx-border-color: #666666; -fx-border-width: 1;"
                + " -fx-background-radius: 8; -fx-border-radius: 8;");
        Tooltip.install(visual, new Tooltip("Caja " + caja.getCodigo()
                + "\nColocada a las " + Utilidades.hora(caja.getHoraColocada())));
        return visual;
    }

    private void dialogoAnadirCaja() {
        Lista<Pedido> candidatos = new Lista<>();
        for (int i = 0; i < repositorio.getPedidos().size(); i++) {
            Pedido pedido = repositorio.getPedidos().get(i);
            if (pedido.getEstado() == EstadoPedido.PREPARACION) {
                candidatos.add(pedido);
            }
        }
        if (candidatos.isEmpty()) {
            Utilidades.error("No hay pedidos en preparación. Cree un pedido primero.");
            return;
        }

        int huecos = repositorio.getHuecosMesa();
        if (huecos == 0) {
            Utilidades.error("La mesa está llena. Entregue un pedido o retire una caja fría antes de añadir otra.");
            return;
        }

        Dialog<ButtonType> dialogo = new Dialog<>();
        dialogo.setTitle("Pizza terminada");
        dialogo.setHeaderText("Añadir cajas a la mesa");
        ButtonType btnAceptar = new ButtonType("Añadir", ButtonBar.ButtonData.OK_DONE);
        dialogo.getDialogPane().getButtonTypes().addAll(btnAceptar, ButtonType.CANCEL);

        ComboBox<Pedido> comboPedido = new ComboBox<>();
        Utilidades.llenarCombo(comboPedido, candidatos);

        ComboBox<Pizza> comboPizza = new ComboBox<>();
        Spinner<Integer> spinner = new Spinner<>(1, 1, 1);
        Label lblPendientes = new Label();

        comboPizza.valueProperty().addListener((obs, anterior, pizza) -> {
            if (pizza != null) {
                int pendientes = repositorio.getDespacho().cajasPendientes(comboPedido.getValue(), pizza);
                int maximo = Math.min(pendientes, huecos);
                lblPendientes.setText("Faltan " + pendientes + " de esta pizza. Huecos en la mesa: " + huecos);
                spinner.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(1, maximo, 1));
            }
        });
        comboPedido.valueProperty().addListener((obs, anterior, pedido) -> {
            Utilidades.llenarCombo(comboPizza, pizzasPendientes(pedido));
            comboPizza.getSelectionModel().selectFirst();
        });
        comboPedido.getSelectionModel().selectFirst();

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(8);
        grid.setPadding(new Insets(10));
        grid.add(new Label("Pedido:"), 0, 0);
        grid.add(comboPedido, 1, 0);
        grid.add(new Label("Pizza:"), 0, 1);
        grid.add(comboPizza, 1, 1);
        grid.add(new Label("Cantidad:"), 0, 2);
        grid.add(spinner, 1, 2);
        grid.add(lblPendientes, 1, 3);
        dialogo.getDialogPane().setContent(grid);

        var resultado = dialogo.showAndWait();
        if (resultado.isEmpty() || resultado.get() != btnAceptar) {
            return;
        }
        colocarCajas(comboPedido.getValue(), comboPizza.getValue(), spinner.getValue());
    }

    private Lista<Pizza> pizzasPendientes(Pedido pedido) {
        Lista<Pizza> pizzas = new Lista<>();
        for (LineaPedido linea : pedido.getLineas()) {
            if (repositorio.getDespacho().cajasPendientes(pedido, linea.getPizza()) > 0) {
                pizzas.add(linea.getPizza());
            }
        }
        return pizzas;
    }

    private void colocarCajas(Pedido pedido, Pizza pizza, int cantidad) {
        int colocadas = 0;
        try {
            while (colocadas < cantidad) {
                repositorio.registrarCaja(pedido, pizza);
                colocadas++;
            }
            refrescar();
            Utilidades.info("Cajas añadidas a la mesa: " + cantidad + ".");
        } catch (SQLException | IllegalArgumentException | IllegalStateException e) {
            refrescar();
            Utilidades.error("Cajas añadidas: " + colocadas + " de " + cantidad + ".\n" + Utilidades.explicar(e));
        }
    }

    private void dialogoReorganizar() {
        Pedido[] pedidos = repositorio.getPedidosEnMesa();
        if (pedidos.length == 0) {
            Utilidades.error("No hay cajas en la mesa para reorganizar.");
            return;
        }
        Lista<Pedido> opciones = new Lista<>();
        for (Pedido pedido : pedidos) {
            opciones.add(pedido);
        }
        Pedido elegido = Utilidades.elegir("Reorganizar mesa",
                "Agrupar las cajas de un pedido en la cima", "Pedido:", opciones);
        if (elegido == null) {
            return;
        }
        try {
            Caja[] antes = repositorio.getCajasEnMesa();
            Movimiento[] movimientos = repositorio.reorganizar(elegido);
            animarMovimientos(antes, movimientos,
                    "Pedido " + elegido.getNumero() + " agrupado en la cima de la mesa.");
        } catch (SQLException | IllegalArgumentException | IllegalStateException e) {
            Utilidades.error(e);
        }
    }

    private void dialogoEntregar() {
        Lista<Pedido> candidatos = new Lista<>();
        for (int i = 0; i < repositorio.getPedidos().size(); i++) {
            Pedido pedido = repositorio.getPedidos().get(i);
            if (pedido.getEstado() == EstadoPedido.LISTO) {
                candidatos.add(pedido);
            }
        }
        if (candidatos.isEmpty()) {
            Utilidades.error("No hay pedidos listos para entregar.");
            return;
        }
        Pedido elegido = Utilidades.elegir("Entregar pedido",
                "Entregar todas las cajas juntas al repartidor", "Pedido:", candidatos);
        if (elegido == null) {
            return;
        }
        try {
            Caja[] entregadas = repositorio.entregarPedido(elegido);
            refrescar();
            Utilidades.info("Pedido " + elegido.getNumero() + " en camino. Se entregaron "
                    + entregadas.length + " caja(s).");
        } catch (Exception e) {
            Utilidades.error(e);
        }
    }

    private void dialogoRetirarFria() {
        Caja[] frias = repositorio.getCajasFrias();
        if (frias.length == 0) {
            Utilidades.error("No hay cajas con más de 25 minutos en la mesa.");
            return;
        }
        Lista<Caja> opciones = new Lista<>();
        for (Caja caja : frias) {
            opciones.add(caja);
        }
        Caja elegida = Utilidades.elegir("Retirar caja fría",
                "La pizza se enfrió y debe rehacerse", "Caja:", opciones);
        if (elegida == null || !Utilidades.confirmar("¿Retirar la caja " + elegida.getCodigo()
                + " y rehacer la pizza del pedido " + elegida.getPedido().getNumero() + "?")) {
            return;
        }
        try {
            Caja[] antes = repositorio.getCajasEnMesa();
            Movimiento[] movimientos = repositorio.retirarCajaFria(elegida);
            animarMovimientos(antes, movimientos,
                    "Caja retirada. La pizza debe rehacerse y colocarse de nuevo en la mesa.");
        } catch (Exception e) {
            Utilidades.error(e);
        }
    }

    private void animarMovimientos(Caja[] estadoInicial, Movimiento[] movimientos, String mensajeFinal) {
        animando = true;
        deshabilitarBotones(true);

        Lista<Caja> mesaVisual = new Lista<>();
        for (Caja caja : estadoInicial) {
            mesaVisual.add(caja);
        }
        Lista<Caja> auxiliarVisual = new Lista<>();
        Caja[] enMano = new Caja[1];

        dibujarLista(pilaMesa, mesaVisual);
        dibujarLista(pilaAuxiliar, auxiliarVisual);
        dibujarMano(null);

        Timeline linea = new Timeline();
        for (int i = 0; i < movimientos.length; i++) {
            final int indice = i;
            linea.getKeyFrames().add(new KeyFrame(Duration.millis(300L * (i + 1)), e -> {
                aplicarMovimiento(mesaVisual, auxiliarVisual, enMano, movimientos[indice]);
                dibujarLista(pilaMesa, mesaVisual);
                dibujarLista(pilaAuxiliar, auxiliarVisual);
                dibujarMano(enMano[0]);
            }));
        }
        linea.setOnFinished(e -> {
            animando = false;
            deshabilitarBotones(false);
            refrescar();
            if (mensajeFinal != null) {
                Platform.runLater(() -> Utilidades.info(mensajeFinal));
            }
        });
        linea.play();
    }

    private void aplicarMovimiento(Lista<Caja> mesa, Lista<Caja> auxiliar, Caja[] mano, Movimiento movimiento) {
        switch (movimiento.origen()) {
            case MESA -> quitarUltima(mesa);
            case AUXILIAR -> quitarUltima(auxiliar);
            case MANO -> mano[0] = null;
            case FUERA -> {
            }
        }
        switch (movimiento.destino()) {
            case MESA -> mesa.add(movimiento.caja());
            case AUXILIAR -> auxiliar.add(movimiento.caja());
            case MANO -> mano[0] = movimiento.caja();
            case FUERA -> {
            }
        }
    }

    private void quitarUltima(Lista<Caja> lista) {
        if (!lista.isEmpty()) {
            lista.remove(lista.size() - 1);
        }
    }

    private void deshabilitarBotones(boolean deshabilitar) {
        btnAnadir.setDisable(deshabilitar);
        btnReorganizar.setDisable(deshabilitar);
        btnEntregar.setDisable(deshabilitar);
        btnRetirarFria.setDisable(deshabilitar);
        btnActualizar.setDisable(deshabilitar);
    }
}
