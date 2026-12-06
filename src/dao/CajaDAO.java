package dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;

import lists.Lista;
import models.Caja;
import models.EstadoCaja;
import models.Pedido;
import models.Pizza;

public class CajaDAO {

    public void insertar(Connection conexion, Caja caja, int posicion) throws SQLException {
        String sql = "INSERT INTO caja (codigo, pedido_numero, pizza_codigo, hora_colocada, estado, posicion) "
                + "VALUES (?, ?, ?, ?, ?, ?)";
        try (PreparedStatement sentencia = conexion.prepareStatement(sql)) {
            sentencia.setInt(1, caja.getCodigo());
            sentencia.setInt(2, caja.getPedido().getNumero());
            sentencia.setInt(3, caja.getPizza().getCodigo());
            sentencia.setTimestamp(4, Timestamp.valueOf(caja.getHoraColocada()));
            sentencia.setString(5, caja.getEstado().name());
            sentencia.setInt(6, posicion);
            sentencia.executeUpdate();
        }
    }

    public void sacarDeLaMesa(Connection conexion, Caja... retiradas) throws SQLException {
        String sql = "UPDATE caja SET estado = ?, posicion = NULL WHERE codigo = ?";
        try (PreparedStatement sentencia = conexion.prepareStatement(sql)) {
            for (Caja caja : retiradas) {
                sentencia.setString(1, caja.getEstado().name());
                sentencia.setInt(2, caja.getCodigo());
                sentencia.addBatch();
            }
            sentencia.executeBatch();
        }
    }

    public void guardarOrden(Connection conexion, Caja[] mesa) throws SQLException {
        String sql = "UPDATE caja SET posicion = ? WHERE codigo = ?";
        try (PreparedStatement sentencia = conexion.prepareStatement(sql)) {
            for (int i = 0; i < mesa.length; i++) {
                sentencia.setInt(1, i + 1);
                sentencia.setInt(2, mesa[i].getCodigo());
                sentencia.addBatch();
            }
            sentencia.executeBatch();
        }
    }

    public Lista<Caja> listar(Lista<Pedido> pedidos, Lista<Pizza> pizzas) throws SQLException {
        Lista<Caja> cajas = new Lista<>();
        String sql = "SELECT codigo, pedido_numero, pizza_codigo, hora_colocada, estado FROM caja "
                + "ORDER BY posicion, codigo";
        try (Connection conexion = ConexionBD.getConexion();
                PreparedStatement sentencia = conexion.prepareStatement(sql);
                ResultSet resultado = sentencia.executeQuery()) {
            while (resultado.next()) {
                Pedido pedido = buscarPedido(pedidos, resultado.getInt("pedido_numero"));
                Pizza pizza = buscarPizza(pizzas, resultado.getInt("pizza_codigo"));
                if (pedido == null || pizza == null) {
                    continue;
                }
                Caja caja = new Caja(
                        resultado.getInt("codigo"),
                        pedido,
                        pizza,
                        resultado.getTimestamp("hora_colocada").toLocalDateTime());
                caja.setEstado(EstadoCaja.valueOf(resultado.getString("estado")));
                cajas.add(caja);
            }
        }
        return cajas;
    }

    private Pedido buscarPedido(Lista<Pedido> pedidos, int numero) {
        for (int i = 0; i < pedidos.size(); i++) {
            if (pedidos.get(i).getNumero() == numero) {
                return pedidos.get(i);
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
}
