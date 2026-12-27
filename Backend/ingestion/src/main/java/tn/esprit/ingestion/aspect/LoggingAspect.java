package tn.esprit.ingestion.aspect;

import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.annotation.*;
import org.springframework.stereotype.Component;
import java.util.Arrays;

@Aspect @Component @Slf4j
public class LoggingAspect {
    @Before("execution(* tn.esprit.ingestion.service..*(..))")
    public void before(JoinPoint jp) {
        log.info("Appel de {} avec paramètres {}", jp.getSignature().getName(), Arrays.toString(jp.getArgs()));
    }
    @After("execution(* tn.esprit.ingestion.service..*(..))")
    public void after(JoinPoint jp) { log.info("Fin d'exécution de {}", jp.getSignature().getName()); }
}
