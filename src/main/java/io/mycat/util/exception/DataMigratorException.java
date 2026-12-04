package io.mycat.util.exception;
/**
 * 从 DataIOFactory.createDataIO 可以跟到这里的构造过程。
 * 
 * @author haonan108
 *
 */
public class DataMigratorException  extends RuntimeException{

	private static final long serialVersionUID = -6706826479467595980L;

	public DataMigratorException() {
		super();
		
	}

	public DataMigratorException(String message, Throwable cause,
			boolean enableSuppression, boolean writableStackTrace) {
		super(message, cause, enableSuppression, writableStackTrace);
		
	}

	public DataMigratorException(String message, Throwable cause) {
		super(message, cause);
		
	}

	public DataMigratorException(String message) {
		super(message);
		
	}

	public DataMigratorException(Throwable cause) {
		super(cause);
		
	}
}
