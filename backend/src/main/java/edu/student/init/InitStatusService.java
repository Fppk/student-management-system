package edu.student.init;

import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

/**
 * 初始化状态（内存态，供 /init/status 与测试读取）。
 * 由 InitRunner 在启动时写入不写盘，不依赖数据库，因此数据库坏了也能显示原因。
 */
@Service
public class InitStatusService {

    public enum State { RUNNING, OK, FAIL }

    private volatile State state = State.RUNNING;
    private volatile String message = "初始化进行中";
    private volatile long costMs = 0;
    private volatile LocalDateTime finishedAt = null;

    public void markOk(long costMs) {
        this.costMs = costMs;
        this.finishedAt = LocalDateTime.now();
        this.message = "schema + seed 执行完成";
        this.state = State.OK;
    }

    public void markFail(String message) {
        this.costMs = -1;
        this.finishedAt = LocalDateTime.now();
        this.message = message;
        this.state = State.FAIL;
    }

    public State getState() { return state; }
    public String getMessage() { return message; }
    public long getCostMs() { return costMs; }
    public LocalDateTime getFinishedAt() { return finishedAt; }
}