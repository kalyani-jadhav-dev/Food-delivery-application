package com.food;
import java.util.*;
import org.springframework.boot.*;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.web.bind.annotation.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
@SpringBootApplication
@RestController
@RequestMapping("/api/deliverys")
public class DeliveryApp {
  private final JdbcTemplate db;
  public DeliveryApp(JdbcTemplate db) { this.db = db; }
  public static void main(String[] a) { SpringApplication.run(DeliveryApp.class, a); }
  @GetMapping("/ping") public String ping() { return "ok"; }
  @PostMapping("/assign/{orderId}") @Transactional
  public Map<String,Object> assign(@PathVariable long orderId, @RequestParam boolean fail) {
    if (fail || db.update("UPDATE riders SET order_id=? WHERE order_id IS NULL LIMIT 1", orderId) == 0)
      throw new IllegalStateException("No delivery partner available");
    return Map.of("rider", db.queryForObject("SELECT name FROM riders WHERE order_id=?", String.class, orderId));
  }
  @PostMapping("/release/{orderId}")
  public void release(@PathVariable long orderId) { db.update("UPDATE riders SET order_id=NULL WHERE order_id=?", orderId); }
}
