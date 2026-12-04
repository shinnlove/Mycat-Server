package io.mycat.manager.response;


import org.slf4j.Logger; import org.slf4j.LoggerFactory;

import io.mycat.manager.ManagerConnection;
import io.mycat.net.mysql.OkPacket;
import io.mycat.statistic.stat.QueryConditionAnalyzer;

/** 从 ReloadHandler.handle 可以跟到这里的 execute 调用。 */
public class ReloadQueryCf {
	
	private static final Logger logger = LoggerFactory.getLogger(ReloadSqlSlowTime.class);

    /** 调用现场见 ReloadHandler.handle，可从那里追踪本次操作所处的流程。 */
    public static void execute(ManagerConnection c, String cf) {
    	
    	if ( cf == null ) {
            cf = "NULL";
        }
    	
    	QueryConditionAnalyzer.getInstance().setCf(cf);
    	
        StringBuilder s = new StringBuilder();
        s.append(c).append("Reset show  @@sql.condition="+ cf +" success by manager");
        
        logger.warn(s.toString());
        
        OkPacket ok = new OkPacket();
        ok.packetId = 1;
        ok.affectedRows = 1;
        ok.serverStatus = 2;
        ok.message = "Reset show  @@sql.condition success".getBytes();
        ok.write(c);
        
        System.out.println(s.toString());
    }

}
