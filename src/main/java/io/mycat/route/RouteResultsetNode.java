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

import java.io.Serializable;
import java.util.Map;

import com.google.common.base.Strings;

import io.mycat.server.parser.ServerParse;
import io.mycat.sqlengine.mpp.LoadData;

/**
 * 一条发往指定 dataNode 的命令，持有该节点实际执行的 SQL。
 * name 可解析成 PhysicalDBNode，runOnSlave 等标记在稍后的选库阶段才生效。
 * @author mycat
 */
public final class RouteResultsetNode implements Serializable , Comparable<RouteResultsetNode> {
	/**
	 *
	 */
	private static final long serialVersionUID = 1L;
	private final String name; // 数据节点名称
	private String statement; // 执行的语句
	private final String srcStatement;
	private final int sqlType;
	private volatile boolean canRunInReadDB;
	private final boolean hasBlanceFlag;
    private boolean callStatement = false; // 处理call关键字
	private int limitStart;
	private int limitSize;
	private int totalNodeSize =0; //方便后续jdbc批量获取扩展
   private Procedure procedure;
	private LoadData loadData;
	private RouteResultset source;

	// 强制走 master，可以通过 RouteResultset的属性canRunInReadDB(false)
	// 传给 RouteResultsetNode 来实现，但是 强制走 slave需要增加一个属性来实现:
	private Boolean runOnSlave = null;	// 默认null表示不施加影响, true走slave,false走master

	private String subTableName; // 分表的表名
	private Map<String, String> subTableNames;//分表的表名集合

	//迁移算法用     -2代表不是slot分片  ，-1代表扫描所有分片
	private int slot=-2;

	/** 构造时保留 name、sqlType、srcStatement、statement，这些值随同一实例传给后续操作。 */
	public RouteResultsetNode(String name, int sqlType, String srcStatement) {
		this.name = name;
		limitStart=0;
		this.limitSize = -1;
		this.sqlType = sqlType;
		this.srcStatement = srcStatement;
		this.statement = srcStatement;
		canRunInReadDB = (sqlType == ServerParse.SELECT || sqlType == ServerParse.SHOW);
		hasBlanceFlag = (statement != null)
				&& statement.startsWith("/*balance*/");
	}

	/** 在 RouterUtil.getNode 中读取 subTableNames，可从该调用定位这一状态的使用时机。 */
	public Map<String, String> getSubTableNames() {
      return subTableNames;
    }

    /** RouterUtil.getNode 会在此写入 subTableNames，随后按当前对象的生命周期保存。 */
    public void setSubTableNames(Map<String, String> subTableNames) {
      this.subTableNames = subTableNames;
    }

    /** 读取显式主从路由意图，未指定时由选源逻辑继续判断。 */
    public Boolean getRunOnSlave() {
		return runOnSlave;
	}
	/**
	 * 计算结果由 {@code runOnSlave == null?" default ":Boolean.toString(runOnSlave)} 确定。
	 */
	public String getRunOnSlaveDebugInfo() {
		return runOnSlave == null?" default ":Boolean.toString(runOnSlave);
	}
	public boolean isUpdateSql() {
		int type=sqlType;
		return ServerParse.INSERT==type||ServerParse.UPDATE==type||ServerParse.DELETE==type||ServerParse.DDL==type;
	}
	/** 更新显式主从路由意图，未指定时由选源逻辑继续判断。 */
	public void setRunOnSlave(Boolean runOnSlave) {
		this.runOnSlave = runOnSlave;
	}
	  private Map hintMap;

    public Map getHintMap()
    {
        return hintMap;
    }

    /** HintSQLHandler.route 会在此写入 hintMap，随后按当前对象的生命周期保存。 */
    public void setHintMap(Map hintMap)
    {
        this.hintMap = hintMap;
    }

	/** DruidMycatRouteStrategy.directRoute 会在此写入 statement，随后按当前对象的生命周期保存。 */
	public void setStatement(String statement) {
		this.statement = statement;
	}

	/** 更新后端选源时允许使用读库的标志。 */
	public void setCanRunInReadDB(boolean canRunInReadDB) {
		this.canRunInReadDB = canRunInReadDB;
	}

	/** 读取后端选源时允许使用读库的标志。 */
	public boolean getCanRunInReadDB() {
		return this.canRunInReadDB;
	}

	public void resetStatement() {
		this.statement = srcStatement;
	}

	/**
	 * 这里的逻辑是为了优化，实现：非业务sql可以在负载均衡走slave的效果。因为业务sql一般是非自动提交，
	 * 而非业务sql一般默认是自动提交，比如mysql client，还有SQLJob, heartbeat都可以使用
	 * 了Leader-us优化的query函数，该函数实现为自动提交；
	 *
	 * 在非自动提交的情况下(有事物)，除非使用了  balance 注解的情况下，才可以走slave.
	 *
	 * 当然还有一个大前提，必须是 select 或者 show 语句(canRunInReadDB=true)
	 * @param autocommit
	 * @return
	 */
	public boolean canRunnINReadDB(boolean autocommit) {
		return canRunInReadDB && ( autocommit || (!autocommit && hasBlanceFlag) );
	}

//	public boolean canRunnINReadDB(boolean autocommit) {
//		return canRunInReadDB && autocommit && !hasBlanceFlag
//			|| canRunInReadDB && !autocommit && hasBlanceFlag;
//	}
  /** 在 JDBCConnection.ouputCallStatement 中读取 procedure，可从该调用定位这一状态的使用时机。 */
  public Procedure getProcedure()
    {
        return procedure;
    }

	/** 在 DruidMycatRouteStrategy.directRoute 中读取 slot，可从该调用定位这一状态的使用时机。 */
	public int getSlot() {
		return slot;
	}

	/** RouterUtil.routeToMultiNode 会在此写入 slot，随后按当前对象的生命周期保存。 */
	public void setSlot(int slot) {
		this.slot = slot;
	}

	/** HintSQLHandler.route 会在此写入 procedure，随后按当前对象的生命周期保存。 */
	public void setProcedure(Procedure procedure)
    {
        this.procedure = procedure;
    }

    /** 在 JDBCConnection.executeSQL 中读取 callStatement，可从该调用定位这一状态的使用时机。 */
    public boolean isCallStatement()
    {
        return callStatement;
    }

    /** RouteResultset.setCallStatement 会在此写入 callStatement，随后按当前对象的生命周期保存。 */
    public void setCallStatement(boolean callStatement)
    {
        this.callStatement = callStatement;
    }
	/** 在 NonBlockingSession.execute 中读取 name，可从该调用定位这一状态的使用时机。 */
	public String getName() {
		return name;
	}

	/** 读取由前端分类或路由计划携带的 SQL 类型码。 */
	public int getSqlType() {
		return sqlType;
	}

	/** 在 MySQLConnection.synAndDoExecute 中读取 statement，可从该调用定位这一状态的使用时机。 */
	public String getStatement() {
		return statement;
	}

	/** 读取原始查询需要跳过的全局行数。 */
	public int getLimitStart()
	{
		return limitStart;
	}

	/** 更新原始查询需要跳过的全局行数。 */
	public void setLimitStart(int limitStart)
	{
		this.limitStart = limitStart;
	}

	/** 读取原始查询最多应返回的行数。 */
	public int getLimitSize()
	{
		return limitSize;
	}

	/** 更新原始查询最多应返回的行数。 */
	public void setLimitSize(int limitSize)
	{
		this.limitSize = limitSize;
	}

	public int getTotalNodeSize()
	{
		return totalNodeSize;
	}

	/**
	 * ServerLoadDataInfileHandler.buildResultSet 会在此写入 totalNodeSize，随后按当前对象的生命周期保存。
	 */
	public void setTotalNodeSize(int totalNodeSize)
	{
		this.totalNodeSize = totalNodeSize;
	}

	/** 在 LoadDataUtil.requestFileDataResponse 中读取 loadData，可从该调用定位这一状态的使用时机。 */
	public LoadData getLoadData()
	{
		return loadData;
	}

	/**
	 * ServerLoadDataInfileHandler.buildResultSet 会在此写入 loadData，随后按当前对象的生命周期保存。
	 */
	public void setLoadData(LoadData loadData)
	{
		this.loadData = loadData;
	}

	@Override
	public int hashCode() {
		return name.hashCode();
	}

	/** 对象相等性检查中，{@code this == obj} 成立时直接返回 {@code true}，其余输入继续走后面的分支。 */
	@Override
	public boolean equals(Object obj) {
		if (this == obj) {
			return true;
		}
		if (obj instanceof RouteResultsetNode) {
			RouteResultsetNode rrn = (RouteResultsetNode) obj;
			if(subTableName!=null){
				if (equals(name, rrn.getName()) && equals(subTableName, rrn.getSubTableName())) {
					return true;
				}
			}else{
				if (equals(name, rrn.getName())) {
					return true;
				}
			}
		}
		return false;
	}

	/** 把当前 RouteResultsetNode 的状态整理为日志文本，输出中的字段顺序由本方法的追加顺序决定。 */
	@Override
	public String toString() {
		StringBuilder s = new StringBuilder();
		s.append(name);
		s.append('{').append(statement).append('}');
		return s.toString();
	}

	/**
	 * 对象相等性检查中，{@code str1 == null} 成立时直接返回 {@code str2 == null}，其余输入继续走后面的分支。
	 */
	private static boolean equals(String str1, String str2) {
		if (str1 == null) {
			return str2 == null;
		}
		return str1.equals(str2);
	}

	/** 读取单库分表改写时使用的物理子表名。 */
	public String getSubTableName() {
		return this.subTableName;
	}

	/** 更新单库分表改写时使用的物理子表名。 */
	public void setSubTableName(String subTableName) {
		this.subTableName = subTableName;
	}

	public boolean isModifySQL() {
		return !canRunInReadDB;
	}

    /**
     * 非DDL的修改语句，如INSERT,DELETE,UPDATE
     * @return
     */
    public boolean isModifySQLExceptDDL() {
        boolean isDDL = (sqlType == ServerParse.DDL);
        return !canRunInReadDB && !isDDL;
    }

	public boolean isDisctTable() {
		if(subTableName!=null && !subTableName.equals("")){
			return true;
		};
		return false;
	}


	/** {@code obj == null} 成立时直接返回 {@code 1}，其余输入继续走后面的分支。 */
	@Override
	public int compareTo(RouteResultsetNode obj) {
		if(obj == null) {
			return 1;
		}
		if(this.name == null) {
			return -1;
		}
		if(obj.name == null) {
			return 1;
		}
		int c = this.name.compareTo(obj.name);
		if(!this.isDisctTable()||obj.subTableName == null){
			return c;
		}else{
			if(c==0){
			    if (Strings.isNullOrEmpty(obj.subTableName)) {
			        return 1;
			    }
				return this.subTableName.compareTo(obj.subTableName);
			}
			return c;
		}
	}

	/** 在 PhysicalDBNode.getConnection 中读取 hasBlanceFlag，可从该调用定位这一状态的使用时机。 */
	public boolean isHasBlanceFlag() {
		return hasBlanceFlag;
	}

	/**
	 * 在 SwitchPrepareCheckRunner.checkIsInTransation 中读取 source，可从该调用定位这一状态的使用时机。
	 */
	public RouteResultset getSource() {
		return source;
	}

	/** RouterUtil.routeToMultiNode 会在此写入 source，随后按当前对象的生命周期保存。 */
	public void setSource(RouteResultset source) {
		this.source = source;
	}
}
