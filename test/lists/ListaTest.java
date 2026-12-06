package lists;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ListaTest {

    @Test
    void listaVacia() {
        Lista<String> lista = new Lista<>();

        assertTrue(lista.isEmpty());
        assertEquals(0, lista.size());
        assertThrows(IndexOutOfBoundsException.class, () -> lista.get(0));
        assertNull(lista.remove(0));
        assertArrayEquals(new Object[0], lista.aArreglo());
    }

    @Test
    void listaConUnSoloElemento() {
        Lista<String> lista = new Lista<>();

        lista.add("A");

        assertFalse(lista.isEmpty());
        assertEquals(1, lista.size());
        assertEquals("A", lista.get(0));
        assertTrue(lista.contains("A"));
        assertEquals(0, lista.indexOf("A"));
        assertEquals("A", lista.remove(0));
        assertTrue(lista.isEmpty());
    }

    @Test
    void creceDeDiezEnDiezYConservaElOrden() {
        Lista<Integer> lista = new Lista<>();

        for (int i = 1; i <= 25; i++) {
            lista.add(i);
        }

        assertEquals(25, lista.size());
        for (int i = 0; i < 25; i++) {
            assertEquals(i + 1, lista.get(i).intValue());
        }
    }

    @Test
    void anadeEnUnaPosicionYDesplazaLosDemas() {
        Lista<String> lista = new Lista<>();
        lista.add("A");
        lista.add("C");

        lista.add("B", 1);
        lista.add("D", 3);

        assertArrayEquals(new Object[] { "A", "B", "C", "D" }, lista.aArreglo());
        assertThrows(IndexOutOfBoundsException.class, () -> lista.add("X", -1));
        assertThrows(IndexOutOfBoundsException.class, () -> lista.add("X", 5));
    }

    @Test
    void anadeEnUnaPosicionConNueveDeDiezOcupados() {
        Lista<Integer> lista = new Lista<>();
        for (int i = 1; i <= 9; i++) {
            lista.add(i);
        }

        lista.add(0, 0);

        assertEquals(10, lista.size());
        assertEquals(0, lista.get(0).intValue());
        assertEquals(9, lista.get(9).intValue());
    }

    @Test
    void eliminaDesplazandoYDevuelveNullSiElIndiceNoExiste() {
        Lista<String> lista = new Lista<>();
        lista.add("A");
        lista.add("B");
        lista.add("C");

        assertEquals("B", lista.remove(1));
        assertNull(lista.remove(5));
        assertNull(lista.remove(-1));

        assertArrayEquals(new Object[] { "A", "C" }, lista.aArreglo());
    }

    @Test
    void clearDejaLaListaVacia() {
        Lista<Integer> lista = new Lista<>();
        for (int i = 0; i < 15; i++) {
            lista.add(i);
        }

        lista.clear();

        assertTrue(lista.isEmpty());
        assertEquals(0, lista.size());
        lista.add(7);
        assertEquals(7, lista.get(0).intValue());
    }
}
