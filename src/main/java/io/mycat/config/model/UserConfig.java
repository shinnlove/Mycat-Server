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

import java.util.Set;

/**
 * 前端账号的逻辑库范围、默认库和只读等属性，授权判断通过这份配置取得上下文。
 * @author mycat
 */
public class UserConfig {

    private String name;
    private String password;						//明文
    private String encryptPassword; 				//密文
    private int benchmark = 0;						// 负载限制, 默认0表示不限制
    private UserPrivilegesConfig privilegesConfig;	//SQL表级的增删改查权限控制
	private String defaultSchema;
	/**
     * 是否无密码登陆的默认账户
     */
    private boolean defaultAccount = false;
    private boolean readOnly = false;
    
    /** 在 MycatPrivileges.isReadOnly 中读取 readOnly，可从该调用定位这一状态的使用时机。 */
    public boolean isReadOnly() {
		return readOnly;
	}

	/** XMLServerLoader.loadUsers 会在此写入 readOnly，随后按当前对象的生命周期保存。 */
	public void setReadOnly(boolean readOnly) {
		this.readOnly = readOnly;
	}

	private Set<String> schemas;

    /** 在 ConfigInitializer.selfChecking0 中读取 name，可从该调用定位这一状态的使用时机。 */
    public String getName() {
        return name;
    }

    /** XMLServerLoader.loadUsers 会在此写入 name，随后按当前对象的生命周期保存。 */
    public void setName(String name) {
        this.name = name;
    }

    /** 在 MycatPrivileges.getPassword 中读取 password，可从该调用定位这一状态的使用时机。 */
    public String getPassword() {
        return password;
    }

    /** XMLServerLoader.loadUsers 会在此写入 password，随后按当前对象的生命周期保存。 */
    public void setPassword(String password) {
        this.password = password;
    }

	/** 在 MycatPrivileges.getBenchmark 中读取 benchmark，可从该调用定位这一状态的使用时机。 */
	public int getBenchmark() {
		return benchmark;
	}

	/** XMLServerLoader.loadUsers 会在此写入 benchmark，随后按当前对象的生命周期保存。 */
	public void setBenchmark(int benchmark) {
		this.benchmark = benchmark;
	}

	/** 读取当前配置或身份可见的数据库集合。 */
	public Set<String> getSchemas() {
        return schemas;
    }

	public String getEncryptPassword() {
		return this.encryptPassword;
	}

	/** XMLServerLoader.loadUsers 会在此写入 encryptPassword，随后按当前对象的生命周期保存。 */
	public void setEncryptPassword(String encryptPassword) {
		this.encryptPassword = encryptPassword;
	}

	/** 更新当前配置或身份可见的数据库集合。 */
	public void setSchemas(Set<String> schemas) {
        this.schemas = schemas;
    }
	
	/**
	 * 在 MycatPrivileges.checkDmlPrivilege 中读取 privilegesConfig，可从该调用定位这一状态的使用时机。
	 */
	public UserPrivilegesConfig getPrivilegesConfig() {
		return privilegesConfig;
	}
	
	/** XMLServerLoader.loadPrivileges 会在此写入 privilegesConfig，随后按当前对象的生命周期保存。 */
	public void setPrivilegesConfig(UserPrivilegesConfig privilegesConfig) {
		this.privilegesConfig = privilegesConfig;
	}

	
	/**
	 * 在 FrontendAuthenticator.setDefaultAccount 中读取 defaultAccount，可从该调用定位这一状态的使用时机。
	 */
	public boolean isDefaultAccount() {
		return defaultAccount;
	}

	/** XMLServerLoader.loadUsers 会在此写入 defaultAccount，随后按当前对象的生命周期保存。 */
	public void setDefaultAccount(boolean defaultAccount) {
		this.defaultAccount = defaultAccount;
	}

	/** 在 ServerConnection.execute 中读取 defaultSchema，可从该调用定位这一状态的使用时机。 */
	public String getDefaultSchema() {
		return defaultSchema;
	}

	/** XMLServerLoader.loadUsers 会在此写入 defaultSchema，随后按当前对象的生命周期保存。 */
	public void setDefaultSchema(String defaultSchema) {
		this.defaultSchema = defaultSchema;
	}

	@Override
	public String toString() {
		return "UserConfig [name=" + name + ", password=" + password + ", encryptPassword=" + encryptPassword
				+ ", benchmark=" + benchmark + ", privilegesConfig=" + privilegesConfig + ", defaultAccount="
				+ defaultAccount + ", readOnly=" + readOnly + ", schemas=" + schemas +", defaultSchema=" + defaultSchema + "]";
	}

	 
	
	

}