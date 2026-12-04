package io.mycat.net.mysql;

import java.nio.ByteBuffer;

import io.mycat.backend.mysql.MySQLMessage;
import io.mycat.config.Capabilities;

import io.mycat.backend.mysql.BufferUtil;
import io.mycat.net.FrontendConnection;


/**
 * 认证过程要求切换插件时的协议消息。
 * 
 * 1              [fe]
 * string[NUL]    plugin name
 * string[EOF]    auth plugin data
 *  
 * @version 1.0<br>
 * @taskId <br>
 * @CreateDate Jun 18, 2021 <br>
 * @since V8.1<br>
 * @see io.mycat.net.mysql <br>
 */
public class AuthSwitchPacket extends MySQLPacket{
    
    private static final byte STATUS = (byte) 0XFE;
    private byte[] authMethodName ;
    private byte[] authMethodData;

    public AuthSwitchPacket(byte[] authMethodName, byte[] authMethodData) {
        super();
        this.authMethodName = authMethodName;
        this.authMethodData = authMethodData;
    }
    
    public AuthSwitchPacket() {
    }
    
    
    /** 按协议位置解出 packetLength、packetId、authMethodData，各字段依次消耗读指针后的字节。 */
    public void read(byte[] data) {
        MySQLMessage mm = new MySQLMessage(data);
        packetLength = mm.readUB3();
        packetId = mm.read();
        authMethodData = mm.readBytes(packetLength);
    }
    
    
    /** 先以三个小端字节写入包体长度，再写包序号及本报文字段，与 MySQL 前端按长度拆包的顺序相配合。 */
    @Override
    public ByteBuffer write(ByteBuffer buffer, FrontendConnection c,
            boolean writeSocketIfFull) {
        int size = calcPacketSize();
        buffer = c.checkWriteBuffer(buffer, c.getPacketHeaderSize() + size,
                writeSocketIfFull);
        BufferUtil.writeUB3(buffer, size);
        buffer.put(packetId);
        buffer.put(STATUS);
        BufferUtil.writeWithNull(buffer, authMethodName);
        BufferUtil.writeWithNull(buffer, authMethodData);
        return buffer;
    }



    /** 后续调用可在 AbstractConnection.allocate 中继续追踪。 */
    public void write(FrontendConnection c) {
        ByteBuffer buffer = c.allocate();
        buffer = this.write(buffer, c, true);
        c.write(buffer);
    }

    /** 计算该报文有效载荷的长度，供写包时填写包头或预留缓冲。包头字节需按调用方约定另行处理。 */
    @Override
    public int calcPacketSize() {
        int size = 3; //status
        size += authMethodName.length;
        size += authMethodData.length;
        return size;
    }

    @Override
    protected String getPacketInfo() {
        return "MySQL Auth Switch Packet";
    }

    public byte[] getAuthMethodName() {
        return authMethodName;
    }

    public void setAuthMethodName(byte[] authMethodName) {
        this.authMethodName = authMethodName;
    }

    /** 在 FrontendAuthenticator.handle 中读取 authMethodData，可从该调用定位这一状态的使用时机。 */
    public byte[] getAuthMethodData() {
        return authMethodData;
    }

    public void setAuthMethodData(byte[] authMethodData) {
        this.authMethodData = authMethodData;
    }
}
