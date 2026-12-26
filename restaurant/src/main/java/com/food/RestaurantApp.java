package com.food;
import java.util.*;
import org.springframework.boot.*;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.web.bind.annotation.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
@SpringBootApplication
@RestController
@RequestMapping("/api/restaurants")
public class RestaurantApp {
  private final JdbcTemplate db;
  public RestaurantApp(JdbcTemplate db) { this.db = db; }
  public static void main(String[] a) { SpringApplication.run(RestaurantApp.class, a); }
  @GetMapping("/ping") public String ping() { return "ok"; }
  @GetMapping public List<Map<String,Object>> menu() { return db.queryForList("SELECT * FROM menu"); }
  public record Item(int id, int qty) {}
  @PostMapping("/reserve") @Transactional
  public Map<String,Object> reserve(@RequestBody List<Item> items) {
    int total = 0;
    for (Item i : items) {
      if (i.qty() < 1 || db.update("UPDATE menu SET stock=stock-? WHERE id=? AND stock>=?", i.qty(), i.id(), i.qty()) == 0)
        throw new IllegalStateException("Item not available");
      total += i.qty() * db.queryForObject("SELECT price FROM menu WHERE id=?", Integer.class, i.id());
    }
    return Map.of("total", total);
  }
  @PostMapping("/release") @Transactional
  public void release(@RequestBody List<Item> items) {
    for (Item i : items) db.update("UPDATE menu SET stock=stock+? WHERE id=?", i.qty(), i.id());
  }
}
