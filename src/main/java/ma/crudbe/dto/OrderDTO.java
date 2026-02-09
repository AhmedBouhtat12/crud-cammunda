package ma.crudbe.dto;


import jakarta.validation.Valid;
import lombok.Data;
import ma.crudbe.emu.OrderStatus;
import org.antlr.v4.runtime.misc.NotNull;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
public class OrderDTO {

    private Long id;

    private String orderNumber;

    @NotNull(message = "Customer ID is required")
    private Long customerId;

    @NotEmpty(message = "Order must contain at least one item")
    @Valid
    private List<OrderItemDTO> items;

    private OrderStatus status;

    private BigDecimal totalAmount;

    private BigDecimal discountAmount;

    private BigDecimal taxAmount;

    private BigDecimal finalAmount;

    @Size(max = 1000, message = "Notes must not exceed 1000 characters")
    private String notes;

    private String processInstanceId;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}