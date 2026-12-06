package dao;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;

import lists.Lista;
import models.Cliente;
import models.Entrega;
import models.EstadoPedido;
import models.LineaPedido;
import models.Pedido;
import models.Pizza;
import models.Repartidor;

public class PedidoDAO {

    public void insertar(Connection conexion, Pedido pedido) throws SQLException {
        String sqlPedido = "INSERT INTO pedido (cliente_codigo, fecha_hora, estado) VALUES (?, ?, ?) RETURNING numero";
        try (PreparedStatement sentencia = conexion.prepareStatement(sqlPedido)) {
            sentencia.setInt(1, pedido.getCliente().getCodigo());
            sentencia.setTimestamp(2, Timestamp.valueOf(pedido.getFechaHora()));
            sentencia.setString(3, pedido.getEstado().name());
            try (ResultSet resultado = sentencia.executeQuery()) {
                resultado.next();
                pedido.setNumero(resultado.getInt(1));
            }
        }

        String sqlLinea = "INSERT INTO linea_pedido (pedido_numero, pizza_codigo, cantidad, precio_unitario) "
                + "VALUES (?, ?, ?, ?)";
        try (PreparedStatement sentencia = conexion.prepareStatement(sqlLinea)) {
            for (LineaPedido linea : pedido.getLineas()) {
                sentencia.setInt(1, pedido.getNumero());
                sentencia.setInt(2, linea.getPizza().getCodigo());
                sentencia.setInt(3, linea.getCantidad());
                sentencia.setBigDecimal(4, BigDecimal.valueOf(linea.getPrecioUnitario()));
                sentencia.addBatch();
            }
            sentencia.executeBatch();
        }
    }

    public void actualizarEstado(Connection conexion, Pedido pedido) throws SQLException {
        String sql = "UPDATE pedido SET estado = ? WHERE numero = ?";
        try (PreparedStatement sentencia = conexion.prepareStatement(sql)) {
            sentencia.setString(1, pedido.getEstado().name());
            sentencia.setInt(2, pedido.getNumero());
            sentencia.executeUpdate();
        }
    }

    public void asignarRepartidor(Pedido pedido, Repartidor repartidor) throws SQLException {
        String sql = "UPDATE pedido SET repartidor_codigo = ? WHERE numero = ?";
        try (Connection conexion = ConexionBD.getConexion();
                PreparedStatement sentencia = conexion.prepareStatement(sql)) {
            sentencia.setInt(1, repartidor.getCodigo());
            sentencia.setInt(2, pedido.getNumero());
            sentencia.executeUpdate();
        }
    }

    public Lista<Pedido> listar(Lista<Cliente> clientes, Lista<Repartidor> repartidores,
            Lista<Pizza> pizzas) throws SQLException {
        Lista<Pedido> pedidos = new Lista<>();

        String sql = "SELECT numero, cliente_codigo, fecha_hora, estado, repartidor_codigo FROM pedido ORDER BY numero";
        try (Connection conexion = ConexionBD.getConexion();
                PreparedStatement sentencia = conexion.prepareStatement(sql);
                ResultSet resultado = sentencia.executeQuery()) {
            while (resultado.next()) {
                Cliente cliente = buscarCliente(clientes, resultado.getInt("cliente_codigo"));
                if (cliente == null) {
                    throw new SQLException("El pedido " + resultado.getInt("numero") + " tiene un cliente inexistente.");
                }
                Pedido pedido = new Pedido(
                        resultado.getInt("numero"),
                        cliente,
                        resultado.getTimestamp("fecha_hora").toLocalDateTime());
                pedido.setEstado(EstadoPedido.valueOf(resultado.getString("estado")));

                int codigoRepartidor = resultado.getInt("repartidor_codigo");
                if (!resultado.wasNull()) {
                    Repartidor repartidor = buscarRepartidor(repartidores, codigoRepartidor);
                    if (repartidor != null) {
                        pedido.setRepartidor(repartidor);
                    }
                }

                pedidos.add(pedido);
            }
        }

        String sqlLineas = "SELECT pedido_numero, pizza_codigo, cantidad, precio_unitario FROM linea_pedido "
                + "ORDER BY pedido_numero, pizza_codigo";
        try (Connection conexion = ConexionBD.getConexion();
                PreparedStatement sentencia = conexion.prepareStatement(sqlLineas);
                ResultSet resultado = sentencia.executeQuery()) {
            while (resultado.next()) {
                Pedido pedido = buscarPedido(pedidos, resultado.getInt("pedido_numero"));
                Pizza pizza = buscarPizza(pizzas, resultado.getInt("pizza_codigo"));
                if (pedido != null && pizza != null) {
                    try {
                        pedido.agregarLinea(pizza, resultado.getInt("cantidad"),
                                resultado.getBigDecimal("precio_unitario").doubleValue());
                    } catch (IllegalArgumentException | IllegalStateException e) {
                        throw new SQLException("El pedido " + pedido.getNumero()
                                + " tiene líneas no válidas: " + e.getMessage(), e);
                    }
                }
            }
        }

        String sqlEntregas = "SELECT pedido_numero, hora_salida, hora_entrega FROM entrega";
        try (Connection conexion = ConexionBD.getConexion();
                PreparedStatement sentencia = conexion.prepareStatement(sqlEntregas);
                ResultSet resultado = sentencia.executeQuery()) {
            while (resultado.next()) {
                Pedido pedido = buscarPedido(pedidos, resultado.getInt("pedido_numero"));
                if (pedido == null) {
                    continue;
                }
                Timestamp salida = resultado.getTimestamp("hora_salida");
                Timestamp entrega = resultado.getTimestamp("hora_entrega");
                Entrega registro = new Entrega(pedido, salida.toLocalDateTime());
                if (entrega != null) {
                    registro.registrarEntrega(entrega.toLocalDateTime());
                }
                pedido.setEntrega(registro);
            }
        }

        return pedidos;
    }

    private Cliente buscarCliente(Lista<Cliente> clientes, int codigo) {
        for (int i = 0; i < clientes.size(); i++) {
            if (clientes.get(i).getCodigo() == codigo) {
                return clientes.get(i);
            }
        }
        return null;
    }

    private Repartidor buscarRepartidor(Lista<Repartidor> repartidores, int codigo) {
        for (int i = 0; i < repartidores.size(); i++) {
            if (repartidores.get(i).getCodigo() == codigo) {
                return repartidores.get(i);
            }
        }
        return null;
    }

    private Pizza buscarPizza(Lista<Pizza> pizzas, int codigo) {
        for (int i = 0; i < pizzas.size(); i++) {
            if (pizzas.get(i).getCodigo() == codigo) {
                return pizzas.get(i);
            }
        }
        return null;
    }

    private Pedido buscarPedido(Lista<Pedido> pedidos, int numero) {
        for (int i = 0; i < pedidos.size(); i++) {
            if (pedidos.get(i).getNumero() == numero) {
                return pedidos.get(i);
            }
        }
        return null;
    }
}
