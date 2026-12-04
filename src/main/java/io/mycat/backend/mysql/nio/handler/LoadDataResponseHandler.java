package io.mycat.backend.mysql.nio.handler;

import io.mycat.backend.BackendConnection;

/**
 * 接收后端 LOAD DATA 的文件请求，把已拆分给该节点的数据送入后端。
 * Created by nange on 2015/3/31.
 */
public interface LoadDataResponseHandler
{
    /**
     * 收到请求发送文件数据包的响应处理
     */
    void requestDataResponse(byte[] row, BackendConnection conn);
}
