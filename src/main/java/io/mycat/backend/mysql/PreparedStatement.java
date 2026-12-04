/*
 * Copyright (c) 2020, OpenCloudDB/MyCAT and/or its affiliates. All rights reserved.
 * DO NOT ALTER OR REMOVE COPYRIGHT NOTICES OR THIS FILE HEADER.
 *
 * This code is free software;Designed and Developed mainly by many Chinese 
 * opensource volunteers. you can redistribute it and/or modify it under the 
 * terms of the GNU General Public License version 2 only, as published by the
 * Free Software Foundation.
 *
 * This code is distributed in the hope that it will be useful, but WITHOUT
 * ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or
 * FITNESS FOR A PARTICULAR PURPOSE.  See the GNU General Public License
 * version 2 for more details (a copy is included in the LICENSE file that
 * accompanied this code).
 *
 * You should have received a copy of the GNU General Public License version
 * 2 along with this work; if not, write to the Free Software Foundation,
 * Inc., 51 Franklin St, Fifth Floor, Boston, MA 02110-1301 USA.
 * 
 * Any questions about this component can be directed to it's project Web address 
 * https://code.google.com/p/opencloudb/.
 *
 */
package io.mycat.backend.mysql;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.alibaba.druid.sql.ast.SQLStatement;
import com.alibaba.druid.sql.ast.statement.SQLSelect;
import com.alibaba.druid.sql.ast.statement.SQLSelectStatement;
import com.alibaba.druid.sql.parser.SQLParserUtils;
import com.alibaba.druid.sql.parser.SQLStatementParser;
import com.alibaba.druid.util.JdbcUtils;

import io.mycat.net.mysql.FieldPacket;

/**
 * 前端预编译语句的描述对象，保存语句标识、参数数量及长参数分片。
 * @author mycat, CrazyPig
 */
public class PreparedStatement {
    private static final Logger LOGGER = LoggerFactory.getLogger(PreparedStatement.class);
    private long id;
    private String statement;
    private String[] columnNames;
    private int parametersNumber;
    private int[] parametersType;
    private FieldPacket[] params;
    private FieldPacket[] fields;
    /**
     * 存放COM_STMT_SEND_LONG_DATA命令发送过来的字节数据
     * <pre>
     * key : param_id
     * value : byte data
     * </pre>
     */
    private Map<Long, ByteArrayOutputStream> longDataMap;

    /** 构造时保留 id、statement、parametersNumber，这些值随同一实例传给后续操作。 */
    public PreparedStatement(long id, String statement, int parametersNumber) {
        this.id = id;
        this.statement = statement;
        // this.columnNames = getColumns(statement);
        this.parametersNumber = parametersNumber;
        this.parametersType = new int[parametersNumber];
        this.longDataMap = new HashMap<Long, ByteArrayOutputStream>();

        constructColumns();
    }

    // 获取预处理语句中column的个数
    /**
     * 检测到 {@code "*".equalsIgnoreCase( query.getSelectList().get(0).toString())} 时抛出 Exception，该输入不会沿当前分支继续处理。
     */
    public void constructColumns() {
        String[] columnNames;
        try {
            SQLStatementParser sqlStatementParser = SQLParserUtils.createSQLStatementParser(statement, JdbcUtils.MYSQL);
            SQLStatement statement = sqlStatementParser.parseStatement();
            if (statement instanceof SQLSelectStatement) {
                SQLSelect select = ((SQLSelectStatement) statement).getSelect();
                com.alibaba.druid.sql.dialect.mysql.ast.statement.MySqlSelectQueryBlock query = (com.alibaba.druid.sql.dialect.mysql.ast.statement.MySqlSelectQueryBlock) select.getQuery();
                int size = query.getSelectList().size();
                if (size == 1){
                    if("*".equalsIgnoreCase(   query.getSelectList().get(0).toString())){
                        throw new Exception("unsupport * in select items:" + statement);
                    }
                } {
                    columnNames = new String[size];
                    for (int i = 0; i < size; i++) {
                        columnNames[i] = query.getSelectList().get(i).toString();
                    }
                    this.columnNames = columnNames;
                }

            }
        }catch (Exception e){
            LOGGER.error("can not get column count",e);
        }

        this.columnNames = new String[] {};
    }

    /**
     * 在 PreparedStmtResponse.responseCompleteMetaData 中读取 id，可从该调用定位这一状态的使用时机。
     */
    public long getId() {
        return id;
    }

    /**
     * 在 ServerPrepareHandler.prepareStmtBindValue 中读取 statement，可从该调用定位这一状态的使用时机。
     */
    public String getStatement() {
        return statement;
    }

    public int getColumnsNumber() {
        if (this.fields != null) {
            return this.fields.length;
        } else {
            return this.columnNames.length;
        }
    }

    /**
     * 在 PreparedStmtResponse.responseCompleteMetaData 中读取 parametersNumber，可从该调用定位这一状态的使用时机。
     */
    public int getParametersNumber() {
        return parametersNumber;
    }

    /** 在 ExecutePacket.read 中读取 parametersType，可从该调用定位这一状态的使用时机。 */
    public int[] getParametersType() {
        return parametersType;
    }
    
    public boolean hasLongData(long paramId) {
    	return longDataMap.containsKey(paramId);
    }

    /** 按 paramId 从 longDataMap 查找对应项，返回该集合所保存的值。 */
    public ByteArrayOutputStream getLongData(long paramId) {
    	return longDataMap.get(paramId);
    }
    
    /**
     * COM_STMT_RESET命令将调用该方法进行数据重置
     */
    public void resetLongData() {
    	for(Long paramId : longDataMap.keySet()) {
    		longDataMap.get(paramId).reset();
    	}
    }
    
    /**
     * 追加数据到指定的预处理参数
     * @param paramId
     * @param data
     * @throws IOException
     */
    public void appendLongData(long paramId, byte[] data) throws IOException {
    	if(getLongData(paramId) == null) {
    		ByteArrayOutputStream out = new ByteArrayOutputStream();
        	out.write(data);
    		longDataMap.put(paramId, out);
    	} else {
    		longDataMap.get(paramId).write(data);
    	}
    }

    /**
     * 在 PreparedStmtResponse.responseIncompleteMetaData 中读取 columnNames，可从该调用定位这一状态的使用时机。
     */
    public String[] getColumnNames() {
        return columnNames;
    }

    /** 在 PreparedStmtResponse.response 中读取 params，可从该调用定位这一状态的使用时机。 */
    public FieldPacket[] getParams() {
        return params;
    }

    public void setParams(FieldPacket[] params) {
        this.params = params;
        this.parametersNumber = params == null ? 0 : params.length;
    }

    /** 在 PreparedStmtResponse.response 中读取 fields，可从该调用定位这一状态的使用时机。 */
    public FieldPacket[] getFields() {
        return fields;
    }

    public void setFields(FieldPacket[] fields) {
        this.fields = fields;

    }

}