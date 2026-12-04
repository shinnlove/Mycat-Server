package io.mycat.config.model;

import java.util.HashMap;
import java.util.Map;


/**
 * 从 XMLServerLoader.loadPrivileges 可以跟到这里的 addSchemaPrivilege 调用。
 * 用户 SQL 权限配置
 *
 * @author zhuam
 *
 */
public class UserPrivilegesConfig {
	
	private boolean check = false;

	/** 库级权限 */
	private Map<String, SchemaPrivilege> schemaPrivileges = new HashMap<String, SchemaPrivilege>();

	/** dataNode权限 */
	private Map<String, DataNodePrivilege> dataNodePrivileges = new HashMap<String, DataNodePrivilege>();

	/** 在 MycatPrivileges.checkDmlPrivilege 中读取 check，可从该调用定位这一状态的使用时机。 */
	public boolean isCheck() {
		return check;
	}

	/** XMLServerLoader.loadPrivileges 会在此写入 check，随后按当前对象的生命周期保存。 */
	public void setCheck(boolean check) {
		this.check = check;
	}

	public void addSchemaPrivilege(String schemaName, SchemaPrivilege privilege) {
		this.schemaPrivileges.put(schemaName, privilege);
	}
	
	public SchemaPrivilege getSchemaPrivilege(String schemaName) {
		return schemaPrivileges.get( schemaName );
	}

	public void addDataNodePrivileges(String dataNodeName, DataNodePrivilege privilege) {
		this.dataNodePrivileges.put(dataNodeName, privilege);
	}

	/** 按 dataNodeName 从 dataNodePrivileges 查找对应项，返回该集合所保存的值。 */
	public DataNodePrivilege getDataNodePrivilege(String dataNodeName) {
		return dataNodePrivileges.get(dataNodeName);
	}

	/**
	 * 库级权限
	 */
	public static class SchemaPrivilege {
		
		private String name;
		private int[] dml = new int[]{0, 0, 0, 0};
		
		private Map<String, TablePrivilege> tablePrivileges = new HashMap<String, TablePrivilege>();
		
		public String getName() {
			return name;
		}
		
		/** XMLServerLoader.loadPrivileges 会在此写入 name，随后按当前对象的生命周期保存。 */
		public void setName(String name) {
			this.name = name;
		}
		
		public int[] getDml() {
			return dml;
		}
		
		/** XMLServerLoader.loadPrivileges 会在此写入 dml，随后按当前对象的生命周期保存。 */
		public void setDml(int[] dml) {
			this.dml = dml;
		}
		
		public void addTablePrivilege(String tableName, TablePrivilege privilege) {
			this.tablePrivileges.put(tableName, privilege);
		}
		
		/** 在 MycatPrivileges.checkDmlPrivilege 中可查到这里的实参和返回后的处理。 */
		public TablePrivilege getTablePrivilege(String tableName) {
			TablePrivilege tablePrivilege = tablePrivileges.get( tableName );
			if ( tablePrivilege == null ) {
				tablePrivilege = new TablePrivilege();
				tablePrivilege.setName(tableName);
				tablePrivilege.setDml(dml);
			}
			return tablePrivilege;
		}
	}
	
	/**
	 * 表级权限
	 */
	public static class TablePrivilege {

		private String name;
		private int[] dml = new int[] { 0, 0, 0, 0 };

		public String getName() {
			return name;
		}

		public void setName(String name) {
			this.name = name;
		}

		/** 在 MycatPrivileges.checkDmlPrivilege 中读取 dml，可从该调用定位这一状态的使用时机。 */
		public int[] getDml() {
			return dml;
		}

		public void setDml(int[] dml) {
			this.dml = dml;
		}

	}

	/**
	 * dataNode权限
	 */
	public static class DataNodePrivilege {

		private String name;
		private int[] dml = new int[] { 0, 0, 0, 0 };

		public String getName() {
			return name;
		}

		public void setName(String name) {
			this.name = name;
		}

		/** 在 MycatPrivileges.checkDataNodeDmlPrivilege 中读取 dml，可从该调用定位这一状态的使用时机。 */
		public int[] getDml() {
			return dml;
		}

		public void setDml(int[] dml) {
			this.dml = dml;
		}
	}
}