package models;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.LocalDateTime;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class PedidoTest {

    private Cliente cliente;
    private Pizza pizza;

    @BeforeEach
    void preparar() {
        cliente = new Cliente(1, "Ana López", "600111222", "Calle Mayor 10");
        pizza = new Pizza(1, "Margarita", TamanoPizza.GRANDE, 10.0);
    }

    @Test
    void admiteExactamenteDiezPizzas() {
        Pedido pedido = new Pedido(1, cliente, LocalDateTime.now());

        pedido.agregarLinea(pizza, 10);

        assertEquals(10, pedido.getTotalPizzas());
    }

    @Test
    void noAdmiteMasDeDiezPizzas() {
        Pedido pedido = new Pedido(1, cliente, LocalDateTime.now());
        pedido.agregarLinea(pizza, 6);
        Pizza otra = new Pizza(2, "Barbacoa", TamanoPizza.GRANDE, 12.0);

        assertThrows(IllegalStateException.class, () -> pedido.agregarLinea(otra, 5));
        assertEquals(6, pedido.getTotalPizzas());
    }

    @Test
    void noPermiteModificarCantidadSiSuperaDiez() {
        Pedido pedido = new Pedido(1, cliente, LocalDateTime.now());
        pedido.agregarLinea(pizza, 6);
        LineaPedido linea = pedido.buscarLinea(pizza);

        assertThrows(IllegalStateException.class, () -> pedido.modificarCantidad(linea, 11));
        assertEquals(6, linea.getCantidad());
    }

    @Test
    void quitarUnaLineaConservaLasDemas() {
        Pedido pedido = new Pedido(1, cliente, LocalDateTime.now());
        Pizza barbacoa = new Pizza(2, "Barbacoa", TamanoPizza.GRANDE, 12.0);
        pedido.agregarLinea(pizza, 2);
        pedido.agregarLinea(barbacoa, 1);

        pedido.quitarLinea(pedido.buscarLinea(pizza));

        assertEquals(1, pedido.getLineas().length);
        assertEquals(12.0, pedido.getImporte(), 0.001);
    }

    @Test
    void elImporteNoCambiaSiLuegoSubeElPrecioDeLaPizza() {
        Pedido pedido = new Pedido(1, cliente, LocalDateTime.now());
        pedido.agregarLinea(pizza, 2);

        pizza.setPrecio(15.0);

        assertEquals(20.0, pedido.getImporte(), 0.001);
    }
}
