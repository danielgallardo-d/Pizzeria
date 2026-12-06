package dao;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public final class ConexionBD {

    public interface Operacion {
        void ejecutar(Connection conexion) throws SQLException;
    }

    private static final int SEGUNDOS_DE_ESPERA = 5;

    private static String url = "jdbc:postgresql://localhost:5432/pizzeria";
    private static String usuario = "postgres";
    private static String password = "postgres";
    private static boolean configurada;

    private ConexionBD() {
    }

    public static Connection getConexion() throws SQLException {
        if (!configurada) {
            leerConfiguracion(Paths.get("db.properties"));
            DriverManager.setLoginTimeout(SEGUNDOS_DE_ESPERA);
            configurada = true;
        }
        return DriverManager.getConnection(url, usuario, password);
    }

    public static void enTransaccion(Operacion operacion) throws SQLException {
        try (Connection conexion = getConexion()) {
            conexion.setAutoCommit(false);
            try {
                operacion.ejecutar(conexion);
                conexion.commit();
            } catch (SQLException e) {
                if (!conexion.isClosed()) {
                    conexion.rollback();
                }
                throw e;
            }
        }
    }

    private static void leerConfiguracion(Path archivo) throws SQLException {
        if (!Files.exists(archivo)) {
            return;
        }
        try (BufferedReader lector = Files.newBufferedReader(archivo, StandardCharsets.UTF_8)) {
            String linea;
            while ((linea = lector.readLine()) != null) {
                linea = linea.trim();
                int separador = linea.indexOf('=');
                if (linea.startsWith("#") || separador <= 0) {
                    continue;
                }
                String valor = linea.substring(separador + 1).trim();
                switch (linea.substring(0, separador).trim()) {
                    case "db.url" -> url = valor;
                    case "db.usuario" -> usuario = valor;
                    case "db.password" -> password = valor;
                    default -> {
                    }
                }
            }
        } catch (IOException e) {
            throw new SQLException("No se pudo leer db.properties. Guárdelo como texto UTF-8.", e);
        }
    }
}
