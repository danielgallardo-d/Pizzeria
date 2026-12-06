package dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

import lists.Lista;
import models.Cliente;

public class ClienteDAO {

    public void insertar(Cliente cliente) throws SQLException {
        String sql = "INSERT INTO cliente (nombre, telefono, direccion) VALUES (?, ?, ?) RETURNING codigo";
        try (Connection conexion = ConexionBD.getConexion();
                PreparedStatement sentencia = conexion.prepareStatement(sql)) {
            sentencia.setString(1, cliente.getNombre());
            sentencia.setString(2, cliente.getTelefono());
            sentencia.setString(3, cliente.getDireccion());
            try (ResultSet resultado = sentencia.executeQuery()) {
                resultado.next();
                cliente.setCodigo(resultado.getInt(1));
            }
        }
    }

    public void actualizar(Cliente cliente) throws SQLException {
        String sql = "UPDATE cliente SET telefono = ?, direccion = ? WHERE codigo = ?";
        try (Connection conexion = ConexionBD.getConexion();
                PreparedStatement sentencia = conexion.prepareStatement(sql)) {
            sentencia.setString(1, cliente.getTelefono());
            sentencia.setString(2, cliente.getDireccion());
            sentencia.setInt(3, cliente.getCodigo());
            sentencia.executeUpdate();
        }
    }

    public Lista<Cliente> listar() throws SQLException {
        Lista<Cliente> clientes = new Lista<>();
        String sql = "SELECT codigo, nombre, telefono, direccion FROM cliente ORDER BY codigo";
        try (Connection conexion = ConexionBD.getConexion();
                PreparedStatement sentencia = conexion.prepareStatement(sql);
                ResultSet resultado = sentencia.executeQuery()) {
            while (resultado.next()) {
                clientes.add(new Cliente(
                        resultado.getInt("codigo"),
                        resultado.getString("nombre"),
                        resultado.getString("telefono"),
                        resultado.getString("direccion")));
            }
        }
        return clientes;
    }
}
