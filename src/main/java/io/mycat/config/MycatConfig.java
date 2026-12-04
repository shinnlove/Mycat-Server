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
package io.mycat.config;

import java.io.IOException;
import java.net.StandardSocketOptions;
import java.nio.channels.NetworkChannel;
import java.util.ArrayList;
import java.util.Map;
import java.util.concurrent.locks.ReentrantLock;

import io.mycat.backend.datasource.PhysicalDBNode;
import io.mycat.backend.datasource.PhysicalDBPool;
import io.mycat.config.model.FirewallConfig;
import io.mycat.config.model.SchemaConfig;
import io.mycat.config.model.SystemConfig;
import io.mycat.config.model.UserConfig;
import io.mycat.net.AbstractConnection;
import io.mycat.util.TimeUtil;

/**
 * 保存代理当前采用的系统、用户、逻辑库、物理库节点与池。
 * 路由线程使用 schemas，执行线程再用路由节点名查 dataNodes。
 * @author mycat
 */
public class MycatConfig {
	
	private static final int RELOAD = 1;
	private static final int ROLLBACK = 2;
    private static final int RELOAD_ALL = 3;

	private volatile SystemConfig system;
	private volatile MycatCluster cluster;
	private volatile MycatCluster _cluster;
	private volatile FirewallConfig firewall;
	private volatile FirewallConfig _firewall;
	private volatile Map<String, UserConfig> users;
	private volatile Map<String, UserConfig> _users;
	private volatile Map<String, SchemaConfig> schemas;
	private volatile Map<String, SchemaConfig> _schemas;
	private volatile Map<String, PhysicalDBNode> dataNodes;
	private volatile Map<String, PhysicalDBNode> _dataNodes;
	private volatile Map<String, PhysicalDBPool> dataHosts;
	private volatile Map<String, PhysicalDBPool> _dataHosts;
	private long reloadTime;
	private long rollbackTime;
	private int status;
	private final ReentrantLock lock;

	/**
	 * 首次构造要求 ConfigInitializer 装配物理后端，并把每个主机组使用的数据库名回填给池。
	 * 一个 dataHost 可以服务多个 database。
	 */
	public MycatConfig() {
		
		//读取schema.xml，rule.xml和server.xml
		ConfigInitializer confInit = new ConfigInitializer(true);
		this.system = confInit.getSystem();
		this.users = confInit.getUsers();
		this.schemas = confInit.getSchemas();
		this.dataHosts = confInit.getDataHosts();

		this.dataNodes = confInit.getDataNodes();
		for (PhysicalDBPool dbPool : dataHosts.values()) {
			dbPool.setSchemas(getDataNodeSchemasOfDataHost(dbPool.getHostName()));
		}
		
		this.firewall = confInit.getFirewall();
		this.cluster = confInit.getCluster();
		
		//初始化重加载配置时间
		this.reloadTime = TimeUtil.currentTimeMillis();
		this.rollbackTime = -1L;
		this.status = RELOAD;
		
		//配置加载锁
		this.lock = new ReentrantLock();
	}

	/** 在 FrontendCommandHandler.handle 中读取 system，可从该调用定位这一状态的使用时机。 */
	public SystemConfig getSystem() {
		return system;
	}

	/** 调用现场见 ServerConnectionFactory.getConnection，可从那里追踪本次操作所处的流程。 */
	public void setSocketParams(AbstractConnection con, boolean isFrontChannel)
			throws IOException {
		
		int sorcvbuf = 0;
		int sosndbuf = 0;
		int soNoDelay = 0;
		if ( isFrontChannel ) {
			sorcvbuf = system.getFrontsocketsorcvbuf();
			sosndbuf = system.getFrontsocketsosndbuf();
			soNoDelay = system.getFrontSocketNoDelay();
		} else {
			sorcvbuf = system.getBacksocketsorcvbuf();
			sosndbuf = system.getBacksocketsosndbuf();
			soNoDelay = system.getBackSocketNoDelay();
		}
		
		NetworkChannel channel = con.getChannel();
		channel.setOption(StandardSocketOptions.SO_RCVBUF, sorcvbuf);
		channel.setOption(StandardSocketOptions.SO_SNDBUF, sosndbuf);
		channel.setOption(StandardSocketOptions.TCP_NODELAY, soNoDelay == 1);
		channel.setOption(StandardSocketOptions.SO_REUSEADDR, true);
		channel.setOption(StandardSocketOptions.SO_KEEPALIVE, true);
		
		con.setMaxPacketSize(system.getMaxPacketSize());
		con.setPacketHeaderSize(system.getPacketHeaderSize());
		con.setIdleTimeout(system.getIdleTimeout());
		con.setCharset(system.getCharset());

	}

	/** 在 ServerConnection.execute 中读取 users，可从该调用定位这一状态的使用时机。 */
	public Map<String, UserConfig> getUsers() {
		return users;
	}

	/** 在 RollbackConfig.rollback 中读取 _users，可从该调用定位这一状态的使用时机。 */
	public Map<String, UserConfig> getBackupUsers() {
		return _users;
	}

	/** 读取当前配置或身份可见的数据库集合。 */
	public Map<String, SchemaConfig> getSchemas() {
		return schemas;
	}

	/** 在 RollbackConfig.rollback 中读取 _schemas，可从该调用定位这一状态的使用时机。 */
	public Map<String, SchemaConfig> getBackupSchemas() {
		return _schemas;
	}

	/** 在 NonBlockingSession.kill 中读取 dataNodes，可从该调用定位这一状态的使用时机。 */
	public Map<String, PhysicalDBNode> getDataNodes() {
		return dataNodes;
	}
	
	public void setDataNodes( Map<String, PhysicalDBNode> map) {
		this.dataNodes = map;
	}

	/**
	 * 完成上述计算后以 {@code schemas.toArray(new String[schemas.size()])} 作为此路径的返回值。
	 */
	public String[] getDataNodeSchemasOfDataHost(String dataHost) {
		ArrayList<String> schemas = new ArrayList<String>(30);
		for (PhysicalDBNode dn: dataNodes.values()) {
			if (dn.getDbPool().getHostName().equals(dataHost)) {
				schemas.add(dn.getDatabase());
			}
		}
		return schemas.toArray(new String[schemas.size()]);
	}

	/** 在 RollbackConfig.rollback 中读取 _dataNodes，可从该调用定位这一状态的使用时机。 */
	public Map<String, PhysicalDBNode> getBackupDataNodes() {
		return _dataNodes;
	}

	/** 在 MycatServer.startup 中读取 dataHosts，可从该调用定位这一状态的使用时机。 */
	public Map<String, PhysicalDBPool> getDataHosts() {
		return dataHosts;
	}

	/** 在 RollbackConfig.rollback 中读取 _dataHosts，可从该调用定位这一状态的使用时机。 */
	public Map<String, PhysicalDBPool> getBackupDataHosts() {
		return _dataHosts;
	}

	/** 在 ShowCobarCluster.getRows 中读取 cluster，可从该调用定位这一状态的使用时机。 */
	public MycatCluster getCluster() {
		return cluster;
	}

	/** 在 RollbackConfig.rollback 中读取 _cluster，可从该调用定位这一状态的使用时机。 */
	public MycatCluster getBackupCluster() {
		return _cluster;
	}

	/**
	 * 在 MycatPrivileges.checkFirewallWhiteHostPolicy 中读取 firewall，可从该调用定位这一状态的使用时机。
	 */
	public FirewallConfig getFirewall() {
		return firewall;
	}

	/** 在 RollbackConfig.rollback 中读取 _firewall，可从该调用定位这一状态的使用时机。 */
	public FirewallConfig getBackupFirewall() {
		return _firewall;
	}

	/** 在 CommandPathListener.reload 中读取 lock，可从该调用定位这一状态的使用时机。 */
	public ReentrantLock getLock() {
		return lock;
	}

	/** 在 ShowServer.getRow 中读取 reloadTime，可从该调用定位这一状态的使用时机。 */
	public long getReloadTime() {
		return reloadTime;
	}

	/** 在 ShowServer.getRow 中读取 rollbackTime，可从该调用定位这一状态的使用时机。 */
	public long getRollbackTime() {
		return rollbackTime;
	}

	/** 后续调用可在 MycatConfig.apply 中继续追踪。 */
	public void reload(
			Map<String, UserConfig> newUsers, 
			Map<String, SchemaConfig> newSchemas,
			Map<String, PhysicalDBNode> newDataNodes, 
			Map<String, PhysicalDBPool> newDataHosts, 
			MycatCluster newCluster,
			FirewallConfig newFirewall, 
			boolean reloadAll) {
		
		apply(newUsers, newSchemas, newDataNodes, newDataHosts, newCluster, newFirewall, reloadAll);
		this.reloadTime = TimeUtil.currentTimeMillis();
		this.status = reloadAll?RELOAD_ALL:RELOAD;
	}

	/** 在 RollbackConfig.rollback 中可查到这里的实参和返回后的处理。 */
	public boolean canRollback() {
		if (_users == null || _schemas == null || _dataNodes == null
				|| _dataHosts == null || _cluster == null
				|| _firewall == null || status == ROLLBACK) {
			return false;
		} else {
			return true;
		}
	}

	public void rollback(
			Map<String, UserConfig> users,
			Map<String, SchemaConfig> schemas,
			Map<String, PhysicalDBNode> dataNodes,
			Map<String, PhysicalDBPool> dataHosts, 
			MycatCluster cluster,
			FirewallConfig firewall) {
		
		apply(users, schemas, dataNodes, dataHosts, cluster, firewall, status==RELOAD_ALL);
		this.rollbackTime = TimeUtil.currentTimeMillis();
		this.status = ROLLBACK;
	}

	/** 这段逻辑需要协调共享状态，进入和退出临界区的边界由同一把锁确定。 */
	private void apply(Map<String, UserConfig> newUsers,
			Map<String, SchemaConfig> newSchemas,
			Map<String, PhysicalDBNode> newDataNodes,
			Map<String, PhysicalDBPool> newDataHosts, 
			MycatCluster newCluster,
			FirewallConfig newFirewall,
			boolean isLoadAll) {
		
		final ReentrantLock lock = this.lock;
		lock.lock();
		try {
			
			// old 处理
			// 1、停止老的数据源心跳
			// 2、备份老的数据源配置
			//--------------------------------------------
			if (isLoadAll) {				
				Map<String, PhysicalDBPool> oldDataHosts = this.dataHosts;
				if (oldDataHosts != null) {
					for (PhysicalDBPool oldDbPool : oldDataHosts.values()) {
						if (oldDbPool != null) {
							oldDbPool.stopHeartbeat();
						}
					}
				}
				this._dataNodes = this.dataNodes;
				this._dataHosts = this.dataHosts;
			}
			
			this._users = this.users;
			this._schemas = this.schemas;
			this._cluster = this.cluster;
			this._firewall = this.firewall;

			// new 处理
			// 1、启动新的数据源心跳
			// 2、执行新的配置
			//---------------------------------------------------
			if (isLoadAll) {
				if (newDataHosts != null) {
					for (PhysicalDBPool newDbPool : newDataHosts.values()) {
						if ( newDbPool != null) {
							newDbPool.startHeartbeat();
						}
					}
				}
				this.dataNodes = newDataNodes;
				this.dataHosts = newDataHosts;
			}			
			this.users = newUsers;
			this.schemas = newSchemas;
			this.cluster = newCluster;
			this.firewall = newFirewall;
			
		} finally {
			lock.unlock();
		}
	}	
}