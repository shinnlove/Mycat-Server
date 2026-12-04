package io.mycat.util.dataMigrator;

import java.io.File;
import java.util.HashMap;
import java.util.Map;

/**
 * 从 DataMigrator.makeClearDataGroup 可以跟到这里的构造过程。
 * 数据节点按照主机ip进行分组
 * @author haonan108
 *
 */
public class DataNodeClearGroup {

	private String ip;
	private Map<File,DataNode>  tempFiles = new HashMap<>();
	private TableMigrateInfo tableInfo;
	
	public DataNodeClearGroup(String ip, TableMigrateInfo tableInfo) {
		super();
		this.ip = ip;
		this.tableInfo = tableInfo;
	}
	/** 在 DataMigrator.getDataNodeClearGroup 中读取 ip，可从该调用定位这一状态的使用时机。 */
	public String getIp() {
		return ip;
	}
	public void setIp(String ip) {
		this.ip = ip;
	}
	/** 在 DataMigrator.clear 中读取 tempFiles，可从该调用定位这一状态的使用时机。 */
	public Map<File,DataNode> getTempFiles() {
		return tempFiles;
	}
	public void setTempFiles(Map<File,DataNode> tempFiles) {
		this.tempFiles = tempFiles;
	}
	/** 在 DataMigrator.clear 中读取 tableInfo，可从该调用定位这一状态的使用时机。 */
	public TableMigrateInfo getTableInfo() {
		return tableInfo;
	}
	public void setTableInfo(TableMigrateInfo tableInfo) {
		this.tableInfo = tableInfo;
	}
	
}
