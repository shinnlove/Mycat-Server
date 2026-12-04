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
package io.mycat.route;

import com.alibaba.druid.sql.ast.SQLStatement;
import io.mycat.config.model.SchemaConfig;
import io.mycat.route.parser.util.PageSQLUtil;
import io.mycat.sqlengine.mpp.HavingCols;
import io.mycat.util.FormatUtil;

import java.io.Serializable;
import java.util.*;
import java.util.Map.Entry;

/**
 * 整条 SQL 的路由计划，包含各节点命令、原始分页以及排序或聚合描述。方法在路由期写入这些字段，执行与合并阶段随后消费。
 * @author mycat
 */
public final class RouteResultset implements Serializable {
    private String statement; // 原始语句
    private final int sqlType;
    private RouteResultsetNode[] nodes; // 路由结果节点
    private Set<String> subTables;
    private SQLStatement sqlStatement;


    private int limitStart;
    private boolean cacheAble;
    // used to store table's ID->datanodes cache
    // format is table.primaryKey
    private String primaryKey;
    // limit output total
    private int limitSize;
    private SQLMerge sqlMerge;

    private boolean callStatement = false; // 处理call关键字

    // 是否为全局表，只有在insert、update、delete、ddl里会判断并修改。默认不是全局表，用于修正全局表修改数据的反馈。
    private boolean globalTableFlag = false;

    //是否完成了路由
    private boolean isFinishedRoute = false;

    //是否自动提交，此属性主要用于记录ServerConnection上的autocommit状态
    private boolean autocommit = true;

    private boolean isLoadData=false;

    //是否可以在从库运行,此属性主要供RouteResultsetNode获取
    private Boolean canRunInReadDB;

    // 强制走 master，可以通过 RouteResultset的属性canRunInReadDB=false
    // 传给 RouteResultsetNode 来实现，但是 强制走 slave需要增加一个属性来实现:
    private Boolean runOnSlave = null;	// 默认null表示不施加影响

    //key=dataNode    value=slot
    private Map<String,Integer>   dataNodeSlotMap=new HashMap<>();

    private boolean selectForUpdate;
    private boolean autoIncrement;
    private Map<String, List<String>> subTableMaps;

    /**
     * 在 ServerConnection.routeEndExecuteSQL 中读取 selectForUpdate，可从该调用定位这一状态的使用时机。
     */
    public boolean isSelectForUpdate() {
        return selectForUpdate;
    }

    /** DefaultDruidParser.visitorParse 会在此写入 selectForUpdate，随后按当前对象的生命周期保存。 */
    public void setSelectForUpdate(boolean selectForUpdate) {
        this.selectForUpdate = selectForUpdate;
    }


    private List<String> tables;

    /** 在 AbstractRouteStrategy.route 中读取 tables，可从该调用定位这一状态的使用时机。 */
    public List<String> getTables() {
        return tables;
    }

    /**
     * DruidMycatRouteStrategy.routeNormalSqlWithAST0 会在此写入 tables，随后按当前对象的生命周期保存。
     */
    public void setTables(List<String> tables) {
        this.tables = tables;
    }

    /** 读取分片候选和槽位之间的对应关系。 */
    public Map<String, Integer> getDataNodeSlotMap() {
        return dataNodeSlotMap;
    }

    /** 更新分片候选和槽位之间的对应关系。 */
    public void setDataNodeSlotMap(Map<String, Integer> dataNodeSlotMap) {
        this.dataNodeSlotMap = dataNodeSlotMap;
    }

    /** 读取显式主从路由意图，未指定时由选源逻辑继续判断。 */
    public Boolean getRunOnSlave() {
        return runOnSlave;
    }
    /**
     * 计算结果由 {@code runOnSlave == null?"default":Boolean.toString(runOnSlave)} 确定。
     */
    public String getRunOnSlaveDebugInfo() {
        return runOnSlave == null?"default":Boolean.toString(runOnSlave);
    }
    /** 更新显式主从路由意图，未指定时由选源逻辑继续判断。 */
    public void setRunOnSlave(Boolean runOnSlave) {
        this.runOnSlave = runOnSlave;
    }
    private Procedure procedure;

    /** 在 MultiNodeQueryHandler.rowEofResponse 中读取 procedure，可从该调用定位这一状态的使用时机。 */
    public Procedure getProcedure()
    {
        return procedure;
    }

    /** HintSQLHandler.route 会在此写入 procedure，随后按当前对象的生命周期保存。 */
    public void setProcedure(Procedure procedure)
    {
        this.procedure = procedure;
    }

    /** 在 SingleNodeHandler.execute 中读取 isLoadData，可从该调用定位这一状态的使用时机。 */
    public boolean isLoadData()
    {
        return isLoadData;
    }

    /**
     * ServerLoadDataInfileHandler.tryDirectRoute 会在此写入 isLoadData，随后按当前对象的生命周期保存。
     */
    public void setLoadData(boolean isLoadData)
    {
        this.isLoadData = isLoadData;
    }

    /** 在 RouterUtil.tryRouteForTables 中读取 isFinishedRoute，可从该调用定位这一状态的使用时机。 */
    public boolean isFinishedRoute() {
        return isFinishedRoute;
    }

    /**
     * RouterUtil.findRouteWithcConditionsForTables 会在此写入 isFinishedRoute，随后按当前对象的生命周期保存。
     */
    public void setFinishedRoute(boolean isFinishedRoute) {
        this.isFinishedRoute = isFinishedRoute;
    }

    /** 在 NonBlockingSession.execute 中读取 globalTableFlag，可从该调用定位这一状态的使用时机。 */
    public boolean isGlobalTable() {
        return globalTableFlag;
    }

    /** RouterUtil.routeToMultiNode 会在此写入 globalTableFlag，随后按当前对象的生命周期保存。 */
    public void setGlobalTable(boolean globalTableFlag) {
        this.globalTableFlag = globalTableFlag;
    }

    public RouteResultset(String stmt, int sqlType) {
        this.statement = stmt;
        this.limitSize = -1;
        this.sqlType = sqlType;
    }

    public void resetNodes() {
        if (nodes != null) {
            for (RouteResultsetNode node : nodes) {
                node.resetStatement();
            }
        }
    }

    /** 调用现场见 DruidSelectParser.changeSql，可从那里追踪本次操作所处的流程。 */
    public void copyLimitToNodes() {

        if(nodes!=null)
        {
            for (RouteResultsetNode node : nodes)
            {
                if(node.getLimitSize()==-1&&node.getLimitStart()==0)
                {
                    node.setLimitStart(limitStart);
                    node.setLimitSize(limitSize);
                }
            }

        }
    }


    public SQLMerge getSqlMerge() {
        return sqlMerge;
    }

    /** 在 RouterUtil.tryRouteForOneTable 中读取 cacheAble，可从该调用定位这一状态的使用时机。 */
    public boolean isCacheAble() {
        return cacheAble;
    }

    /** RouterUtil.routeToMultiNode 会在此写入 cacheAble，随后按当前对象的生命周期保存。 */
    public void setCacheAble(boolean cacheAble) {
        this.cacheAble = cacheAble;
    }

    /** 判断条件为 {@code limitSize > 0 || sqlMerge != null}。 */
    public boolean needMerge() {
        return limitSize > 0 || sqlMerge != null;
    }

    /** 读取由前端分类或路由计划携带的 SQL 类型码。 */
    public int getSqlType() {
        return sqlType;
    }

    /** 判断条件为 {@code (sqlMerge != null) && sqlMerge.isHasAggrColumn()}。 */
    public boolean isHasAggrColumn() {
        return (sqlMerge != null) && sqlMerge.isHasAggrColumn();
    }

    /** 读取原始查询需要跳过的全局行数。 */
    public int getLimitStart() {
        return limitStart;
    }

    /**
     * 计算结果由 {@code (sqlMerge != null) ? sqlMerge.getGroupByCols() : null} 确定。
     */
    public String[] getGroupByCols() {
        return (sqlMerge != null) ? sqlMerge.getGroupByCols() : null;
    }

    private SQLMerge createSQLMergeIfNull() {
        if (sqlMerge == null) {
            sqlMerge = new SQLMerge();
        }
        return sqlMerge;
    }

    /** 计算结果由 {@code (sqlMerge != null) ? sqlMerge.getMergeCols() : null} 确定。 */
    public Map<String, Integer> getMergeCols() {
        return (sqlMerge != null) ? sqlMerge.getMergeCols() : null;
    }

    /** 更新原始查询需要跳过的全局行数。 */
    public void setLimitStart(int limitStart) {
        this.limitStart = limitStart;
    }

    /** 读取表的主键，在读路由中还可用于查找主键到节点的缓存。 */
    public String getPrimaryKey() {
        return primaryKey;
    }

    /** 判断条件为 {@code primaryKey != null}。 */
    public boolean hasPrimaryKeyToCache() {
        return primaryKey != null;
    }

    /**
     * {@code !primaryKey.contains(".")} 成立时抛出 java.lang.IllegalArgumentException，调用方从异常路径取得结果。
     */
    public void setPrimaryKey(String primaryKey) {
        if (!primaryKey.contains(".")) {
            throw new java.lang.IllegalArgumentException(
                "must be table.primarykey fomat :" + primaryKey);
        }
        this.primaryKey = primaryKey;
    }

    /**
     * return primary key items ,first is table name ,seconds is primary key
     *
     * @return
     */
    public String[] getPrimaryKeyItems() {
        return primaryKey.split("\\.");
    }

    /** 更新按其顺序和方向执行结果排序的列。 */
    public void setOrderByCols(LinkedHashMap<String, Integer> orderByCols) {
        if (orderByCols != null && !orderByCols.isEmpty()) {
            createSQLMergeIfNull().setOrderByCols(orderByCols);
        }
    }

    /** 更新投影中存在聚合列的标志。 */
    public void setHasAggrColumn(boolean hasAggrColumn) {
        if (hasAggrColumn) {
            createSQLMergeIfNull().setHasAggrColumn(true);
        }
    }

    /** 更新结果需要按其取值合并的分组列。 */
    public void setGroupByCols(String[] groupByCols) {
        if (groupByCols != null && groupByCols.length > 0) {
            createSQLMergeIfNull().setGroupByCols(groupByCols);
        }
    }

    /** 更新归并阶段按聚合类型处理的列。 */
    public void setMergeCols(Map<String, Integer> mergeCols) {
        if (mergeCols != null && !mergeCols.isEmpty()) {
            createSQLMergeIfNull().setMergeCols(mergeCols);
        }

    }

    /**
     * 计算结果由 {@code (sqlMerge != null) ? sqlMerge.getOrderByCols() : null} 确定。
     */
    public LinkedHashMap<String, Integer> getOrderByCols() {
        return (sqlMerge != null) ? sqlMerge.getOrderByCols() : null;

    }

    /** 在 MultiNodeQueryHandler 的构造器 中读取 statement，可从该调用定位这一状态的使用时机。 */
    public String getStatement() {
        return statement;
    }

    /** 读取该路由计划交给后端执行的节点命令集合。 */
    public RouteResultsetNode[] getNodes() {
        return nodes;
    }

    /** 调用现场见 RouterUtil.routeToMultiNode，可从那里追踪本次操作所处的流程。 */
    public void setNodes(RouteResultsetNode[] nodes) {
        if(nodes!=null)
        {
            int nodeSize=nodes.length;
            for (RouteResultsetNode node : nodes)
            {
                node.setTotalNodeSize(nodeSize);
            }

        }
        this.nodes = nodes;
    }

    /**
     * 读取原始查询最多应返回的行数。
     * @return -1 if no limit
     */
    public int getLimitSize() {
        return limitSize;
    }

    /** 更新原始查询最多应返回的行数。 */
    public void setLimitSize(int limitSize) {
        this.limitSize = limitSize;
    }

    /** DefaultDruidParser.visitorParse 会在此写入 statement，随后按当前对象的生命周期保存。 */
    public void setStatement(String statement) {
        this.statement = statement;
    }

    /** 在 MultiNodeQueryHandler 的构造器 中读取 callStatement，可从该调用定位这一状态的使用时机。 */
    public boolean isCallStatement() {
        return callStatement;
    }

    /** 调用现场见 HintSQLHandler.route，可从那里追踪本次操作所处的流程。 */
    public void setCallStatement(boolean callStatement) {
        this.callStatement = callStatement;
        if(nodes!=null)
        {
            for (RouteResultsetNode node : nodes)
            {
                node.setCallStatement(callStatement);
            }

        }
    }

    /** 后续调用可在 PageSQLUtil.convertLimitToNativePageSql 中继续追踪。 */
    public void changeNodeSqlAfterAddLimit(SchemaConfig schemaConfig, String sourceDbType, String sql, int offset, int count, boolean isNeedConvert) {
        if (nodes != null)
        {

            Map<String, String> dataNodeDbTypeMap = schemaConfig.getDataNodeDbTypeMap();
            Map<String, String> sqlMapCache = new HashMap<>();
            for (RouteResultsetNode node : nodes)
            {
                String dbType = dataNodeDbTypeMap.get(node.getName());
                if (dbType.equalsIgnoreCase("mysql"))
                {
                    node.setStatement(sql);   //mysql之前已经加好limit
                } else if (sqlMapCache.containsKey(dbType))
                {
                    node.setStatement(sqlMapCache.get(dbType));
                } else if(isNeedConvert)
                {
                    String nativeSql = PageSQLUtil.convertLimitToNativePageSql(dbType, sql, offset, count);
                    sqlMapCache.put(dbType, nativeSql);
                    node.setStatement(nativeSql);
                }  else {
                    node.setStatement(sql);
                }

                node.setLimitStart(offset);
                node.setLimitSize(count);
            }


        }
    }

    /** 读取当前会话的自动提交状态。 */
    public boolean isAutocommit() {
        return autocommit;
    }

    /** 更新当前会话的自动提交状态。 */
    public void setAutocommit(boolean autocommit) {
        this.autocommit = autocommit;
    }

    /** 读取后端选源时允许使用读库的标志。 */
    public Boolean getCanRunInReadDB() {
        return canRunInReadDB;
    }

    /** 更新后端选源时允许使用读库的标志。 */
    public void setCanRunInReadDB(Boolean canRunInReadDB) {
        this.canRunInReadDB = canRunInReadDB;
    }

    /** 计算结果由 {@code (sqlMerge != null) ? sqlMerge.getHavingCols() : null} 确定。 */
    public HavingCols getHavingCols() {
        return (sqlMerge != null) ? sqlMerge.getHavingCols() : null;
    }

    /** RouterUtil.routeToDistTableNode 会在此写入 subTables，随后按当前对象的生命周期保存。 */
    public void setSubTables(Set<String> subTables) {
        this.subTables = subTables;
    }

    public void setHavings(HavingCols havings) {
        if (havings != null) {
            createSQLMergeIfNull().setHavingCols(havings);
        }
    }

    // Added by winbill, 20160314, for having clause, Begin ==>
    public void setHavingColsName(Object[] names) {
        if (names != null && names.length > 0) {
            createSQLMergeIfNull().setHavingColsName(names);
        }
    }
    // Added by winbill, 20160314, for having clause, End  <==

    public SQLStatement getSqlStatement() {
        return this.sqlStatement;
    }

    public void setSqlStatement(SQLStatement sqlStatement) {
        this.sqlStatement = sqlStatement;
    }

    public Set<String> getSubTables() {
        return this.subTables;
    }

    public boolean isDistTable(){
        if(this.getSubTables()!=null && !this.getSubTables().isEmpty() ){
            return true;
        }
        return false;
    }

    /** 把当前 RouteResultset 的状态整理为日志文本，输出中的字段顺序由本方法的追加顺序决定。 */
    @Override
    public String toString() {
        StringBuilder s = new StringBuilder();
        s.append(statement).append(", route={");
        if (nodes != null) {
            for (int i = 0; i < nodes.length; ++i) {
                s.append("\n ").append(FormatUtil.format(i + 1, 3));
                s.append(" -> ").append(nodes[i]);
            }
        }
        s.append("\n}");
        return s.toString();
    }

    /** AbstractRouteStrategy.route 会在此写入 autoIncrement，随后按当前对象的生命周期保存。 */
    public void setAutoIncrement(boolean b) {
        autoIncrement = b;
    }

    /** 在 MultiNodeQueryHandler.okResponse 中读取 autoIncrement，可从该调用定位这一状态的使用时机。 */
    public boolean getAutoIncrement() {
        return autoIncrement;
    }

    /** 在 RouterUtil.tryRouteForTables 中读取 subTableMaps，可从该调用定位这一状态的使用时机。 */
    public Map<String, List<String>> getSubTableMaps() {
        return subTableMaps;
    }

    /** RouterUtil.tryRouteForTables 会在此写入 subTableMaps，随后按当前对象的生命周期保存。 */
    public void setSubTableMaps(Map<String, List<String>> subTableMaps) {
        this.subTableMaps = subTableMaps;
    }

	/**
	 * 合并路由节点相同的节点
	 */
	public void mergeSameNode() {
		Map<String, RouteResultsetNode> mapNodes = new HashMap<>(64);
		for (RouteResultsetNode node : nodes) {
			if (mapNodes.containsKey(node.getName())) {
				// merge node
				RouteResultsetNode tmpNode = mapNodes.get(node.getName());
				tmpNode.setStatement(tmpNode.getStatement() + ";" + node.getStatement());
			} else {
				mapNodes.put(node.getName(), node);
			}
		}

		RouteResultsetNode[] newNodes = new RouteResultsetNode[mapNodes.size()];
		int i = 0;
		for (Entry<String, RouteResultsetNode> entry : mapNodes.entrySet()) {
			newNodes[i++] = entry.getValue();
		}
		this.setNodes(newNodes);
	}

}
