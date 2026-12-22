package tn.esprit.air_et_sante.aspect;

import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.annotation.AfterThrowing;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.stereotype.Component;

@Aspect
@Component
@Slf4j
public class ExceptionHandlingAspect {

    @AfterThrowing(
            pointcut = "execution(* tn.esprit.air_et_sante.service..*(..))",
            throwing = "exception"
    )
    public void gererException(JoinPoint joinPoint, Throwable exception) {
        log.error("Exception dans la méthode {} : {}",
                joinPoint.getSignature().getName(),
                exception.getMessage(), exception);
    }
}
