package ma.crudbe.dto;

import jakarta.validation.constraints.*;
import lombok.Data;
import ma.crudbe.emu.CustomerStatus;

import java.time.LocalDateTime;
import java.util.List;

@Data
public class CustomerDTO {

    private Long id;

    @NotBlank(message = "First name is required")
    @Size(min = 2, max = 50, message = "First name must be between 2 and 50 characters")
    private String firstName;

    @NotBlank(message = "Last name is required")
    @Size(min = 2, max = 50, message = "Last name must be between 2 and 50 characters")
    private String lastName;

    @NotBlank(message = "Email is required")
    @Email(message = "Email should be valid")
    private String email;

    @Pattern(regexp = "^[+]?[0-9]{10,15}$", message = "Phone number should be valid")
    private String phone;

    @Size(max = 500, message = "Address must not exceed 500 characters")
    private String address;

    private CustomerStatus status;

    private List<OrderDTO> orders;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
