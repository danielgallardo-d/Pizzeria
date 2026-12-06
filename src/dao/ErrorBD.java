package dao;

import java.sql.SQLException;

import org.postgresql.util.PSQLException;

public final class ErrorBD {

    private static final String REGLA_DEL_ESQUEMA = "P0001";

    private ErrorBD() {
    }

    public static String explicar(SQLException error) {
        String codigo = error.getSQLState();
        if (codigo == null) {
            return error.getMessage();
        }
        if (codigo.startsWith("08")) {
            return "No hay conexión con la base de datos.\n"
                    + "Compruebe que PostgreSQL está encendido y vuelva a intentarlo.";
        }
        return switch (codigo) {
            case "28P01", "28000" -> "El usuario o la contraseña de db.properties no son correctos.";
            case "3D000" -> "La base de datos indicada en db.properties no existe. Créela y ejecute schema.sql.";
            case "42P01", "42703" -> "Las tablas no existen o son de una versión anterior. Vuelva a ejecutar schema.sql.";
            case "57P01", "57P02", "57P03" -> "PostgreSQL se está apagando o reiniciando. Espere un momento y vuelva a intentarlo.";
            case "22001" -> "Uno de los textos es demasiado largo.";
            case "23505" -> "Ese dato ya está registrado o cambió desde otra ventana. Reinicie la aplicación.";
            case "23503", "23514", "23502" -> "Los datos no cumplen las reglas de la pizzería y no se guardaron.";
            case REGLA_DEL_ESQUEMA -> mensajeDelEsquema(error);
            default -> "La base de datos no pudo completar la operación (código " + codigo + ").";
        };
    }

    private static String mensajeDelEsquema(SQLException error) {
        if (error instanceof PSQLException propio && propio.getServerErrorMessage() != null) {
            return propio.getServerErrorMessage().getMessage();
        }
        return error.getNextException() != null ? mensajeDelEsquema(error.getNextException()) : error.getMessage();
    }
}
