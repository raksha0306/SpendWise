package com.spendwise.config;

import com.spendwise.repository.AccountRepository;
import com.spendwise.service.Accounts;
import org.springframework.context.annotation.*;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.*;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.util.matcher.RequestMatcher;

@Configuration
public class SecurityConfig {
    @Bean BCryptPasswordEncoder passwordEncoder() { return new BCryptPasswordEncoder(); }

    @Bean UserDetailsService login(AccountRepository users) {
        return email -> {
            var account = users.findByEmail(Accounts.normalize(email))
                    .orElseThrow(() -> new UsernameNotFoundException("Invalid login"));
            return User.withUsername(account.email).password(account.passwordHash).roles("USER").build();
        };
    }

    @Bean SecurityFilterChain security(HttpSecurity http) throws Exception {
        RequestMatcher api = request -> request.getRequestURI().startsWith("/api/");
        return http.authorizeHttpRequests(auth -> auth
                .requestMatchers("/register","/login","/css/**","/js/**","/webjars/**","/error").permitAll()
                .anyRequest().authenticated())
            .formLogin(form -> form.loginPage("/login").defaultSuccessUrl("/",true))
            .logout(logout -> logout.logoutSuccessUrl("/login?logout"))
            .exceptionHandling(errors -> errors.authenticationEntryPoint((req,res,ex) -> {
                if (api.matches(req)) res.setStatus(401);
                else res.sendRedirect("/login");
            }))
            .build();
    }
}
