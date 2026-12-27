package dz.netmonitor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.*;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.*;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
@Configuration
public class SecurityConfig {
 @Bean PasswordEncoder encoder(){return new BCryptPasswordEncoder();}
 @Bean UserDetailsService users(PasswordEncoder e,@Value("${netmonitor.password}") String admin,@Value("${netmonitor.viewer-password}") String viewer){
  return new InMemoryUserDetailsManager(User.withUsername("admin").password(e.encode(admin)).roles("ADMIN").build(),User.withUsername("viewer").password(e.encode(viewer)).roles("VIEWER").build());
 }
 @Bean SecurityFilterChain filter(HttpSecurity h) throws Exception{
  h.authorizeHttpRequests(a->a
   .requestMatchers("/","/index.html","/assets/**","/favicon.ico","/api/csrf","/login","/error").permitAll()
   .requestMatchers(org.springframework.http.HttpMethod.GET,"/api/**").authenticated()
   .requestMatchers("/api/**").hasRole("ADMIN")
   .anyRequest().authenticated())
  .formLogin(f->f.loginPage("/").loginProcessingUrl("/login").successHandler((q,r,a)->r.setStatus(204)).failureHandler((q,r,e)->r.setStatus(401)).permitAll())
  .logout(l->l.logoutSuccessHandler((q,r,a)->r.setStatus(204)))
  .exceptionHandling(e->e.authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)));
  return h.build();
 }
}
