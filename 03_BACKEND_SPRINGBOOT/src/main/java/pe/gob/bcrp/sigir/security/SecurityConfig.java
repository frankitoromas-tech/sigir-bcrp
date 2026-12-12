package pe.gob.bcrp.sigir.security;

import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AnonymousAuthenticationFilter;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;
import org.springframework.security.web.csrf.HttpSessionCsrfTokenRepository;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import pe.gob.bcrp.sigir.domain.enums.RolUsuario;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        HttpSessionCsrfTokenRepository csrfRepository = new HttpSessionCsrfTokenRepository();
        csrfRepository.setHeaderName("X-CSRF-TOKEN");
        HttpSessionSecurityContextRepository contextRepository = new HttpSessionSecurityContextRepository();

        http
            .csrf(csrf -> csrf
                .csrfTokenRepository(csrfRepository)
                .csrfTokenRequestHandler(new CsrfTokenRequestAttributeHandler()))
            .securityContext(context -> context
                .securityContextRepository(contextRepository)
                .requireExplicitSave(true))
            .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.IF_REQUIRED))
            .addFilterAfter(new PasswordChangeRequiredFilter(), AnonymousAuthenticationFilter.class)
            .httpBasic(basic -> basic.disable())
            .formLogin(form -> form.disable())
            .logout(logout -> logout.disable())
            .exceptionHandling(exceptions -> exceptions
                .authenticationEntryPoint((request, response, ex) ->
                    response.sendError(HttpServletResponse.SC_UNAUTHORIZED))
                .accessDeniedHandler((request, response, ex) ->
                    response.sendError(HttpServletResponse.SC_FORBIDDEN)))
            .authorizeHttpRequests(auth -> auth
                .requestMatchers(
                    "/v3/api-docs/**",
                    "/swagger-ui/**",
                    "/swagger-ui.html",
                    "/actuator/**",
                    "/api/v1/auth/csrf",
                    "/api/v1/auth/login",
                    "/api/v1/telemetria/**"
                ).permitAll()
                .requestMatchers(HttpMethod.POST, "/api/v1/auth/registration-requests").permitAll()
                .requestMatchers("/api/v1/auth/**").authenticated()
                .requestMatchers("/api/v1/admin/users", "/api/v1/admin/users/**")
                    .hasRole(RolUsuario.ADMIN.name())
                .requestMatchers(HttpMethod.GET, "/api/v1/auditoria")
                    .hasAnyRole(RolUsuario.ADMIN.name(), RolUsuario.AUDITOR.name())
                .requestMatchers(HttpMethod.POST, "/api/v1/entidades/**")
                    .hasAnyRole(RolUsuario.ADMIN.name(), RolUsuario.SUPERVISOR.name())
                .requestMatchers(HttpMethod.GET, "/api/v1/entidades/**")
                    .hasAnyRole(RolUsuario.ADMIN.name(), RolUsuario.SUPERVISOR.name(),
                            RolUsuario.OPERADOR.name(), RolUsuario.AUDITOR.name())
                .requestMatchers(HttpMethod.HEAD, "/api/v1/entidades/**")
                    .hasAnyRole(RolUsuario.ADMIN.name(), RolUsuario.SUPERVISOR.name(),
                            RolUsuario.OPERADOR.name(), RolUsuario.AUDITOR.name())
                .requestMatchers(HttpMethod.POST, "/api/v1/incidentes/**")
                    .hasAnyRole(RolUsuario.ADMIN.name(), RolUsuario.SUPERVISOR.name(), RolUsuario.OPERADOR.name())
                .requestMatchers(HttpMethod.PATCH, "/api/v1/incidentes/**")
                    .hasAnyRole(RolUsuario.ADMIN.name(), RolUsuario.SUPERVISOR.name(), RolUsuario.OPERADOR.name())
                .requestMatchers(HttpMethod.GET, "/api/v1/incidentes/**")
                    .hasAnyRole(RolUsuario.ADMIN.name(), RolUsuario.SUPERVISOR.name(),
                            RolUsuario.OPERADOR.name(), RolUsuario.AUDITOR.name())
                .requestMatchers(HttpMethod.HEAD, "/api/v1/incidentes/**")
                    .hasAnyRole(RolUsuario.ADMIN.name(), RolUsuario.SUPERVISOR.name(),
                            RolUsuario.OPERADOR.name(), RolUsuario.AUDITOR.name())
                .requestMatchers(HttpMethod.GET, "/api/v1/reportes/**")
                    .hasAnyRole(RolUsuario.ADMIN.name(), RolUsuario.SUPERVISOR.name(),
                            RolUsuario.OPERADOR.name(), RolUsuario.AUDITOR.name())
                .requestMatchers(HttpMethod.HEAD, "/api/v1/reportes/**")
                    .hasAnyRole(RolUsuario.ADMIN.name(), RolUsuario.SUPERVISOR.name(),
                            RolUsuario.OPERADOR.name(), RolUsuario.AUDITOR.name())
                .requestMatchers(HttpMethod.POST, "/api/v1/reportes/generar-sft")
                    .hasAnyRole(RolUsuario.ADMIN.name(), RolUsuario.SUPERVISOR.name(),
                            RolUsuario.OPERADOR.name(), RolUsuario.AUDITOR.name())
                .requestMatchers("/api/v1/entidades/**", "/api/v1/incidentes/**", "/api/v1/reportes/**")
                    .denyAll()
                .requestMatchers("/api/v1/**").denyAll()
                .anyRequest().authenticated());

        return http.build();
    }

    @Bean
    public AuthenticationManager authenticationManager(
            UserDetailsService userDetailsService, PasswordEncoder passwordEncoder) {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider();
        provider.setUserDetailsService(userDetailsService);
        provider.setPasswordEncoder(passwordEncoder);
        return new ProviderManager(provider);
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
