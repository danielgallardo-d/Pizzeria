import java.time.LocalDateTime;

import models.Caja;
import models.Cliente;
import models.Pedido;
import models.Pizza;
import models.TamanoPizza;
import servicio.Reloj;
import servicio.ServicioDespacho;

public class TodasLasMesas {

    private static final int CAJAS = 10;

    public static void main(String[] args) {
        LocalDateTime hora = LocalDateTime.now();
        Pizza pizza = new Pizza(1, "Margarita", TamanoPizza.GRANDE, 9.5);
        Cliente cliente = new Cliente(1, "Ana Lopez", "600111222", "Calle Mayor 10");
        Pedido elegido = new Pedido(1, cliente, hora);
        Pedido ajeno = new Pedido(2, cliente, hora);

        int[] maximo = new int[CAJAS + 1];
        int mesas = 0;
        for (int reparto = 1; reparto < (1 << CAJAS); reparto++) {
            ServicioDespacho despacho = new ServicioDespacho(new Reloj());
            for (int i = 0; i < CAJAS; i++) {
                boolean esDelElegido = (reparto >> i & 1) == 1;
                despacho.cargarCaja(new Caja(i + 1, esDelElegido ? elegido : ajeno, pizza, hora));
            }
            int delPedido = Integer.bitCount(reparto);
            int movimientos = despacho.reorganizar(elegido).length;
            comprobar(despacho.cajasEnMesa(), elegido, CAJAS - delPedido);
            maximo[delPedido] = Math.max(maximo[delPedido], movimientos);
            mesas++;
        }

        System.out.println("Mesas comprobadas: " + mesas + ". Todas correctas.");
        for (int k = 1; k <= CAJAS; k++) {
            System.out.println(k + " cajas del pedido: " + maximo[k] + " movimientos como maximo");
        }
    }

    private static void comprobar(Caja[] mesa, Pedido elegido, int ajenas) {
        int anterior = 0;
        for (int i = 0; i < mesa.length; i++) {
            if (i == ajenas) {
                anterior = 0;
            }
            boolean esDelElegido = mesa[i].getPedido() == elegido;
            if (esDelElegido != (i >= ajenas) || mesa[i].getCodigo() < anterior) {
                throw new IllegalStateException("Mesa mal reorganizada.");
            }
            anterior = mesa[i].getCodigo();
        }
    }
}
