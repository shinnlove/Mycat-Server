
package io.mycat.memory.unsafe;

import java.io.IOException;

/** 从 UnsafeRowGrouper.insertValue 可以跟到这里的 next 调用。 */
public abstract class KVIterator<K, V> {

  public abstract boolean next() throws IOException;

  public abstract K getKey();

  public abstract V getValue();

  public abstract void close();
}
