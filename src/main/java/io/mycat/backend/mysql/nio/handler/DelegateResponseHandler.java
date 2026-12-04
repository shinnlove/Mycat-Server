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
package io.mycat.backend.mysql.nio.handler;

import java.util.List;

import io.mycat.backend.BackendConnection;

/**
 * 将后端连接与结果事件转交给指定接收者，保留 ResponseHandler 的统一回调约定。
 * @author mycat
 */
public class DelegateResponseHandler implements ResponseHandler {
    private final ResponseHandler target;

    public DelegateResponseHandler(ResponseHandler target) {
        if (target == null) {
            throw new IllegalArgumentException("delegate is null!");
        }
        this.target = target;
    }

    /** 数据源已交付可用连接，将该事件继续转交给下一级响应处理器。 */
    @Override
    public void connectionAcquired(BackendConnection conn) {
        target.connectionAcquired(conn);
    }

    /** 取得后端连接失败，将该事件继续转交给下一级响应处理器。 */
    @Override
    public void connectionError(Throwable e, BackendConnection conn) {
        target.connectionError(e, conn);
    }

    /** 后端返回命令成功包，将该事件继续转交给下一级响应处理器。 */
    @Override
    public void okResponse(byte[] ok, BackendConnection conn) {
        target.okResponse(ok, conn);
    }

    /** 后端返回 MySQL 错误包，将该事件继续转交给下一级响应处理器。 */
    @Override
    public void errorResponse(byte[] err, BackendConnection conn) {
        target.errorResponse(err, conn);
    }

    /** 字段定义已到齐，将该事件继续转交给下一级响应处理器。 */
    @Override
    public void fieldEofResponse(byte[] header, List<byte[]> fields, byte[] eof, BackendConnection conn) {
        target.fieldEofResponse(header, fields, eof, conn);
    }

    /** 收到一行后端数据，将该事件继续转交给下一级响应处理器。 */
    @Override
    public void rowResponse(byte[] row, BackendConnection conn) {
        target.rowResponse(row, conn);
    }

    /** 收到当前后端的行结束包，将该事件继续转交给下一级响应处理器。 */
    @Override
    public void rowEofResponse(byte[] eof, BackendConnection conn) {
        target.rowEofResponse(eof, conn);
    }

	@Override
	public void writeQueueAvailable() {
		target.writeQueueAvailable();
		
	}

	/** 后端连接已关闭，将该事件继续转交给下一级响应处理器。 */
	@Override
	public void connectionClose(BackendConnection conn, String reason) {
		target.connectionClose(conn, reason);
	}

	
}