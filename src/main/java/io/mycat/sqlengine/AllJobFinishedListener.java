package io.mycat.sqlengine;
/**
 * 从 EngineCtx.onJobFinished 可以跟到这里的 onAllJobFinished 调用。
 * called when all jobs in EngineCxt finished
 * @author wuzhih
 *
 */
public interface AllJobFinishedListener {

	void onAllJobFinished(EngineCtx ctx);
}
