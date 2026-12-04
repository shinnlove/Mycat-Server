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
package io.mycat.manager;

import java.io.IOException;
import java.nio.channels.NetworkChannel;

import io.mycat.config.model.SystemConfig;
import io.mycat.net.FrontendConnection;
import io.mycat.util.TimeUtil;

/**
 * 代表管理端口上的客户端会话，通过 MySQL 协议返回代理运行状态与管理命令结果。
 * @author mycat
 */
public class ManagerConnection extends FrontendConnection {
	private long authTimeout = SystemConfig.DEFAULT_AUTH_TIMEOUT;

	public ManagerConnection(NetworkChannel channel) throws IOException {
		super(channel);
	}

	/** 用当前时间与最近一次活动时刻比较，判定本轮空闲或超时检查的结果。 */
	@Override
	public boolean isIdleTimeout() {
		if (isAuthenticated) {
			return super.isIdleTimeout();
		} else {
			return TimeUtil.currentTimeMillis() > Math.max(lastWriteTime, lastReadTime) + this.authTimeout;
		}
	}

	public long getAuthTimeout() {
		return authTimeout;
	}

	/**
	 * ManagerConnectionFactory.getConnection 会在此写入 authTimeout，随后按当前对象的生命周期保存。
	 */
	public void setAuthTimeout(long authTimeout) {
		this.authTimeout = authTimeout;
	}

	@Override
	public void handle(final byte[] data) {
		this.executeSqlId ++;
		handler.handle(data);
	}

    @Override
    public void checkQueueFlow() {
        // TODO Auto-generated method stub

    }

}