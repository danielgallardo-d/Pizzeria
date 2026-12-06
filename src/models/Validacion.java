package models;

final class Validacion {

    static final int MAX_NOMBRE = 100;
    static final int MAX_DIRECCION = 200;

    private Validacion() {
    }

    static String nombrePersona(String nombre, String quien) {
        String limpio = nombre == null ? "" : nombre.trim();
        if (limpio.isEmpty()) {
            throw new IllegalArgumentException("El nombre del " + quien + " es obligatorio.");
        }
        if (limpio.length() < 2 || limpio.length() > MAX_NOMBRE) {
            throw new IllegalArgumentException("El nombre del " + quien + " debe tener entre 2 y "
                    + MAX_NOMBRE + " letras.");
        }
        if (!limpio.matches("\\p{L}[\\p{L}\\p{M} .'-]*")) {
            throw new IllegalArgumentException("El nombre del " + quien
                    + " solo puede llevar letras, espacios, puntos, guiones y apóstrofos.");
        }
        return limpio;
    }

    static String telefono(String telefono, String quien) {
        String limpio = telefono == null ? "" : telefono.trim();
        if (limpio.isEmpty()) {
            throw new IllegalArgumentException("El teléfono del " + quien + " es obligatorio.");
        }
        if (!limpio.matches("[0-9]{6,15}")) {
            throw new IllegalArgumentException("El teléfono del " + quien
                    + " debe tener entre 6 y 15 dígitos, sin espacios ni otros signos.");
        }
        return limpio;
    }

    static String direccion(String direccion) {
        String limpia = direccion == null ? "" : direccion.trim();
        if (limpia.isEmpty()) {
            throw new IllegalArgumentException("La dirección del cliente es obligatoria.");
        }
        if (limpia.length() < 5 || limpia.length() > MAX_DIRECCION) {
            throw new IllegalArgumentException("La dirección debe tener entre 5 y "
                    + MAX_DIRECCION + " caracteres.");
        }
        return limpia;
    }
}
