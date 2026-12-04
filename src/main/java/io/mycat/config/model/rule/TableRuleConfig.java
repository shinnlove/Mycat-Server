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
package io.mycat.config.model.rule;

import java.io.Serializable;

/**
 * 从 XMLRuleLoader.loadTableRules 可以跟到这里的构造过程。
 * @author mycat
 */
public class TableRuleConfig implements Serializable {
    private  String name;
    private final RuleConfig rule;

    /** {@code name == null} 成立时抛出 IllegalArgumentException，调用方从异常路径取得结果。 */
    public TableRuleConfig(String name, RuleConfig rule) {
        if (name == null) {
            throw new IllegalArgumentException("name is null");
        }
        this.name = name;
        if (rule == null) {
            throw new IllegalArgumentException("no rule is found");
        }
        this.rule =rule;
    }

    /** 在 XMLSchemaLoader.loadTable 中读取 name，可从该调用定位这一状态的使用时机。 */
    public String getName() {
        return name;
    }

    /** XMLSchemaLoader.loadTable 会在此写入 name，随后按当前对象的生命周期保存。 */
    public void setName(String name) {
        this.name = name;
    }

    /**
     * 在 XMLSchemaLoader.loadTable 中读取 rule，可从该调用定位这一状态的使用时机。
     * @return unmodifiable
     */
    public RuleConfig getRule() {
        return rule;
    }

}
