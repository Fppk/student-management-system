package edu.student.init;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 初始化配置（第 2 章：@ConfigurationProperties 强类型绑定）。
 * 配置项在 application.yml 的 app.init 下，可被 application-dev.yml 覆盖。
 * 不用 Lombok，避免不同 JDK 版本的注解处理器兼容问题。
 */
@Component
@ConfigurationProperties(prefix = "app.init")
public class InitProperties {
    /** 是否执行 schema.sql（建表）。 */
    private boolean schema = true;
    /** 是否执行 data.sql（种子数据）。 */
    private boolean seed = true;
    /** /init/status 是否对外公开。 */
    private boolean statusPublic = true;

    public boolean isSchema() { return schema; }
    public void setSchema(boolean schema) { this.schema = schema; }
    public boolean isSeed() { return seed; }
    public void setSeed(boolean seed) { this.seed = seed; }
    public boolean isStatusPublic() { return statusPublic; }
    public void setStatusPublic(boolean statusPublic) { this.statusPublic = statusPublic; }
}