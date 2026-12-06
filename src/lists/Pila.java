package lists;

public class Pila<T> implements MetodosPila<T> {

    private Nodo<T> cima;
    private int tamano;
    private final int capacidad;

    public Pila(int capacidad) {
        if (capacidad <= 0) {
            throw new IllegalArgumentException("La capacidad de la pila debe ser mayor que cero.");
        }
        this.capacidad = capacidad;
        this.cima = null;
        this.tamano = 0;
    }

    @Override
    public void push(T item) {
        if (item == null) {
            throw new IllegalArgumentException("No se puede apilar un elemento nulo.");
        }
        if (isFull()) {
            throw new IllegalStateException("La pila está llena (capacidad " + capacidad + ").");
        }
        Nodo<T> nuevo = new Nodo<>(item);
        nuevo.setNext(cima);
        cima = nuevo;
        tamano++;
    }

    @Override
    public T pop() {
        if (isEmpty()) {
            throw new IllegalStateException("No se puede desapilar: la pila está vacía.");
        }
        T item = cima.getInfo();
        cima = cima.getNext();
        tamano--;
        return item;
    }

    @Override
    public T peek() {
        if (isEmpty()) {
            throw new IllegalStateException("No se puede consultar la cima: la pila está vacía.");
        }
        return cima.getInfo();
    }

    @Override
    public boolean isEmpty() {
        return tamano == 0;
    }

    @Override
    public boolean isFull() {
        return tamano == capacidad;
    }

    @Override
    public int size() {
        return tamano;
    }

    @Override
    public int getCapacidad() {
        return capacidad;
    }

    public void moverCimaA(Pila<T> destino) {
        if (destino == null) {
            throw new IllegalArgumentException("La pila destino no puede ser nula.");
        }
        if (isEmpty()) {
            throw new IllegalStateException("La pila de origen está vacía.");
        }
        if (destino.isFull()) {
            throw new IllegalStateException("La pila destino está llena.");
        }
        destino.push(pop());
    }

    public Object[] aArreglo() {
        Object[] datos = new Object[tamano];
        Nodo<T> actual = cima;
        for (int i = tamano - 1; i >= 0; i--) {
            datos[i] = actual.getInfo();
            actual = actual.getNext();
        }
        return datos;
    }
}
