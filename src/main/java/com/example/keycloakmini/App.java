package com.example.keycloakmini;

import java.security.Principal;
import java.util.Collection;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.mapping.GrantedAuthoritiesMapper;
import org.springframework.security.oauth2.client.oidc.web.logout.OidcClientInitiatedLogoutSuccessHandler;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.core.oidc.user.OidcUserAuthority;
import org.springframework.security.oauth2.core.user.OAuth2UserAuthority;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.util.matcher.AntPathRequestMatcher;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

@SpringBootApplication // Đánh dấu đây là ứng dụng Spring Boot
@Controller            // Cho phép class này xử lý request (Controller)
public class App {

    // Hàm main khởi chạy ứng dụng
    public static void main(String[] args) {
        SpringApplication.run(App.class, args);
    }

    // ========================== CẤU HÌNH BẢO MẬT ==========================
    @Bean
    SecurityFilterChain filterChain(HttpSecurity http, ClientRegistrationRepository clientRegistrationRepository) throws Exception {
        // Logout handler sẽ gọi end_session_endpoint của Keycloak với id_token_hint và post_logout_redirect_uri
        OidcClientInitiatedLogoutSuccessHandler oidcLogout = new OidcClientInitiatedLogoutSuccessHandler(clientRegistrationRepository);
        // {baseUrl} sẽ được Spring thay bằng http://localhost:8080 (theo server.port)
        oidcLogout.setPostLogoutRedirectUri("{baseUrl}/");
        http
            // Quy định phân quyền cho từng URL
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/", "/css/**", "/js/**", "/images/**", "/debug", "/session-test").permitAll() // public
                .requestMatchers("/admin/**", "/admin").hasRole("ADMIN") // chỉ ADMIN mới vào được
                .requestMatchers("/user/**", "/user").hasAnyRole("USER", "ADMIN") // USER hoặc ADMIN đều vào được
                .anyRequest().authenticated() // còn lại yêu cầu login
            )
            // Cấu hình logout
            .logout(logout -> logout
                .logoutRequestMatcher(new AntPathRequestMatcher("/logout", "GET")) // cho phép logout bằng GET để bấm nút
                .logoutSuccessHandler(oidcLogout) // gọi Keycloak end_session và redirect về {baseUrl}/
                .invalidateHttpSession(true) // xoá session
                .clearAuthentication(true)   // xoá authentication
                .deleteCookies("JSESSIONID", "remember-me") // xoá cookie
                .permitAll()
            )
            // Cấu hình login qua OAuth2 (Keycloak)
            .oauth2Login(oauth2 -> oauth2
                .defaultSuccessUrl("/dashboard", true) // login xong thì chuyển về /dashboard
            )
            .csrf(csrf -> csrf.disable()); // Tắt CSRF (đơn giản khi dev)
        return http.build();
    }

    // ========================== ÁNH XẠ ROLE ==========================
    @Bean
    GrantedAuthoritiesMapper authoritiesMapper() {
        return authorities -> {
            Set<GrantedAuthority> mappedAuthorities = new HashSet<>();
            
            // Duyệt qua danh sách quyền từ Keycloak token
            authorities.forEach(authority -> {
                // Nếu user login bằng OIDC
                if (authority instanceof OidcUserAuthority oidcUserAuthority) {
                    try {
                        Object realmAccessObj = oidcUserAuthority.getAttributes().get("realm_access");
                        if (realmAccessObj instanceof Map<?, ?> realmAccess) {
                            Object rolesObj = realmAccess.get("roles");
                            if (rolesObj instanceof Collection<?> roles) {
                                roles.stream()
                                    .filter(String.class::isInstance)
                                    .map(String.class::cast)
                                    // chỉ map 2 role: admin / user
                                    .filter(role -> "admin".equals(role) || "user".equals(role))
                                    .forEach(role -> mappedAuthorities.add(() -> "ROLE_" + role.toUpperCase()));
                            }
                        }
                    } catch (Exception e) {
                        System.err.println("Error processing OidcUserAuthority: " + e.getMessage());
                    }
                } 
                // Nếu user login bằng OAuth2 chuẩn
                else if (authority instanceof OAuth2UserAuthority oauth2UserAuthority) {
                    try {
                        Object realmAccessObj = oauth2UserAuthority.getAttributes().get("realm_access");
                        if (realmAccessObj instanceof Map<?, ?> realmAccess) {
                            Object rolesObj = realmAccess.get("roles");
                            if (rolesObj instanceof Collection<?> roles) {
                                roles.stream()
                                    .filter(String.class::isInstance)
                                    .map(String.class::cast)
                                    .filter(role -> "admin".equals(role) || "user".equals(role))
                                    .forEach(role -> mappedAuthorities.add(() -> "ROLE_" + role.toUpperCase()));
                            }
                        }
                    } catch (Exception e) {
                        System.err.println("Error processing OAuth2UserAuthority: " + e.getMessage());
                    }
                }
            });
            
            return mappedAuthorities;
        };
    }

    // ========================== CONTROLLER ENDPOINTS ==========================

    @GetMapping("/")
    public String home() {
        return "home"; // trả về view home.html
    }

    @GetMapping("/dashboard")
    public String dashboard(Authentication authentication) {
        // Sau khi login → redirect theo role
        if (authentication != null && authentication.getAuthorities().stream()
                .anyMatch(auth -> auth.getAuthority().equals("ROLE_ADMIN"))) {
            return "redirect:/admin"; // nếu là admin
        }
        return "redirect:/user"; // mặc định user
    }




    // Endpoint login cho user + admin → chuyển hướng sang Keycloak login
    @GetMapping("/user/login")
    public String userLogin() {
        return "redirect:/oauth2/authorization/keycloak";
    }

    // Trang admin
    @GetMapping("/admin")
    public String adminPage(Model model, Principal principal) {
        model.addAttribute("username", principal != null ? principal.getName() : "Admin");
        return "admin"; // trả về view admin.html
    }

    // Trang user
    @GetMapping("/user")
    public String userPage(Model model, Principal principal) {
        model.addAttribute("username", principal != null ? principal.getName() : "User");
        return "user"; // trả về view user.html
    }

    // Logout bằng xoá session
    @GetMapping("/easy-logout")
    public String easyLogout(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }
        return "redirect:/";
    }


    // Private page → redirect sang dashboard
    @GetMapping("/private")
    public String privatePage() {
        return "redirect:/dashboard";
    }





//log out


}