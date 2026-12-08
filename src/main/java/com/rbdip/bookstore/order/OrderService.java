package com.rbdip.bookstore.order;

import com.rbdip.bookstore.customer.Customer;
import com.rbdip.bookstore.customer.CustomerService;
import com.rbdip.bookstore.product.Product;
import com.rbdip.bookstore.product.ProductRepository;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** ЛР1: только координирует шаги, логика вынесена в отдельные классы. */
@Service
public class OrderService {

    private final OrderRequestValidator validator;
    private final CustomerService customerService;
    private final ProductRepository productRepository;
    private final PricingCalculator pricingCalculator;
    private final OrderRepository orderRepository;
    private final OrderNotifier notifier;

    OrderService(
            OrderRequestValidator validator,
            CustomerService customerService,
            ProductRepository productRepository,
            PricingCalculator pricingCalculator,
            OrderRepository orderRepository,
            OrderNotifier notifier) {
        this.validator = validator;
        this.customerService = customerService;
        this.productRepository = productRepository;
        this.pricingCalculator = pricingCalculator;
        this.orderRepository = orderRepository;
        this.notifier = notifier;
    }

    @Transactional
    public Order createOrder(CreateOrderRequest request) {
        validator.validate(request);
        List<OrderLine> lines = request.items().stream()
                .map(item -> new OrderLine(findProduct(item.productId()), validator.validQuantity(item)))
                .toList();

        BigDecimal total = pricingCalculator.calculateOrderTotal(
                lines.stream().map(OrderLine::toLineItem).toList(), request.customerType(), request.couponCode());

        Customer customer = customerService.findOrCreate(
                request.customerFullName(), request.customerAddress(), request.customerPhone());
        Order order = new Order(customer);
        lines.forEach(line -> order.addItem(line.product(), line.quantity()));
        Order saved = orderRepository.save(order);

        notifier.orderPlaced(saved, total);
        return saved;
    }

    @Transactional(readOnly = true)
    public List<Order> listOrders() {
        return orderRepository.findAllWithCustomerAndItems();
    }

    private Product findProduct(Long productId) {
        return productRepository.findById(productId)
                .orElseThrow(() -> new IllegalArgumentException("product " + productId + " not found"));
    }

    private record OrderLine(Product product, int quantity) {

        PricingCalculator.LineItem toLineItem() {
            return new PricingCalculator.LineItem(product.getPrice(), quantity);
        }
    }
}
