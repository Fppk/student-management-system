package edu.student.common;

import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.io.IOException;
import java.util.stream.Collectors;

/**
 * 全局异常处理（第 4 章）。业务代码只管抛 {@link BizException} 或直接返回 Result，
 * 禁止在各 Controller 里手写 try/catch 包装返回。公共契约，改动请走 PR。
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(BizException.class)
    public ResponseEntity<Result<Void>> onBiz(BizException e) {
        return ResponseEntity.status(e.getHttpStatus())
                .body(Result.fail(e.getCode(), e.getMessage()));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Result<Void>> onInvalid(MethodArgumentNotValidException e) {
        String msg = e.getBindingResult().getFieldErrors().stream()
                .map(FieldError::getDefaultMessage)
                .collect(Collectors.joining("; "));
        return ResponseEntity.badRequest().body(Result.fail(400, msg));
    }

    @ExceptionHandler(DuplicateKeyException.class)
    public ResponseEntity<Result<Void>> onDuplicate(DuplicateKeyException e) {
        return ResponseEntity.badRequest()
                .body(Result.fail(400, "数据已存在（学号、课程代码或选课记录重复），请检查后重试"));
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<Result<Void>> onDataIntegrity(DataIntegrityViolationException e) {
        log.warn("数据完整性约束校验失败：{}", e.getMessage());
        return ResponseEntity.badRequest()
                .body(Result.fail(400, "数据格式或长度不符合要求，请检查输入"));
    }

    @ExceptionHandler({
            HttpMessageNotReadableException.class,
            MissingServletRequestParameterException.class,
            MethodArgumentTypeMismatchException.class
    })
    public ResponseEntity<Result<Void>> onBadRequest(Exception e) {
        log.warn("请求参数错误：{}", e.getMessage());
        return ResponseEntity.badRequest()
                .body(Result.fail(400, "请求参数格式错误或缺失，请检查输入"));
    }

    /**
     * 路径不存在（打错地址、静态资源缺失）。不能落到下面的 {@link #onAny}，否则会变成 500。
     * 这里走容器的 sendError 重新派发到 /error，浏览器拿到 templates/error/404.html，接口拿到 404 JSON。
     */
    @ExceptionHandler(NoResourceFoundException.class)
    public void onNotFound(NoResourceFoundException e, HttpServletResponse response) throws IOException {
        response.sendError(HttpServletResponse.SC_NOT_FOUND);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Result<Void>> onAny(Exception e) {
        log.error("未处理服务异常", e);
        return ResponseEntity.internalServerError()
                .body(Result.fail(500, "服务内部错误，请稍后重试"));
    }
}
