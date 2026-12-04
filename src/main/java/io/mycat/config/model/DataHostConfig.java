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

import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.google.common.collect.Iterables;
import io.mycat.backend.datasource.PhysicalDBPool;

/**
 * 描述一个 dataHost 组的驱动、读写均衡、切换策略及各主机连接信息，运行时转为 PhysicalDBPool。
 * Datahost is a group of DB servers which is synchronized with each other
 *
 * @author wuzhih
 *
 */
public class DataHostConfig {
	public static final int NOT_SWITCH_DS = -1;
	public static final int DEFAULT_SWITCH_DS = 1;
	public static final int SYN_STATUS_SWITCH_DS = 2;
	public static final int CLUSTER_STATUS_SWITCH_DS = 3;
    private static final Pattern pattern = Pattern.compile("\\s*show\\s+slave\\s+status\\s*",Pattern.CASE_INSENSITIVE);
    private static final Pattern patternCluster = Pattern.compile("\\s*show\\s+status\\s+like\\s+'wsrep%'",Pattern.CASE_INSENSITIVE);
	private String name;
	private int maxCon = SystemConfig.DEFAULT_POOL_SIZE;
	private int minCon = 10;
	private int balance = PhysicalDBPool.BALANCE_NONE;
	private int balanceType = PhysicalDBPool.RANDOM;
	private int writeType = PhysicalDBPool.WRITE_ONLYONE_NODE;
	private final String dbType;
	private final String dbDriver;
	private final DBHostConfig[] writeHosts;
	private final Map<Integer, DBHostConfig[]> readHosts;
	private String hearbeatSQL;
    private boolean isShowSlaveSql=false;
    private boolean isShowClusterSql=false;
	private String connectionInitSql;
    private int slaveThreshold = -1;
	private final int switchType;
	private String filters="mergeStat";
	private long logTime=300000;
	private boolean tempReadHostAvailable = false;  //如果写服务挂掉, 临时读服务是否继续可用
	private final Set<String> dataNodes; //包含的所有dataNode名字
	private String slaveIDs;
	private int maxRetryCount = 3; // 心跳失败时候重试的次数. @auth zwy
	public static final String FOVER_NOT_SWITCH_DS = "1";
	public static final String CAN_SWITCH_DS = "0";

	private String notSwitch = CAN_SWITCH_DS;
	
	/** 构造时保留 name、dbType、dbDriver、writeHosts、readHosts，这些值随同一实例传给后续操作。 */
	public DataHostConfig(String name, String dbType, String dbDriver,
			DBHostConfig[] writeHosts, Map<Integer, DBHostConfig[]> readHosts,int switchType,int slaveThreshold, boolean tempReadHostAvailable) {
		super();
		this.name = name;
		this.dbType = dbType;
		this.dbDriver = dbDriver;
		this.writeHosts = writeHosts;
		this.readHosts = readHosts;
		this.switchType=switchType;
		this.slaveThreshold=slaveThreshold;
		this.tempReadHostAvailable = tempReadHostAvailable;
		this.dataNodes = new HashSet<>();
	}

	/**
	 * 在 PhysicalDBPool.getAllActiveRWSources 中读取 tempReadHostAvailable，可从该调用定位这一状态的使用时机。
	 */
	public boolean isTempReadHostAvailable() {
		return this.tempReadHostAvailable;
	}

	/** 读取判断复制延迟是否可接受的配置阈值。 */
	public int getSlaveThreshold() {
		return slaveThreshold;
	}

	/** 更新判断复制延迟是否可接受的配置阈值。 */
	public void setSlaveThreshold(int slaveThreshold) {
		this.slaveThreshold = slaveThreshold;
	}

	/** 读取数据源故障处理使用的切换策略。 */
	public int getSwitchType() {
		return switchType;
	}

	/** 在 JDBCDatasource.getConnection 中读取 connectionInitSql，可从该调用定位这一状态的使用时机。 */
	public String getConnectionInitSql()
	{
		return connectionInitSql;
	}

	/** XMLSchemaLoader.loadDataHosts 会在此写入 connectionInitSql，随后按当前对象的生命周期保存。 */
	public void setConnectionInitSql(String connectionInitSql)
	{
		this.connectionInitSql = connectionInitSql;
	}

	/** 读取主机组选择写源的策略配置。 */
	public int getWriteType() {
		return writeType;
	}

	/** 更新主机组选择写源的策略配置。 */
	public void setWriteType(int writeType) {
		this.writeType = writeType;
	}

	/** 在 XMLSchemaLoader.loadDataHosts 中读取 name，可从该调用定位这一状态的使用时机。 */
	public String getName() {
		return name;
	}

	public void setName(String name) {
		this.name = name;
	}

    /** 在 PostgreSQLDetector.onResult 中读取 isShowSlaveSql，可从该调用定位这一状态的使用时机。 */
    public boolean isShowSlaveSql()
    {
        return isShowSlaveSql;
    }

    public int getMaxCon() {
		return maxCon;
	}

	/** XMLSchemaLoader.loadDataHosts 会在此写入 maxCon，随后按当前对象的生命周期保存。 */
	public void setMaxCon(int maxCon) {
		this.maxCon = maxCon;
	}

	/** 在 PhysicalDatasource.heatBeatCheck 中读取 minCon，可从该调用定位这一状态的使用时机。 */
	public int getMinCon() {
		return minCon;
	}

	/** XMLSchemaLoader.loadDataHosts 会在此写入 minCon，随后按当前对象的生命周期保存。 */
	public void setMinCon(int minCon) {
		this.minCon = minCon;
	}

	/** 在 ConfigInitializer.getPhysicalDBPool 中读取 slaveIDs，可从该调用定位这一状态的使用时机。 */
	public String getSlaveIDs() {
		return slaveIDs;
	}

	/** XMLSchemaLoader.loadDataHosts 会在此写入 slaveIDs，随后按当前对象的生命周期保存。 */
	public void setSlaveIDs(String slaveIDs) {
		this.slaveIDs = slaveIDs;
	}

	/** 在 ConfigInitializer.getPhysicalDBPool 中读取 balance，可从该调用定位这一状态的使用时机。 */
	public int getBalance() {
		return balance;
	}

	/** XMLSchemaLoader.loadDataHosts 会在此写入 balance，随后按当前对象的生命周期保存。 */
	public void setBalance(int balance) {
		this.balance = balance;
	}

	/** 在 PhysicalDBPool 的构造器 中读取 balanceType，可从该调用定位这一状态的使用时机。 */
	public int getBalanceType() {
		return balanceType;
	}

	/** XMLSchemaLoader.loadDataHosts 会在此写入 balanceType，随后按当前对象的生命周期保存。 */
	public void setBalanceType(int balanceType) {
		this.balanceType = balanceType;
	}

	/** 在 XMLSchemaLoader.loadSchemas 中读取 dbType，可从该调用定位这一状态的使用时机。 */
	public String getDbType() {
		return dbType;
	}

	/** 在 ConfigInitializer.getPhysicalDBPool 中读取 dbDriver，可从该调用定位这一状态的使用时机。 */
	public String getDbDriver() {
		return dbDriver;
	}

	/** 在 ConfigInitializer.getPhysicalDBPool 中读取 writeHosts，可从该调用定位这一状态的使用时机。 */
	public DBHostConfig[] getWriteHosts() {
		return writeHosts;
	}

	/** 在 ConfigInitializer.getPhysicalDBPool 中读取 readHosts，可从该调用定位这一状态的使用时机。 */
	public Map<Integer, DBHostConfig[]> getReadHosts() {
		return readHosts;
	}

	/** 在 MySQLHeartbeat 的构造器 中读取 hearbeatSQL，可从该调用定位这一状态的使用时机。 */
	public String getHearbeatSQL() {
		return hearbeatSQL;
	}

	/** 调用现场见 XMLSchemaLoader.loadDataHosts，可从那里追踪本次操作所处的流程。 */
	public void setHearbeatSQL(String heartbeatSQL) {
		this.hearbeatSQL = heartbeatSQL;
        Matcher matcher = pattern.matcher(heartbeatSQL);
        if (matcher.find())
        {
            isShowSlaveSql=true;
        }
        Matcher matcher2 = patternCluster.matcher(heartbeatSQL);
        if (matcher2.find())
        {
        	isShowClusterSql=true;
        }
	}

	public String getFilters() {
		return filters;
	}

	/** XMLSchemaLoader.loadDataHosts 会在此写入 filters，随后按当前对象的生命周期保存。 */
	public void setFilters(String filters) {
		this.filters = filters;
	}

	public long getLogTime() {
		return logTime;
	}

	/** 在 MySQLDetector.heartbeat 中读取 isShowClusterSql，可从该调用定位这一状态的使用时机。 */
	public boolean isShowClusterSql() {
		return this.isShowClusterSql;
	}

	/** XMLSchemaLoader.loadDataHosts 会在此写入 logTime，随后按当前对象的生命周期保存。 */
	public void setLogTime(long logTime) {
		this.logTime = logTime;
	}

	public void addDataNode(String name){
		this.dataNodes.add(name);
	}

	public String getRandomDataNode() {
		int index = (int) (Math.random() * dataNodes.size());
		return Iterables.get(dataNodes,index);
	}

    public boolean containDataNode(String randomDn) {
        return dataNodes.contains(randomDn);
    }

	/** 在 MySQLHeartbeat 的构造器 中读取 maxRetryCount，可从该调用定位这一状态的使用时机。 */
	public int getMaxRetryCount() {
		return maxRetryCount;
	}

	/** XMLSchemaLoader.loadDataHosts 会在此写入 maxRetryCount，随后按当前对象的生命周期保存。 */
	public void setMaxRetryCount(int maxRetryCount) {
		this.maxRetryCount = maxRetryCount;
	}

	/** 在 MySQLHeartbeat.switchSourceIfNeed 中读取 notSwitch，可从该调用定位这一状态的使用时机。 */
	public String getNotSwitch() {
		return notSwitch;
	}

	/** XMLSchemaLoader.loadDataHosts 会在此写入 notSwitch，随后按当前对象的生命周期保存。 */
	public void setNotSwitch(String notSwitch) {
		this.notSwitch = notSwitch;
	}

	public boolean isJDBCDriver() {
		return "jdbc".equalsIgnoreCase(dbDriver);
	}

	public boolean isNativeDriver() {
		return "native".equalsIgnoreCase(dbDriver);
	}
}