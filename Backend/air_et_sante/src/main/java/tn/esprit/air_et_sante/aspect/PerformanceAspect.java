package tn.esprit.air_et_sante.aspect;

import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.stereotype.Component;

@Aspect
@Component
@Slf4j
public class PerformanceAspect {

    @Around("execution(* tn.esprit.air_et_sante.service..*(..))")
    public Object mesurerPerformance(ProceedingJoinPoint joinPoint)
            throws Throwable {

        long debut = System.currentTimeMillis();

        try {
            return joinPoint.proceed();
        } finally {
            long duree = System.currentTimeMillis() - debut;
            String methode = joinPoint.getSignature().getName();

            log.info("Temps d'exécution de {} : {} ms", methode, duree);

            if (duree > 1000) {
                log.warn("ALERTE PERFORMANCE : {} a dépassé 1000 ms",
                        methode);
            }
        }
    }
}
