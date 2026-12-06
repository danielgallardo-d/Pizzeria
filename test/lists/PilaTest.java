package lists;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class PilaTest {

    @Test
    void pilaVacia() {
        Pila<String> pila = new Pila<>(3);

        assertTrue(pila.isEmpty());
        assertFalse(pila.isFull());
        assertEquals(0, pila.size());
        assertThrows(IllegalStateException.class, pila::pop);
        assertThrows(IllegalStateException.class, pila::peek);
    }

    @Test
    void pilaConUnSoloElemento() {
        Pila<String> pila = new Pila<>(3);

        pila.push("A");

        assertFalse(pila.isEmpty());
        assertEquals(1, pila.size());
        assertEquals("A", pila.peek());
        assertEquals("A", pila.pop());
        assertTrue(pila.isEmpty());
        assertEquals(0, pila.size());
    }

    @Test
    void pilaLlenaYDesbordamiento() {
        Pila<String> pila = new Pila<>(2);

        pila.push("A");
        pila.push("B");

        assertTrue(pila.isFull());
        assertEquals(2, pila.size());
        assertThrows(IllegalStateException.class, () -> pila.push("C"));

        assertEquals("B", pila.pop());
        assertFalse(pila.isFull());
        assertEquals(1, pila.size());
    }

    @Test
    void devuelveElementosDeAbajoArribaSinModificarLaPila() {
        Pila<String> pila = new Pila<>(3);
        pila.push("A");
        pila.push("B");
        pila.push("C");

        assertArrayEquals(new Object[] { "A", "B", "C" }, pila.aArreglo());
        assertEquals(3, pila.size());
        assertEquals("C", pila.peek());
    }

    @Test
    void mueveLaCimaAUnaPilaAuxiliar() {
        Pila<String> mesa = new Pila<>(3);
        Pila<String> auxiliar = new Pila<>(3);
        mesa.push("A");
        mesa.push("B");

        mesa.moverCimaA(auxiliar);

        assertEquals(1, mesa.size());
        assertEquals("A", mesa.peek());
        assertEquals(1, auxiliar.size());
        assertEquals("B", auxiliar.peek());
    }

    @Test
    void capacidadInvalidaYElementoNulo() {
        assertThrows(IllegalArgumentException.class, () -> new Pila<>(0));

        Pila<String> pila = new Pila<>(2);
        assertThrows(IllegalArgumentException.class, () -> pila.push(null));
    }
}
