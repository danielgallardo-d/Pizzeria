package dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Timestamp;

import models.Entrega;

public class EntregaDAO {

    public void registrarSalida(Connection conexion, Entrega entrega) throws SQLException {
        String sql = "INSERT INTO entrega (pedido_numero, hora_salida) VALUES (?, ?)";
        try (PreparedStatement sentencia = conexion.prepareStatement(sql)) {
            sentencia.setInt(1, entrega.getPedido().getNumero());
            sentencia.setTimestamp(2, Timestamp.valueOf(entrega.getHoraSalida()));
            sentencia.executeUpdate();
        }
    }

    public void registrarLlegada(Connection conexion, Entrega entrega) throws SQLException {
        String sql = "UPDATE entrega SET hora_entrega = ? WHERE pedido_numero = ?";
        try (PreparedStatement sentencia = conexion.prepareStatement(sql)) {
            sentencia.setTimestamp(1, Timestamp.valueOf(entrega.getHoraEntrega()));
            sentencia.setInt(2, entrega.getPedido().getNumero());
            sentencia.executeUpdate();
        }
    }
}
