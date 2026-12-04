package io.mycat.backend.jdbc.mongodb;

import java.sql.Date;
import java.sql.Time;
import java.sql.Timestamp;
import java.sql.Types;
import java.util.HashMap;

import com.mongodb.DBCursor;
import com.mongodb.DBObject;
import com.mongodb.BasicDBList;

/** 从 MongoSQLParser.query 可以跟到这里的构造过程。 */
public class MongoData {
	
   private DBCursor cursor;
   private long count;
   private String table;
   private DBObject groupby;
   
   private HashMap<String,Integer> map = new HashMap<String,Integer>(); 
   private boolean type=false;
   
   public MongoData(){
	 this.count=0;
	 this.cursor=null;
   }
   
   /** 在 MongoResultSet 的构造器 中读取 count，可从该调用定位这一状态的使用时机。 */
   public long getCount() {
	  return this.count;
   } 
   
   
   /** MongoSQLParser.query 会在此写入 count，随后按当前对象的生命周期保存。 */
   public void setCount(long count)  {
	  this.count=count;		
   } 
   
   /** 在 MongoResultSet 的构造器 中读取 table，可从该调用定位这一状态的使用时机。 */
   public String getTable() {
	  return this.table;
   }   
   
   /** MongoSQLParser.query 会在此写入 table，随后按当前对象的生命周期保存。 */
   public void setTable(String table)  {
	  this.table=table;		
   } 
   
   public DBObject getGrouyBy() {
	  return this.groupby;
   }   
   
   public BasicDBList getGrouyBys() {
	   if (this.groupby instanceof BasicDBList) {
		  return (BasicDBList)this.groupby;  
	   }	     
	   else {
	     return null;
	   }
   }

	/** 调用现场见 MongoSQLParser.query，可从那里追踪本次操作所处的流程。 */
	public void setGrouyBy(DBObject gb) {
		this.groupby = gb;
		this.type = true;
		if (gb instanceof BasicDBList) {
			BasicDBList basicDBList = (BasicDBList)gb;
			if(!basicDBList.isEmpty()){
				Object gb2 = basicDBList.get(0);
				if (gb2 instanceof DBObject) {
					for (String field : ((DBObject) gb2).keySet()) {
						Object val = ((DBObject) gb2).get(field);
						setField(field, getObjectToType(val));
					}
				}
			}
		}
	}
   
   /**
    * {@code ob instanceof Integer} 成立时直接返回 {@code Types.INTEGER}，其余输入继续走后面的分支。
    * 调用处见 MongoResultSet.SetFieldType。
    */
   public static int getObjectToType(Object ob){
		if (ob instanceof Integer) {
			return Types.INTEGER;
		}
		else if (ob instanceof Boolean) {
			return Types.BOOLEAN;
		}
		else if (ob instanceof Byte) {
			return Types.BIT;
		}	
		else if (ob instanceof Short) {
			return Types.INTEGER;
		}	
		else if (ob instanceof Float) {
			return Types.FLOAT;
		}			
		else if (ob instanceof Long) {
			return Types.BIGINT;
		}
		else if (ob instanceof Double) {
			return Types.DOUBLE;
		}			
		else if (ob instanceof Date) {
			return Types.DATE;
		}	
		else if (ob instanceof Time) {
			return Types.TIME;
		}	
		else if (ob instanceof Timestamp) {
			return Types.TIMESTAMP;
		}
		else if (ob instanceof String) {
			return Types.VARCHAR;
		}			
		else  {
			return Types.VARCHAR;
		}	   
   }
      
   public void setField(String field,int ftype)  {
	   map.put(field, ftype);
   } 
   
   /** 在 MongoResultSet 的构造器 中读取 map，可从该调用定位这一状态的使用时机。 */
   public HashMap<String,Integer> getFields()  {
	   return this.map;
   } 
   
   /** 在 MongoResultSet 的构造器 中读取 type，可从该调用定位这一状态的使用时机。 */
   public boolean getType() {
	  return this.type;
   }  
   
   /** 在 MongoStatement.executeQuery 中读取 cursor，可从该调用定位这一状态的使用时机。 */
   public DBCursor getCursor() {
	  return this.cursor;
   }  
  
   public DBCursor setCursor(DBCursor cursor)  {
	   return this.cursor=cursor;		
   }    
   
}
