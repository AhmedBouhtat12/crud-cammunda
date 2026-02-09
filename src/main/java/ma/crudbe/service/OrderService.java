package ma.crudbe.service;


import ma.crudbe.dto.OrderDTO;
import ma.crudbe.dto.OrderItemDTO;
import ma.crudbe.dto.OrderStatisticsDTO;
import ma.crudbe.emu.OrderStatus;

import java.time.LocalDateTime;
import java.util.List;

public interface OrderService {

    /**
     * Create a new order and start workflow
     */
    OrderDTO createOrder(OrderDTO orderDTO);

    /**
     * Get order by ID with items
     */
    OrderDTO getOrderById(Long id);

    /**
     * Get order by order number
     */
    OrderDTO getOrderByOrderNumber(String orderNumber);

    /**
     * Get all orders
     */
    List<OrderDTO> getAllOrders();

    /**
     * Get orders by customer
     */
    List<OrderDTO> getOrdersByCustomer(Long customerId);

    /**
     * Get orders by status
     */
    List<OrderDTO> getOrdersByStatus(OrderStatus status);

    /**
     * Get orders between dates
     */
    List<OrderDTO> getOrdersBetweenDates(LocalDateTime startDate, LocalDateTime endDate);

    /**
     * Update order
     */
    OrderDTO updateOrder(Long id, OrderDTO orderDTO);

    /**
     * Update order status
     */
    void updateOrderStatus(Long orderId, OrderStatus status);

    /**
     * Update order status by process instance
     */
    void updateOrderStatusByProcessInstance(String processInstanceId, OrderStatus status);

    /**
     * Cancel order
     */
    void cancelOrder(Long id);

    /**
     * Delete order (soft delete)
     */
    void deleteOrder(Long id);

    /**
     * Add item to order
     */
    OrderDTO addItemToOrder(Long orderId, OrderItemDTO itemDTO);

    /**
     * Remove item from order
     */
    OrderDTO removeItemFromOrder(Long orderId, Long itemId);

    /**
     * Get order statistics
     */
    OrderStatisticsDTO getOrderStatistics();
}