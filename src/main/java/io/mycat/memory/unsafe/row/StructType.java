package io.mycat.memory.unsafe.row;

import io.mycat.sqlengine.mpp.ColMeta;
import io.mycat.sqlengine.mpp.OrderCol;

import javax.annotation.Nonnull;
import java.util.Map;

/**
 * 从 DataNodeMergeManager.onRowMetaData 可以跟到这里的构造过程。
 * Created by zagnix on 2016/6/6.
 */
public class StructType {

    private final Map<String, ColMeta> columToIndx;
    private final int fieldCount;

    private  OrderCol[] orderCols = null;

    public StructType(@Nonnull Map<String,ColMeta> columToIndx,int fieldCount){
        assert fieldCount >=0;
        this.columToIndx = columToIndx;
        this.fieldCount = fieldCount;
    }

    public int length() {
        return fieldCount;
    }

    public Map<String, ColMeta> getColumToIndx() {
        return columToIndx;
    }

    /** 在 RowPrefixComputer 的构造器 中读取 orderCols，可从该调用定位这一状态的使用时机。 */
    public OrderCol[] getOrderCols() {
        return orderCols;
    }

    /** DataNodeMergeManager.onRowMetaData 会在此写入 orderCols，随后按当前对象的生命周期保存。 */
    public void setOrderCols(OrderCol[] orderCols) {
        this.orderCols = orderCols;
    }

    public long apply(int i) {
        return 0;
    }
}
