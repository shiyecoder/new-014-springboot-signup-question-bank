package com.exam.config;

import com.exam.common.LoginUser;
import com.exam.common.OpLog;
import com.exam.entity.SysOperationLog;
import com.exam.mapper.SysOperationLogMapper;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import java.time.LocalDateTime;
import java.util.Arrays;

/**
 * 后台写操作审计：拦截 @OpLog 注解方法，记录操作人、模块、URI、耗时。
 * 日志落库失败不影响主流程（审计是旁路）。
 */
@Slf4j
@Aspect
@Component
public class OperationLogAspect {

    @Resource
    private SysOperationLogMapper logMapper;

    @Around("@annotation(opLog)")
    public Object around(ProceedingJoinPoint pjp, OpLog opLog) throws Throwable {
        long start = System.currentTimeMillis();
        try {
            return pjp.proceed();
        } finally {
            try {
                SysOperationLog entity = new SysOperationLog();
                entity.setOperatorId(LoginUser.id());
                entity.setModule(opLog.module());
                entity.setAction(opLog.action());
                ServletRequestAttributes attrs =
                        (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
                if (attrs != null) {
                    HttpServletRequest req = attrs.getRequest();
                    entity.setRequestUri(req.getRequestURI());
                    entity.setRequestMethod(req.getMethod());
                    entity.setIp(req.getRemoteAddr());
                }
                String args = Arrays.toString(pjp.getArgs());
                entity.setParams(args.length() > 500 ? args.substring(0, 500) : args);
                entity.setCostMs((int) (System.currentTimeMillis() - start));
                entity.setCreateTime(LocalDateTime.now());
                logMapper.insert(entity);
            } catch (Exception e) {
                log.warn("操作日志落库失败：{}", e.getMessage());
            }
        }
    }
}
