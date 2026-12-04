package io.mycat.sqlengine.mpp.tmp;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Random;
import java.util.Set;

/**
 * 
 * @author coderczp-2014-12-8
 */
public class IntMinHeap {

    private int i;
    private int[] data;

    public IntMinHeap(int[] data) {
        this.data = data;
    }

    /** 后续调用可在 IntMinHeap.heapify 中继续追踪。 */
    public void buildMinHeap() {
        int len = data.length;
        for (int i = len / 2 - 1; i >= 0; i--) {
            heapify(i);
        }
    }

    /** {@code i == max} 成立时提前结束本次操作，后面的处理只在此条件未命中时执行。 */
    private void heapify(int i) {
        int l = left(i);
        int r = right(i);
        int max = i;
        int len = data.length;
        if (l < len && data[l] < data[i]) {
            max = l;
        }
        if (r < len && data[r] < data[max]) {
            max = r;
        }
        if (i == max) {
            return;
        }
        swap(i, max);
        heapify(max);
    }

    /** 计算结果由 {@code (i + 1) << 1} 确定。 */
    private int right(int i) {
        return (i + 1) << 1;
    }

    /** 计算结果由 {@code ((i + 1) << 1) - 1} 确定。 */
    private int left(int i) {
        return ((i + 1) << 1) - 1;
    }

    private void swap(int i, int j) {
        int tmp = data[i];
        data[i] = data[j];
        data[j] = tmp;
    }

    /** 计算结果由 {@code data[0]} 确定。 */
    public int getRoot() {
        return data[0];
    }

    public void setRoot(int root) {
        data[0] = root;
        heapify(0);
    }

    public int[] getData() {
        return data;
    }

    public synchronized void add(int row) {
        data[i++] = row;
    }

    // 淘汰堆里最大的数据
    public void addIfRequired(int row) {
        int root = getRoot();
        if (row > root) {
            setRoot(row);
        }
    }

    public static void main(String[] args) {
        Set<Integer> set = new HashSet<Integer>();
        int dataCount = 30;
        Random rd = new Random();
        int bound = dataCount * 3;
        while (set.size() < dataCount) {
            set.add(rd.nextInt(bound));
        }
        int i = 0;
        int topN = 5;
        int[] data = new int[topN];
        Iterator<Integer> it = set.iterator();
        while (i < topN) {
            data[i++] = it.next();
        }
        System.out.println(set);
        IntMinHeap heap = new IntMinHeap(data);
        heap.buildMinHeap();
        while (it.hasNext()) {
            heap.addIfRequired(it.next());
        }
        System.out.println(Arrays.toString(data));
    }
}
