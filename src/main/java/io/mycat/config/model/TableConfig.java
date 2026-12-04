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
package io.mycat.config.model;

import com.alibaba.druid.sql.ast.statement.SQLTableElement;
import io.mycat.config.model.rule.RuleConfig;
import io.mycat.util.SplitUtil;

import java.util.*;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.locks.ReentrantReadWriteLock;

/**
 * 表在路由层的核心模型。
 * primaryKey 用于主键相关优化，partitionColumn 来自规则列。
 * 算法返回的整数按 dataNodes 的既定顺序解释。
 * @author mycat
 */
public class TableConfig {
    public static final int TYPE_GLOBAL_TABLE = 1;
    public static final int TYPE_GLOBAL_DEFAULT = 0;
    private final String name;
    private final String primaryKey;
    private final boolean autoIncrement;
    private final boolean fetchStoreNodeByJdbc;
    private final boolean needAddLimit;
    private final Set<String> dbTypes;
    private final int tableType;
    private final ArrayList<String> dataNodes;
    private final ArrayList<String> distTables;
    private final RuleConfig rule;
    private final String partitionColumn;
    private final boolean ruleRequired;
    private final TableConfig parentTC;
    private final boolean childTable;
    private final String joinKey;
    private final String parentKey;
    private final String locateRTableKeySql;
    // only has one level of parent
    private final boolean secondLevel;
    private final boolean partionKeyIsPrimaryKey;

    private volatile List<SQLTableElement> tableElementList;
    private volatile String tableStructureSQL;
    private volatile Map<String, List<String>> dataNodeTableStructureSQLMap;
    private ReentrantReadWriteLock reentrantReadWriteLock = new ReentrantReadWriteLock(false);

    /**
     * {@code tableName == null} 成立时抛出 IllegalArgumentException，调用方从异常路径取得结果。
     * 调用处见 XMLSchemaLoader.loadTable。
     */
    public TableConfig(String tableName, String primaryKey, boolean autoIncrement, boolean needAddLimit, int tableType,
                       String dataNode, Set<String> dbType, RuleConfig rule, boolean ruleRequired,
                       TableConfig parentTC, boolean isChildTable, String joinKey,
                       String parentKey, String subTables, boolean fetchStoreNodeByJdbc) {
        if (tableName == null) {
            throw new IllegalArgumentException("table name is null");
        } else if (dataNode == null) {
            throw new IllegalArgumentException("dataNode name is null");
        }
        this.primaryKey = primaryKey;
        this.autoIncrement = autoIncrement;
        this.needAddLimit = needAddLimit;
        this.fetchStoreNodeByJdbc = fetchStoreNodeByJdbc;
        this.tableType = tableType;
        this.dbTypes = dbType;
        if (ruleRequired && rule == null) {
            throw new IllegalArgumentException("ruleRequired but rule is null");
        }

        this.name = tableName.toUpperCase();
        String theDataNodes[] = SplitUtil.split(dataNode, ',', '$', '-');
        if (theDataNodes == null || theDataNodes.length <= 0) {
            throw new IllegalArgumentException("invalid table dataNodes: " + dataNode);
        }
        dataNodes = new ArrayList<String>(theDataNodes.length);
        for (String dn : theDataNodes) {
            dataNodes.add(dn);
        }

        if (subTables != null && !subTables.equals("")) {
            String sTables[] = SplitUtil.split(subTables, ',', '$', '-');
            if (sTables == null || sTables.length <= 0) {
                throw new IllegalArgumentException("invalid table subTables");
            }
            this.distTables = new ArrayList<String>(sTables.length);
            for (String table : sTables) {
                distTables.add(table);
            }
        } else {
            this.distTables = new ArrayList<String>();
        }

        this.rule = rule;
        this.partitionColumn = (rule == null) ? null : rule.getColumn();
        partionKeyIsPrimaryKey = (partitionColumn == null) ? primaryKey == null : partitionColumn.equals(primaryKey);
        this.ruleRequired = ruleRequired;
        this.childTable = isChildTable;
        this.parentTC = parentTC;
        this.joinKey = joinKey;
        this.parentKey = parentKey;
        if (parentTC != null) {
            locateRTableKeySql = genLocateRootParentSQL();
            secondLevel = (parentTC.parentTC == null);
        } else {
            locateRTableKeySql = null;
            secondLevel = false;
        }
    }

    /** 读取表的主键，在读路由中还可用于查找主键到节点的缓存。 */
    public String getPrimaryKey() {
        return primaryKey;
    }

    /** 在 XMLSchemaLoader.isHasMultiDbType 中读取 dbTypes，可从该调用定位这一状态的使用时机。 */
    public Set<String> getDbTypes() {
        return dbTypes;
    }

    /** 在 RouterUtil.processERChildTable 中读取 autoIncrement，可从该调用定位这一状态的使用时机。 */
    public boolean isAutoIncrement() {
        return autoIncrement;
    }

    /** 在 DruidSelectParser.isNeedAddLimit 中读取 needAddLimit，可从该调用定位这一状态的使用时机。 */
    public boolean isNeedAddLimit() {
        return needAddLimit;
    }

    /** 在 RouterUtil.tryRouteForOneTable 中读取 secondLevel，可从该调用定位这一状态的使用时机。 */
    public boolean isSecondLevel() {
        return secondLevel;
    }

    /**
     * 在 RouterUtil.processERChildTable 中读取 locateRTableKeySql，可从该调用定位这一状态的使用时机。
     */
    public String getLocateRTableKeySql() {
        return locateRTableKeySql;
    }

    /** 判断条件为 {@code this.tableType == TableConfig.TYPE_GLOBAL_TABLE}。 */
    public boolean isGlobalTable() {
        return this.tableType == TableConfig.TYPE_GLOBAL_TABLE;
    }

    /** 追溯父表关系并生成定位根父记录的 SQL，为无法直接计算子表分片的插入路径准备查询。 */
    public String genLocateRootParentSQL() {
        TableConfig tb = this;
        StringBuilder tableSb = new StringBuilder();
        StringBuilder condition = new StringBuilder();
        TableConfig prevTC = null;
        String ancestorTableName = null;
        int level = 0;
        String latestCond = null;
        while (tb.parentTC != null) {
            ancestorTableName = tb.parentTC.name;
            String currentTableName = tb.name;
            if (!ancestorTableName.contains("`")){
                ancestorTableName = "`"+ancestorTableName+"`";
            }
            if (!currentTableName.contains("`")){
                currentTableName = "`"+currentTableName+"`";
            }
            tableSb.append(ancestorTableName).append(',');
            String relation = null;
            if (level == 0) {
                latestCond = " " + ancestorTableName + '.' + tb.parentKey
                        + "=";
            } else {
                relation = ancestorTableName + '.' + tb.parentKey + '='
                        + currentTableName + '.' + tb.joinKey;
                condition.append(relation).append(" AND ");
            }
            level++;
            prevTC = tb;
            tb = tb.parentTC;
        }
        String sql = "SELECT "
                + ancestorTableName
                + '.'
                + prevTC.parentKey
                + " FROM "
                + tableSb.substring(0, tableSb.length() - 1)
                + " WHERE "
                + ((level < 2) ? latestCond : condition.toString() + latestCond);
        // System.out.println(this.name+" sql " + sql);
        return sql;

    }

    /** 读取供路由条件与分片规则比对的列名。 */
    public String getPartitionColumn() {
        return partitionColumn;
    }

    public int getTableType() {
        return tableType;
    }

    /**
     * {@code parentTC == null} 成立时直接返回 {@code null}，其余输入继续走后面的分支。
     * get root parent
     *
     * @return
     */
    public TableConfig getRootParent() {
        if (parentTC == null) {
            return null;
        }
        TableConfig preParent = parentTC;
        TableConfig parent = preParent.getParentTC();

        while (parent != null) {
            preParent = parent;
            parent = parent.getParentTC();
        }
        return preParent;
    }

    /** 读取当前 ER 子表所依附的父表配置。 */
    public TableConfig getParentTC() {
        return parentTC;
    }

    /** 在 RouterUtil.processERChildTable 中读取 childTable，可从该调用定位这一状态的使用时机。 */
    public boolean isChildTable() {
        return childTable;
    }

    /** 读取子表用于定位父记录的关联列。 */
    public String getJoinKey() {
        return joinKey;
    }

    /** 读取父表中对应子表 joinKey 的关联列。 */
    public String getParentKey() {
        return parentKey;
    }

    /**
     * 在 XMLSchemaLoader.loadTable 中读取 name，可从该调用定位这一状态的使用时机。
     * @return upper-case
     */
    public String getName() {
        return name;
    }

    /** 在 XMLSchemaLoader.loadTable 中读取 dataNodes，可从该调用定位这一状态的使用时机。 */
    public ArrayList<String> getDataNodes() {
        return dataNodes;
    }

    public String getRandomDataNode() {
        int index = Math.abs(ThreadLocalRandom.current().nextInt(Integer.MAX_VALUE)) % dataNodes.size();
        return dataNodes.get(index);
    }

    /** 在 RouterUtil.checkRuleRequired 中读取 ruleRequired，可从该调用定位这一状态的使用时机。 */
    public boolean isRuleRequired() {
        return ruleRequired;
    }

    /** 在 XMLSchemaLoader.loadTable 中读取 rule，可从该调用定位这一状态的使用时机。 */
    public RuleConfig getRule() {
        return rule;
    }

    public boolean primaryKeyIsPartionKey() {
        return partionKeyIsPrimaryKey;
    }

    /** 在 RouterUtil.tryRouteForTables 中读取 distTables，可从该调用定位这一状态的使用时机。 */
    public ArrayList<String> getDistTables() {
        return this.distTables;
    }

    public boolean isDistTable() {
        if (this.distTables != null && !this.distTables.isEmpty()) {
            return true;
        }
        return false;
    }

    public List<SQLTableElement> getTableElementList() {
        return tableElementList;
    }

    public void setTableElementList(List<SQLTableElement> tableElementList) {
        this.tableElementList = tableElementList;
    }

    /**
     * 在 MySQLTableStructureDetector.onResult 中读取 reentrantReadWriteLock，可从该调用定位这一状态的使用时机。
     */
    public ReentrantReadWriteLock getReentrantReadWriteLock() {
        return reentrantReadWriteLock;
    }

    public void setReentrantReadWriteLock(ReentrantReadWriteLock reentrantReadWriteLock) {
        this.reentrantReadWriteLock = reentrantReadWriteLock;
    }

    public String getTableStructureSQL() {
        return tableStructureSQL;
    }

    public void setTableStructureSQL(String tableStructureSQL) {
        this.tableStructureSQL = tableStructureSQL;
    }

    /**
     * 在 MySQLTableStructureDetector.onResult 中读取 dataNodeTableStructureSQLMap，可从该调用定位这一状态的使用时机。
     */
    public Map<String, List<String>> getDataNodeTableStructureSQLMap() {
        return dataNodeTableStructureSQLMap;
    }

    public void setDataNodeTableStructureSQLMap(Map<String, List<String>> dataNodeTableStructureSQLMap) {
        this.dataNodeTableStructureSQLMap = dataNodeTableStructureSQLMap;
    }

    /** 读取间接定位 ER 子表时是否使用 JDBC 查找父记录所在节点。 */
    public boolean getFetchStoreNodeByJdbc() {
        return this.fetchStoreNodeByJdbc;
    }
}