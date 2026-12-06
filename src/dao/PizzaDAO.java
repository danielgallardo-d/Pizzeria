package dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

import lists.Lista;
import models.Pizza;
import models.TamanoPizza;

public class PizzaDAO {

    public Lista<Pizza> listar() throws SQLException {
        Lista<Pizza> pizzas = new Lista<>();
        String sql = "SELECT codigo, nombre, tamano, precio FROM pizza ORDER BY codigo";
        try (Connection conexion = ConexionBD.getConexion();
                PreparedStatement sentencia = conexion.prepareStatement(sql);
                ResultSet resultado = sentencia.executeQuery()) {
            while (resultado.next()) {
                pizzas.add(new Pizza(
                        resultado.getInt("codigo"),
                        resultado.getString("nombre"),
                        TamanoPizza.valueOf(resultado.getString("tamano")),
                        resultado.getBigDecimal("precio").doubleValue()));
            }
        }
        return pizzas;
    }
}
