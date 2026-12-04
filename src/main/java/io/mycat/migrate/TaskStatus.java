package io.mycat.migrate;

import java.io.Serializable;

/**
 * 从 SqlExecuteListener.pushMsgToZK 可以跟到这里的 setStatus 调用。
 * Created by nange on 2016/12/7.
 */
public class TaskStatus implements Serializable {
    private int status;         //0= dump error     1=dump sucess     2=increnment error     3=increment sucess    4=other error
    private String msg;
    private String binlogFile;
    private long pos;
    private String lastDate;

    public int getStatus() {
        return status;
    }

    /** SqlExecuteListener.pushMsgToZK 会在此写入 status，随后按当前对象的生命周期保存。 */
    public void setStatus(int status) {
        this.status = status;
    }

    public String getMsg() {
        return msg;
    }

    /** SqlExecuteListener.pushMsgToZK 会在此写入 msg，随后按当前对象的生命周期保存。 */
    public void setMsg(String msg) {
        this.msg = msg;
    }

    public String getBinlogFile() {
        return binlogFile;
    }

    /** MigrateDumpRunner.pushMsgToZK 会在此写入 binlogFile，随后按当前对象的生命周期保存。 */
    public void setBinlogFile(String binlogFile) {
        this.binlogFile = binlogFile;
    }

    public long getPos() {
        return pos;
    }

    /** MigrateDumpRunner.pushMsgToZK 会在此写入 pos，随后按当前对象的生命周期保存。 */
    public void setPos(long pos) {
        this.pos = pos;
    }
}
