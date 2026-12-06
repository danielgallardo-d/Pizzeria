package lists;

public interface MetodosPila<T> {

    void push(T item);

    T pop();

    T peek();

    boolean isEmpty();

    boolean isFull();

    int size();

    int getCapacidad();
}
