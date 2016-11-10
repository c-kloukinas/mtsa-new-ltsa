package MTSSynthesis.ar.dc.uba.util;

import java.util.*;
import java.util.concurrent.locks.ReentrantLock;

/**
 * Created by Ezequiel Castellano on 11/8/16.
 */
public class UniqueQueue<T> implements Queue<T> {

    private Set<T> queue;
    final ReentrantLock lock;

    public UniqueQueue() {
        queue = Collections.synchronizedSet(new LinkedHashSet<T>());
        lock = new ReentrantLock();
    }

    @Override
    public int size() {
        return queue.size();
    }

    @Override
    public boolean isEmpty() {
        return queue.isEmpty();
    }

    @Override
    public boolean contains(Object o) {
        return queue.contains(o);
    }

    @Override
    public Iterator<T> iterator() {
        return queue.iterator();
    }

    @Override
    public Object[] toArray() {
        return queue.toArray();
    }

    @Override
    public <T1> T1[] toArray(T1[] a) {
        return queue.toArray(a);
    }

    @Override
    public boolean add(T t) {
        return queue.add(t);
    }

    @Override
    public boolean remove(Object o) {
        return queue.remove(o);
    }

    @Override
    public boolean containsAll(Collection<?> c) {
        return queue.containsAll(c);
    }

    @Override
    public boolean addAll(Collection<? extends T> c) {
        return queue.addAll(c);
    }

    @Override
    public boolean removeAll(Collection<?> c) {
        return queue.removeAll(c);
    }

    @Override
    public boolean retainAll(Collection<?> c) {
        return queue.retainAll(c);
    }

    @Override
    public void clear() {
        queue.clear();
    }

    @Override
    public boolean offer(T t) {
        final ReentrantLock lock = this.lock;
        lock.lock();
        try {
            return queue.add(t);
        } finally {
            lock.unlock();
        }
    }

    @Override
    public T remove() {
        T next = this.poll();
        if (next == null)
            throw new NoSuchElementException();
        return next;
    }

    @Override
    public T poll() {
        final ReentrantLock lock = this.lock;
        lock.lock();
        try {
            if (queue.isEmpty())
                return null;
            Iterator<T> i = queue.iterator();
            T next = i.next();
            i.remove();
            return next;
        } finally {
            lock.unlock();
        }
    }

    @Override
    public T element() {
        T next = this.peek();
        if (next == null)
            throw new NoSuchElementException();
        return next;
    }

    @Override
    public T peek() {
        final ReentrantLock lock = this.lock;
        lock.lock();
        try {
            if (queue.isEmpty())
                return null;
            Iterator<T> i = queue.iterator();
            T next = i.next();
            return next;
        } finally {
            lock.unlock();
        }
    }
}
