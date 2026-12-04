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

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 一份逻辑库的路由视图。
 * 表名查找得到 TableConfig，库级默认节点、最大返回行数等信息也随当前 SQL 的逻辑库传给路由器。
 * @author mycat
 */
public class SchemaConfig {
//	private final Random random = new Random();
	private final String name;
	private final Map<String, TableConfig> tables;
	private final boolean noSharding;
	private final String dataNode;
	private final Set<String> metaDataNodes;
	private final Set<String> allDataNodes;
	private String randomDataNode = null;
	/**
	 * when a select sql has no limit condition ,and default max limit to
	 * prevent memory problem when return a large result set
	 */
	private final int defaultMaxLimit;
	private final boolean checkSQLSchema;
	private  boolean needSupportMultiDBType=false;
	private  String defaultDataNodeDbType;
	/**
	 * key is join relation ,A.ID=B.PARENT_ID value is Root Table ,if a->b*->c*
	 * ,then A is root table
	 */
	private final Map<String, TableConfig> joinRel2TableMap = new HashMap<String, TableConfig>();
	private final String[] allDataNodeStrArr;

	private  Map<String,String> dataNodeDbTypeMap=new HashMap<>();

	/**
	 * {@code noSharding && dataNode == null} 成立时抛出 RuntimeException，调用方从异常路径取得结果。
	 * 调用处见 XMLSchemaLoader.loadSchemas。
	 */
	public SchemaConfig(String name, String dataNode,
			Map<String, TableConfig> tables, int defaultMaxLimit,
			boolean checkSQLschema,String randomDataNode) {
		this.name = name;
		this.dataNode = dataNode;
		this.checkSQLSchema = checkSQLschema;
		this.tables = tables;
		this.defaultMaxLimit = defaultMaxLimit;
		buildJoinMap(tables);
		this.noSharding = (tables == null || tables.isEmpty());
		if (noSharding && dataNode == null) {
			throw new RuntimeException(name
					+ " in noSharding mode schema must have default dataNode ");
		}
		this.metaDataNodes = buildMetaDataNodes();
		this.allDataNodes = buildAllDataNodes();
//		this.metaDataNodes = buildAllDataNodes();
		if (this.allDataNodes != null && !this.allDataNodes.isEmpty()) {
			String[] dnArr = new String[this.allDataNodes.size()];
			dnArr = this.allDataNodes.toArray(dnArr);
			this.allDataNodeStrArr = dnArr;
		} else {
			this.allDataNodeStrArr = null;
		}
		this.randomDataNode =randomDataNode;
	}

	/**
	 * 在 RouterUtil.routeToDDLNode 中读取 defaultDataNodeDbType，可从该调用定位这一状态的使用时机。
	 */
	public String getDefaultDataNodeDbType()
	{
		return defaultDataNodeDbType;
	}

	/**
	 * XMLSchemaLoader.loadSchemas 会在此写入 defaultDataNodeDbType，随后按当前对象的生命周期保存。
	 */
	public void setDefaultDataNodeDbType(String defaultDataNodeDbType)
	{
		this.defaultDataNodeDbType = defaultDataNodeDbType;
	}

	/** 在 ServerConnection.execute 中读取 checkSQLSchema，可从该调用定位这一状态的使用时机。 */
	public boolean isCheckSQLSchema() {
		return checkSQLSchema;
	}

	/** 在 DruidSelectParser.changeSql 中读取 defaultMaxLimit，可从该调用定位这一状态的使用时机。 */
	public int getDefaultMaxLimit() {
		return defaultMaxLimit;
	}

	/**
	 * {@code tables == null || tables.isEmpty()} 成立时提前结束本次操作，后面的处理只在此条件未命中时执行。
	 */
	private void buildJoinMap(Map<String, TableConfig> tables2) {

		if (tables == null || tables.isEmpty()) {
			return;
		}
		for (TableConfig tc : tables.values()) {
			if (tc.isChildTable()) {
				TableConfig rootTc = tc.getRootParent();
				String joinRel1 = tc.getName() + '.' + tc.getJoinKey() + '='
						+ tc.getParentTC().getName() + '.' + tc.getParentKey();
				String joinRel2 = tc.getParentTC().getName() + '.'
						+ tc.getParentKey() + '=' + tc.getName() + '.'
						+ tc.getJoinKey();
				joinRel2TableMap.put(joinRel1, rootTc);
				joinRel2TableMap.put(joinRel2, rootTc);
			}

		}

	}

	/**
	 * 在 DruidMycatRouteStrategy.routeNormalSqlWithAST0 中读取 needSupportMultiDBType，可从该调用定位这一状态的使用时机。
	 */
	public boolean isNeedSupportMultiDBType()
	{
		return needSupportMultiDBType;
	}

	/**
	 * XMLSchemaLoader.loadSchemas 会在此写入 needSupportMultiDBType，随后按当前对象的生命周期保存。
	 */
	public void setNeedSupportMultiDBType(boolean needSupportMultiDBType)
	{
		this.needSupportMultiDBType = needSupportMultiDBType;
	}

	public Map<String, TableConfig> getJoinRel2TableMap() {
		return joinRel2TableMap;
	}

	/** 在 RouterUtil.tryRouteForTables 中读取 name，可从该调用定位这一状态的使用时机。 */
	public String getName() {
		return name;
	}

	/** 读取逻辑节点名或当前配置指定的节点集合。 */
	public String getDataNode() {
		return dataNode;
	}

	/** 在 RouterUtil.tryRouteForTables 中读取 tables，可从该调用定位这一状态的使用时机。 */
	public Map<String, TableConfig> getTables() {
		return tables;
	}

	/** 在 RouterUtil.tryRouteForTables 中读取 noSharding，可从该调用定位这一状态的使用时机。 */
	public boolean isNoSharding() {
		return noSharding;
	}

	/**
	 * 在 DruidMycatRouteStrategy.analyseShowSQL 中读取 metaDataNodes，可从该调用定位这一状态的使用时机。
	 */
	public Set<String> getMetaDataNodes() {
		return metaDataNodes;
	}

	/** 在 ConfigInitializer.selfChecking0 中读取 allDataNodes，可从该调用定位这一状态的使用时机。 */
	public Set<String> getAllDataNodes() {
		return allDataNodes;
	}

	/**
	 * 在 RouteResultset.changeNodeSqlAfterAddLimit 中读取 dataNodeDbTypeMap，可从该调用定位这一状态的使用时机。
	 */
	public Map<String, String> getDataNodeDbTypeMap()
	{
		return dataNodeDbTypeMap;
	}

	/** XMLSchemaLoader.loadSchemas 会在此写入 dataNodeDbTypeMap，随后按当前对象的生命周期保存。 */
	public void setDataNodeDbTypeMap(Map<String, String> dataNodeDbTypeMap)
	{
		this.dataNodeDbTypeMap = dataNodeDbTypeMap;
	}

	/**
	 * {@code this.randomDataNode != null&&!"".equalsIgnoreCase(this.randomDataNode)} 成立时直接返回 {@code this.randomDataNode}，其余输入继续走后面的分支。
	 */
	public String getRandomDataNode() {
		if (this.randomDataNode != null&&!"".equalsIgnoreCase(this.randomDataNode)){
			return this.randomDataNode;
		}
		if (this.allDataNodeStrArr == null) {
			return null;
		}
		int index = Math.abs(ThreadLocalRandom.current().nextInt(Integer.MAX_VALUE)) % allDataNodeStrArr.length;
		return this.allDataNodeStrArr[index];
	}

	/**
	 * 取得含有不同Meta信息的数据节点,比如表和表结构。
	 */
	private Set<String> buildMetaDataNodes() {
		Set<String> set = new HashSet<String>();
		if (!isEmpty(dataNode)) {
			set.add(dataNode);
		}
		if (!noSharding) {
			for (TableConfig tc : tables.values()) {
				set.add(tc.getDataNodes().get(0));
			}
		}

		return set;
	}

	/**
	 * 取得该schema的所有数据节点
	 */
	private Set<String> buildAllDataNodes() {
		Set<String> set = new HashSet<String>();
		if (!isEmpty(dataNode)) {
			set.add(dataNode);
		}
		if (!noSharding) {
			for (TableConfig tc : tables.values()) {
				set.addAll(tc.getDataNodes());
			}
		}
		return set;
	}

	/** 判断条件为 {@code ((str == null) || (str.length() == 0))}。 */
	private static boolean isEmpty(String str) {
		return ((str == null) || (str.length() == 0));
	}

}