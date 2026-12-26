package com.food;
import java.util.*;
import java.util.stream.Collectors;
import java.security.MessageDigest;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.client.RestClient;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.boot.*;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.web.bind.annotation.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
@SpringBootApplication
@RestController
@RequestMapping("/api/orders")
public class OrderApp {
  private final JdbcTemplate db;
  public OrderApp(JdbcTemplate db) { this.db = db; }
  public static void main(String[] a) { SpringApplication.run(OrderApp.class, a); }
  @GetMapping("/ping") public String ping() { return "ok"; }
  private final RestClient restaurant = RestClient.create("http://localhost:8081/api/restaurants");
  private final RestClient delivery = RestClient.create("http://localhost:8083/api/deliverys");
  public record Item(int id, int qty) {}
  public record Req(List<Item> items, boolean failDelivery) {}

  @GetMapping public List<Map<String,Object>> all(@RequestHeader(value = "Authorization", required = false) String token) {
    return db.queryForList("SELECT o.* FROM orders o JOIN user_orders u ON u.order_id=o.id WHERE u.user_id=? ORDER BY o.id DESC LIMIT 10", AuthController.userId(db, token));
  }

  // Saga orchestrator: each step is a local transaction; failures are compensated in reverse.
  private Map<String,Object> place(Req req) {
    List<String> steps = new ArrayList<>();
    Object total;
    try {
      total = restaurant.post().uri("/reserve").body(req.items()).retrieve().body(Map.class).get("total");
      steps.add("RESTAURANT_OK");
    } catch (Exception e) { return Map.of("status", "REJECTED", "steps", List.of("RESTAURANT_FAILED")); }
    Long id = null;
    try {
      var key = new GeneratedKeyHolder();
      db.update(c -> {
        var p = c.prepareStatement("INSERT INTO orders(total,status) VALUES(?, 'PENDING')", new String[]{"id"});
        p.setObject(1, total); return p;
      }, key);
      id = key.getKey().longValue();
      steps.add("ORDER_OK");
      Object rider = delivery.post().uri("/assign/{id}?fail={f}", id, req.failDelivery()).retrieve().body(Map.class).get("rider");
      db.update("UPDATE orders SET status='ON_THE_WAY', rider=? WHERE id=?", rider, id);
      steps.add("DELIVERY_OK");
      return Map.of("id", id, "status", "ON_THE_WAY", "rider", rider, "total", total, "steps", steps);
    } catch (Exception e) {
      steps.add(id == null ? "ORDER_FAILED" : "DELIVERY_FAILED");
      String status = "CANCELLED";
      try {
        if (id != null) delivery.post().uri("/release/{id}", id).retrieve().toBodilessEntity();
      } catch (Exception x) { status = "COMPENSATION_FAILED"; }
      try { restaurant.post().uri("/release").body(req.items()).retrieve().toBodilessEntity(); }
      catch (Exception x) { status = "COMPENSATION_FAILED"; }
      if (id != null) db.update("UPDATE orders SET status=? WHERE id=?", status, id);
      steps.add(status);
      return Map.of("status", status, "steps", steps);
    }
  }
  @Value("${razorpay.key-id:}") private String keyId;
  @Value("${razorpay.key-secret:}") private String keySecret;
  private RestClient razorpay() {
    return RestClient.builder().baseUrl("https://api.razorpay.com/v1").defaultHeaders(h -> h.setBasicAuth(keyId, keySecret)).build();
  }

  @PostMapping("/checkout") public Map<String,Object> checkout(@RequestHeader(value = "Authorization", required = false) String token, @RequestBody List<Item> items) {
    long user = AuthController.userId(db, token);
    List<?> menu = restaurant.get().uri("").retrieve().body(List.class);
    int total = 0;
    for (Item i : items) {
      if (i.qty() < 1) throw new IllegalArgumentException("Bad quantity");
      Map<?,?> dish = menu.stream().map(m -> (Map<?,?>) m).filter(m -> ((Number) m.get("id")).intValue() == i.id()).findFirst().orElseThrow();
      total += ((Number) dish.get("price")).intValue() * i.qty();
    }
    Object rid = razorpay().post().uri("/orders").body(Map.of("amount", total * 100, "currency", "INR", "payment_capture", 1)).retrieve().body(Map.class).get("id");
    db.update("INSERT INTO payments(rid,items) VALUES(?,?)", rid, items.stream().map(i -> i.id() + ":" + i.qty()).collect(Collectors.joining(",")));
    db.update("INSERT INTO payment_users VALUES(?,?)", rid, user);
    return Map.of("key", keyId, "orderId", rid, "amount", total * 100);
  }

  public record Pay(String orderId, String paymentId, String signature, boolean failDelivery) {}

  @PostMapping("/pay") public Map<String,Object> pay(@RequestBody Pay p) throws Exception {
    Mac mac = Mac.getInstance("HmacSHA256");
    mac.init(new SecretKeySpec(keySecret.getBytes(), "HmacSHA256"));
    String expected = HexFormat.of().formatHex(mac.doFinal((p.orderId() + "|" + p.paymentId()).getBytes()));
    if (!MessageDigest.isEqual(expected.getBytes(), String.valueOf(p.signature()).getBytes())
        || db.update("UPDATE payments SET used=TRUE WHERE rid=? AND used=FALSE", p.orderId()) == 0)
      throw new IllegalStateException("Payment verification failed");
    Map<String,Object> result;
    try {
      String saved = db.queryForObject("SELECT items FROM payments WHERE rid=?", String.class, p.orderId());
      List<Item> items = Arrays.stream(saved.split(",")).map(x -> x.split(":")).map(x -> new Item(Integer.parseInt(x[0]), Integer.parseInt(x[1]))).toList();
      result = new HashMap<>(place(new Req(items, p.failDelivery())));
    } catch (Exception e) { result = new HashMap<>(Map.of("status", "CANCELLED", "steps", List.of())); }
    if (result.get("id") != null)
      db.update("INSERT INTO user_orders SELECT ?, user_id FROM payment_users WHERE rid=?", result.get("id"), p.orderId());
    if (!"ON_THE_WAY".equals(result.get("status"))) {
      try {
        razorpay().post().uri("/payments/{id}/refund", p.paymentId()).body(Map.of()).retrieve().toBodilessEntity();
        result.put("refunded", true);
      } catch (Exception e) { result.put("refunded", false); }
    }
    return result;
  }

  @PostMapping("/{id}/delivered") public void delivered(@PathVariable long id, @RequestHeader(value = "Authorization", required = false) String token) {
    if (db.queryForObject("SELECT COUNT(*) FROM user_orders WHERE order_id=? AND user_id=?", Integer.class, id, AuthController.userId(db, token)) == 0) return;
    delivery.post().uri("/release/{id}", id).retrieve().toBodilessEntity();
    db.update("UPDATE orders SET status='DELIVERED' WHERE id=? AND status='ON_THE_WAY'", id);
  }
}
