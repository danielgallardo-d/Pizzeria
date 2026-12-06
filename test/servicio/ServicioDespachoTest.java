package servicio;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import models.Caja;
import models.Cliente;
import models.EstadoCaja;
import models.EstadoPedido;
import models.Pedido;
import models.Pizza;
import models.Repartidor;
import models.TamanoPizza;
import models.Transporte;

class ServicioDespachoTest {

    private RelojFijo reloj;
    private ServicioDespacho servicio;
    private Cliente cliente;
    private Pizza pizza;

    @BeforeEach
    void preparar() {
        reloj = new RelojFijo(LocalDateTime.of(2026, 1, 1, 12, 0));
        servicio = new ServicioDespacho(reloj);
        cliente = new Cliente(1, "Ana López", "600111222", "Calle Mayor 10");
        pizza = new Pizza(1, "Margarita", TamanoPizza.GRANDE, 10.0);
    }

    @Test
    void reorganizaElEjemploDelEnunciado() {
        Pedido pedido51 = pedido(51, 2);
        Pedido pedido52 = pedido(52, 1);
        Pedido pedido53 = pedido(53, 1);

        servicio.registrarCaja(pedido51, pizza);
        servicio.registrarCaja(pedido52, pizza);
        servicio.registrarCaja(pedido51, pizza);
        servicio.registrarCaja(pedido53, pizza);

        Caja[] antes = servicio.cajasEnMesa();
        assertEquals(51, antes[0].getPedido().getNumero());
        assertEquals(52, antes[1].getPedido().getNumero());
        assertEquals(51, antes[2].getPedido().getNumero());
        assertEquals(53, antes[3].getPedido().getNumero());

        servicio.reorganizar(pedido51);

        Caja[] despues = servicio.cajasEnMesa();
        assertEquals(4, despues.length);
        assertEquals(52, despues[0].getPedido().getNumero());
        assertEquals(53, despues[1].getPedido().getNumero());
        assertEquals(51, despues[2].getPedido().getNumero());
        assertEquals(51, despues[3].getPedido().getNumero());
        assertEquals(0, servicio.cajasEnAuxiliar().length);
    }

    @Test
    void elPedidoSeMarcaListoCuandoTodasSusCajasEstanEnLaMesa() {
        Pedido pedido = pedido(10, 2);

        servicio.registrarCaja(pedido, pizza);
        assertEquals(EstadoPedido.PREPARACION, pedido.getEstado());

        servicio.registrarCaja(pedido, pizza);
        assertEquals(EstadoPedido.LISTO, pedido.getEstado());
    }

    @Test
    void calculaPromedioYAvisosDeEspera() {
        Pedido pedido = pedido(10, 2);

        servicio.registrarCaja(pedido, pizza);
        reloj.avanzarMinutos(10);
        servicio.registrarCaja(pedido, pizza);
        reloj.avanzarMinutos(10);

        assertEquals(15.0, servicio.promedioEsperaMinutos(), 0.001);
        assertEquals(1, servicio.cajasConEsperaMayor(15).length);
        assertEquals(0, servicio.cajasFrias().length);

        reloj.avanzarMinutos(6);
        assertEquals(1, servicio.cajasFrias().length);
        assertEquals(2, servicio.cajasConEsperaMayor(15).length);
    }

    @Test
    void retirarUnaCajaFriaLaMarcaYDevuelveElPedidoAPreparacion() {
        Pedido pedido = pedido(10, 2);
        servicio.registrarCaja(pedido, pizza);
        servicio.registrarCaja(pedido, pizza);
        assertEquals(EstadoPedido.LISTO, pedido.getEstado());

        reloj.avanzarMinutos(26);
        Caja[] frias = servicio.cajasFrias();
        assertEquals(2, frias.length);

        servicio.retirarCajaFria(frias[0]);

        assertEquals(EstadoCaja.FRIA, frias[0].getEstado());
        assertEquals(1, servicio.cajasEnMesa().length);
        assertEquals(EstadoPedido.PREPARACION, pedido.getEstado());
    }

    @Test
    void entregaJuntasLasCajasYElPedidoQuedaEnCamino() {
        Pedido pedido = pedido(10, 2);
        Repartidor repartidor = new Repartidor(1, "Carlos Gil", "611222333", Transporte.MOTO);
        pedido.setRepartidor(repartidor);
        servicio.registrarCaja(pedido, pizza);
        servicio.registrarCaja(pedido, pizza);

        Caja[] entregadas = servicio.entregarPedido(pedido, 0);

        assertEquals(2, entregadas.length);
        assertEquals(EstadoPedido.EN_CAMINO, pedido.getEstado());
        assertEquals(0, servicio.cajasEnMesa().length);
        assertNotNull(pedido.getEntrega());
        for (Caja caja : entregadas) {
            assertEquals(EstadoCaja.DESPACHADA, caja.getEstado());
        }
    }

    @Test
    void noSePuedeEntregarUnPedidoQueNoEstaEnLaCima() {
        Pedido pedido51 = pedido(51, 1);
        Pedido pedido52 = pedido(52, 1);
        Repartidor repartidor = new Repartidor(1, "Carlos Gil", "611222333", Transporte.MOTO);
        pedido51.setRepartidor(repartidor);

        servicio.registrarCaja(pedido51, pizza);
        servicio.registrarCaja(pedido52, pizza);

        assertThrows(IllegalStateException.class, () -> servicio.entregarPedido(pedido51, 0));

        servicio.reorganizar(pedido51);
        Caja[] entregadas = servicio.entregarPedido(pedido51, 0);
        assertEquals(1, entregadas.length);
    }

    @Test
    void laMotoNoPuedeLlevarMasDeSeisCajas() {
        Pedido pedido = pedido(10, 7);
        Repartidor repartidor = new Repartidor(1, "Carlos Gil", "611222333", Transporte.MOTO);
        pedido.setRepartidor(repartidor);
        for (int i = 0; i < 7; i++) {
            servicio.registrarCaja(pedido, pizza);
        }

        assertThrows(IllegalStateException.class, () -> servicio.entregarPedido(pedido, 0));
    }

    @Test
    void aplicaDescuentoSiLaEntregaTardaMasDeSesentaMinutos() {
        Pedido pedido = pedido(10, 1);
        Repartidor repartidor = new Repartidor(1, "Carlos Gil", "611222333", Transporte.MOTO);
        pedido.setRepartidor(repartidor);
        servicio.registrarCaja(pedido, pizza);
        servicio.entregarPedido(pedido, 0);

        reloj.avanzarMinutos(61);
        servicio.registrarEntrega(pedido);

        assertEquals(EstadoPedido.ENTREGADO, pedido.getEstado());
        assertTrue(pedido.getEntrega().tieneDescuento());
        assertEquals(1.0, pedido.getDescuento(), 0.001);
        assertEquals(9.0, pedido.getImporteFinal(), 0.001);
    }

    @Test
    void noAplicaDescuentoSiLaEntregaTardaSesentaMinutosOMenos() {
        Pedido pedido = pedido(10, 1);
        Repartidor repartidor = new Repartidor(1, "Carlos Gil", "611222333", Transporte.MOTO);
        pedido.setRepartidor(repartidor);
        servicio.registrarCaja(pedido, pizza);
        servicio.entregarPedido(pedido, 0);

        reloj.avanzarMinutos(60);
        servicio.registrarEntrega(pedido);

        assertFalse(pedido.getEntrega().tieneDescuento());
        assertEquals(0.0, pedido.getDescuento(), 0.001);
    }

    @Test
    void noSePuedeEntregarUnPedidoConCajasFrias() {
        Pedido pedido = pedido(10, 1);
        Repartidor repartidor = new Repartidor(1, "Carlos Gil", "611222333", Transporte.MOTO);
        pedido.setRepartidor(repartidor);
        servicio.registrarCaja(pedido, pizza);
        reloj.avanzarMinutos(26);

        assertThrows(IllegalStateException.class, () -> servicio.entregarPedido(pedido, 0));
    }

    private Pedido pedido(int numero, int cantidad) {
        Pedido pedido = new Pedido(numero, cliente, reloj.ahora());
        pedido.agregarLinea(pizza, cantidad);
        return pedido;
    }

    @Test
    void losLimitesDeTiempoCuentanLosSegundos() {
        Pedido pedido = pedido(10, 1);
        pedido.setRepartidor(new Repartidor(1, "Carlos Gil", "611222333", Transporte.MOTO));
        Caja caja = servicio.registrarCaja(pedido, pizza);

        reloj.avanzarMinutos(15);
        assertFalse(servicio.esperaMasDe(caja, ServicioDespacho.MINUTOS_AVISO));
        reloj.avanzarSegundos(1);
        assertTrue(servicio.esperaMasDe(caja, ServicioDespacho.MINUTOS_AVISO));

        servicio.entregarPedido(pedido, 0);
        reloj.avanzarMinutos(60);
        reloj.avanzarSegundos(1);
        servicio.registrarEntrega(pedido);
        assertTrue(pedido.getEntrega().tieneDescuento());
    }

    @Test
    void laMotoCuentaLasCajasQueYaLleva() {
        Pedido pedido = pedido(10, 3);
        pedido.setRepartidor(new Repartidor(1, "Carlos Gil", "611222333", Transporte.MOTO));
        for (int i = 0; i < 3; i++) {
            servicio.registrarCaja(pedido, pizza);
        }

        assertThrows(IllegalStateException.class, () -> servicio.entregarPedido(pedido, 4));
        assertEquals(3, servicio.getTamanoMesa());
        assertEquals(3, servicio.entregarPedido(pedido, 3).length);
    }

    @Test
    void restaurarDevuelveLaMesaYElPedidoASuEstadoAnterior() {
        Pedido pedido51 = pedido(51, 1);
        Pedido pedido52 = pedido(52, 1);
        pedido52.setRepartidor(new Repartidor(1, "Carlos Gil", "611222333", Transporte.MOTO));
        servicio.registrarCaja(pedido51, pizza);
        servicio.registrarCaja(pedido52, pizza);
        Caja[] antes = servicio.cajasEnMesa();

        servicio.entregarPedido(pedido52, 0);
        servicio.restaurar(antes, pedido52, EstadoPedido.LISTO);

        assertArrayEquals(antes, servicio.cajasEnMesa());
        assertEquals(EstadoPedido.LISTO, pedido52.getEstado());
        assertEquals(EstadoCaja.EN_MESA, antes[1].getEstado());
        assertNull(pedido52.getEntrega());
    }

    @Test
    void reorganizarConLaMesaVaciaOConUnaSolaCaja() {
        Pedido pedido = pedido(10, 1);
        assertThrows(IllegalArgumentException.class, () -> servicio.reorganizar(pedido));

        Caja unica = servicio.registrarCaja(pedido, pizza);
        servicio.reorganizar(pedido);

        assertArrayEquals(new Caja[] { unica }, servicio.cajasEnMesa());
    }
}
