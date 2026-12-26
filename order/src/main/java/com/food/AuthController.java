package com.food;
import java.security.*;
import java.util.*;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/orders/auth")
public class AuthController {
  private final JdbcTemplate db;
  public AuthController(JdbcTemplate db) { this.db = db; }
  public record Form(String name, String email, String password) {}

  @PostMapping("/signup") public Map<String,String> signup(@RequestBody Form f) throws Exception {
    if (f.name() == null || f.name().isBlank() || f.email() == null || !f.email().contains("@") || f.password() == null || f.password().length() < 8)
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
    byte[] salt = new byte[16];
    new SecureRandom().nextBytes(salt);
    String s = Base64.getEncoder().encodeToString(salt), token = UUID.randomUUID().toString();
    try {
      db.update("INSERT INTO users(name,email,salt,hash,token) VALUES(?,?,?,?,?)", f.name(), f.email().trim().toLowerCase(), s, hash(f.password(), s), token);
    } catch (org.springframework.dao.DuplicateKeyException e) { throw new ResponseStatusException(HttpStatus.CONFLICT); }
    return Map.of("token", token);
  }

  @PostMapping("/login") public Map<String,String> login(@RequestBody Form f) throws Exception {
    var rows = db.queryForList("SELECT * FROM users WHERE email=?", String.valueOf(f.email()).trim().toLowerCase());
    if (rows.isEmpty() || f.password() == null || f.password().isEmpty()
        || !MessageDigest.isEqual(hash(f.password(), (String) rows.get(0).get("salt")).getBytes(), ((String) rows.get(0).get("hash")).getBytes()))
      throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
    String token = UUID.randomUUID().toString();
    db.update("UPDATE users SET token=? WHERE id=?", token, rows.get(0).get("id"));
    return Map.of("token", token);
  }

  private static String hash(String password, String salt) throws Exception {
    var spec = new PBEKeySpec(password.toCharArray(), Base64.getDecoder().decode(salt), 120_000, 256);
    return Base64.getEncoder().encodeToString(SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded());
  }

  static long userId(JdbcTemplate db, String token) {
    var ids = db.queryForList("SELECT id FROM users WHERE token=?", Long.class, token);
    if (ids.isEmpty()) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
    return ids.get(0);
  }
}
