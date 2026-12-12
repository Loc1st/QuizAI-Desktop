package com.quizai.server.auth;
import com.quizai.server.security.SessionPrincipal;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.http.*;
import java.util.Map;
@RestController @Profile({"v2-dev","v2-test"}) @RequestMapping("/api/v2")
public class AccountController {
 private final AccountService accounts;private final AuthService auth;
 public AccountController(AccountService accounts,AuthService auth){this.accounts=accounts;this.auth=auth;}
 private static <T> ResponseEntity<T> ok(T value){return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(value);}
 @PostMapping("/auth/register") public ResponseEntity<AccountDtos.User> register(@RequestBody AccountDtos.Register r){return ResponseEntity.status(201).cacheControl(CacheControl.noStore()).body(accounts.register(r));}
 @PostMapping("/auth/login") public ResponseEntity<AccountDtos.LoginResult> login(@RequestBody AccountDtos.Login r){return ok(accounts.login(r));}
 @GetMapping("/auth/session") public ResponseEntity<AccountDtos.Session> session(@AuthenticationPrincipal SessionPrincipal p){return ok(new AccountDtos.Session(p.expiresAt(),accounts.profile(p)));}
 @PostMapping("/auth/logout") public ResponseEntity<Void> logout(@AuthenticationPrincipal SessionPrincipal p){auth.logout(p);return ResponseEntity.noContent().cacheControl(CacheControl.noStore()).build();}
 @GetMapping("/account/profile") public ResponseEntity<AccountDtos.User> profile(@AuthenticationPrincipal SessionPrincipal p){return ok(accounts.profile(p));}
 @PatchMapping("/account/profile") public ResponseEntity<AccountDtos.User> update(@AuthenticationPrincipal SessionPrincipal p,@RequestBody Map<String,Object> fields){return ok(accounts.update(p,fields));}
 @PostMapping("/account/password") public ResponseEntity<Void> password(@AuthenticationPrincipal SessionPrincipal p,@RequestBody AccountDtos.Password r){accounts.password(p,r);return ResponseEntity.noContent().cacheControl(CacheControl.noStore()).build();}
}
