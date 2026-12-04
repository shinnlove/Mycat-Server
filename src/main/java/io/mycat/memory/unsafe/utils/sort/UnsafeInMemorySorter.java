/*
 * Licensed to the Apache Software Foundation (ASF) under one or more
 * contributor license agreements.  See the NOTICE file distributed with
 * this work for additional information regarding copyright ownership.
 * The ASF licenses this file to You under the Apache License, Version 2.0
 * (the "License"); you may not use this file except in compliance with
 * the License.  You may obtain a copy of the License at
 *
 *    http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package io.mycat.memory.unsafe.utils.sort;





import io.mycat.memory.unsafe.Platform;
import io.mycat.memory.unsafe.array.LongArray;
import io.mycat.memory.unsafe.memory.mm.DataNodeMemoryManager;
import io.mycat.memory.unsafe.memory.mm.MemoryConsumer;

import javax.annotation.Nullable;
import java.util.Comparator;

/**
 * 从 UnsafeExternalSorter.spill 可以跟到这里的 free 调用。
 * Sorts records using an AlphaSort-style key-prefix sort. This sort stores pointers to records
 * alongside a user-defined prefix of the record's sorting key. When the underlying sort algorithm
 * compares records, it will first compare the stored key prefixes; if the prefixes are not equal,
 * then we do not need to traverse the record pointers to compare the actual records. Avoiding these
 * random memory accesses improves cache hit rates.
 */
public final class UnsafeInMemorySorter {

  private static final class SortComparator implements Comparator<RecordPointerAndKeyPrefix> {

    private final RecordComparator recordComparator;
    private final PrefixComparator prefixComparator;
    private final DataNodeMemoryManager memoryManager;

    SortComparator(
        RecordComparator recordComparator,
        PrefixComparator prefixComparator,
        DataNodeMemoryManager memoryManager) {
      this.recordComparator = recordComparator;
      this.prefixComparator = prefixComparator;
      this.memoryManager = memoryManager;
    }

    /** 后续调用可在 RecordComparator.compare 中继续追踪。 */
    @Override
    public int compare(RecordPointerAndKeyPrefix r1, RecordPointerAndKeyPrefix r2) {

      final int prefixComparisonResult = prefixComparator.compare(r1.keyPrefix, r2.keyPrefix);

      if (prefixComparisonResult == 0) {
        final Object baseObject1 = memoryManager.getPage(r1.recordPointer);
        final long baseOffset1 = memoryManager.getOffsetInPage(r1.recordPointer) + 4; // skip length
        final Object baseObject2 = memoryManager.getPage(r2.recordPointer);
        final long baseOffset2 = memoryManager.getOffsetInPage(r2.recordPointer) + 4; // skip length
        return recordComparator.compare(baseObject1, baseOffset1, baseObject2, baseOffset2);
      } else {
        return prefixComparisonResult;
      }
    }
  }

  private final MemoryConsumer consumer;
  private final DataNodeMemoryManager memoryManager;
  @Nullable
  private final Sorter<RecordPointerAndKeyPrefix,LongArray> sorter;
  @Nullable
  private final Comparator<RecordPointerAndKeyPrefix> sortComparator;

  /**
   * If non-null, specifies the radix sort parameters and that radix sort will be used.
   */
  @Nullable
  private final PrefixComparators.RadixSortSupport radixSortSupport;

  /**
   * Set to 2x for radix sort to reserve extra memory for sorting, otherwise 1x.
   */
  private final int memoryAllocationFactor;

  /**
   * Within this buffer, position {@code 2 * i} holds a pointer pointer to the record at
   * index {@code i}, while position {@code 2 * i + 1} in the array holds an 8-byte key prefix.
   */
  private LongArray array;

  /**
   * The position in the sort buffer where new records can be inserted.
   */
  private int pos = 0;

  private long initialSize;

  private long totalSortTimeNanos = 0L;
  private  boolean enableSort = true;

  /** 后续调用可在 MemoryConsumer.allocateLongArray 中继续追踪。 */
  public UnsafeInMemorySorter(
    final MemoryConsumer consumer,
    final DataNodeMemoryManager memoryManager,
    final RecordComparator recordComparator,
    final PrefixComparator prefixComparator,
    long initialSize,
    boolean canUseRadixSort,boolean enableSort) {
    this(consumer, memoryManager, recordComparator, prefixComparator,
      consumer.allocateLongArray(initialSize * 2), canUseRadixSort,enableSort);
  }

  /**
   * 构造时保留 consumer、memoryManager、radixSortSupport、sorter、sortComparator，这些值随同一实例传给后续操作。
   */
  public UnsafeInMemorySorter(
      final MemoryConsumer consumer,
      final DataNodeMemoryManager memoryManager,
      final RecordComparator recordComparator,
      final PrefixComparator prefixComparator,
      LongArray array,
      boolean canUseRadixSort,
      boolean enableSort) {

    this.consumer = consumer;

    this.memoryManager = memoryManager;

    this.initialSize = array.size();

    if (recordComparator != null) {
      this.sorter = new Sorter<RecordPointerAndKeyPrefix,LongArray>(UnsafeSortDataFormat.INSTANCE);

      this.sortComparator = new SortComparator(recordComparator, prefixComparator, memoryManager);

      if (canUseRadixSort && prefixComparator instanceof PrefixComparators.RadixSortSupport) {
        this.radixSortSupport = (PrefixComparators.RadixSortSupport)prefixComparator;
      } else {
        this.radixSortSupport = null;
      }
    } else {
      this.sorter = null;
      this.sortComparator = null;
      this.radixSortSupport = null;
    }
    this.enableSort = enableSort;
    this.memoryAllocationFactor = this.radixSortSupport != null ? 2 : 1;
    this.array = array;
  }

  /**
   * Free the memory used by pointer array.
   */
  public void free() {
    if (consumer != null) {
      consumer.freeLongArray(array);
      array = null;
    }
  }

  public void reset() {
    if (consumer != null) {
      consumer.freeLongArray(array);
      this.array = consumer.allocateLongArray(initialSize);
    }
    pos = 0;
  }

  /**
   * @return the number of records that have been inserted into this sorter.
   */
  public int numRecords() {
    return pos / 2;
  }

  /**
   * 在 UnsafeExternalSorter.spill 中读取 totalSortTimeNanos，可从该调用定位这一状态的使用时机。
   * @return the total amount of time spent sorting data (in-memory only).
   */
  public long getSortTimeNanos() {
    return totalSortTimeNanos;
  }

  public long getMemoryUsage() {
    return array.size() * 8;
  }

  /** 判断条件为 {@code pos + 1 < (array.size() / memoryAllocationFactor)}。 */
  public boolean hasSpaceForAnotherRecord() {
    return pos + 1 < (array.size() / memoryAllocationFactor);
  }

  /**
   * 直接在源和目标内存区域之间搬运字节。
   * 长度与偏移决定本次读写的边界。
   * 对应调用见 UnsafeExternalSorter.growPointerArrayIfNecessary。
   */
  public void expandPointerArray(LongArray newArray) {
    if (newArray.size() < array.size()) {
      throw new OutOfMemoryError("Not enough memory to grow pointer array");
    }
    Platform.copyMemory(
      array.getBaseObject(),
      array.getBaseOffset(),
      newArray.getBaseObject(),
      newArray.getBaseOffset(),
      array.size() * (8 / memoryAllocationFactor));
    consumer.freeLongArray(array);
    array = newArray;
  }

  /**
   * {@code !hasSpaceForAnotherRecord()} 成立时抛出 IllegalStateException，调用方从异常路径取得结果。
   * Inserts a record to be sorted. Assumes that the record pointer points to a record length
   * stored as a 4-byte integer, followed by the record's bytes.
   *
   * @param recordPointer pointer to a record in a data page, encoded by {@link DataNodeMemoryManager}.
   * @param keyPrefix a user-defined key prefix
   */
  public void insertRecord(long recordPointer, long keyPrefix) {
    if (!hasSpaceForAnotherRecord()) {
      throw new IllegalStateException("There is no space for new record");
    }
      /**
       * 先插入recordPointer，然后插入keyPrefix值
       * */
    array.set(pos, recordPointer);
    pos++;
    array.set(pos, keyPrefix);
    pos++;
  }

  public final class SortedIterator extends UnsafeSorterIterator implements Cloneable {

    private final int numRecords;
    private int position;
    private int offset;
    private Object baseObject;
    private long baseOffset;
    private long keyPrefix;
    private int recordLength;

    private SortedIterator(int numRecords, int offset) {
      this.numRecords = numRecords;
      this.position = 0;
      this.offset = offset;
    }

    /** 在 UnsafeExternalSorter.spill 中可查到这里的实参和返回后的处理。 */
    public SortedIterator clone() {
      SortedIterator iter = new SortedIterator(numRecords, offset);
      iter.position = position;
      iter.baseObject = baseObject;
      iter.baseOffset = baseOffset;
      iter.keyPrefix = keyPrefix;
      iter.recordLength = recordLength;
      return iter;
    }

    /**
     * 在 UnsafeExternalSorter.SpillableIterator 中读取 numRecords，可从该调用定位这一状态的使用时机。
     */
    @Override
    public int getNumRecords() {
      return numRecords;
    }

    /** 判断条件为 {@code position / 2 < numRecords}。 */
    @Override
    public boolean hasNext() {
      return position / 2 < numRecords;
    }

    /**
     * 更新迭代器相关指针信息，和当前记录内容的大小
     */
    @Override
    public void loadNext() {
      // This pointer points to a 4-byte record length, followed by the record's bytes
      final long recordPointer = array.get(offset + position);
      baseObject = memoryManager.getPage(recordPointer);
      baseOffset = memoryManager.getOffsetInPage(recordPointer) + 4;  // Skip over record length
      recordLength = Platform.getInt(baseObject, baseOffset - 4);
      keyPrefix = array.get(offset + position + 1);
      position += 2;
    }

    /** 在 UnsafeExternalSorter.spill 中读取 baseObject，可从该调用定位这一状态的使用时机。 */
    @Override
    public Object getBaseObject() { return baseObject; }

    /** 在 UnsafeExternalSorter.spill 中读取 baseOffset，可从该调用定位这一状态的使用时机。 */
    @Override
    public long getBaseOffset() { return baseOffset; }

    /** 在 UnsafeExternalSorter.spill 中读取 recordLength，可从该调用定位这一状态的使用时机。 */
    @Override
    public int getRecordLength() { return recordLength; }

    /** 在 UnsafeExternalSorter.spill 中读取 keyPrefix，可从该调用定位这一状态的使用时机。 */
    @Override
    public long getKeyPrefix() { return keyPrefix; }
  }

  /**
   * 把本次操作得到的数据封装为新的 SortedIterator 返回给调用方。
   * Return an iterator over record pointers in sorted order. For efficiency, all calls to
   * {@code next()} will return the same mutable object.
   */
  public SortedIterator getSortedIterator() {
    int offset = 0;
    long start = System.nanoTime();
    if (sorter != null && enableSort) {
      if (this.radixSortSupport != null) {
        // TODO(ekl) we should handle NULL values before radix sort for efficiency, since they
        // force a full-width sort (and we cannot radix-sort nullable long fields at all).
        offset = RadixSort.sortKeyPrefixArray(array, pos / 2, 0, 7, radixSortSupport.sortDescending(),radixSortSupport.sortSigned());
      } else {
        sorter.sort(array,0,pos / 2,sortComparator);
      }
    }
    totalSortTimeNanos += System.nanoTime() - start;
    return new SortedIterator(pos / 2, offset);
  }

  /**
   * 每次调用都构造新的 SortedIterator，返回对象的生命周期由接收方管理。
   * Return an iterator over record pointers int not sorted order. For efficiency, all calls to
   * {@code next()} will return the same mutable object.
   */
  public SortedIterator getIterator() {
    return new SortedIterator(pos / 2,0);
  }

}
