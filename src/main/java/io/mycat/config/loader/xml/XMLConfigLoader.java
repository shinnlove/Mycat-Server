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
package io.mycat.config.loader.xml;

import java.util.Map;

import io.mycat.config.loader.ConfigLoader;
import io.mycat.config.loader.SchemaLoader;
import io.mycat.config.model.ClusterConfig;
import io.mycat.config.model.DataHostConfig;
import io.mycat.config.model.DataNodeConfig;
import io.mycat.config.model.FirewallConfig;
import io.mycat.config.model.SchemaConfig;
import io.mycat.config.model.SystemConfig;
import io.mycat.config.model.UserConfig;

/**
 * 汇合两套加载结果。
 * 流量路由所需的 schema 和 dataNode 来自 SchemaLoader，系统参数、用户与防火墙来自 XMLServerLoader。
 * @author mycat
 */
public class XMLConfigLoader implements ConfigLoader {

    /** unmodifiable */
    private final Map<String, DataHostConfig> dataHosts;
    /** unmodifiable */
    private final Map<String, DataNodeConfig> dataNodes;
    /** unmodifiable */
    private final Map<String, SchemaConfig> schemas;
    private final SystemConfig system;
    /** unmodifiable */
    private final Map<String, UserConfig> users;
    private final FirewallConfig firewall;
    private final ClusterConfig cluster;

    /**
     * 在本次处理中把 system 置为 {@code serverLoader.getSystem()}，再将 users 更新为 {@code serverLoader.getUsers()}。
     */
    public XMLConfigLoader(SchemaLoader schemaLoader) {
        XMLServerLoader serverLoader = new XMLServerLoader();
        this.system = serverLoader.getSystem();
        this.users = serverLoader.getUsers();
        this.firewall = serverLoader.getFirewall();
        this.cluster = serverLoader.getCluster();
        this.dataHosts = schemaLoader.getDataHosts();
        this.dataNodes = schemaLoader.getDataNodes();
        this.schemas = schemaLoader.getSchemas();
        schemaLoader = null;
    }

    @Override
    public ClusterConfig getClusterConfig() {
        return cluster;
    }

    /** 在 ConfigInitializer 的构造器 中读取 firewall，可从该调用定位这一状态的使用时机。 */
    @Override
    public FirewallConfig getFirewallConfig() {
        return firewall;
    }

    /** 按 user 从 users 查找对应项，返回该集合所保存的值。 */
    @Override
    public UserConfig getUserConfig(String user) {
        return users.get(user);
    }

    /** 在 ConfigInitializer 的构造器 中读取 users，可从该调用定位这一状态的使用时机。 */
    @Override
    public Map<String, UserConfig> getUserConfigs() {
        return users;
    }

    /** 在 ConfigInitializer 的构造器 中读取 system，可从该调用定位这一状态的使用时机。 */
    @Override
    public SystemConfig getSystemConfig() {
        return system;
    }
    /** 在 ConfigInitializer 的构造器 中读取 schemas，可从该调用定位这一状态的使用时机。 */
    @Override
    public Map<String, SchemaConfig> getSchemaConfigs() {
        return schemas;
    }

    @Override
    public Map<String, DataNodeConfig> getDataNodes() {
        return dataNodes;
    }

    @Override
    public Map<String, DataHostConfig> getDataHosts() {
        return dataHosts;
    }

    /** 按 schema 从 schemas 查找对应项，返回该集合所保存的值。 */
    @Override
    public SchemaConfig getSchemaConfig(String schema) {
        return schemas.get(schema);
    }

}