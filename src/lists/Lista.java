package lists;

public class Lista<E> implements MetodosLista<E> {

    private Object[] items;
    private int size;
    private int capacity;

    public Lista() {
        this.size = 0;
        this.capacity = 10;
        this.items = new Object[capacity];
    }

    protected void Expand() {
        Object[] aux = new Object[capacity + 10];
        System.arraycopy(items, 0, aux, 0, size);
        capacity += 10;
        items = aux;
    }

    protected boolean isFull() {
        return capacity == size;
    }

    @Override
    public void add(E e) {
        if (isFull()) {
            Expand();
        }
        items[size++] = e;
    }

    @Override
    public void add(E e, int index) {
        if (index < 0 || index > size) {
            throw new IndexOutOfBoundsException("No se puede añadir en la posición " + index
                    + ": la lista tiene " + size + " elementos.");
        }
        if (isFull()) {
            Expand();
        }
        for (int i = size; i > index; i--) {
            items[i] = items[i - 1];
        }
        items[index] = e;
        size++;
    }

    @Override
    @SuppressWarnings("unchecked")
    public E remove(int index) {
        if (index >= 0 && index < size) {
            E aux = (E) items[index];
            for (int i = index; i < size - 1; i++) {
                items[i] = items[i + 1];
            }
            size--;
            items[size] = null;
            return aux;
        }
        return null;
    }

    @Override
    @SuppressWarnings("unchecked")
    public E get(int index) {
        if (index < 0 || index >= size) {
            throw new IndexOutOfBoundsException("No existe la posición " + index
                    + ": la lista tiene " + size + " elementos.");
        }
        return (E) items[index];
    }

    @Override
    public int size() {
        return size;
    }

    @Override
    public void clear() {
        capacity = 10;
        items = new Object[capacity];
        size = 0;
    }

    @Override
    public boolean isEmpty() {
        return size == 0;
    }

    public void addAll(Lista<E> otra) {
        for (int i = 0; i < otra.size(); i++) {
            add(otra.get(i));
        }
    }

    public int indexOf(E e) {
        for (int i = 0; i < size; i++) {
            if (e == null ? items[i] == null : e.equals(items[i])) {
                return i;
            }
        }
        return -1;
    }

    public boolean contains(E e) {
        return indexOf(e) >= 0;
    }

    public Object[] aArreglo() {
        Object[] copia = new Object[size];
        System.arraycopy(items, 0, copia, 0, size);
        return copia;
    }
}
