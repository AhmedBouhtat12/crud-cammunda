package ma.crudbe.service.serviceimpl;


import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import ma.crudbe.domain.Customer;
import ma.crudbe.domain.Order;
import ma.crudbe.domain.OrderItem;
import ma.crudbe.dto.OrderDTO;
import ma.crudbe.dto.OrderItemDTO;
import ma.crudbe.dto.OrderStatisticsDTO;
import ma.crudbe.emu.OrderStatus;
import ma.crudbe.repository.CustomerRepository;
import ma.crudbe.repository.OrderItemRepository;
import ma.crudbe.repository.OrderRepository;
import ma.crudbe.service.OrderService;
import ma.crudbe.service.WorkflowService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class OrderServiceImpl implements OrderService {

    private final OrderRepository orderRepository;
    private final CustomerRepository customerRepository;
    private final OrderItemRepository orderItemRepository;
    private final WorkflowService workflowService;
    private final OrderMapper orderMapper;

    @Override
    public OrderDTO createOrder(OrderDTO orderDTO) {
        log.info("Creating new order for customer: {}", orderDTO.getCustomerId());

        // Validate customer exists
        Customer customer = customerRepository.findById(orderDTO.getCustomerId())
                .orElseThrow(() -> new CustomerNotFoundException(
                        "Customer not found with ID: " + orderDTO.getCustomerId()));

        // Check customer status
        if (customer.getStatus() == Customer.CustomerStatus.BLOCKED) {
            throw new InvalidOrderStateException("Cannot create order for blocked customer");
        }

        // Create order entity
        Order order = Order.builder()
                .orderNumber(generateOrderNumber())
                .customer(customer)
                .status(OrderStatus.PENDING)
                .discountAmount(orderDTO.getDiscountAmount() != null ?
                        orderDTO.getDiscountAmount() : BigDecimal.ZERO)
                .taxAmount(orderDTO.getTaxAmount() != null ?
                        orderDTO.getTaxAmount() : BigDecimal.ZERO)
                .notes(orderDTO.getNotes())
                .build();

        // Add items
        if (orderDTO.getItems() != null && !orderDTO.getItems().isEmpty()) {
            orderDTO.getItems().forEach(itemDTO -> {
                OrderItem item = OrderItem.builder()
                        .productCode(itemDTO.getProductCode())
                        .productName(itemDTO.getProductName())
                        .quantity(itemDTO.getQuantity())
                        .unitPrice(itemDTO.getUnitPrice())
                        .build();
                order.addItem(item);
            });
        }

        // Calculate totals
        order.calculateTotals();

        // Save order
        Order savedOrder = orderRepository.save(order);
        log.debug("Order saved with ID: {}", savedOrder.getId());

        // Start Camunda workflow
        try {
            String processInstanceId = workflowService.startOrderProcess(savedOrder.getId());
            savedOrder.setProcessInstanceId(processInstanceId);
            orderRepository.save(savedOrder);
            log.info("Order created successfully: {} with process instance: {}",
                    savedOrder.getOrderNumber(), processInstanceId);
        } catch (Exception e) {
            log.error("Failed to start workflow for order: {}", savedOrder.getId(), e);
            throw new RuntimeException("Failed to start order workflow", e);
        }

        return orderMapper.toDTO(savedOrder);
    }

    @Override
    @Transactional(readOnly = true)
    public OrderDTO getOrderById(Long id) {
        log.debug("Fetching order with ID: {}", id);
        Order order = orderRepository.findByIdWithItems(id)
                .orElseThrow(() -> new OrderNotFoundException("Order not found with ID: " + id));
        return orderMapper.toDTO(order);
    }

    @Override
    @Transactional(readOnly = true)
    public OrderDTO getOrderByOrderNumber(String orderNumber) {
        log.debug("Fetching order with number: {}", orderNumber);
        Order order = orderRepository.findByOrderNumber(orderNumber)
                .orElseThrow(() -> new OrderNotFoundException(
                        "Order not found with number: " + orderNumber));
        return orderMapper.toDTO(order);
    }

    @Override
    @Transactional(readOnly = true)
    public List<OrderDTO> getAllOrders() {
        log.debug("Fetching all orders");
        return orderRepository.findAll().stream()
                .map(orderMapper::toDTO)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<OrderDTO> getOrdersByCustomer(Long customerId) {
        log.debug("Fetching orders for customer: {}", customerId);

        // Validate customer exists
        if (!customerRepository.existsById(customerId)) {
            throw new CustomerNotFoundException("Customer not found with ID: " + customerId);
        }

        return orderRepository.findByCustomerId(customerId).stream()
                .map(orderMapper::toDTO)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<OrderDTO> getOrdersByStatus(OrderStatus status) {
        log.debug("Fetching orders with status: {}", status);
        return orderRepository.findByStatus(status).stream()
                .map(orderMapper::toDTO)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<OrderDTO> getOrdersBetweenDates(LocalDateTime startDate, LocalDateTime endDate) {
        log.debug("Fetching orders between {} and {}", startDate, endDate);
        return orderRepository.findOrdersBetweenDates(startDate, endDate).stream()
                .map(orderMapper::toDTO)
                .collect(Collectors.toList());
    }

    @Override
    public OrderDTO updateOrder(Long id, OrderDTO orderDTO) {
        log.info("Updating order with ID: {}", id);

        Order order = orderRepository.findById(id)
                .orElseThrow(() -> new OrderNotFoundException("Order not found with ID: " + id));

        // Only allow updates for certain statuses
        if (order.getStatus() == OrderStatus.DELIVERED ||
                order.getStatus() == OrderStatus.CANCELLED) {
            throw new InvalidOrderStateException(
                    "Cannot update order in " + order.getStatus() + " status");
        }

        // Update allowed fields
        if (orderDTO.getNotes() != null) {
            order.setNotes(orderDTO.getNotes());
        }

        if (orderDTO.getDiscountAmount() != null) {
            order.setDiscountAmount(orderDTO.getDiscountAmount());
            order.calculateTotals();
        }

        if (orderDTO.getTaxAmount() != null) {
            order.setTaxAmount(orderDTO.getTaxAmount());
            order.calculateTotals();
        }

        Order updatedOrder = orderRepository.save(order);
        log.info("Order updated successfully: {}", id);

        return orderMapper.toDTO(updatedOrder);
    }

    @Override
    public void updateOrderStatus(Long orderId, OrderStatus status) {
        log.info("Updating status for order {} to {}", orderId, status);

        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new OrderNotFoundException("Order not found with ID: " + orderId));

        OrderStatus previousStatus = order.getStatus();
        order.setStatus(status);

        // Set completion date for final statuses
        if (status == OrderStatus.DELIVERED || status == OrderStatus.CANCELLED) {
            order.setCompletedAt(LocalDateTime.now());
        }

        orderRepository.save(order);
        log.info("Order {} status updated from {} to {}",
                order.getOrderNumber(), previousStatus, status);
    }

    @Override
    public void updateOrderStatusByProcessInstance(String processInstanceId, OrderStatus status) {
        log.info("Updating status for process {} to {}", processInstanceId, status);

        Order order = orderRepository.findByProcessInstanceId(processInstanceId)
                .orElseThrow(() -> new OrderNotFoundException(
                        "Order not found with process instance: " + processInstanceId));

        updateOrderStatus(order.getId(), status);
    }

    @Override
    public void cancelOrder(Long id) {
        log.info("Cancelling order with ID: {}", id);

        Order order = orderRepository.findById(id)
                .orElseThrow(() -> new OrderNotFoundException("Order not found with ID: " + id));

        // Cannot cancel already delivered orders
        if (order.getStatus() == OrderStatus.DELIVERED) {
            throw new InvalidOrderStateException("Cannot cancel delivered order");
        }

        // Cannot cancel already cancelled orders
        if (order.getStatus() == OrderStatus.CANCELLED) {
            throw new InvalidOrderStateException("Order is already cancelled");
        }

        // Update order status
        order.setStatus(OrderStatus.CANCELLED);
        order.setCompletedAt(LocalDateTime.now());
        orderRepository.save(order);

        // Cancel workflow if exists
        if (order.getProcessInstanceId() != null) {
            try {
                if (workflowService.isProcessActive(order.getProcessInstanceId())) {
                    workflowService.cancelProcess(order.getProcessInstanceId());
                    log.info("Workflow cancelled for order: {}", order.getOrderNumber());
                }
            } catch (Exception e) {
                log.error("Failed to cancel workflow for order: {}", id, e);
            }
        }

        log.info("Order cancelled successfully: {}", order.getOrderNumber());
    }

    @Override
    public void deleteOrder(Long id) {
        log.info("Deleting order with ID: {}", id);

        Order order = orderRepository.findById(id)
                .orElseThrow(() -> new OrderNotFoundException("Order not found with ID: " + id));

        // Only allow deletion of pending or cancelled orders
        if (order.getStatus() != OrderStatus.PENDING &&
                order.getStatus() != OrderStatus.CANCELLED) {
            throw new InvalidOrderStateException(
                    "Can only delete orders in PENDING or CANCELLED status");
        }

        orderRepository.delete(order);
        log.info("Order deleted successfully: {}", id);
    }

    @Override
    public OrderDTO addItemToOrder(Long orderId, OrderItemDTO itemDTO) {
        log.info("Adding item to order: {}", orderId);

        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new OrderNotFoundException("Order not found with ID: " + orderId));

        // Only allow adding items to pending orders
        if (order.getStatus() != OrderStatus.PENDING) {
            throw new InvalidOrderStateException(
                    "Can only add items to orders in PENDING status");
        }

        OrderItem item = OrderItem.builder()
                .productCode(itemDTO.getProductCode())
                .productName(itemDTO.getProductName())
                .quantity(itemDTO.getQuantity())
                .unitPrice(itemDTO.getUnitPrice())
                .build();

        order.addItem(item);
        order.calculateTotals();

        Order updatedOrder = orderRepository.save(order);
        log.info("Item added to order: {}", orderId);

        return orderMapper.toDTO(updatedOrder);
    }

    @Override
    public OrderDTO removeItemFromOrder(Long orderId, Long itemId) {
        log.info("Removing item {} from order: {}", itemId, orderId);

        Order order = orderRepository.findByIdWithItems(orderId)
                .orElseThrow(() -> new OrderNotFoundException("Order not found with ID: " + orderId));

        // Only allow removing items from pending orders
        if (order.getStatus() != OrderStatus.PENDING) {
            throw new InvalidOrderStateException(
                    "Can only remove items from orders in PENDING status");
        }

        OrderItem item = order.getItems().stream()
                .filter(i -> i.getId().equals(itemId))
                .findFirst()
                .orElseThrow(() -> new RuntimeException("Item not found with ID: " + itemId));

        order.removeItem(item);
        order.calculateTotals();

        Order updatedOrder = orderRepository.save(order);
        orderItemRepository.delete(item);

        log.info("Item removed from order: {}", orderId);

        return orderMapper.toDTO(updatedOrder);
    }

    @Override
    @Transactional(readOnly = true)
    public OrderStatisticsDTO getOrderStatistics() {
        log.debug("Calculating order statistics");

        List<Order> allOrders = orderRepository.findAll();

        long totalOrders = allOrders.size();
        long pendingOrders = allOrders.stream()
                .filter(o -> o.getStatus() == OrderStatus.PENDING)
                .count();
        long completedOrders = allOrders.stream()
                .filter(o -> o.getStatus() == OrderStatus.DELIVERED)
                .count();
        long cancelledOrders = allOrders.stream()
                .filter(o -> o.getStatus() == OrderStatus.CANCELLED)
                .count();

        BigDecimal totalRevenue = allOrders.stream()
                .filter(o -> o.getStatus() == OrderStatus.DELIVERED)
                .map(Order::getFinalAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return OrderStatisticsDTO.builder()
                .totalOrders(totalOrders)
                .pendingOrders(pendingOrders)
                .completedOrders(completedOrders)
                .cancelledOrders(cancelledOrders)
                .totalRevenue(totalRevenue)
                .build();
    }

    private String generateOrderNumber() {
        return "ORD-" + System.currentTimeMillis() + "-" +
                UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    }
}