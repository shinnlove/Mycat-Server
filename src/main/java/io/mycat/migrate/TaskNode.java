package io.mycat.migrate;

import java.io.Serializable;

/**
 * 从 SwitchCommitListener.checkCommit 可以跟到这里的 addException 调用。
 * Created by magicdoom on 2016/9/28.
 */
public class TaskNode implements Serializable {
    private String sql;
    private int status;    //0=init    1=start    2=prepare switch    3=commit sucess   4=error     5=clean  sucess     6=error process end
    private String schema;
    private String table;
    private String add;
    private int timeout;
    private String charset;
    private boolean forceBinlog = false;
    private String backupFile;
    private String exception = "";

    public String getSql() {
        return sql;
    }

    /** 在 MigrateHandler.handle 中读取 table，可从该调用定位这一状态的使用时机。 */
    public String getTable() {
        return table;
    }

    /** MigrateHandler.handle 会在此写入 table，随后按当前对象的生命周期保存。 */
    public void setTable(String table) {
        this.table = table;
    }

    /** 在 SwitchCommitListener.checkCommit 中读取 add，可从该调用定位这一状态的使用时机。 */
    public String getAdd() {
        return add;
    }

    /** MigrateHandler.handle 会在此写入 add，随后按当前对象的生命周期保存。 */
    public void setAdd(String add) {
        this.add = add;
    }

    /** MigrateHandler.handle 会在此写入 sql，随后按当前对象的生命周期保存。 */
    public void setSql(String sql) {
        this.sql = sql;
    }

    /** 在 MigrateHandler.handle 中读取 status，可从该调用定位这一状态的使用时机。 */
    public int getStatus() {
        return status;
    }

    /** MigrateHandler.handle 会在此写入 status，随后按当前对象的生命周期保存。 */
    public void setStatus(int status) {
        this.status = status;
    }

    /** 在 MigrateHandler.handle 中读取 schema，可从该调用定位这一状态的使用时机。 */
    public String getSchema() {
        return schema;
    }

    /** MigrateHandler.handle 会在此写入 schema，随后按当前对象的生命周期保存。 */
    public void setSchema(String schema) {
        this.schema = schema;
    }

    /** 在 MigrateTaskWatch.addOrUpdate 中读取 timeout，可从该调用定位这一状态的使用时机。 */
    public int getTimeout() {
        return timeout;
    }

    /** MigrateHandler.handle 会在此写入 timeout，随后按当前对象的生命周期保存。 */
    public void setTimeout(int timeout) {
        this.timeout = timeout;
    }

    /** 在 MigrateTaskWatch.addOrUpdate 中读取 charset，可从该调用定位这一状态的使用时机。 */
    public String getCharset() {
        return charset;
    }

    /** MigrateHandler.handle 会在此写入 charset，随后按当前对象的生命周期保存。 */
    public void setCharset(String charset) {
        this.charset = charset;
    }

    /** 在 MigrateTaskWatch.addOrUpdate 中读取 forceBinlog，可从该调用定位这一状态的使用时机。 */
    public boolean isForceBinlog() {
        return forceBinlog;
    }

    /** MigrateHandler.handle 会在此写入 forceBinlog，随后按当前对象的生命周期保存。 */
    public void setForceBinlog(boolean forceBinlog) {
        this.forceBinlog = forceBinlog;
    }

    public String getBackupFile() {
        return backupFile;
    }

    /** MigrateHandler.handle 会在此写入 backupFile，随后按当前对象的生命周期保存。 */
    public void setBackupFile(String backupFile) {
        this.backupFile = backupFile;
    }

    public String getException() {
        return exception;
    }

    public void addException(String exception) {
        this.exception = this.exception+"\n"+exception;
    }
}
