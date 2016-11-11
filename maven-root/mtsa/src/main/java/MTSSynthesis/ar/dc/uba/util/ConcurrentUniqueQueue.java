package MTSSynthesis.ar.dc.uba.util;

import java.util.*;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.locks.ReentrantLock;


/**
 * Created by Ezequiel Castellano on 11/8/16.
 */
public class ConcurrentUniqueQueue<T> implements Queue<T> {

    private Set<T> internalSet;
    private ConcurrentLinkedQueue<T> internalQueue;

    /**
     * Main lock guarding all access
     */
    final ReentrantLock lock;

    public ConcurrentUniqueQueue() {
        internalSet = new HashSet<T>();
        internalQueue = new ConcurrentLinkedQueue<T>();
        lock = new ReentrantLock(true); //fair condition for producer consumer scheme
    }

    @Override
    public int size() {
        return internalSet.size();
    }

    @Override
    public boolean isEmpty() {
        return internalSet.isEmpty();
    }

    @Override
    public boolean contains(Object o) {
        return internalSet.contains(o);
    }

    @Override
    public Iterator<T> iterator() {
        throw new NoSuchMethodError("This method is not implemented");
    }

    @Override
    public Object[] toArray() {
        return internalQueue.toArray();
    }

    @Override
    public <T1> T1[] toArray(T1[] a) {
        return (T1[]) internalQueue.toArray(a);
    }

    @Override
    public boolean add(T t) {
        final ReentrantLock lock = this.lock;
        lock.lock();
        try {
            return internalSet.add(t) ? internalQueue.add(t) : false;
        } finally {
            lock.unlock();
        }
    }

    @Override
    public boolean remove(Object o) {
        final ReentrantLock lock = this.lock;
        lock.lock();
        try {
            return internalSet.remove(o) ? internalQueue.remove(o) : false;
        } finally {
            lock.unlock();
        }
    }

    @Override
    public boolean containsAll(Collection<?> c) {
        return internalSet.containsAll(c);
    }

    @Override
    public boolean addAll(Collection<? extends T> c) {
        throw new NoSuchMethodError("This method is not implemented");
    }

    @Override
    public boolean removeAll(Collection<?> c) {
        throw new NoSuchMethodError("This method is not implemented");
    }

    @Override
    public boolean retainAll(Collection<?> c) {
        throw new NoSuchMethodError("This method is not implemented");
    }

    @Override
    public void clear() {
        final ReentrantLock lock = this.lock;
        lock.lock();
        try {
            internalQueue.clear();
            internalSet.clear();
        } finally {
            lock.unlock();
        }
    }

    @Override
    public boolean offer(T t) {
        return this.add(t);
    }

    @Override
    public T remove() {
        final ReentrantLock lock = this.lock;
        lock.lock();
        try {
            T next = this.poll();
            if (next == null)
                throw new NoSuchElementException();
            return next;
        } finally {
            lock.unlock();
        }
    }


    @Override
    public T poll() {
        final ReentrantLock lock = this.lock;
        lock.lock();
        try {
            T o = internalQueue.poll();
            if (o != null)
                internalSet.remove(o);
            return o;
        } finally {
            lock.unlock();
        }
    }

    @Override
    public T element() {
        final ReentrantLock lock = this.lock;
        lock.lock();
        try {
            T next = this.peek();
            if (next == null)
                throw new NoSuchElementException();
            return next;
        } finally {
            lock.unlock();
        }
    }

    @Override
    public T peek() {
        return internalQueue.peek();
    }
}