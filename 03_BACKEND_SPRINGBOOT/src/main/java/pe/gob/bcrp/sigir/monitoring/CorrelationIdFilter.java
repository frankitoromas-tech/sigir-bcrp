package pe.gob.bcrp.sigir.monitoring;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.lang.NonNull;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.io.IOException;
import java.util.UUID;

/**
 * Filtro de observabilidad que asigna un Correlation-ID único (MDC traceId) a cada solicitud HTTP
 * para trazabilidad forense unificada en logs estructurados y respuestas API.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class CorrelationIdFilter extends OncePerRequestFilter implements WebMvcConfigurer {

    public static final String HEADER_CORRELATION_ID = "X-Correlation-Id";
    public static final String MDC_TRACE_ID = "traceId";
    public static final String MDC_USER = "usuario";
    private static final Logger log = LoggerFactory.getLogger(CorrelationIdFilter.class);

    @Override
    public void addInterceptors(@NonNull InterceptorRegistry registry) {
        registry.addInterceptor(new HandlerInterceptor() {
            @Override
            public boolean preHandle(@NonNull HttpServletRequest req,
                                     @NonNull HttpServletResponse res,
                                     @NonNull Object handler) {
                Authentication auth = SecurityContextHolder.getContext().getAuthentication();
                if (auth != null && auth.isAuthenticated() && !"anonymousUser".equals(auth.getName())) {
                    MDC.put(MDC_USER, auth.getName());
                }
                return true;
            }
        });
    }

    @Override
    protected void doFilterInternal(@NonNull HttpServletRequest request,
                                    @NonNull HttpServletResponse response,
                                    @NonNull FilterChain filterChain) throws ServletException, IOException {
        String incomingId = request.getHeader(HEADER_CORRELATION_ID);
        String traceId = (incomingId != null && !incomingId.isBlank())
                ? incomingId.trim()
                : UUID.randomUUID().toString().substring(0, 12);

        long inicio = System.currentTimeMillis();
        MDC.put(MDC_TRACE_ID, traceId);
        MDC.put(MDC_USER, "anonimo");
        response.setHeader(HEADER_CORRELATION_ID, traceId);

        try {
            filterChain.doFilter(request, response);
        } finally {
            long duracionMs = System.currentTimeMillis() - inicio;
            String uri = request.getRequestURI();
            if (uri != null && !uri.startsWith("/actuator/prometheus")) {
                log.info("HTTP {} {} -> status={} duracionMs={}",
                        request.getMethod(), uri, response.getStatus(), duracionMs);
            }
            MDC.remove(MDC_TRACE_ID);
            MDC.remove(MDC_USER);
        }
    }
}
