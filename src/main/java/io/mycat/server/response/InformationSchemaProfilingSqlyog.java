package io.mycat.server.response;

import java.nio.ByteBuffer;

import io.mycat.backend.mysql.PacketUtil;
import io.mycat.config.Fields;
import io.mycat.net.mysql.EOFPacket;
import io.mycat.net.mysql.FieldPacket;
import io.mycat.net.mysql.ResultSetHeaderPacket;
import io.mycat.server.ServerConnection;


/**
 * MySQL 客户端查询响应的列布局由本类定义。
 * 返回字段包括 State、duration (summed) in sec，行数据按相同次序编码。
 */
public class InformationSchemaProfilingSqlyog
{

    private static final int FIELD_COUNT = 2;



	/**
	 * 依 MySQL 结果集协议先确定结果字段，数据行随后按相同列顺序生成。
	 * 对应调用见 ServerConnection.execute。
	 * response method.
	 * @param c
	 */
	public static void response(ServerConnection c) {

        ResultSetHeaderPacket header = PacketUtil.getHeader(FIELD_COUNT);
        FieldPacket[] fields = new FieldPacket[FIELD_COUNT];
        EOFPacket eof = new EOFPacket();


        int i = 0;
        byte packetId = 0;
        header.packetId = ++packetId;
        fields[i] = PacketUtil.getField("State" , Fields.FIELD_TYPE_VAR_STRING);
        fields[i].packetId = ++packetId;
        fields[i+1] = PacketUtil.getField("duration (summed) in sec" , Fields.FIELD_TYPE_DECIMAL);
        fields[i+1].packetId = ++packetId;

        eof.packetId = ++packetId;
        ByteBuffer buffer = c.allocate();

        // write header
        buffer = header.write(buffer, c,true);

        // write fields
        for (FieldPacket field : fields) {
            buffer = field.write(buffer, c,true);
        }

        // write eof
        buffer = eof.write(buffer, c,true);

        // write rows
         packetId = eof.packetId;


        // write last eof
        EOFPacket lastEof = new EOFPacket();
        lastEof.packetId = ++packetId;
        buffer = lastEof.write(buffer, c,true);

        // post write
        c.write(buffer);
		
		
    }






	
}
