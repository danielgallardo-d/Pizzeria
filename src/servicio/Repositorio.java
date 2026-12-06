package servicio;

import java.sql.SQLException;

import dao.CajaDAO;
import dao.ClienteDAO;
import dao.ConexionBD;
import dao.EntregaDAO;
import dao.PedidoDAO;
import dao.PizzaDAO;
import dao.RepartidorDAO;
import lists.Lista;
import models.Caja;
import models.Cliente;
import models.Entrega;
import models.EstadoCaja;
import models.EstadoPedido;
import models.Pedido;
import models.Pizza;
import models.Repartidor;

public class Repositorio {

    private final ClienteDAO clienteDAO = new ClienteDAO();
    private final PizzaDAO pizzaDAO = new PizzaDAO();
    private final RepartidorDAO repartidorDAO = new RepartidorDAO();
    private final PedidoDAO pedidoDAO = new PedidoDAO();
    private final CajaDAO cajaDAO = new CajaDAO();
    private final EntregaDAO entregaDAO = new EntregaDAO();

    private final ServicioDespacho despacho;

    private final Lista<Cliente> clientes = new Lista<>();
    private final Lista<Pizza> pizzas = new Lista<>();
    private final Lista<Repartidor> repartidores = new Lista<>();
    private final Lista<Pedido> pedidos = new Lista<>();
    private final Lista<Caja> cajas = new Lista<>();

    public Repositorio(Reloj reloj) {
        this.despacho = new ServicioDespacho(reloj);
    }

    public void cargar() throws SQLException {
        clientes.clear();
        clientes.addAll(clienteDAO.listar());
        pizzas.clear();
        pizzas.addAll(pizzaDAO.listar());
        repartidores.clear();
        repartidores.addAll(repartidorDAO.listar());

        pedidos.clear();
        pedidos.addAll(pedidoDAO.listar(clientes, repartidores, pizzas));

        cajas.clear();
        cajas.addAll(cajaDAO.listar(pedidos, pizzas));

        int maximoCodigo = 0;
        for (int i = 0; i < cajas.size(); i++) {
            Caja caja = cajas.get(i);
            maximoCodigo = Math.max(maximoCodigo, caja.getCodigo());
            if (caja.getEstado() == EstadoCaja.EN_MESA) {
                EstadoPedido estado = caja.getPedido().getEstado();
                if (estado == EstadoPedido.PREPARACION || estado == EstadoPedido.LISTO) {
                    if (despacho.getTamanoMesa() >= despacho.getCapacidadMesa()) {
                        throw new IllegalStateException("Hay más de " + despacho.getCapacidadMesa()
                                + " cajas en la mesa. Corrija la base de datos antes de arrancar.");
                    }
                    despacho.cargarCaja(caja);
                }
            }
        }
        despacho.setSiguienteCodigoCaja(maximoCodigo + 1);
    }

    public Cliente agregarCliente(String nombre, String telefono, String direccion) throws SQLException {
        Cliente cliente = new Cliente(0, nombre, telefono, direccion);
        clienteDAO.insertar(cliente);
        clientes.add(cliente);
        return cliente;
    }

    public void actualizarCliente(Cliente cliente) throws SQLException {
        if (cliente == null) {
            throw new IllegalArgumentException("El cliente no puede ser nulo.");
        }
        clienteDAO.actualizar(cliente);
    }

    public void guardarPedido(Pedido pedido) throws SQLException {
        if (pedido == null) {
            throw new IllegalArgumentException("El pedido no puede ser nulo.");
        }
        if (pedido.getLineas().length == 0) {
            throw new IllegalArgumentException("El pedido debe tener al menos una línea.");
        }
        if (pedidos.contains(pedido)) {
            throw new IllegalStateException("El pedido ya está guardado.");
        }
        ConexionBD.enTransaccion(conexion -> pedidoDAO.insertar(conexion, pedido));
        pedidos.add(pedido);
    }

    public void asignarRepartidor(Pedido pedido, Repartidor repartidor) throws SQLException {
        if (pedido == null) {
            throw new IllegalArgumentException("Debe seleccionar un pedido.");
        }
        if (repartidor == null) {
            throw new IllegalArgumentException("Debe seleccionar un repartidor.");
        }
        if (pedido.getEstado() == EstadoPedido.EN_CAMINO || pedido.getEstado() == EstadoPedido.ENTREGADO) {
            throw new IllegalStateException("No se puede cambiar el repartidor de un pedido que ya salió.");
        }
        repartidor.comprobarCarga(pedido.getTotalPizzas());
        pedidoDAO.asignarRepartidor(pedido, repartidor);
        pedido.setRepartidor(repartidor);
    }

    public Caja registrarCaja(Pedido pedido, Pizza pizza) throws SQLException {
        Caja[] mesaAnterior = despacho.cajasEnMesa();
        EstadoPedido estadoAnterior = pedido != null ? pedido.getEstado() : null;
        Caja caja = despacho.registrarCaja(pedido, pizza);
        guardarODeshacer(mesaAnterior, pedido, estadoAnterior, conexion -> {
            cajaDAO.insertar(conexion, caja, despacho.getTamanoMesa());
            pedidoDAO.actualizarEstado(conexion, pedido);
        });
        cajas.add(caja);
        return caja;
    }

    public Movimiento[] reorganizar(Pedido pedido) throws SQLException {
        Caja[] mesaAnterior = despacho.cajasEnMesa();
        Movimiento[] movimientos = despacho.reorganizar(pedido);
        guardarODeshacer(mesaAnterior, pedido, pedido.getEstado(),
                conexion -> cajaDAO.guardarOrden(conexion, despacho.cajasEnMesa()));
        return movimientos;
    }

    public Movimiento[] retirarCajaFria(Caja caja) throws SQLException {
        Caja[] mesaAnterior = despacho.cajasEnMesa();
        EstadoPedido estadoAnterior = caja != null ? caja.getPedido().getEstado() : null;
        Movimiento[] movimientos = despacho.retirarCajaFria(caja);
        guardarODeshacer(mesaAnterior, caja.getPedido(), estadoAnterior, conexion -> {
            cajaDAO.sacarDeLaMesa(conexion, caja);
            cajaDAO.guardarOrden(conexion, despacho.cajasEnMesa());
            pedidoDAO.actualizarEstado(conexion, caja.getPedido());
        });
        return movimientos;
    }

    public Caja[] entregarPedido(Pedido pedido) throws SQLException {
        Caja[] mesaAnterior = despacho.cajasEnMesa();
        Caja[] entregadas = despacho.entregarPedido(pedido, cajasQueYaLleva(pedido));
        guardarODeshacer(mesaAnterior, pedido, EstadoPedido.LISTO, conexion -> {
            cajaDAO.sacarDeLaMesa(conexion, entregadas);
            pedidoDAO.actualizarEstado(conexion, pedido);
            entregaDAO.registrarSalida(conexion, pedido.getEntrega());
        });
        return entregadas;
    }

    public Entrega registrarEntrega(Pedido pedido) throws SQLException {
        Caja[] mesaAnterior = despacho.cajasEnMesa();
        despacho.registrarEntrega(pedido);
        guardarODeshacer(mesaAnterior, pedido, EstadoPedido.EN_CAMINO, conexion -> {
            pedidoDAO.actualizarEstado(conexion, pedido);
            entregaDAO.registrarLlegada(conexion, pedido.getEntrega());
        });
        return pedido.getEntrega();
    }

    private void guardarODeshacer(Caja[] mesaAnterior, Pedido pedido, EstadoPedido estadoAnterior,
            ConexionBD.Operacion operacion) throws SQLException {
        try {
            ConexionBD.enTransaccion(operacion);
        } catch (SQLException e) {
            despacho.restaurar(mesaAnterior, pedido, estadoAnterior);
            throw e;
        }
    }

    private int cajasQueYaLleva(Pedido pedido) {
        if (pedido == null || pedido.getRepartidor() == null) {
            return 0;
        }
        int total = 0;
        for (int i = 0; i < pedidos.size(); i++) {
            Pedido otro = pedidos.get(i);
            if (otro.getEstado() == EstadoPedido.EN_CAMINO && otro.getRepartidor().equals(pedido.getRepartidor())) {
                total += otro.getTotalPizzas();
            }
        }
        return total;
    }

    public Lista<Cliente> getClientes() {
        return clientes;
    }

    public Lista<Pizza> getPizzas() {
        return pizzas;
    }

    public Lista<Repartidor> getRepartidores() {
        return repartidores;
    }

    public Lista<Pedido> getPedidos() {
        return pedidos;
    }

    public Lista<Caja> getCajas() {
        return cajas;
    }

    public ServicioDespacho getDespacho() {
        return despacho;
    }

    public Caja[] getCajasEnMesa() {
        return despacho.cajasEnMesa();
    }

    public Caja[] getCajasEnAuxiliar() {
        return despacho.cajasEnAuxiliar();
    }

    public Caja[] getCajasConEsperaMayor(int minutos) {
        return despacho.cajasConEsperaMayor(minutos);
    }

    public Caja[] getCajasFrias() {
        return despacho.cajasFrias();
    }

    public double getPromedioEsperaMinutos() {
        return despacho.promedioEsperaMinutos();
    }

    public Pedido[] getPedidosEnMesa() {
        return despacho.pedidosEnMesa();
    }

    public int getCapacidadMesa() {
        return despacho.getCapacidadMesa();
    }

    public int getHuecosMesa() {
        return despacho.getHuecosMesa();
    }

    public long getMinutosEspera(Caja caja) {
        return despacho.minutosEspera(caja);
    }

    public boolean esperaMasDe(Caja caja, int minutos) {
        return despacho.esperaMasDe(caja, minutos);
    }
}
