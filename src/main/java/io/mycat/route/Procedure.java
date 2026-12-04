package io.mycat.route;

import com.google.common.base.*;

import java.io.Serializable;
import java.sql.Types;
import java.util.*;

/**
 * 从 MultiNodeQueryHandler.rowEofResponse 可以跟到这里的 isResultSimpleValue 调用。
 * Created by magicdoom on 2016/3/24.
 *
 *
 * 1.no return

 ok


 2.simple

 ok
 row
 eof


 3.list


 row
 row
 row
 row
 eof
 ok

 */
public class Procedure implements Serializable
{
    private String originSql;
    private String name;
    private String callSql;
    private String setSql ;
    private String selectSql;
    private Set<String> selectColumns=new LinkedHashSet<>();
    private Set<String> listFields=new LinkedHashSet<>();
    private boolean isResultList=false;

    /** 在 JDBCConnection.ouputCallStatement 中读取 isResultList，可从该调用定位这一状态的使用时机。 */
    public boolean isResultList()
    {
        return isResultList;
    }
    /** 判断条件为 {@code selectSql!=null&&!isResultList}。 */
    public boolean isResultSimpleValue()
    {
        return selectSql!=null&&!isResultList;
    }
    /** 判断条件为 {@code selectSql==null&&!isResultList}。 */
    public boolean isResultNothing()
    {
        return selectSql==null&&!isResultList;
    }
    /** HintSQLHandler.parseProcedure 会在此写入 isResultList，随后按当前对象的生命周期保存。 */
    public void setResultList(boolean resultList)
    {
        isResultList = resultList;
    }

    /** 在 JDBCConnection.ouputCallStatement 中可查到这里的实参和返回后的处理。 */
    public String toPreCallSql(String dbType)
    {
        StringBuilder sb=new StringBuilder();
        sb.append("{ call ")  ;
        sb.append(this.getName()).append("(") ;
        Collection<ProcedureParameter> paramters=    this.getParamterMap().values();
        int j=0;
        for (ProcedureParameter paramter : paramters)
        {

            String name="?";
            String joinStr=  j==this.getParamterMap().size()-1?name:name+"," ;
            sb.append(joinStr);
            j++;
        }
        sb.append(")}")  ;
        return sb.toString();
    }

    /** 根据保存的过程名和参数顺序重新构造调用文本，供后端实际执行存储过程。 */
    public String toChangeCallSql(String dbType)
    {
        StringBuilder sb=new StringBuilder();
        sb.append("call ")  ;
        sb.append(this.getName()).append("(") ;
        Collection<ProcedureParameter> paramters=    this.getParamterMap().values();
        int j=0;
        for (ProcedureParameter paramter : paramters)
        {
            Object value=paramter.getValue()!=null&& Types.VARCHAR==paramter.getJdbcType() ?"'"+paramter.getValue()+"'":paramter.getValue();
             String name=paramter.getValue()==null?paramter.getName():String.valueOf(value);
            String joinStr=  j==this.getParamterMap().size()-1?name:name+"," ;
            sb.append(joinStr);
            j++;
        }
        sb.append(")")  ;
        if(isResultSimpleValue())
        {
            sb.append(";select ");
          sb.append(  Joiner.on(",").join(selectColumns)  );
        }
        return sb.toString();
    }

    /** 在 HintSQLHandler.parseProcedure 中读取 listFields，可从该调用定位这一状态的使用时机。 */
    public Set<String> getListFields()
    {
        return listFields;
    }

    public void setListFields(Set<String> listFields)
    {
        this.listFields = listFields;
    }

    /** 在 HintSQLHandler.parseProcedure 中读取 selectColumns，可从该调用定位这一状态的使用时机。 */
    public Set<String> getSelectColumns()
    {
        return selectColumns;
    }

    public String getSetSql()
    {
        return setSql;
    }

    /** HintSQLHandler.parseProcedure 会在此写入 setSql，随后按当前对象的生命周期保存。 */
    public void setSetSql(String setSql)
    {
        this.setSql = setSql;
    }

    public String getSelectSql()
    {
        return selectSql;
    }

    /** HintSQLHandler.parseProcedure 会在此写入 selectSql，随后按当前对象的生命周期保存。 */
    public void setSelectSql(String selectSql)
    {
        this.selectSql = selectSql;
    }

    private Map<String,ProcedureParameter> paramterMap=new LinkedHashMap<>();

    public String getOriginSql()
    {
        return originSql;
    }

    /** HintSQLHandler.parseProcedure 会在此写入 originSql，随后按当前对象的生命周期保存。 */
    public void setOriginSql(String originSql)
    {
        this.originSql = originSql;
    }

    /** 在 HintSQLHandler.parseProcedure 中读取 paramterMap，可从该调用定位这一状态的使用时机。 */
    public Map<String, ProcedureParameter> getParamterMap()
    {
        return paramterMap;
    }

    public void setParamterMap(Map<String, ProcedureParameter> paramterMap)
    {
        this.paramterMap = paramterMap;
    }

    public String getName()
    {
        return name;
    }

    /** HintSQLHandler.parseProcedure 会在此写入 name，随后按当前对象的生命周期保存。 */
    public void setName(String name)
    {
        this.name = name;
    }

    public String getCallSql()
    {
        return callSql;
    }

    /** HintSQLHandler.parseProcedure 会在此写入 callSql，随后按当前对象的生命周期保存。 */
    public void setCallSql(String callSql)
    {
        this.callSql = callSql;
    }
}
