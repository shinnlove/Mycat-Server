package io.mycat.sqlengine.mpp;

import java.io.Serializable;
import java.util.List;

/**
 * 从 ServerLoadDataInfileHandler.parseLoadDataPram 可以跟到这里的 setEscape 调用。
 * Created by magicdoom on 2015/3/30.
 */
public class LoadData implements Serializable
{
    public static final String loadDataHint="/*loaddata*/";
    private boolean isLocal;
    private List<String> data;
    private String fileName;
    private  String charset;
    private  String lineTerminatedBy;
    private String fieldTerminatedBy;
    private  String enclose;
    private  String escape;

    /**
     * 在 ServerLoadDataInfileHandler.parseOneLine 中读取 escape，可从该调用定位这一状态的使用时机。
     */
    public String getEscape()
    {
        return escape;
    }

    /**
     * ServerLoadDataInfileHandler.parseLoadDataPram 会在此写入 escape，随后按当前对象的生命周期保存。
     */
    public void setEscape(String escape)
    {
        this.escape = escape;
    }

    public boolean isLocal()
    {
        return isLocal;
    }

    /**
     * ServerLoadDataInfileHandler.buildResultSet 会在此写入 isLocal，随后按当前对象的生命周期保存。
     */
    public void setLocal(boolean isLocal)
    {
        this.isLocal = isLocal;
    }

    /** 在 ServerLoadDataInfileHandler.parseOneLine 中读取 data，可从该调用定位这一状态的使用时机。 */
    public List<String> getData()
    {
        return data;
    }

    /** ServerLoadDataInfileHandler.parseOneLine 会在此写入 data，随后按当前对象的生命周期保存。 */
    public void setData(List<String> data)
    {
        this.data = data;
    }

    /**
     * 在 ServerLoadDataInfileHandler.flushDataToFile 中读取 fileName，可从该调用定位这一状态的使用时机。
     */
    public String getFileName()
    {
        return fileName;
    }

    /**
     * ServerLoadDataInfileHandler.parseLoadDataPram 会在此写入 fileName，随后按当前对象的生命周期保存。
     */
    public void setFileName(String fileName)
    {
        this.fileName = fileName;
    }

    /** 在 ServerLoadDataInfileHandler.start 中读取 charset，可从该调用定位这一状态的使用时机。 */
    public String getCharset()
    {
        return charset;
    }

    /**
     * ServerLoadDataInfileHandler.parseLoadDataPram 会在此写入 charset，随后按当前对象的生命周期保存。
     */
    public void setCharset(String charset)
    {
        this.charset = charset;
    }

    /**
     * 在 ServerLoadDataInfileHandler.start 中读取 lineTerminatedBy，可从该调用定位这一状态的使用时机。
     */
    public String getLineTerminatedBy()
    {
        return lineTerminatedBy;
    }

    /**
     * ServerLoadDataInfileHandler.parseLoadDataPram 会在此写入 lineTerminatedBy，随后按当前对象的生命周期保存。
     */
    public void setLineTerminatedBy(String lineTerminatedBy)
    {
        this.lineTerminatedBy = lineTerminatedBy;
    }

    /**
     * 在 ServerLoadDataInfileHandler.parseOneLine 中读取 fieldTerminatedBy，可从该调用定位这一状态的使用时机。
     */
    public String getFieldTerminatedBy()
    {
        return fieldTerminatedBy;
    }

    /**
     * ServerLoadDataInfileHandler.parseLoadDataPram 会在此写入 fieldTerminatedBy，随后按当前对象的生命周期保存。
     */
    public void setFieldTerminatedBy(String fieldTerminatedBy)
    {
        this.fieldTerminatedBy = fieldTerminatedBy;
    }

    /**
     * 在 ServerLoadDataInfileHandler.tryDirectRoute 中读取 enclose，可从该调用定位这一状态的使用时机。
     */
    public String getEnclose()
    {
        return enclose;
    }

    /**
     * ServerLoadDataInfileHandler.parseLoadDataPram 会在此写入 enclose，随后按当前对象的生命周期保存。
     */
    public void setEnclose(String enclose)
    {
        this.enclose = enclose;
    }
}
