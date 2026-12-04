package io.mycat.util.dataMigrator;

import java.io.File;

/**
 * 从 MigratorConditonFilesMaker.statisticalData 可以跟到这里的构造过程。
 * 数据迁移时数据节点间迁移信息
 * @author haonan108
 *
 */
public class DataNodeMigrateInfo {

	private DataNode src;
	private DataNode target;
	private File tempFile;
	private long size;
	private TableMigrateInfo table;
	
	/** 构造时保留 table、src、target、tempFile、size，这些值随同一实例传给后续操作。 */
	public DataNodeMigrateInfo(TableMigrateInfo table, DataNode src, DataNode target, File tempFile, long size) {
		super();
		this.table = table;
		this.src = src;
		this.target = target;
		this.tempFile = tempFile;
		this.size = size;
	}
	
	public TableMigrateInfo getTable() {
		return table;
	}

	public void setTable(TableMigrateInfo table) {
		this.table = table;
	}

	/** 在 DataMigrator.migrateData 中读取 src，可从该调用定位这一状态的使用时机。 */
	public DataNode getSrc() {
		return src;
	}
	public void setSrc(DataNode src) {
		this.src = src;
	}
	/** 在 DataMigrator.migrateData 中读取 target，可从该调用定位这一状态的使用时机。 */
	public DataNode getTarget() {
		return target;
	}
	public void setTarget(DataNode target) {
		this.target = target;
	}
	/** 在 DataMigrator.migrateData 中读取 tempFile，可从该调用定位这一状态的使用时机。 */
	public File getTempFile() {
		return tempFile;
	}
	public void setTempFile(File tempFile) {
		this.tempFile = tempFile;
	}
	public long getSize() {
		return size;
	}
	public void setSize(long size) {
		this.size = size;
	}
	
}
