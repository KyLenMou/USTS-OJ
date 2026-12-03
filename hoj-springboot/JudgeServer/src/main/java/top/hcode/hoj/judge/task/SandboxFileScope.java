package top.hcode.hoj.judge.task;

import org.springframework.util.StringUtils;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

/**
 * 沙箱缓存文件作用域管理（三级缓存 GC 核心组件）
 * 追踪当前作用域内的 go-judge copyOutCached fileId，支持所有权转移与按轮即时释放，
 * 并在退出作用域（含异常路径）时兜底回收全部剩余缓存文件，确保零泄漏。
 */
public class SandboxFileScope implements AutoCloseable {

    private final Consumer<String> fileDeleter;
    private final Set<String> trackedFileIds = ConcurrentHashMap.newKeySet();

    public SandboxFileScope(Consumer<String> fileDeleter) {
        this.fileDeleter = fileDeleter;
    }

    public void track(String fileId) {
        if (!StringUtils.isEmpty(fileId)) {
            trackedFileIds.add(fileId);
        }
    }

    public void detach(String fileId) {
        if (!StringUtils.isEmpty(fileId)) {
            trackedFileIds.remove(fileId);
        }
    }

    public void releaseNow(String fileId) {
        if (StringUtils.isEmpty(fileId)) {
            return;
        }
        if (trackedFileIds.remove(fileId) && fileDeleter != null) {
            fileDeleter.accept(fileId);
        }
    }

    @Override
    public void close() {
        if (fileDeleter == null) {
            trackedFileIds.clear();
            return;
        }
        for (String fileId : trackedFileIds) {
            if (trackedFileIds.remove(fileId)) {
                fileDeleter.accept(fileId);
            }
        }
    }
}
