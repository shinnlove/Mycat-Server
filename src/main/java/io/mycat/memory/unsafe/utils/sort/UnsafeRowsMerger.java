package io.mycat.memory.unsafe.utils.sort;

import java.io.IOException;
import java.util.Comparator;
import java.util.PriorityQueue;

/**
 * 从 UnsafeExternalRowSorter.mergerSort 可以跟到这里的 getSortedIterator 调用。
 * Created by zagnix on 2016/6/25.
 */
public final class UnsafeRowsMerger {
    private int numRecords = 0;
    private final PriorityQueue<UnsafeSorterIterator> priorityQueue;

    /** 在 UnsafeExternalRowSorter.mergerSort 中可查到这里的实参和返回后的处理。 */
    UnsafeRowsMerger(
            final RecordComparator recordComparator,
            final PrefixComparator prefixComparator,
            final int numSpills) {

        final Comparator<UnsafeSorterIterator> comparator = new Comparator<UnsafeSorterIterator>() {
            /** 后续调用可在 RecordComparator.compare 中继续追踪。 */
            @Override
            public int compare(UnsafeSorterIterator left, UnsafeSorterIterator right) {
                final int prefixComparisonResult = prefixComparator.compare(left.getKeyPrefix(), right.getKeyPrefix());
                if (prefixComparisonResult == 0) {
                    return recordComparator.compare(
                            left.getBaseObject(), left.getBaseOffset(),
                            right.getBaseObject(), right.getBaseOffset());
                } else {
                    return prefixComparisonResult;
                }
            }
        };

        /**
         * 使用优先级队列实现多个Spill File 合并排序,并且支持已经排序内存记录
         * 重新写入一个排序文件中。
         */
        priorityQueue = new PriorityQueue<UnsafeSorterIterator>(numSpills,comparator);
    }

    /**
     * 调用现场见 UnsafeExternalRowSorter.mergerSort，可从那里追踪本次操作所处的流程。
     * Add an UnsafeSorterIterator to this merger
     *
     */
    public void addSpillIfNotEmpty(UnsafeSorterIterator iterator) throws IOException {
        /**
         * 添加迭代器到priorityQueue中
         */
        if (iterator.hasNext()) {
            iterator.loadNext();
            priorityQueue.add(iterator);
            numRecords += iterator.getNumRecords();
        }
    }

    public int getNumRecords() {
        return numRecords;
    }

    /** 从各有序输入的当前位置选择下一行，消费后推进相应输入，使对外迭代结果保持全局顺序。 */
    public UnsafeSorterIterator getSortedIterator() throws IOException {
        return new UnsafeSorterIterator() {
            private UnsafeSorterIterator spillReader;

            @Override
            public int getNumRecords() {
                return numRecords;
            }

            /**
             * 判断条件为 {@code !priorityQueue.isEmpty() || (spillReader != null && spillReader.hasNext())}。
             */
            @Override
            public boolean hasNext() {
                return !priorityQueue.isEmpty() || (spillReader != null && spillReader.hasNext());
            }

            @Override
            public void loadNext() throws IOException {
                if (spillReader != null) {
                    if (spillReader.hasNext()) {
                        spillReader.loadNext();
                        priorityQueue.add(spillReader);
                    }
                }
                spillReader = priorityQueue.remove();
            }

            @Override
            public Object getBaseObject() { return spillReader.getBaseObject(); }

            @Override
            public long getBaseOffset() { return spillReader.getBaseOffset(); }

            @Override
            public int getRecordLength() { return spillReader.getRecordLength(); }

            @Override
            public long getKeyPrefix() { return spillReader.getKeyPrefix(); }
        };
    }
}
