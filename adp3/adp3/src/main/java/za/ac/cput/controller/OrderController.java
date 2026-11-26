package za.ac.cput.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;
import za.ac.cput.domain.Book;
import za.ac.cput.domain.Order;
import za.ac.cput.domain.OrderItem;
import za.ac.cput.domain.User;
import za.ac.cput.repository.IBookRepository;
import za.ac.cput.repository.IOrderRepository;
import za.ac.cput.repository.IUserRepository;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/orders")
public class OrderController {

    @Autowired
    private IOrderRepository orderRepository;

    @Autowired
    private IUserRepository userRepository;

    @Autowired
    private IBookRepository bookRepository;

    private static final Logger logger = LoggerFactory.getLogger(OrderController.class);

        @GetMapping("")
        @PreAuthorize("hasRole('ADMIN')")
        public ResponseEntity<List<Order>> getAllOrders() {
            List<Order> orders = orderRepository.findAll();
            return ResponseEntity.ok(orders);
        }

    @PostMapping("/create")
    @Transactional
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<?> createOrder(@RequestBody Order order, @RequestParam Long userId) {
        // Fetch the user from the database
        User user = null;
        if (userId != null) {
            user = userRepository.findById(userId).orElse(null);
        }
        if (user == null) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("User not found for id: " + userId);
        }

        // Validate items list
        if (order.getItems() == null || order.getItems().isEmpty()) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Order must contain at least one item");
        }

        // Iterate items, attach managed Book entities, check/decrement stock
        for (OrderItem item : order.getItems()) {
            if (item == null || item.getBook() == null) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Invalid order item or book reference");
            }
            Long bookId = item.getBook().getBookId();
            Book book = bookRepository.findById(bookId).orElse(null);
            if (book == null) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Book not found: " + bookId);
            }
            if (item.getQuantity() <= 0) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Item quantity must be positive");
            }
            if (book.getQuantity() < item.getQuantity()) {
                return ResponseEntity.status(HttpStatus.CONFLICT).body("Insufficient stock for book: " + book.getTitle());
            }

            // decrement stock and save book
            book.setQuantity(book.getQuantity() - item.getQuantity());
            bookRepository.save(book);

            // replace the item's book reference with the managed entity (important for JPA to persist relationships)
            item.setBook(book);
            // ensure the item references the parent order
            item.setOrder(order);
        }

        order.setUser(user);
        if (order.getCreatedAt() == null) {
            order.setCreatedAt(java.time.LocalDateTime.now());
        }
        // Recalculate total on the order entity before saving
        order.calculateTotal();

        // Ensure payment is linked and saved
        if (order.getPayment() != null) {
            order.getPayment().setOrder(order);
        }

        Order saved = orderRepository.save(order);
        return ResponseEntity.ok(saved);
    }

    @GetMapping("/{orderId}")
        @PreAuthorize("isAuthenticated()")
        public ResponseEntity<?> getOrder(@PathVariable Long orderId) {
            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            String email = auth.getName();
            Order order = orderRepository.findById(orderId).orElse(null);
            if (order == null) return ResponseEntity.notFound().build();
            // Only allow owner or admin
            if (order.getUser() != null && (order.getUser().getContact().getEmail().equals(email) || auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN")))) {
                return ResponseEntity.ok(order);
            }
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body("Access denied");
        }
    

    @GetMapping("/customer/{customerId}")
        @PreAuthorize("isAuthenticated()")
        public ResponseEntity<?> getOrdersByCustomerId(@PathVariable Long customerId) {
            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            User user = userRepository.findById(customerId).orElse(null);
            if (user == null) return ResponseEntity.notFound().build();
            String email = auth.getName();
            if (user.getContact().getEmail().equals(email) || auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"))) {
                List<Order> orders = orderRepository.findByUser_UserId(customerId);
                return ResponseEntity.ok(orders);
            }
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body("Access denied");
        }
    

    @GetMapping("/status/{status}")
        @PreAuthorize("hasRole('ADMIN')")
        public List<Order> getOrdersByStatus(@PathVariable String status) {
            return orderRepository.findByStatus(status);
        }
    

    @PutMapping("/update")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> updateOrder(@RequestBody Map<String, Object> payload) {
        Long orderId = null;
        Object idObj = payload.get("orderId");
        if (idObj instanceof Integer) {
            orderId = ((Integer) idObj).longValue();
        } else if (idObj instanceof Long) {
            orderId = (Long) idObj;
        }
        String status = (String) payload.get("status");
        if (orderId == null || status == null) {
            return ResponseEntity.badRequest().body("Missing orderId or status");
        }
        Order order = orderRepository.findById(orderId).orElse(null);
        if (order == null) return ResponseEntity.notFound().build();
    order.updateStatus(status);
        Order saved = orderRepository.save(order);
        return ResponseEntity.ok(saved);
    }
    

    @DeleteMapping("/delete/{orderId}")
        @PreAuthorize("hasRole('ADMIN')")
        public boolean deleteOrder(@PathVariable Long orderId) {
            if (orderRepository.existsById(orderId)) {
                orderRepository.deleteById(orderId);
                return true;
            }
            return false;
    }

    @PutMapping("/cancel/{orderId}")
        @Transactional
        @PreAuthorize("isAuthenticated()")
        public ResponseEntity<?> cancelOrder(@PathVariable Long orderId) {
            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            String email = auth.getName();
            return orderRepository.findById(orderId)
                    .map(order -> {
                        if (order.getUser() != null && (order.getUser().getContact().getEmail().equals(email) || auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN")))) {
                            if ("cancelled".equalsIgnoreCase(order.getStatus())) {
                                return ResponseEntity.badRequest().body("Order already cancelled");
                            }
                            // Put the books back in stock
                            if (order.getItems() != null) {
                                for (OrderItem item : order.getItems()) {
                                    Book book = item.getBook();
                                    if (book != null) {
                                        book.setQuantity(book.getQuantity() + item.getQuantity());
                                        bookRepository.save(book);
                                    }
                                }
                            }
                            order.updateStatus("cancelled");
                            Order saved = orderRepository.save(order);
                            logger.info("Order {} cancelled", orderId);
                            return ResponseEntity.ok(saved);
                        }
                        return ResponseEntity.status(HttpStatus.FORBIDDEN).body("Access denied");
                    })
                    .orElse(ResponseEntity.status(HttpStatus.NOT_FOUND).body("Order not found"));
    }
}
