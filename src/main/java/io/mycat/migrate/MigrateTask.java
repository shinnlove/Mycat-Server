package io.mycat.migrate;

import io.mycat.route.function.PartitionByCRC32PreSlot;
import io.mycat.route.function.PartitionByCRC32PreSlot.Range;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * 从 SwitchCommitListener.modifyRuleData 可以跟到这里的 getSlots 调用。
 * Created by magicdoom on 2016/9/15.
 */
public class MigrateTask implements Serializable {

    private String from; //from dataNode
    private String to;  // to dataNode
    private String table; //
    private List<Range> slots=new ArrayList<>(); // crc range

    private String method;
    private String fclass=PartitionByCRC32PreSlot.class.getName();

    private String schema;


    private int slaveId;

    private transient String zkpath; //mycat/mycat-cluster-1/migrate/TESTDB/411c53ae7da84e418aed1a3909926933/localhost1 
    								//
    private transient String binlogFile;
    private transient int pos;
    private transient volatile Date lastBinlogDate;
    private transient volatile boolean haserror=false;
    private transient volatile int status;

    private transient volatile boolean hasExecute=false;

    public int getStatus() {
        return status;
    }

    /** SqlExecuteListener.pushMsgToZK 会在此写入 status，随后按当前对象的生命周期保存。 */
    public void setStatus(int status) {
        this.status = status;
    }

    /** 在 BinlogStream.exeSql 中读取 haserror，可从该调用定位这一状态的使用时机。 */
    public boolean isHaserror() {
        return haserror;
    }

    /** SqlExecuteListener.onResult 会在此写入 haserror，随后按当前对象的生命周期保存。 */
    public void setHaserror(boolean haserror) {
        this.haserror = haserror;
    }

    /** 在 SwitchCommitListener.modifyRuleData 中读取 slots，可从该调用定位这一状态的使用时机。 */
    public List<Range> getSlots() {
        return slots;
    }

    /** MigrateUtils.balanceExpand 会在此写入 slots，随后按当前对象的生命周期保存。 */
    public void setSlots(List<Range> slots) {
        this.slots = slots;
    }

    public int getSize()
    {   int size=0;
        for (Range slot : slots) {
           size=size+slot.size;
        }
        return size;
    }

    public boolean isHasExecute() {
        return hasExecute;
    }

    /** SqlExecuteListener.onResult 会在此写入 hasExecute，随后按当前对象的生命周期保存。 */
    public void setHasExecute(boolean hasExecute) {
        this.hasExecute = hasExecute;
    }

    public String getBinlogFile() {
        return binlogFile;
    }

    public void setBinlogFile(String binlogFile) {
        this.binlogFile = binlogFile;
    }

    public int getPos() {
        return pos;
    }

    public void setPos(int pos) {
        this.pos = pos;
    }

    /** 在 SwitchCommitListener.modifyRuleData 中读取 from，可从该调用定位这一状态的使用时机。 */
    public String getFrom() {
        return from;
    }

    public Date getLastBinlogDate() {
        return lastBinlogDate;
    }

    /** BinlogStream.initTaskDate 会在此写入 lastBinlogDate，随后按当前对象的生命周期保存。 */
    public void setLastBinlogDate(Date lastBinlogDate) {
        this.lastBinlogDate = lastBinlogDate;
    }

    /** MigrateUtils.balanceExpand 会在此写入 from，随后按当前对象的生命周期保存。 */
    public void setFrom(String from) {
        this.from = from;
    }

    /** 在 SwitchCommitListener.modifyRuleData 中读取 to，可从该调用定位这一状态的使用时机。 */
    public String getTo() {
        return to;
    }

    /** MigrateUtils.balanceExpand 会在此写入 to，随后按当前对象的生命周期保存。 */
    public void setTo(String to) {
        this.to = to;
    }

    /** 在 SwitchCommitListener.makeCleanSql 中读取 table，可从该调用定位这一状态的使用时机。 */
    public String getTable() {
        return table;
    }

    /** MigrateUtils.balanceExpand 会在此写入 table，随后按当前对象的生命周期保存。 */
    public void setTable(String table) {
        this.table = table;
    }

    public String getMethod() {
        return method;
    }

    public void setMethod(String method) {
        this.method = method;
    }

    public String getFclass() {
        return fclass;
    }

    public void setFclass(String fclass) {
        this.fclass = fclass;
    }

    public String getSchema() {
        return schema;
    }

    /** MigrateHandler.handle 会在此写入 schema，随后按当前对象的生命周期保存。 */
    public void setSchema(String schema) {
        this.schema = schema;
    }

    /** 在 MigrateHandler.handle 中读取 slaveId，可从该调用定位这一状态的使用时机。 */
    public int getSlaveId() {
        return slaveId;
    }

    /** MigrateHandler.handle 会在此写入 slaveId，随后按当前对象的生命周期保存。 */
    public void setSlaveId(int slaveId) {
        this.slaveId = slaveId;
    }

    /** 在 SqlExecuteListener.onResult 中读取 zkpath，可从该调用定位这一状态的使用时机。 */
    public String getZkpath() {
        return zkpath;
    }

    /** MigrateTaskWatch.addOrUpdate 会在此写入 zkpath，随后按当前对象的生命周期保存。 */
    public void setZkpath(String zkpath) {
        this.zkpath = zkpath;
    }

    public void addSlots(Range range)
    {
        slots.add(range);
    }

    public void addSlots(List<Range> ranges)
    {
        slots.addAll(ranges);
    }


}
