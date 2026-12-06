package models;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class ClienteTest {

    @Test
    void recortaLosEspaciosYAdmiteNombresConTildesYGuiones() {
        Cliente cliente = new Cliente(1, "  José-Luis O'Brien Muñoz ", " 600111222 ", " Calle Mayor 10 ");

        assertEquals("José-Luis O'Brien Muñoz", cliente.getNombre());
        assertEquals("600111222", cliente.getTelefono());
        assertEquals("Calle Mayor 10", cliente.getDireccion());
    }

    @Test
    void rechazaNombresVaciosConNumerosOMuyLargos() {
        rechaza("", "600111222", "Calle Mayor 10");
        rechaza("   ", "600111222", "Calle Mayor 10");
        rechaza(null, "600111222", "Calle Mayor 10");
        rechaza("12345", "600111222", "Calle Mayor 10");
        rechaza("a".repeat(101), "600111222", "Calle Mayor 10");
    }

    @Test
    void rechazaTelefonosQueNoSonDeSeisAQuinceDigitos() {
        rechaza("Ana López", "", "Calle Mayor 10");
        rechaza("Ana López", "12345", "Calle Mayor 10");
        rechaza("Ana López", "1234567890123456", "Calle Mayor 10");
        rechaza("Ana López", "600-111-222", "Calle Mayor 10");
    }

    @Test
    void rechazaDireccionesVaciasOFueraDeTamano() {
        rechaza("Ana López", "600111222", " ");
        rechaza("Ana López", "600111222", "x");
        rechaza("Ana López", "600111222", "c".repeat(201));
    }

    private void rechaza(String nombre, String telefono, String direccion) {
        assertThrows(IllegalArgumentException.class, () -> new Cliente(1, nombre, telefono, direccion));
    }
}
