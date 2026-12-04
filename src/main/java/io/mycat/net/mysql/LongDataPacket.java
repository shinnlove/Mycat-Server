package io.mycat.net.mysql;

import io.mycat.backend.mysql.MySQLMessage;

/**
 * 为预编译语句的某个参数分段传输长数据，执行时再引用累积内容。
 * 
 * <pre>
 * 
 * COM_STMT_SEND_LONG_DATA sends the data for a column. Repeating to send it, appends the data to the parameter.
 * No response is sent back to the client.

 * COM_STMT_SEND_LONG_DATA:
 * COM_STMT_SEND_LONG_DATA
 * direction: client -> server
 * response: none

 * payload:
 *   1              [18] COM_STMT_SEND_LONG_DATA
 *   4              statement-id
 *   2              param-id
 *   n              data
 * 
 * </pre>
 * 
 * @see https://dev.mysql.com/doc/internals/en/com-stmt-send-long-data.html
 * 
 * @author CrazyPig
 * @since 2016-09-08
 *
 */
public class LongDataPacket extends MySQLPacket {

	private static final byte PACKET_FALG = (byte) 24;
	private long pstmtId;
	private long paramId;
	private byte[] longData = new byte[0];
	
	/**
	 * 按协议位置解出 packetLength、packetId、pstmtId、paramId，各字段依次消耗读指针后的字节。
	 * 对应调用见 ServerPrepareHandler.sendLongData。
	 */
	public void read(byte[] data) {
		MySQLMessage mm = new MySQLMessage(data);
		packetLength = mm.readUB3();
		packetId = mm.read();
		byte code = mm.read();
		assert code == PACKET_FALG;
		pstmtId = mm.readUB4();
		paramId = mm.readUB2();
		this.longData = mm.readBytes(packetLength - (1 + 4 + 2));
	}

	/** 计算该报文有效载荷的长度，供写包时填写包头或预留缓冲。包头字节需按调用方约定另行处理。 */
	@Override
	public int calcPacketSize() {
		return 1 + 4 + 2 + this.longData.length;
	}

	@Override
	protected String getPacketInfo() {
		return "MySQL Long Data Packet";
	}

	/** 在 ServerPrepareHandler.sendLongData 中读取 pstmtId，可从该调用定位这一状态的使用时机。 */
	public long getPstmtId() {
		return pstmtId;
	}

	/** 在 ServerPrepareHandler.sendLongData 中读取 paramId，可从该调用定位这一状态的使用时机。 */
	public long getParamId() {
		return paramId;
	}

	/** 在 ServerPrepareHandler.sendLongData 中读取 longData，可从该调用定位这一状态的使用时机。 */
	public byte[] getLongData() {
		return longData;
	}

	
}
