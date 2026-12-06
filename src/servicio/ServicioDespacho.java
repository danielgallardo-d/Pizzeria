package servicio;

import java.time.Duration;
import java.time.LocalDateTime;

import lists.Lista;
import lists.Pila;
import models.Caja;
import models.EstadoCaja;
import models.EstadoPedido;
import models.LineaPedido;
import models.Pedido;
import models.Pizza;
import servicio.Movimiento.Lugar;

public class ServicioDespacho {

    public static final int CAPACIDAD_MESA = 10;
    public static final int MINUTOS_AVISO = 15;
    public static final int MINUTOS_FRIO = 25;

    private final Pila<Caja> mesa;
    private final Pila<Caja> auxiliar;
    private final Reloj reloj;
    private int siguienteCodigoCaja;

    public ServicioDespacho(Reloj reloj) {
        if (reloj == null) {
            throw new IllegalArgumentException("El reloj no puede ser nulo.");
        }
        this.reloj = reloj;
        this.mesa = new Pila<>(CAPACIDAD_MESA);
        this.auxiliar = new Pila<>(CAPACIDAD_MESA);
        this.siguienteCodigoCaja = 1;
    }

    public int getSiguienteCodigoCaja() {
        return siguienteCodigoCaja;
    }

    public void setSiguienteCodigoCaja(int siguienteCodigoCaja) {
        if (siguienteCodigoCaja <= 0) {
            throw new IllegalArgumentException("El siguiente código de caja debe ser mayor que cero.");
        }
        this.siguienteCodigoCaja = siguienteCodigoCaja;
    }

    public int getCapacidadMesa() {
        return mesa.getCapacidad();
    }

    public int getTamanoMesa() {
        return mesa.size();
    }

    public int getHuecosMesa() {
        return mesa.getCapacidad() - mesa.size();
    }

    public long minutosEspera(Caja caja) {
        return caja.getMinutosEspera(reloj.ahora());
    }

    public boolean esperaMasDe(Caja caja, int minutos) {
        return caja.esperaMasDe(minutos, reloj.ahora());
    }

    public Caja registrarCaja(Pedido pedido, Pizza pizza) {
        if (pedido == null) {
            throw new IllegalArgumentException("Debe seleccionar un pedido.");
        }
        if (pizza == null) {
            throw new IllegalArgumentException("Debe seleccionar una pizza.");
        }
        if (pedido.getEstado() != EstadoPedido.PREPARACION) {
            throw new IllegalStateException("Solo se pueden añadir cajas de pedidos en preparación.");
        }
        if (cajasPendientes(pedido, pizza) <= 0) {
            throw new IllegalStateException("Ya están terminadas todas las pizzas de ese tipo para el pedido.");
        }
        if (mesa.isFull()) {
            throw new IllegalStateException("La mesa está llena: solo caben " + CAPACIDAD_MESA + " cajas.");
        }

        Caja caja = new Caja(siguienteCodigoCaja, pedido, pizza, reloj.ahora());
        mesa.push(caja);
        siguienteCodigoCaja++;

        if (pedidoListo(pedido)) {
            pedido.marcarListo();
        }
        return caja;
    }

    public void cargarCaja(Caja caja) {
        if (caja == null) {
            throw new IllegalArgumentException("La caja no puede ser nula.");
        }
        if (caja.getEstado() != EstadoCaja.EN_MESA) {
            return;
        }
        mesa.push(caja);
        if (caja.getCodigo() >= siguienteCodigoCaja) {
            siguienteCodigoCaja = caja.getCodigo() + 1;
        }
    }

    public int cajasPendientes(Pedido pedido, Pizza pizza) {
        if (pedido == null || pizza == null) {
            return 0;
        }
        int pedidas = 0;
        for (LineaPedido linea : pedido.getLineas()) {
            if (linea.getPizza().equals(pizza)) {
                pedidas += linea.getCantidad();
            }
        }
        int enMesa = 0;
        for (Caja caja : cajasEnMesa()) {
            if (caja.getPedido().equals(pedido) && caja.getPizza().equals(pizza)) {
                enMesa++;
            }
        }
        return Math.max(0, pedidas - enMesa);
    }

    public boolean pedidoListo(Pedido pedido) {
        if (pedido == null || pedido.getLineas().length == 0) {
            return false;
        }
        for (LineaPedido linea : pedido.getLineas()) {
            if (cajasPendientes(pedido, linea.getPizza()) > 0) {
                return false;
            }
        }
        return true;
    }

    public Caja[] cajasEnMesa() {
        Object[] datos = mesa.aArreglo();
        Caja[] cajas = new Caja[datos.length];
        for (int i = 0; i < datos.length; i++) {
            cajas[i] = (Caja) datos[i];
        }
        return cajas;
    }

    public Caja[] cajasEnAuxiliar() {
        Object[] datos = auxiliar.aArreglo();
        Caja[] cajas = new Caja[datos.length];
        for (int i = 0; i < datos.length; i++) {
            cajas[i] = (Caja) datos[i];
        }
        return cajas;
    }

    public Caja[] cajasConEsperaMayor(int minutos) {
        LocalDateTime ahora = reloj.ahora();
        Caja[] todas = cajasEnMesa();
        int total = 0;
        for (Caja caja : todas) {
            if (caja.esperaMasDe(minutos, ahora)) {
                total++;
            }
        }
        Caja[] resultado = new Caja[total];
        int indice = 0;
        for (Caja caja : todas) {
            if (caja.esperaMasDe(minutos, ahora)) {
                resultado[indice] = caja;
                indice++;
            }
        }
        return resultado;
    }

    public Caja[] cajasFrias() {
        return cajasConEsperaMayor(MINUTOS_FRIO);
    }

    public double promedioEsperaMinutos() {
        Caja[] cajas = cajasEnMesa();
        if (cajas.length == 0) {
            return 0;
        }
        LocalDateTime ahora = reloj.ahora();
        long segundos = 0;
        for (Caja caja : cajas) {
            segundos += Math.max(0, Duration.between(caja.getHoraColocada(), ahora).toSeconds());
        }
        return segundos / 60.0 / cajas.length;
    }

    public Pedido[] pedidosEnMesa() {
        Caja[] cajas = cajasEnMesa();
        Pedido[] resultado = new Pedido[cajas.length];
        int total = 0;
        for (Caja caja : cajas) {
            boolean existe = false;
            for (int i = 0; i < total; i++) {
                if (resultado[i].equals(caja.getPedido())) {
                    existe = true;
                    break;
                }
            }
            if (!existe) {
                resultado[total] = caja.getPedido();
                total++;
            }
        }
        Pedido[] definitivo = new Pedido[total];
        System.arraycopy(resultado, 0, definitivo, 0, total);
        return definitivo;
    }

    public Movimiento[] reorganizar(Pedido pedido) {
        if (pedido == null) {
            throw new IllegalArgumentException("Debe seleccionar un pedido.");
        }
        if (!auxiliar.isEmpty()) {
            throw new IllegalStateException("La pila auxiliar debe estar vacía antes de reorganizar.");
        }

        Object[] datos = mesa.aArreglo();
        int totalObjetivos = 0;
        for (Object dato : datos) {
            if (((Caja) dato).getPedido().equals(pedido)) {
                totalObjetivos++;
            }
        }
        if (totalObjetivos == 0) {
            throw new IllegalArgumentException("El pedido seleccionado no tiene cajas en la mesa.");
        }

        Caja[] objetivos = new Caja[totalObjetivos];
        int indice = 0;
        for (Object dato : datos) {
            Caja caja = (Caja) dato;
            if (caja.getPedido().equals(pedido)) {
                objetivos[indice] = caja;
                indice++;
            }
        }

        Lista<Movimiento> movimientos = new Lista<>();
        for (Caja objetivo : objetivos) {
            while (!mesa.peek().equals(objetivo)) {
                Caja caja = mesa.pop();
                auxiliar.push(caja);
                movimientos.add(new Movimiento(caja, Lugar.MESA, Lugar.AUXILIAR));
            }

            Caja objetivoEnMano = mesa.pop();
            movimientos.add(new Movimiento(objetivoEnMano, Lugar.MESA, Lugar.MANO));

            while (!auxiliar.isEmpty()) {
                Caja caja = auxiliar.pop();
                mesa.push(caja);
                movimientos.add(new Movimiento(caja, Lugar.AUXILIAR, Lugar.MESA));
            }

            mesa.push(objetivoEnMano);
            movimientos.add(new Movimiento(objetivoEnMano, Lugar.MANO, Lugar.MESA));
        }

        return aArreglo(movimientos);
    }

    public Movimiento[] retirarCajaFria(Caja caja) {
        if (caja == null) {
            throw new IllegalArgumentException("Debe seleccionar una caja.");
        }
        if (caja.getEstado() != EstadoCaja.EN_MESA) {
            throw new IllegalStateException("La caja seleccionada no está en la mesa.");
        }
        if (!esperaMasDe(caja, MINUTOS_FRIO)) {
            throw new IllegalStateException("La caja todavía no lleva más de " + MINUTOS_FRIO + " minutos.");
        }
        if (!contiene(mesa, caja)) {
            throw new IllegalStateException("La caja seleccionada no está en la mesa.");
        }
        if (!auxiliar.isEmpty()) {
            throw new IllegalStateException("La pila auxiliar debe estar vacía antes de retirar la caja.");
        }

        Lista<Movimiento> movimientos = new Lista<>();
        while (!mesa.peek().equals(caja)) {
            Caja arriba = mesa.pop();
            auxiliar.push(arriba);
            movimientos.add(new Movimiento(arriba, Lugar.MESA, Lugar.AUXILIAR));
        }

        Caja fria = mesa.pop();
        fria.setEstado(EstadoCaja.FRIA);
        movimientos.add(new Movimiento(fria, Lugar.MESA, Lugar.FUERA));

        while (!auxiliar.isEmpty()) {
            Caja arriba = auxiliar.pop();
            mesa.push(arriba);
            movimientos.add(new Movimiento(arriba, Lugar.AUXILIAR, Lugar.MESA));
        }

        Pedido pedido = fria.getPedido();
        if (pedido.getEstado() == EstadoPedido.LISTO) {
            pedido.setEstado(EstadoPedido.PREPARACION);
        }
        return aArreglo(movimientos);
    }

    public Caja[] entregarPedido(Pedido pedido, int cajasEnCamino) {
        if (pedido == null) {
            throw new IllegalArgumentException("Debe seleccionar un pedido.");
        }
        if (pedido.getEstado() != EstadoPedido.LISTO) {
            throw new IllegalStateException("El pedido no está listo: faltan cajas en la mesa.");
        }
        if (pedido.getRepartidor() == null) {
            throw new IllegalStateException("Debe asignar un repartidor al pedido.");
        }

        int total = pedido.getTotalPizzas();
        if (total <= 0) {
            throw new IllegalStateException("El pedido no tiene pizzas.");
        }

        Caja[] enMesa = cajasEnMesa();
        int delPedido = 0;
        for (Caja caja : enMesa) {
            if (caja.getPedido().equals(pedido)) {
                delPedido++;
            }
        }
        if (delPedido != total) {
            throw new IllegalStateException("Faltan cajas del pedido en la mesa.");
        }

        for (int i = enMesa.length - total; i < enMesa.length; i++) {
            if (!enMesa[i].getPedido().equals(pedido)) {
                throw new IllegalStateException(
                        "Las cajas del pedido no están juntas en la cima. Reorganice el pedido primero.");
            }
        }

        LocalDateTime ahora = reloj.ahora();
        for (Caja caja : enMesa) {
            if (caja.getPedido().equals(pedido) && caja.esperaMasDe(MINUTOS_FRIO, ahora)) {
                throw new IllegalStateException("El pedido tiene cajas frías. Retírelas y rehaga esas pizzas.");
            }
        }

        pedido.getRepartidor().comprobarCarga(cajasEnCamino + total);

        Caja[] entregadas = new Caja[total];
        for (int i = total - 1; i >= 0; i--) {
            Caja caja = mesa.pop();
            caja.setEstado(EstadoCaja.DESPACHADA);
            entregadas[i] = caja;
        }

        pedido.marcarEnCamino(ahora);
        return entregadas;
    }

    public void registrarEntrega(Pedido pedido) {
        if (pedido == null) {
            throw new IllegalArgumentException("Debe seleccionar un pedido.");
        }
        pedido.marcarEntregado(reloj.ahora());
    }

    public void restaurar(Caja[] cajas, Pedido pedido, EstadoPedido estado) {
        while (!mesa.isEmpty()) {
            mesa.pop();
        }
        for (Caja caja : cajas) {
            caja.setEstado(EstadoCaja.EN_MESA);
            mesa.push(caja);
        }
        pedido.volverA(estado);
    }

    private Movimiento[] aArreglo(Lista<Movimiento> movimientos) {
        Object[] datos = movimientos.aArreglo();
        Movimiento[] resultado = new Movimiento[datos.length];
        for (int i = 0; i < datos.length; i++) {
            resultado[i] = (Movimiento) datos[i];
        }
        return resultado;
    }

    private boolean contiene(Pila<Caja> pila, Caja buscada) {
        Object[] datos = pila.aArreglo();
        for (Object dato : datos) {
            if (dato.equals(buscada)) {
                return true;
            }
        }
        return false;
    }
}
