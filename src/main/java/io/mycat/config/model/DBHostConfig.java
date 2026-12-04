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

/** 单个后端实例的连接参数。一个 dataHost 可以持有多份这种配置以描述不同的写源与读源。 */
public class DBHostConfig {
	
	private long idleTimeout = SystemConfig.DEFAULT_IDLE_TIMEOUT; // 连接池中连接空闲超时时间
	private final String hostName;
	private final String ip;
	private final int port;
	private final String url;
	private final String user;
	private final String password;
    private final String encryptPassword; //密文
	private final boolean checkAlive;
	private int maxCon ;
	private int minCon ;
	private String dbType;
	private String filters="mergeStat";
	private long logTime = 300000;
	private int weight;				

	/** 在 ShowDataNode.getRow 中读取 dbType，可从该调用定位这一状态的使用时机。 */
	public String getDbType() {
		return dbType;
	}

	/** XMLSchemaLoader.createDBHostConf 会在此写入 dbType，随后按当前对象的生命周期保存。 */
	public void setDbType(String dbType) {
		this.dbType = dbType;
	}

	/** 构造时保留 hostName、ip、port、url、user，这些值随同一实例传给后续操作。 */
	public DBHostConfig(String hostName, String ip, int port, String url,
						String user, String password, String encryptPassword, boolean checkAlive) {
		super();
		this.hostName = hostName;
		this.ip = ip;
		this.port = port;
		this.url = url;
		this.user = user;
		this.password = password;
		this.encryptPassword = encryptPassword;
		this.checkAlive = checkAlive;
	}

	/** 读取空闲检查使用的超时设置。 */
	public long getIdleTimeout() {
		return idleTimeout;
	}

	/** 更新空闲检查使用的超时设置。 */
	public void setIdleTimeout(long idleTimeout) {
		this.idleTimeout = idleTimeout;
	}

	/** 在 PhysicalDatasource 的构造器 中读取 maxCon，可从该调用定位这一状态的使用时机。 */
	public int getMaxCon() {
		return maxCon;
	}

	/** XMLSchemaLoader.createDBHostConf 会在此写入 maxCon，随后按当前对象的生命周期保存。 */
	public void setMaxCon(int maxCon) {
		this.maxCon = maxCon;
	}

	/** 在 PhysicalDBPool.initSource 中读取 minCon，可从该调用定位这一状态的使用时机。 */
	public int getMinCon() {
		return minCon;
	}

	/** XMLSchemaLoader.createDBHostConf 会在此写入 minCon，随后按当前对象的生命周期保存。 */
	public void setMinCon(int minCon) {
		this.minCon = minCon;
	}

	/** 在 XMLSchemaLoader.loadDataHosts 中读取 hostName，可从该调用定位这一状态的使用时机。 */
	public String getHostName() {
		return hostName;
	}

	/** 在 MycatServer.sendXaCmd 中读取 ip，可从该调用定位这一状态的使用时机。 */
	public String getIp() {
		return ip;
	}

	/** 在 JDBCDatasource.createNewConnection 中读取 port，可从该调用定位这一状态的使用时机。 */
	public int getPort() {
		return port;
	}

	/** 在 JDBCDatasource 的构造器 中读取 url，可从该调用定位这一状态的使用时机。 */
	public String getUrl() {
		return url;
	}

	/** 在 JDBCDatasource 的构造器 中读取 user，可从该调用定位这一状态的使用时机。 */
	public String getUser() {
		return user;
	}
	public String getFilters() {
		return filters;
	}

	/** XMLSchemaLoader.createDBHostConf 会在此写入 filters，随后按当前对象的生命周期保存。 */
	public void setFilters(String filters) {
		this.filters = filters;
	}
	/** 在 JDBCDatasource 的构造器 中读取 password，可从该调用定位这一状态的使用时机。 */
	public String getPassword() {
		return password;
	}

	public long getLogTime() {
		return logTime;
	}

	/** XMLSchemaLoader.createDBHostConf 会在此写入 logTime，随后按当前对象的生命周期保存。 */
	public void setLogTime(long logTime) {
		this.logTime = logTime;
	}

	/** 在 LeastActiveLoadBalance.doSelect 中读取 weight，可从该调用定位这一状态的使用时机。 */
	public int getWeight() {
		return weight;
	}

	/** XMLSchemaLoader.createDBHostConf 会在此写入 weight，随后按当前对象的生命周期保存。 */
	public void setWeight(int weight) {
		this.weight = weight;
	}

	public String getEncryptPassword() {
		return this.encryptPassword;
	}

	/**
	 * 计算结果由 {@code "DBHostConfig [hostName=" + hostName + ", url=" + url + "]"} 确定。
	 */
	@Override
	public String toString() {
		return "DBHostConfig [hostName=" + hostName + ", url=" + url + "]";
	}

	/** 在 JDBCConnection.checkAlive 中读取 checkAlive，可从该调用定位这一状态的使用时机。 */
	public boolean isCheckAlive() {
		return checkAlive;
	}
}