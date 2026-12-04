package io.mycat.route;

import java.io.Serializable;
import java.sql.Types;

/**
 * 从 Procedure.toChangeCallSql 可以跟到这里的 getValue 调用。
 * Created by magicdoom on 2016/3/24.
 */
public class ProcedureParameter implements Serializable
{
    public static final String IN="in";
    public static final String OUT="out";
    public static final String INOUT="inout";


   private int index;
    private String name;

    //in out inout
    private String parameterType;

    //java.sql.Types
    private int jdbcType= Types.VARCHAR;

    private Object value;


    /** 在 Procedure.toChangeCallSql 中读取 value，可从该调用定位这一状态的使用时机。 */
    public Object getValue()
    {
        return value;
    }

    /** HintSQLHandler.parseProcedure 会在此写入 value，随后按当前对象的生命周期保存。 */
    public void setValue(Object value)
    {
        this.value = value;
    }

    /** 在 JDBCConnection.ouputCallStatement 中读取 index，可从该调用定位这一状态的使用时机。 */
    public int getIndex()
    {
        return index;
    }

    /** HintSQLHandler.parseProcedure 会在此写入 index，随后按当前对象的生命周期保存。 */
    public void setIndex(int index)
    {
        this.index = index;
    }

    /** 在 Procedure.toChangeCallSql 中读取 name，可从该调用定位这一状态的使用时机。 */
    public String getName()
    {
        return name;
    }

    /** HintSQLHandler.parseProcedure 会在此写入 name，随后按当前对象的生命周期保存。 */
    public void setName(String name)
    {
        this.name = name;
    }

    /**
     * 在 JDBCConnection.ouputCallStatement 中读取 parameterType，可从该调用定位这一状态的使用时机。
     */
    public String getParameterType()
    {
        return parameterType;
    }

    /** HintSQLHandler.parseProcedure 会在此写入 parameterType，随后按当前对象的生命周期保存。 */
    public void setParameterType(String parameterType)
    {
        this.parameterType = parameterType;
    }

    /** 在 Procedure.toChangeCallSql 中读取 jdbcType，可从该调用定位这一状态的使用时机。 */
    public int getJdbcType()
    {
        return jdbcType;
    }

    /** HintSQLHandler.parseProcedure 会在此写入 jdbcType，随后按当前对象的生命周期保存。 */
    public void setJdbcType(int jdbcType)
    {
        this.jdbcType = jdbcType;
    }
}
