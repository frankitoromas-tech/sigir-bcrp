package pe.gob.bcrp.sigir.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

public class PasswordChangeRequiredFilter extends OncePerRequestFilter {

    @Override
    protected void doFilterInternal(
            HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null
                && authentication.getPrincipal() instanceof UsuarioAppUserDetails details
                && details.getUsuario().isDebeCambiarPassword()
                && !isAllowedDuringPasswordChange(request)) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN);
            return;
        }
        filterChain.doFilter(request, response);
    }

    private boolean isAllowedDuringPasswordChange(HttpServletRequest request) {
        String contextPath = request.getContextPath();
        String path = request.getRequestURI().substring(contextPath.length());
        String method = request.getMethod();
        return ("GET".equals(method) && ("/api/v1/auth/csrf".equals(path) || "/api/v1/auth/me".equals(path)))
                || ("POST".equals(method)
                && ("/api/v1/auth/login".equals(path)
                || "/api/v1/auth/password".equals(path)
                || "/api/v1/auth/logout".equals(path)));
    }
}
