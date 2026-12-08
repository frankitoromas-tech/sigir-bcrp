package pe.gob.bcrp.sigir.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.ldap.authentication.ad.ActiveDirectoryLdapAuthenticationProvider;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.Arrays;
import java.util.List;

/**
 * Configuración de seguridad de la API: autenticación HTTP Basic sin estado (sin sesión ni CSRF),
 * CORS, autorización por rol y usuarios de respaldo para entorno local. Habilita además la
 * seguridad a nivel de método ({@code @EnableMethodSecurity}).
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    @Value("${spring.ldap.urls:${ldap.urls:ldap://localhost:389}}")
    private String ldapUrl;

    @Value("${spring.ldap.domain:${ldap.domain:bcrp.local}}")
    private String ldapDomain;

    /**
     * Define la cadena de filtros de seguridad. Son públicos: las solicitudes {@code OPTIONS}, la
     * documentación Swagger/OpenAPI, {@code /actuator/**}, {@code /api/v1/auth/**} y
     * {@code /api/v1/telemetria/**}. Las rutas {@code /api/v1/entidades/**}, {@code /api/v1/incidentes/**}
     * y {@code /api/v1/reportes/**} exigen alguno de los roles {@code OPERADOR}, {@code SUPERVISOR} o
     * {@code ADMIN}; el resto de solicitudes solo requiere autenticación.
     *
     * @param http constructor de seguridad HTTP de Spring Security
     * @param problemDetailHandler traduce los rechazos 401/403 a respuestas RFC 7807
     * @return la cadena de filtros construida
     * @throws Exception si falla la construcción de la cadena de filtros
     */
    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http,
                                                   ProblemDetailSecurityHandler problemDetailHandler) throws Exception {
        http
            .cors(cors -> cors.configurationSource(corsConfigurationSource()))
            .csrf(AbstractHttpConfigurer::disable)
            .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(auth -> auth
                // Endpoints públicos: Documentación Swagger, estado de salud y recursos estáticos
                .requestMatchers(org.springframework.http.HttpMethod.OPTIONS, "/**").permitAll()
                .requestMatchers(
                    "/v3/api-docs/**",
                    "/swagger-ui/**",
                    "/swagger-ui.html",
                    "/actuator/**",
                    "/api/v1/auth/**",
                    "/api/v1/telemetria/**"
                ).permitAll()
                // Operaciones de consulta y monitoreo
                .requestMatchers("/api/v1/entidades/**", "/api/v1/incidentes/**", "/api/v1/reportes/**")
                .hasAnyRole("OPERADOR", "SUPERVISOR", "ADMIN")
                .anyRequest().authenticated()
            )
            .httpBasic(basic -> basic.authenticationEntryPoint(problemDetailHandler))
            // 401/403 como ProblemDetail (RFC 7807) también fuera de los controladores
            .exceptionHandling(ex -> ex
                .authenticationEntryPoint(problemDetailHandler)
                .accessDeniedHandler(problemDetailHandler));

        return http.build();
    }

    /**
     * Proveedor de Autenticación integrado con Active Directory (LDAP corporativo).
     * Mantiene un solo login institucional.
     *
     * Si la creación del proveedor falla, devuelve un {@link ProviderManager} sin proveedores
     * (ninguna autenticación tendrá éxito a través de este gestor).
     *
     * @param userDetailsService servicio de usuarios de respaldo (recibido, no utilizado en este método)
     * @param passwordEncoder    codificador de contraseñas (recibido, no utilizado en este método)
     * @return el gestor de autenticación basado en Active Directory
     */
    @Bean
    public AuthenticationManager authenticationManager(UserDetailsService userDetailsService, PasswordEncoder passwordEncoder) {
        try {
            ActiveDirectoryLdapAuthenticationProvider adProvider =
                    new ActiveDirectoryLdapAuthenticationProvider(ldapDomain, ldapUrl);
            adProvider.setConvertSubErrorCodesToExceptions(true);
            adProvider.setUseAuthenticationRequestCredentials(true);
            return new ProviderManager(List.of(adProvider));
        } catch (Exception ex) {
            // Fallback en memoria si el controlador de dominio no está presente en entorno local
            return new ProviderManager(List.of());
        }
    }

    /**
     * Usuarios de respaldo corporativos para pruebas locales sin requerir Active Directory real.
     * Define en memoria los usuarios {@code operador.noc} (rol OPERADOR), {@code supervisor.bcrp}
     * (SUPERVISOR y OPERADOR) y {@code admin.ti} (ADMIN, SUPERVISOR y OPERADOR).
     *
     * @param passwordEncoder codificador con el que se cifran las contraseñas de los usuarios
     * @return el servicio de usuarios en memoria
     */
    @Bean
    public UserDetailsService userDetailsService(PasswordEncoder passwordEncoder) {
        UserDetails operador = User.builder()
                .username("operador.noc")
                .password(passwordEncoder.encode("Bcrp2026!"))
                .roles("OPERADOR")
                .build();

        UserDetails supervisor = User.builder()
                .username("supervisor.bcrp")
                .password(passwordEncoder.encode("Bcrp2026!"))
                .roles("SUPERVISOR", "OPERADOR")
                .build();

        UserDetails admin = User.builder()
                .username("admin.ti")
                .password(passwordEncoder.encode("Bcrp2026!"))
                .roles("ADMIN", "SUPERVISOR", "OPERADOR")
                .build();

        return new InMemoryUserDetailsManager(operador, supervisor, admin);
    }

    /**
     * Codificador de contraseñas BCrypt usado para las credenciales de los usuarios de respaldo.
     *
     * @return el codificador de contraseñas
     */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    /**
     * Configuración CORS aplicada a todas las rutas: permite cualquier origen, los métodos GET, POST,
     * PUT, PATCH, DELETE y OPTIONS, y las cabeceras {@code Authorization}, {@code Content-Type} y
     * {@code X-Requested-With}.
     *
     * @return la fuente de configuración CORS
     */
    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowedOrigins(List.of("*"));
        configuration.setAllowedMethods(Arrays.asList("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        configuration.setAllowedHeaders(Arrays.asList("Authorization", "Content-Type", "X-Requested-With"));
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }
}
