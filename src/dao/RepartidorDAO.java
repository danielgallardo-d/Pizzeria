package dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

import lists.Lista;
import models.Repartidor;
import models.Transporte;

public class RepartidorDAO {

    public Lista<Repartidor> listar() throws SQLException {
        Lista<Repartidor> repartidores = new Lista<>();
        String sql = "SELECT codigo, nombre, telefono, transporte FROM repartidor ORDER BY codigo";
        try (Connection conexion = ConexionBD.getConexion();
                PreparedStatement sentencia = conexion.prepareStatement(sql);
                ResultSet resultado = sentencia.executeQuery()) {
            while (resultado.next()) {
                repartidores.add(new Repartidor(
                        resultado.getInt("codigo"),
                        resultado.getString("nombre"),
                        resultado.getString("telefono"),
                        Transporte.valueOf(resultado.getString("transporte"))));
            }
        }
        return repartidores;
    }
}
