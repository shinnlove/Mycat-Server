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

import java.io.File;
import java.io.IOException;

import io.mycat.config.Isolations;

/**
 * 接收 server.xml 中的系统属性，影响监听、执行线程、缓冲池和路由策略。
 * 属性的 Java 默认值与 XML 覆盖值需要结合查看。
 * 系统基础配置项
 *
 * @author mycat
 */
public final class SystemConfig {

	public static final String SYS_HOME = "MYCAT_HOME";
	private static final int DEFAULT_PORT = 8066;
	private static final int DEFAULT_MANAGER_PORT = 9066;
	private static final String DEFAULT_CHARSET = "utf8";

	private static final String DEFAULT_SQL_PARSER = "druidparser";// fdbparser, druidparser
	private static final short DEFAULT_BUFFER_CHUNK_SIZE = 4096;
	private static final int DEFAULT_BUFFER_POOL_PAGE_SIZE = 512*1024*4;
	private static final short DEFAULT_BUFFER_POOL_PAGE_NUMBER = 64;



	private int removeGraveAccent;
	private int processorBufferLocalPercent;
	private static final int DEFAULT_PROCESSORS = Runtime.getRuntime().availableProcessors();
	private int frontSocketSoRcvbuf = 1024 * 1024;
	private int frontSocketSoSndbuf = 4 * 1024 * 1024;
	private int backSocketSoRcvbuf = 4 * 1024 * 1024;// mysql 5.6
														// net_buffer_length
														// defaut 4M
    
	private final  static String RESERVED_SYSTEM_MEMORY_BYTES = "384m";
	private final static String MEMORY_PAGE_SIZE = "1m";
	private final static String SPILLS_FILE_BUFFER_SIZE = "2K";
	private final static String DATANODE_SORTED_TEMP_DIR = "datanode";
	private int backSocketSoSndbuf = 1024 * 1024;
	private int frontSocketNoDelay = 1; // 0=false
	private int backSocketNoDelay = 1; // 1=true
	public static final int DEFAULT_POOL_SIZE = 128;// 保持后端数据通道的默认最大值
	public static final long  DEFAULT_IDLE_TIMEOUT = 30 * 60 * 1000L;
	public static final long  DEFAULT_AUTH_TIMEOUT = 15 * 1000L;
	private static final long DEFAULT_PROCESSOR_CHECK_PERIOD = 1 * 1000L;
	private static final long DEFAULT_DATANODE_IDLE_CHECK_PERIOD = 5 * 60 * 1000L; //连接空闲检查
	private static final long DEFAULT_DATANODE_HEARTBEAT_PERIOD = 10 * 1000L;  //心跳检查周期
	private static final long DEFAULT_CLUSTER_HEARTBEAT_PERIOD = 5 * 1000L;
	private static final long DEFAULT_CLUSTER_HEARTBEAT_TIMEOUT = 10 * 1000L;
	private static final int  DEFAULT_CLUSTER_HEARTBEAT_RETRY = 10;
	private static final int  DEFAULT_MAX_LIMIT = 100;
	private static final String  DEFAULT_CLUSTER_HEARTBEAT_USER = "_HEARTBEAT_USER_";
	private static final String  DEFAULT_CLUSTER_HEARTBEAT_PASS = "_HEARTBEAT_PASS_";
	private static final int     DEFAULT_PARSER_COMMENT_VERSION = 50148;
	private static final int     DEFAULT_SQL_RECORD_COUNT = 10;
	private static final boolean DEFAULT_USE_ZK_SWITCH = false;
	private static final int     DEFAULT_MAX_PREPAREDSTMT_COUNT = 16382;
	private int maxStringLiteralLength = 65535;
	private int frontWriteQueueSize = 2048;
	private String bindIp = "0.0.0.0";
	private String fakeMySQLVersion = null;
	private int serverPort;
	private int managerPort;
	private String charset;
	private int processors;
	private int processorExecutor;
	private int timerExecutor;
	private int managerExecutor;
	private int serverBacklog = 2048;
	private long idleTimeout;
	private long authTimeout;
	private int catletClassCheckSeconds = 60;
	// sql execute timeout (second)
	private long sqlExecuteTimeout = 300;
	private long processorCheckPeriod;
	private long dataNodeIdleCheckPeriod;
	private long dataNodeHeartbeatPeriod;
	private String clusterHeartbeatUser;
	private String clusterHeartbeatPass;
	private long clusterHeartbeatPeriod;
	private long clusterHeartbeatTimeout;
	private int clusterHeartbeatRetry;
	private int txIsolation;
	private int parserCommentVersion;
	private int sqlRecordCount;
	private String sequnceHandlerPattern = SEQUENCEHANDLER_PATTERN;

	/**
	 * 预处理占位符最大数量
	 */
	private int maxPreparedStmtCount;

	// a page size
	private int bufferPoolPageSize;

	//minimum allocation unit
	private short bufferPoolChunkSize;
	
	// buffer pool page number 
	private short bufferPoolPageNumber;
	
	//大结果集阈值，默认512kb
	private int maxResultSet=512*1024;
	//大结果集拒绝策略次数过滤限制,默认10次
	private int bigResultSizeSqlCount=10;
	//大结果集拒绝策咯，bufferpool使用率阈值(0-100)，默认80%
	private int  bufferUsagePercent=80;
	//大结果集保护策咯，0:不开启,1:级别1为在当前mucat bufferpool
	//使用率大于bufferUsagePercent阈值时，拒绝超过defaultBigResultSizeSqlCount
	//sql次数阈值并且符合超过大结果集阈值maxResultSet的所有sql
	//默认值0
	private int  flowControlRejectStrategy=0;
	//清理大结果集记录周期
	private long clearBigSqLResultSetMapMs=10*60*1000;

	private int defaultMaxLimit = DEFAULT_MAX_LIMIT;
	public static final int SEQUENCEHANDLER_LOCALFILE = 0;
	public static final int SEQUENCEHANDLER_MYSQLDB = 1;
	public static final int SEQUENCEHANDLER_LOCAL_TIME = 2;
	public static final int SEQUENCEHANDLER_ZK_DISTRIBUTED = 3;
	public static final int SEQUENCEHANDLER_ZK_GLOBAL_INCREMENT = 4;
	public static final int SEQUENCEHANDLER_DEF_GLOBAL_INCREMENT = 5;
	public static String sequenceHanlderClass = null;
	public static final String SEQUENCEHANDLER_PATTERN = "(?:(\\s*next\\s+value\\s+for\\s*MYCATSEQ_(\\w+))(,|\\)|\\s)*)+";
	
	private final int DEFAULT_SEQUNCE_MYSQL_RETRY_COUT=4;  //mysql全局序列默认重试次数
	private final long DEFAULT_SEQUNCE_MYSQL_WATI_TIME=10 * 1000;//mysql db方式默认等待时间

	private int sequnceMySqlRetryCount = DEFAULT_SEQUNCE_MYSQL_RETRY_COUT;
	private long sequnceMySqlWaitTime = DEFAULT_SEQUNCE_MYSQL_WATI_TIME;
	private int ignoreUnknownCommand = 0;//io/mycat/net/handler/FrontendCommandHandler.java:忽略未知命令
	
	
	/*
	 * 注意！！！ 目前mycat支持的MySQL版本，如果后续有新的MySQL版本,请添加到此数组， 对于MySQL的其他分支，
	 * 比如MariaDB目前版本号已经到10.1.x，但是其驱动程序仍然兼容官方的MySQL,因此这里版本号只需要MySQL官方的版本号即可。
	 */
	public static final String[] MySQLVersions = { "5.5", "5.6", "5.7" };
	private int sequenceHandlerType = SEQUENCEHANDLER_LOCALFILE;
	private String sqlInterceptor = "io.mycat.server.interceptor.impl.DefaultSqlInterceptor";
	private String sqlInterceptorType = "select";
	private String sqlInterceptorFile = System.getProperty("user.dir")+"/logs/sql.txt";
	public static final int MUTINODELIMIT_SMALL_DATA = 0;
	public static final int MUTINODELIMIT_LAR_DATA = 1;
	private int mutiNodeLimitType = MUTINODELIMIT_SMALL_DATA;

	public static final int MUTINODELIMIT_PATCH_SIZE = 100;
	private int mutiNodePatchSize = MUTINODELIMIT_PATCH_SIZE;

	private String defaultSqlParser = DEFAULT_SQL_PARSER;
	private int usingAIO = 0;
	private int packetHeaderSize = 4;
	private int maxPacketSize = 16 * 1024 * 1024;
	private int mycatNodeId=1;
	private int useCompression =0;	
	private int useSqlStat = 1;
	//子查询中存在关联查询的情况下,检查关联字段中是否有分片字段 .默认 false
	private boolean subqueryRelationshipCheck = false;
	
	// 是否使用HandshakeV10Packet来与client进行通讯, 1:是 , 0:否(使用HandshakePacket)
	// 使用HandshakeV10Packet为的是兼容高版本的jdbc驱动, 后期稳定下来考虑全部采用HandshakeV10Packet来通讯
	private int useHandshakeV10 = 0;

	//处理分布式事务开关，默认为不过滤分布式事务
	private int handleDistributedTransactions = 0;

	private int checkTableConsistency = 0;
	private long checkTableConsistencyPeriod = CHECKTABLECONSISTENCYPERIOD;
	private final static long CHECKTABLECONSISTENCYPERIOD = 1 * 60 * 1000;

	private int processorBufferPoolType = 0;

	// 全局表一致性检测任务，默认24小时调度一次
	private static final long DEFAULT_GLOBAL_TABLE_CHECK_PERIOD = 24 * 60 * 60 * 1000L;
	private int useGlobleTableCheck = 1;	// 全局表一致性检查开关
	
	private long glableTableCheckPeriod;

	// 如果为true的话 严格遵守隔离级别,不会在仅仅只有select语句的时候在事务中切换连接
	private boolean strictTxIsolation = false;
	/**
	 * Mycat 使用 Off Heap For Merge/Order/Group/Limit计算相关参数
	 */


	/**
	 * 是否启用Off Heap for Merge  1-启用，0-不启用
	 */
	private int useOffHeapForMerge;

	/**
	 *页大小,对应MemoryBlock的大小，单位为M
	 */
	private String memoryPageSize;


	/**
	 * DiskRowWriter写磁盘是临时写Buffer，单位为K
	 */
	private String spillsFileBufferSize;

	/**
	 * 启用结果集流输出，不经过merge模块,
	 */
	private int useStreamOutput;

	/**
	 * 该变量仅在Merge使用On Heap
	 * 内存方式时起作用，如果使用Off Heap内存方式
	 * 那么可以认为-Xmx就是系统预留内存。
	 * 在On Heap上给系统预留的内存，
	 * 主要供新小对象创建，JAVA简单数据结构使用
	 * 以保证在On Heap上大结果集计算时情况，能快速响应其他
	 * 连接操作。
	 */
	private String systemReserveMemorySize;

	private String XARecoveryLogBaseDir;

	private String XARecoveryLogBaseName;

	/**
	 * 排序时，内存不够时，将已经排序的结果集
	 * 写入到临时目录
	 */
	private String dataNodeSortedTempDir;

	/**
	 * 是否启用zk切换
	 */
	private boolean	useZKSwitch=DEFAULT_USE_ZK_SWITCH;

	
 	/**
 	 * huangyiming add
	 * 无密码登陆标示, 0:否,1:是,默认为0
	 */
	private int nonePasswordLogin = DEFAULT_NONEPASSWORDLOGIN ;

	private final static int DEFAULT_NONEPASSWORDLOGIN = 0;

	private int parallExecute;
	
    private boolean enableWriteQueueFlowControl;// 写队列流量控制
    private int writeQueueStopThreshold;// 写队列停止写入阈值
    private int writeQueueRecoverThreshold;// 写队列恢复写入阈值

	public String getDefaultSqlParser() {
		return defaultSqlParser;
	}

	/** 更新启动时用来选择路由策略的解析器名。 */
	public void setDefaultSqlParser(String defaultSqlParser) {
		this.defaultSqlParser = defaultSqlParser;
	}

	/**
	 * 构造时保留 serverPort、managerPort、charset、processors、bufferPoolPageSize，这些值随同一实例传给后续操作。
	 */
	public SystemConfig() {
		this.serverPort = DEFAULT_PORT;
		this.managerPort = DEFAULT_MANAGER_PORT;
		this.charset = DEFAULT_CHARSET;
		this.processors = DEFAULT_PROCESSORS;
		this.bufferPoolPageSize = DEFAULT_BUFFER_POOL_PAGE_SIZE;
		this.bufferPoolChunkSize = DEFAULT_BUFFER_CHUNK_SIZE;
		
		/**
		 * 大结果集时 需增大 network buffer pool pages.
		 */
		this.bufferPoolPageNumber = (short) (DEFAULT_PROCESSORS*20);

		this.processorExecutor = (DEFAULT_PROCESSORS != 1) ? DEFAULT_PROCESSORS * 2 : 4;
		this.managerExecutor = 2;

		this.processorBufferLocalPercent = 100;
		this.timerExecutor = 2;
		this.idleTimeout = DEFAULT_IDLE_TIMEOUT;
		this.authTimeout = DEFAULT_AUTH_TIMEOUT;
		this.processorCheckPeriod = DEFAULT_PROCESSOR_CHECK_PERIOD;
		this.dataNodeIdleCheckPeriod = DEFAULT_DATANODE_IDLE_CHECK_PERIOD;
		this.dataNodeHeartbeatPeriod = DEFAULT_DATANODE_HEARTBEAT_PERIOD;
		this.clusterHeartbeatUser = DEFAULT_CLUSTER_HEARTBEAT_USER;
		this.clusterHeartbeatPass = DEFAULT_CLUSTER_HEARTBEAT_PASS;
		this.clusterHeartbeatPeriod = DEFAULT_CLUSTER_HEARTBEAT_PERIOD;
		this.clusterHeartbeatTimeout = DEFAULT_CLUSTER_HEARTBEAT_TIMEOUT;
		this.clusterHeartbeatRetry = DEFAULT_CLUSTER_HEARTBEAT_RETRY;
		this.txIsolation = Isolations.REPEATED_READ;
		this.parserCommentVersion = DEFAULT_PARSER_COMMENT_VERSION;
		this.sqlRecordCount = DEFAULT_SQL_RECORD_COUNT;
		this.glableTableCheckPeriod = DEFAULT_GLOBAL_TABLE_CHECK_PERIOD;
		this.useOffHeapForMerge = 0;
		this.memoryPageSize = MEMORY_PAGE_SIZE;
		this.spillsFileBufferSize = SPILLS_FILE_BUFFER_SIZE;
		this.useStreamOutput = 0;
		this.systemReserveMemorySize = RESERVED_SYSTEM_MEMORY_BYTES;
		this.dataNodeSortedTempDir = System.getProperty("user.dir");
		this.XARecoveryLogBaseDir = SystemConfig.getHomePath()+"/tmlogs/";
		this.XARecoveryLogBaseName ="tmlog";

		this.maxPreparedStmtCount = DEFAULT_MAX_PREPAREDSTMT_COUNT;
		this.ignoreUnknownCommand = 0;
		this.parallExecute = 0;
		this.removeGraveAccent = 1;

        // 流量控制相关
        this.enableWriteQueueFlowControl = false;
        this.writeQueueStopThreshold = 10 * 1024;
        this.writeQueueRecoverThreshold = 512;
	}

	/**
	 * 配置属性 maxPreparedStmtCount 的 JavaBean 写入口，装配完成后由使用这份 SystemConfig 的组件读取。
	 */
	public void setMaxPreparedStmtCount(int maxPreparedStmtCount){
		this.maxPreparedStmtCount = maxPreparedStmtCount;
	}

	/**
	 * 在 ServerConnectionFactory.getConnection 中读取 maxPreparedStmtCount，可从该调用定位这一状态的使用时机。
	 */
	public int getMaxPreparedStmtCount(){
		return this.maxPreparedStmtCount;
	}

	/** 在 MyCatMemory 的构造器 中读取 dataNodeSortedTempDir，可从该调用定位这一状态的使用时机。 */
	public String getDataNodeSortedTempDir() {
		return dataNodeSortedTempDir;
	}

	/** 读取是否启用堆外结果归并路径。 */
	public int getUseOffHeapForMerge() {
		return useOffHeapForMerge;
	}

	/** 更新是否启用堆外结果归并路径。 */
	public void setUseOffHeapForMerge(int useOffHeapForMerge) {
		this.useOffHeapForMerge = useOffHeapForMerge;
	}

	/** 在 MyCatMemory 的构造器 中读取 memoryPageSize，可从该调用定位这一状态的使用时机。 */
	public String getMemoryPageSize() {
		return memoryPageSize;
	}

	/** 配置属性 memoryPageSize 的 JavaBean 写入口，装配完成后由使用这份 SystemConfig 的组件读取。 */
	public void setMemoryPageSize(String memoryPageSize) {
		this.memoryPageSize = memoryPageSize;
	}

	/** 在 MyCatMemory 的构造器 中读取 spillsFileBufferSize，可从该调用定位这一状态的使用时机。 */
	public String getSpillsFileBufferSize() {
		return spillsFileBufferSize;
	}

	/**
	 * 配置属性 spillsFileBufferSize 的 JavaBean 写入口，装配完成后由使用这份 SystemConfig 的组件读取。
	 */
	public void setSpillsFileBufferSize(String spillsFileBufferSize) {
		this.spillsFileBufferSize = spillsFileBufferSize;
	}

	/** 在 DataMergeService.onRowMetaData 中读取 useStreamOutput，可从该调用定位这一状态的使用时机。 */
	public int getUseStreamOutput() {
		return useStreamOutput;
	}

	/** 配置属性 useStreamOutput 的 JavaBean 写入口，装配完成后由使用这份 SystemConfig 的组件读取。 */
	public void setUseStreamOutput(int useStreamOutput) {
		this.useStreamOutput = useStreamOutput;
	}

	/** 在 MyCatMemory 的构造器 中读取 systemReserveMemorySize，可从该调用定位这一状态的使用时机。 */
	public String getSystemReserveMemorySize() {
		return systemReserveMemorySize;
	}

	/**
	 * 配置属性 systemReserveMemorySize 的 JavaBean 写入口，装配完成后由使用这份 SystemConfig 的组件读取。
	 */
	public void setSystemReserveMemorySize(String systemReserveMemorySize) {
		this.systemReserveMemorySize = systemReserveMemorySize;
	}

	/** 在 MycatServer.isUseZkSwitch 中读取 useZKSwitch，可从该调用定位这一状态的使用时机。 */
	public boolean isUseZKSwitch() {
		return useZKSwitch;
	}

	/** 配置属性 useZKSwitch 的 JavaBean 写入口，装配完成后由使用这份 SystemConfig 的组件读取。 */
	public void setUseZKSwitch(boolean useZKSwitch) {
		this.useZKSwitch = useZKSwitch;
	}

	/** 在 FileSystemRepository.init 中读取 XARecoveryLogBaseDir，可从该调用定位这一状态的使用时机。 */
	public String getXARecoveryLogBaseDir() {
		return XARecoveryLogBaseDir;
	}

	/**
	 * 配置属性 xARecoveryLogBaseDir 的 JavaBean 写入口，装配完成后由使用这份 SystemConfig 的组件读取。
	 */
	public void setXARecoveryLogBaseDir(String XARecoveryLogBaseDir) {
		this.XARecoveryLogBaseDir = XARecoveryLogBaseDir;
	}

	/**
	 * 在 FileSystemRepository.init 中读取 XARecoveryLogBaseName，可从该调用定位这一状态的使用时机。
	 */
	public String getXARecoveryLogBaseName() {
		return XARecoveryLogBaseName;
	}

	/**
	 * 配置属性 xARecoveryLogBaseName 的 JavaBean 写入口，装配完成后由使用这份 SystemConfig 的组件读取。
	 */
	public void setXARecoveryLogBaseName(String XARecoveryLogBaseName) {
		this.XARecoveryLogBaseName = XARecoveryLogBaseName;
	}

	/** 在 MycatServer.startup 中读取 useGlobleTableCheck，可从该调用定位这一状态的使用时机。 */
	public int getUseGlobleTableCheck() {
		return useGlobleTableCheck;
	}

	/** 配置属性 useGlobleTableCheck 的 JavaBean 写入口，装配完成后由使用这份 SystemConfig 的组件读取。 */
	public void setUseGlobleTableCheck(int useGlobleTableCheck) {
		this.useGlobleTableCheck = useGlobleTableCheck;
	}

	public long getGlableTableCheckPeriod() {
		return glableTableCheckPeriod;
	}

	/**
	 * 配置属性 glableTableCheckPeriod 的 JavaBean 写入口，装配完成后由使用这份 SystemConfig 的组件读取。
	 */
	public void setGlableTableCheckPeriod(long glableTableCheckPeriod) {
		this.glableTableCheckPeriod = glableTableCheckPeriod;
	}

	/** 在 MycatServer 的构造器 中读取 sqlInterceptor，可从该调用定位这一状态的使用时机。 */
	public String getSqlInterceptor() {
		return sqlInterceptor;
	}

	/** 配置属性 sqlInterceptor 的 JavaBean 写入口，装配完成后由使用这份 SystemConfig 的组件读取。 */
	public void setSqlInterceptor(String sqlInterceptor) {
		this.sqlInterceptor = sqlInterceptor;
	}

	/** 在 ConfigInitializer 的构造器 中读取 sequenceHandlerType，可从该调用定位这一状态的使用时机。 */
	public int getSequenceHandlerType() {
		return sequenceHandlerType;
	}

	/** 配置属性 sequenceHandlerType 的 JavaBean 写入口，装配完成后由使用这份 SystemConfig 的组件读取。 */
	public void setSequenceHandlerType(int sequenceHandlerType) {
		this.sequenceHandlerType = sequenceHandlerType;
	}

	/** 在 ShowSysParam.execute 中读取 packetHeaderSize，可从该调用定位这一状态的使用时机。 */
	public int getPacketHeaderSize() {
		return packetHeaderSize;
	}

	/** 配置属性 packetHeaderSize 的 JavaBean 写入口，装配完成后由使用这份 SystemConfig 的组件读取。 */
	public void setPacketHeaderSize(int packetHeaderSize) {
		this.packetHeaderSize = packetHeaderSize;
	}

	/** 在 ShowSysParam.execute 中读取 maxPacketSize，可从该调用定位这一状态的使用时机。 */
	public int getMaxPacketSize() {
		return maxPacketSize;
	}

	/** 在 MycatServer 的构造器 中读取 catletClassCheckSeconds，可从该调用定位这一状态的使用时机。 */
	public int getCatletClassCheckSeconds() {
		return catletClassCheckSeconds;
	}

	/**
	 * 配置属性 catletClassCheckSeconds 的 JavaBean 写入口，装配完成后由使用这份 SystemConfig 的组件读取。
	 */
	public void setCatletClassCheckSeconds(int catletClassCheckSeconds) {
		this.catletClassCheckSeconds = catletClassCheckSeconds;
	}

	/** 配置属性 maxPacketSize 的 JavaBean 写入口，装配完成后由使用这份 SystemConfig 的组件读取。 */
	public void setMaxPacketSize(int maxPacketSize) {
		this.maxPacketSize = maxPacketSize;
	}

	public int getFrontWriteQueueSize() {
		return frontWriteQueueSize;
	}

	/** 配置属性 frontWriteQueueSize 的 JavaBean 写入口，装配完成后由使用这份 SystemConfig 的组件读取。 */
	public void setFrontWriteQueueSize(int frontWriteQueueSize) {
		this.frontWriteQueueSize = frontWriteQueueSize;
	}

	/** 读取前端业务和管理监听器绑定的地址。 */
	public String getBindIp() {
		return bindIp;
	}

	/** 更新前端业务和管理监听器绑定的地址。 */
	public void setBindIp(String bindIp) {
		this.bindIp = bindIp;
	}

	public int getDefaultMaxLimit() {
		return defaultMaxLimit;
	}

	/** 配置属性 defaultMaxLimit 的 JavaBean 写入口，装配完成后由使用这份 SystemConfig 的组件读取。 */
	public void setDefaultMaxLimit(int defaultMaxLimit) {
		this.defaultMaxLimit = defaultMaxLimit;
	}

	/** 在 MycatServer 的构造器 中可查到这里的实参和返回后的处理。 */
	public static String getHomePath() {
		String home = System.getProperty(SystemConfig.SYS_HOME);
		if (home != null
				&& home.endsWith(File.pathSeparator)) {
				home = home.substring(0, home.length() - 1);
				System.setProperty(SystemConfig.SYS_HOME, home);
		}

		// MYCAT_HOME为空，默认尝试设置为当前目录或上级目录。BEN
		if(home == null) {
			try {
				String path = new File("..").getCanonicalPath().replaceAll("\\\\", "/");
				File conf = new File(path+"/conf");
				if(conf.exists() && conf.isDirectory()) {
					home = path;
				} else {
					path = new File(".").getCanonicalPath().replaceAll("\\\\", "/");
					conf = new File(path+"/conf");
					if(conf.exists() && conf.isDirectory()) {
						home = path;
					}
				}

				if (home != null) {
					System.setProperty(SystemConfig.SYS_HOME, home);
				}
			} catch (IOException e) {
				// 如出错，则忽略。
			}
		}

		return home;
	}
	
	// 是否使用SQL统计
	public int getUseSqlStat() 
	{
		return useSqlStat;
	}
	
	/** 更新是否收集 SQL 执行统计的开关。 */
	public void setUseSqlStat(int useSqlStat) 
	{
		this.useSqlStat = useSqlStat;
	}

	/** 在 MySQLConnection.initClientFlags 中读取 useCompression，可从该调用定位这一状态的使用时机。 */
	public int getUseCompression()
	{
		return useCompression;
	}

	/** 配置属性 useCompression 的 JavaBean 写入口，装配完成后由使用这份 SystemConfig 的组件读取。 */
	public void setUseCompression(int useCompression)
	{
		this.useCompression = useCompression;
	}

	/** 在 ShowSysParam.execute 中读取 charset，可从该调用定位这一状态的使用时机。 */
	public String getCharset() {
		return charset;
	}

	/** 配置属性 charset 的 JavaBean 写入口，装配完成后由使用这份 SystemConfig 的组件读取。 */
	public void setCharset(String charset) {
		this.charset = charset;
	}

	/** 在 XMLServerLoader.loadSystem 中读取 fakeMySQLVersion，可从该调用定位这一状态的使用时机。 */
	public String getFakeMySQLVersion() {
		return fakeMySQLVersion;
	}

	/** 配置属性 fakeMySQLVersion 的 JavaBean 写入口，装配完成后由使用这份 SystemConfig 的组件读取。 */
	public void setFakeMySQLVersion(String mysqlVersion) {
		this.fakeMySQLVersion = mysqlVersion;
	}

	/** 读取应用使用 MySQL 客户端连接代理的业务端口。 */
	public int getServerPort() {
		return serverPort;
	}

	/** 更新应用使用 MySQL 客户端连接代理的业务端口。 */
	public void setServerPort(int serverPort) {
		this.serverPort = serverPort;
	}

	/** 读取接收代理管理命令的独立监听端口。 */
	public int getManagerPort() {
		return managerPort;
	}

	/** 更新接收代理管理命令的独立监听端口。 */
	public void setManagerPort(int managerPort) {
		this.managerPort = managerPort;
	}

	/** 读取启动时创建的网络处理器数量。 */
	public int getProcessors() {
		return processors;
	}

	/** 更新启动时创建的网络处理器数量。 */
	public void setProcessors(int processors) {
		this.processors = processors;
	}

	/** 读取业务工作线程池的配置大小。 */
	public int getProcessorExecutor() {
		return processorExecutor;
	}

	/** 更新业务工作线程池的配置大小。 */
	public void setProcessorExecutor(int processorExecutor) {
		this.processorExecutor = processorExecutor;
	}

	public int getManagerExecutor() {
		return managerExecutor;
	}

	/** 配置属性 managerExecutor 的 JavaBean 写入口，装配完成后由使用这份 SystemConfig 的组件读取。 */
	public void setManagerExecutor(int managerExecutor) {
		this.managerExecutor = managerExecutor;
	}

	/** 在 MycatServer.startup 中读取 timerExecutor，可从该调用定位这一状态的使用时机。 */
	public int getTimerExecutor() {
		return timerExecutor;
	}

	/** 配置属性 timerExecutor 的 JavaBean 写入口，装配完成后由使用这份 SystemConfig 的组件读取。 */
	public void setTimerExecutor(int timerExecutor) {
		this.timerExecutor = timerExecutor;
	}

	/** 在 MycatServer.startup 中读取 serverBacklog，可从该调用定位这一状态的使用时机。 */
	public int getServerBacklog() {
		return serverBacklog;
	}

	/** 配置属性 serverBacklog 的 JavaBean 写入口，装配完成后由使用这份 SystemConfig 的组件读取。 */
	public void setServerBacklog(int serverBacklog) {
		this.serverBacklog = serverBacklog;
	}

	/** 读取空闲检查使用的超时设置。 */
	public long getIdleTimeout() {
		return idleTimeout;
	}

	/** 更新空闲检查使用的超时设置。 */
	public void setIdleTimeout(long idleTimeout) {
		this.idleTimeout = idleTimeout;
	}

	/**
	 * 在 ServerConnectionFactory.getConnection 中读取 authTimeout，可从该调用定位这一状态的使用时机。
	 */
	public long getAuthTimeout() {
		return authTimeout;
	}

	/** 配置属性 authTimeout 的 JavaBean 写入口，装配完成后由使用这份 SystemConfig 的组件读取。 */
	public void setAuthTimeout(long authTimeout) {
		this.authTimeout = authTimeout;
	}

	/** 在 MycatServer.startup 中读取 processorCheckPeriod，可从该调用定位这一状态的使用时机。 */
	public long getProcessorCheckPeriod() {
		return processorCheckPeriod;
	}

	/**
	 * 配置属性 processorCheckPeriod 的 JavaBean 写入口，装配完成后由使用这份 SystemConfig 的组件读取。
	 */
	public void setProcessorCheckPeriod(long processorCheckPeriod) {
		this.processorCheckPeriod = processorCheckPeriod;
	}

	/** 在 MycatServer.startup 中读取 dataNodeIdleCheckPeriod，可从该调用定位这一状态的使用时机。 */
	public long getDataNodeIdleCheckPeriod() {
		return dataNodeIdleCheckPeriod;
	}

	/**
	 * 配置属性 dataNodeIdleCheckPeriod 的 JavaBean 写入口，装配完成后由使用这份 SystemConfig 的组件读取。
	 */
	public void setDataNodeIdleCheckPeriod(long dataNodeIdleCheckPeriod) {
		this.dataNodeIdleCheckPeriod = dataNodeIdleCheckPeriod;
	}

	/** 在 MycatServer.startup 中读取 dataNodeHeartbeatPeriod，可从该调用定位这一状态的使用时机。 */
	public long getDataNodeHeartbeatPeriod() {
		return dataNodeHeartbeatPeriod;
	}

	/**
	 * 配置属性 dataNodeHeartbeatPeriod 的 JavaBean 写入口，装配完成后由使用这份 SystemConfig 的组件读取。
	 */
	public void setDataNodeHeartbeatPeriod(long dataNodeHeartbeatPeriod) {
		this.dataNodeHeartbeatPeriod = dataNodeHeartbeatPeriod;
	}

	/**
	 * 在 MycatPrivileges.getPassword 中读取 clusterHeartbeatUser，可从该调用定位这一状态的使用时机。
	 */
	public String getClusterHeartbeatUser() {
		return clusterHeartbeatUser;
	}

	/**
	 * 配置属性 clusterHeartbeatUser 的 JavaBean 写入口，装配完成后由使用这份 SystemConfig 的组件读取。
	 */
	public void setClusterHeartbeatUser(String clusterHeartbeatUser) {
		this.clusterHeartbeatUser = clusterHeartbeatUser;
	}

	/** 在 NIOProcessor.backendCheck 中读取 sqlExecuteTimeout，可从该调用定位这一状态的使用时机。 */
	public long getSqlExecuteTimeout() {
		return sqlExecuteTimeout;
	}

	/** 配置属性 sqlExecuteTimeout 的 JavaBean 写入口，装配完成后由使用这份 SystemConfig 的组件读取。 */
	public void setSqlExecuteTimeout(long sqlExecuteTimeout) {
		this.sqlExecuteTimeout = sqlExecuteTimeout;
	}

	/**
	 * 在 MycatPrivileges.getPassword 中读取 clusterHeartbeatPass，可从该调用定位这一状态的使用时机。
	 */
	public String getClusterHeartbeatPass() {
		return clusterHeartbeatPass;
	}

	/**
	 * 配置属性 clusterHeartbeatPass 的 JavaBean 写入口，装配完成后由使用这份 SystemConfig 的组件读取。
	 */
	public void setClusterHeartbeatPass(String clusterHeartbeatPass) {
		this.clusterHeartbeatPass = clusterHeartbeatPass;
	}

	public long getClusterHeartbeatPeriod() {
		return clusterHeartbeatPeriod;
	}

	/**
	 * 配置属性 clusterHeartbeatPeriod 的 JavaBean 写入口，装配完成后由使用这份 SystemConfig 的组件读取。
	 */
	public void setClusterHeartbeatPeriod(long clusterHeartbeatPeriod) {
		this.clusterHeartbeatPeriod = clusterHeartbeatPeriod;
	}

	public long getClusterHeartbeatTimeout() {
		return clusterHeartbeatTimeout;
	}

	/**
	 * 配置属性 clusterHeartbeatTimeout 的 JavaBean 写入口，装配完成后由使用这份 SystemConfig 的组件读取。
	 */
	public void setClusterHeartbeatTimeout(long clusterHeartbeatTimeout) {
		this.clusterHeartbeatTimeout = clusterHeartbeatTimeout;
	}

	/** 读取前端套接字的接收缓冲设置。 */
	public int getFrontsocketsorcvbuf() {
		return frontSocketSoRcvbuf;
	}

	/** 读取前端套接字的发送缓冲设置。 */
	public int getFrontsocketsosndbuf() {
		return frontSocketSoSndbuf;
	}

	/** 读取后端套接字的接收缓冲设置。 */
	public int getBacksocketsorcvbuf() {
		return backSocketSoRcvbuf;
	}

	/** 读取后端套接字的发送缓冲设置。 */
	public int getBacksocketsosndbuf() {
		return backSocketSoSndbuf;
	}

	public int getClusterHeartbeatRetry() {
		return clusterHeartbeatRetry;
	}

	/**
	 * 配置属性 clusterHeartbeatRetry 的 JavaBean 写入口，装配完成后由使用这份 SystemConfig 的组件读取。
	 */
	public void setClusterHeartbeatRetry(int clusterHeartbeatRetry) {
		this.clusterHeartbeatRetry = clusterHeartbeatRetry;
	}

	/** 读取同后端连接同步的事务隔离级别。 */
	public int getTxIsolation() {
		return txIsolation;
	}

	/** 更新同后端连接同步的事务隔离级别。 */
	public void setTxIsolation(int txIsolation) {
		this.txIsolation = txIsolation;
	}

	public int getParserCommentVersion() {
		return parserCommentVersion;
	}

	/**
	 * 配置属性 parserCommentVersion 的 JavaBean 写入口，装配完成后由使用这份 SystemConfig 的组件读取。
	 */
	public void setParserCommentVersion(int parserCommentVersion) {
		this.parserCommentVersion = parserCommentVersion;
	}

	/** 在 MycatServer 的构造器 中读取 sqlRecordCount，可从该调用定位这一状态的使用时机。 */
	public int getSqlRecordCount() {
		return sqlRecordCount;
	}

	/** 配置属性 sqlRecordCount 的 JavaBean 写入口，装配完成后由使用这份 SystemConfig 的组件读取。 */
	public void setSqlRecordCount(int sqlRecordCount) {
		this.sqlRecordCount = sqlRecordCount;
	}


	/** 读取缓冲池页内分配单元大小。 */
	public short getBufferPoolChunkSize() {
		return bufferPoolChunkSize;
	}

	/** 更新缓冲池页内分配单元大小。 */
	public void setBufferPoolChunkSize(short bufferPoolChunkSize) {
		this.bufferPoolChunkSize = bufferPoolChunkSize;
	}
	
	/** 在 UserStat.update 中读取 maxResultSet，可从该调用定位这一状态的使用时机。 */
	public int getMaxResultSet() {
		return maxResultSet;
	}

	/** 配置属性 maxResultSet 的 JavaBean 写入口，装配完成后由使用这份 SystemConfig 的组件读取。 */
	public void setMaxResultSet(int maxResultSet) {
		this.maxResultSet = maxResultSet;
	}

	public int getBigResultSizeSqlCount() {
		return bigResultSizeSqlCount;
	}

	/**
	 * 配置属性 bigResultSizeSqlCount 的 JavaBean 写入口，装配完成后由使用这份 SystemConfig 的组件读取。
	 */
	public void setBigResultSizeSqlCount(int bigResultSizeSqlCount) {
		this.bigResultSizeSqlCount = bigResultSizeSqlCount;
	}

	public int getBufferUsagePercent() {
		return bufferUsagePercent;
	}

	/** 配置属性 bufferUsagePercent 的 JavaBean 写入口，装配完成后由使用这份 SystemConfig 的组件读取。 */
	public void setBufferUsagePercent(int bufferUsagePercent) {
		this.bufferUsagePercent = bufferUsagePercent;
	}

	public int getFlowControlRejectStrategy() {
		return flowControlRejectStrategy;
	}

	/**
	 * 配置属性 flowControlRejectStrategy 的 JavaBean 写入口，装配完成后由使用这份 SystemConfig 的组件读取。
	 */
	public void setFlowControlRejectStrategy(int flowControlRejectStrategy) {
		this.flowControlRejectStrategy = flowControlRejectStrategy;
	}

	/** 在 MycatServer.startup 中读取 clearBigSqLResultSetMapMs，可从该调用定位这一状态的使用时机。 */
	public long getClearBigSqLResultSetMapMs() {
		return clearBigSqLResultSetMapMs;
	}

	/**
	 * 配置属性 clearBigSqLResultSetMapMs 的 JavaBean 写入口，装配完成后由使用这份 SystemConfig 的组件读取。
	 */
	public void setClearBigSqLResultSetMapMs(long clearBigSqLResultSetMapMs) {
		this.clearBigSqLResultSetMapMs = clearBigSqLResultSetMapMs;
	}

	/** 读取缓冲池每页大小，按字节计。 */
	public int getBufferPoolPageSize() {
		return bufferPoolPageSize;
	}

	/** 更新缓冲池每页大小，按字节计。 */
	public void setBufferPoolPageSize(int bufferPoolPageSize) {
		this.bufferPoolPageSize = bufferPoolPageSize;
	}

	/** 读取缓冲池创建时分配的页数。 */
	public short getBufferPoolPageNumber() {
		return bufferPoolPageNumber;
	}

	/** 更新缓冲池创建时分配的页数。 */
	public void setBufferPoolPageNumber(short bufferPoolPageNumber) {
		this.bufferPoolPageNumber = bufferPoolPageNumber;
	}

	public int getFrontSocketSoRcvbuf() {
		return frontSocketSoRcvbuf;
	}

	/** 更新前端套接字的接收缓冲设置。 */
	public void setFrontSocketSoRcvbuf(int frontSocketSoRcvbuf) {
		this.frontSocketSoRcvbuf = frontSocketSoRcvbuf;
	}

	public int getFrontSocketSoSndbuf() {
		return frontSocketSoSndbuf;
	}

	/** 更新前端套接字的发送缓冲设置。 */
	public void setFrontSocketSoSndbuf(int frontSocketSoSndbuf) {
		this.frontSocketSoSndbuf = frontSocketSoSndbuf;
	}

	public int getBackSocketSoRcvbuf() {
		return backSocketSoRcvbuf;
	}

	/** 更新后端套接字的接收缓冲设置。 */
	public void setBackSocketSoRcvbuf(int backSocketSoRcvbuf) {
		this.backSocketSoRcvbuf = backSocketSoRcvbuf;
	}

	public int getBackSocketSoSndbuf() {
		return backSocketSoSndbuf;
	}

	/** 更新后端套接字的发送缓冲设置。 */
	public void setBackSocketSoSndbuf(int backSocketSoSndbuf) {
		this.backSocketSoSndbuf = backSocketSoSndbuf;
	}

	/** 在 MycatConfig.setSocketParams 中读取 frontSocketNoDelay，可从该调用定位这一状态的使用时机。 */
	public int getFrontSocketNoDelay() {
		return frontSocketNoDelay;
	}

	/** 配置属性 frontSocketNoDelay 的 JavaBean 写入口，装配完成后由使用这份 SystemConfig 的组件读取。 */
	public void setFrontSocketNoDelay(int frontSocketNoDelay) {
		this.frontSocketNoDelay = frontSocketNoDelay;
	}

	/** 在 MycatConfig.setSocketParams 中读取 backSocketNoDelay，可从该调用定位这一状态的使用时机。 */
	public int getBackSocketNoDelay() {
		return backSocketNoDelay;
	}

	/** 配置属性 backSocketNoDelay 的 JavaBean 写入口，装配完成后由使用这份 SystemConfig 的组件读取。 */
	public void setBackSocketNoDelay(int backSocketNoDelay) {
		this.backSocketNoDelay = backSocketNoDelay;
	}

	public int getMaxStringLiteralLength() {
		return maxStringLiteralLength;
	}

	/**
	 * 配置属性 maxStringLiteralLength 的 JavaBean 写入口，装配完成后由使用这份 SystemConfig 的组件读取。
	 */
	public void setMaxStringLiteralLength(int maxStringLiteralLength) {
		this.maxStringLiteralLength = maxStringLiteralLength;
	}

	public int getMutiNodeLimitType() {
		return mutiNodeLimitType;
	}

	/** 配置属性 mutiNodeLimitType 的 JavaBean 写入口，装配完成后由使用这份 SystemConfig 的组件读取。 */
	public void setMutiNodeLimitType(int mutiNodeLimitType) {
		this.mutiNodeLimitType = mutiNodeLimitType;
	}

	public int getMutiNodePatchSize() {
		return mutiNodePatchSize;
	}

	/** 配置属性 mutiNodePatchSize 的 JavaBean 写入口，装配完成后由使用这份 SystemConfig 的组件读取。 */
	public void setMutiNodePatchSize(int mutiNodePatchSize) {
		this.mutiNodePatchSize = mutiNodePatchSize;
	}

	/**
	 * 在 MycatServer.startup 中读取 processorBufferLocalPercent，可从该调用定位这一状态的使用时机。
	 */
	public int getProcessorBufferLocalPercent() {
		return processorBufferLocalPercent;
	}

	/**
	 * 配置属性 processorBufferLocalPercent 的 JavaBean 写入口，装配完成后由使用这份 SystemConfig 的组件读取。
	 */
	public void setProcessorBufferLocalPercent(int processorBufferLocalPercent) {
		this.processorBufferLocalPercent = processorBufferLocalPercent;
	}

	public String getSqlInterceptorType() {
		return sqlInterceptorType;
	}

	/** 配置属性 sqlInterceptorType 的 JavaBean 写入口，装配完成后由使用这份 SystemConfig 的组件读取。 */
	public void setSqlInterceptorType(String sqlInterceptorType) {
		this.sqlInterceptorType = sqlInterceptorType;
	}

	public String getSqlInterceptorFile() {
		return sqlInterceptorFile;
	}

	/** 配置属性 sqlInterceptorFile 的 JavaBean 写入口，装配完成后由使用这份 SystemConfig 的组件读取。 */
	public void setSqlInterceptorFile(String sqlInterceptorFile) {
		this.sqlInterceptorFile = sqlInterceptorFile;
	}

	/** 在 MycatServer.startup 中读取 usingAIO，可从该调用定位这一状态的使用时机。 */
	public int getUsingAIO() {
		return usingAIO;
	}

	/** 配置属性 usingAIO 的 JavaBean 写入口，装配完成后由使用这份 SystemConfig 的组件读取。 */
	public void setUsingAIO(int usingAIO) {
		this.usingAIO = usingAIO;
	}

	/** 读取构造节点级标识时使用的 Mycat 实例编号。 */
	public int getMycatNodeId() {
		return mycatNodeId;
	}

	/** 更新构造节点级标识时使用的 Mycat 实例编号。 */
	public void setMycatNodeId(int mycatNodeId) {
		this.mycatNodeId = mycatNodeId;
	}

	/** 把当前实例实际采用的端口、执行线程和缓冲等配置写入诊断字符串，启动日志可据此核对配置加载结果。 */
	@Override
	public String toString() {
		return "SystemConfig [processorBufferLocalPercent="
				+ processorBufferLocalPercent + ", frontSocketSoRcvbuf="
				+ frontSocketSoRcvbuf + ", frontSocketSoSndbuf="
				+ frontSocketSoSndbuf + ", backSocketSoRcvbuf="
				+ backSocketSoRcvbuf + ", backSocketSoSndbuf="
				+ backSocketSoSndbuf + ", frontSocketNoDelay="
				+ frontSocketNoDelay + ", backSocketNoDelay="
				+ backSocketNoDelay + ", maxStringLiteralLength="
				+ maxStringLiteralLength + ", frontWriteQueueSize="
				+ frontWriteQueueSize + ", bindIp=" + bindIp + ", serverPort="
				+ serverPort + ", managerPort=" + managerPort + ", charset="
				+ charset + ", processors=" + processors
				+ ", processorExecutor=" + processorExecutor
				+ ", timerExecutor=" + timerExecutor
				+ ", managerExecutor=" + managerExecutor
				+ ", serverBacklog=" + serverBacklog
				+ ", idleTimeout=" + idleTimeout
        + ", authTimeout=" + authTimeout
				+ ", catletClassCheckSeconds=" + catletClassCheckSeconds
				+ ", sqlExecuteTimeout=" + sqlExecuteTimeout
				+ ", processorCheckPeriod=" + processorCheckPeriod
				+ ", dataNodeIdleCheckPeriod=" + dataNodeIdleCheckPeriod
				+ ", dataNodeHeartbeatPeriod=" + dataNodeHeartbeatPeriod
				+ ", clusterHeartbeatUser=" + clusterHeartbeatUser
				+ ", clusterHeartbeatPass=" + clusterHeartbeatPass
				+ ", clusterHeartbeatPeriod=" + clusterHeartbeatPeriod
				+ ", clusterHeartbeatTimeout=" + clusterHeartbeatTimeout
				+ ", clusterHeartbeatRetry=" + clusterHeartbeatRetry
				+ ", txIsolation=" + txIsolation + ", parserCommentVersion="
				+ parserCommentVersion + ", sqlRecordCount=" + sqlRecordCount
				+ ", bufferPoolPageSize=" + bufferPoolPageSize
				+ ", bufferPoolChunkSize=" + bufferPoolChunkSize
				+ ", bufferPoolPageNumber=" + bufferPoolPageNumber
				+ ", maxResultSet=" +maxResultSet
				+ ", bigResultSizeSqlCount="+bigResultSizeSqlCount
				+ ", bufferUsagePercent="+bufferUsagePercent
				+ ", flowControlRejectStrategy="+flowControlRejectStrategy
				+ ", clearBigSqLResultSetMapMs="+clearBigSqLResultSetMapMs
				+ ", defaultMaxLimit=" + defaultMaxLimit
				+ ", sequenceHandlerType=" + sequenceHandlerType
				+ ", sqlInterceptor=" + sqlInterceptor
				+ ", sqlInterceptorType=" + sqlInterceptorType
				+ ", sqlInterceptorFile=" + sqlInterceptorFile
				+ ", mutiNodeLimitType=" + mutiNodeLimitType 
				+ ", mutiNodePatchSize=" + mutiNodePatchSize 
				+ ", defaultSqlParser=" + defaultSqlParser
				+ ", usingAIO=" + usingAIO 
				+ ", packetHeaderSize=" + packetHeaderSize 
				+ ", maxPacketSize=" + maxPacketSize
				+ ", mycatNodeId=" + mycatNodeId
				+ ",ignoreUnknownCommand="+ignoreUnknownCommand
				+ ",parallExecute="+parallExecute
				+ ",removeGraveAccent="+ removeGraveAccent
				+ "]";
	}


	/** 在 MycatServer.startup 中读取 checkTableConsistency，可从该调用定位这一状态的使用时机。 */
	public int getCheckTableConsistency() {
		return checkTableConsistency;
	}

	/**
	 * 配置属性 checkTableConsistency 的 JavaBean 写入口，装配完成后由使用这份 SystemConfig 的组件读取。
	 */
	public void setCheckTableConsistency(int checkTableConsistency) {
		this.checkTableConsistency = checkTableConsistency;
	}

	/**
	 * 在 MycatServer.startup 中读取 checkTableConsistencyPeriod，可从该调用定位这一状态的使用时机。
	 */
	public long getCheckTableConsistencyPeriod() {
		return checkTableConsistencyPeriod;
	}

	/**
	 * 配置属性 checkTableConsistencyPeriod 的 JavaBean 写入口，装配完成后由使用这份 SystemConfig 的组件读取。
	 */
	public void setCheckTableConsistencyPeriod(long checkTableConsistencyPeriod) {
		this.checkTableConsistencyPeriod = checkTableConsistencyPeriod;
	}

	/** 在 MycatServer.startup 中读取 processorBufferPoolType，可从该调用定位这一状态的使用时机。 */
	public int getProcessorBufferPoolType() {
		return processorBufferPoolType;
	}

	/**
	 * 配置属性 processorBufferPoolType 的 JavaBean 写入口，装配完成后由使用这份 SystemConfig 的组件读取。
	 */
	public void setProcessorBufferPoolType(int processorBufferPoolType) {
		this.processorBufferPoolType = processorBufferPoolType;
	}

	/**
	 * 在 NonBlockingSession.checkDistriTransaxAndExecute 中读取 handleDistributedTransactions，可从该调用定位这一状态的使用时机。
	 */
	public int getHandleDistributedTransactions() {
		return handleDistributedTransactions;
	}

	/**
	 * 配置属性 handleDistributedTransactions 的 JavaBean 写入口，装配完成后由使用这份 SystemConfig 的组件读取。
	 */
	public void setHandleDistributedTransactions(int handleDistributedTransactions) {
		this.handleDistributedTransactions = handleDistributedTransactions;
	}

	/**
	 * 在 FrontendConnection.getServerCapabilities 中读取 useHandshakeV10，可从该调用定位这一状态的使用时机。
	 */
	public int getUseHandshakeV10() {
		return useHandshakeV10;
	}

	/** 配置属性 useHandshakeV10 的 JavaBean 写入口，装配完成后由使用这份 SystemConfig 的组件读取。 */
	public void setUseHandshakeV10(int useHandshakeV10) {
		this.useHandshakeV10 = useHandshakeV10;
	}

	/** 在 FrontendAuthenticator.handle 中读取 nonePasswordLogin，可从该调用定位这一状态的使用时机。 */
	public int getNonePasswordLogin() {
		return nonePasswordLogin;
	}

	/** 配置属性 nonePasswordLogin 的 JavaBean 写入口，装配完成后由使用这份 SystemConfig 的组件读取。 */
	public void setNonePasswordLogin(int nonePasswordLogin) {
		this.nonePasswordLogin = nonePasswordLogin;
	}

	/**
	 * 在 DruidMycatRouteStrategy.checkRuleField 中读取 subqueryRelationshipCheck，可从该调用定位这一状态的使用时机。
	 */
	public boolean isSubqueryRelationshipCheck() {
		return subqueryRelationshipCheck;
	}

	/**
	 * 配置属性 subqueryRelationshipCheck 的 JavaBean 写入口，装配完成后由使用这份 SystemConfig 的组件读取。
	 */
	public void setSubqueryRelationshipCheck(boolean subqueryRelationshipCheck) {
		this.subqueryRelationshipCheck = subqueryRelationshipCheck;
	}

	/**
	 * 在 NonBlockingSession.releaseConnectionIfSafe 中读取 strictTxIsolation，可从该调用定位这一状态的使用时机。
	 */
	public boolean isStrictTxIsolation() {
		return strictTxIsolation;
	}

	/** 配置属性 strictTxIsolation 的 JavaBean 写入口，装配完成后由使用这份 SystemConfig 的组件读取。 */
	public void setStrictTxIsolation(boolean strictTxIsolation) {
		this.strictTxIsolation = strictTxIsolation;
	}
	
	/**
	 * 在 SequenceVal.getSequenceByNaitve 中读取 sequnceMySqlRetryCount，可从该调用定位这一状态的使用时机。
	 */
	public int getSequnceMySqlRetryCount() {
		return sequnceMySqlRetryCount;
	}

	/**
	 * 配置属性 sequnceMySqlRetryCount 的 JavaBean 写入口，装配完成后由使用这份 SystemConfig 的组件读取。
	 */
	public void setSequnceMySqlRetryCount(int sequnceMySqlRetryCount) {
		this.sequnceMySqlRetryCount = sequnceMySqlRetryCount;
	}

	/**
	 * 在 SequenceVal.getSequenceByNaitve 中读取 sequnceMySqlWaitTime，可从该调用定位这一状态的使用时机。
	 */
	public long getSequnceMySqlWaitTime() {
		return sequnceMySqlWaitTime;
	}

	/**
	 * 配置属性 sequnceMySqlWaitTime 的 JavaBean 写入口，装配完成后由使用这份 SystemConfig 的组件读取。
	 */
	public void setSequnceMySqlWaitTime(long sequnceMySqlWaitTime) {
		this.sequnceMySqlWaitTime = sequnceMySqlWaitTime;
	}

	/**
	 * 计算结果由 {@code sequnceHandlerPattern==null?SEQUENCEHANDLER_PATTERN:sequnceHandlerPattern} 确定。
	 */
	public String getSequnceHandlerPattern() {
		return sequnceHandlerPattern==null?SEQUENCEHANDLER_PATTERN:sequnceHandlerPattern;
	}
	/**
	 * 配置属性 sequnceHandlerPattern 的 JavaBean 写入口，装配完成后由使用这份 SystemConfig 的组件读取。
	 */
	public void setSequnceHandlerPattern(String sequnceHandlerPattern) {
		this.sequnceHandlerPattern = sequnceHandlerPattern;
	}

	/** 在 DruidSequenceHandler 的构造器 中读取 sequenceHanlderClass，可从该调用定位这一状态的使用时机。 */
	public  String getSequenceHanlderClass() {
		return sequenceHanlderClass;
	}
	/**
	 * 配置属性 sequenceHanlderClass 的 JavaBean 写入口，装配完成后由使用这份 SystemConfig 的组件读取。
	 */
	public void setSequenceHanlderClass(String value) {
		 sequenceHanlderClass = value;
	}

	/**
	 * 在 FrontendCommandHandler.handle 中读取 ignoreUnknownCommand，可从该调用定位这一状态的使用时机。
	 */
	public int getIgnoreUnknownCommand() {
		return ignoreUnknownCommand;
	}

	/**
	 * 配置属性 ignoreUnknownCommand 的 JavaBean 写入口，装配完成后由使用这份 SystemConfig 的组件读取。
	 */
	public void setIgnoreUnknownCommand(int ignoreUnknownCommand) {
		this.ignoreUnknownCommand = ignoreUnknownCommand;
	}

	/** 在 BatchSQLJob.addJob 中读取 parallExecute，可从该调用定位这一状态的使用时机。 */
	public int getParallExecute() {
		return parallExecute;
	}

	/** 配置属性 parallExecute 的 JavaBean 写入口，装配完成后由使用这份 SystemConfig 的组件读取。 */
	public void setParallExecute(int parallExecute) {
		this.parallExecute = parallExecute;
	}

	public int getRemoveGraveAccent() {
		return removeGraveAccent;
	}
	/** 配置属性 removeGraveAccent 的 JavaBean 写入口，装配完成后由使用这份 SystemConfig 的组件读取。 */
	public void setRemoveGraveAccent(int removeGraveAccent) {
		this.removeGraveAccent = removeGraveAccent;
	}

    /**
     * 在 AbstractConnection 的构造器 中读取 enableWriteQueueFlowControl，可从该调用定位这一状态的使用时机。
     */
    public boolean isEnableWriteQueueFlowControl() {
        return enableWriteQueueFlowControl;
    }

    /**
     * 配置属性 enableWriteQueueFlowControl 的 JavaBean 写入口，装配完成后由使用这份 SystemConfig 的组件读取。
     */
    public void setEnableWriteQueueFlowControl(boolean enableWriteQueueFlowControl) {
        this.enableWriteQueueFlowControl = enableWriteQueueFlowControl;
    }

    /**
     * 在 AbstractConnection 的构造器 中读取 writeQueueStopThreshold，可从该调用定位这一状态的使用时机。
     */
    public int getWriteQueueStopThreshold() {
        return writeQueueStopThreshold;
    }

    /**
     * 配置属性 writeQueueStopThreshold 的 JavaBean 写入口，装配完成后由使用这份 SystemConfig 的组件读取。
     */
    public void setWriteQueueStopThreshold(int writeQueueStopThreshold) {
        this.writeQueueStopThreshold = writeQueueStopThreshold;
    }

    /**
     * 在 AbstractConnection 的构造器 中读取 writeQueueRecoverThreshold，可从该调用定位这一状态的使用时机。
     */
    public int getWriteQueueRecoverThreshold() {
        return writeQueueRecoverThreshold;
    }

    /**
     * 配置属性 writeQueueRecoverThreshold 的 JavaBean 写入口，装配完成后由使用这份 SystemConfig 的组件读取。
     */
    public void setWriteQueueRecoverThreshold(int writeQueueRecoverThreshold) {
        this.writeQueueRecoverThreshold = writeQueueRecoverThreshold;
    }

}
