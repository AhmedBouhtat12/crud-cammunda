package ma.crudbe.service.serviceimpl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import ma.crudbe.domain.Customer;
import ma.crudbe.dto.CustomerDTO;
import ma.crudbe.emu.CustomerStatus;
import ma.crudbe.repository.CustomerRepository;
import ma.crudbe.service.CustomerService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class CustomerServiceImpl implements CustomerService {

    private final CustomerRepository customerRepository;
    private final CustomerMapper customerMapper;

    @Override
    public CustomerDTO createCustomer(CustomerDTO customerDTO) {
        log.info("Creating new customer with email: {}", customerDTO.getEmail());

        // Check if email already exists
        if (customerRepository.existsByEmail(customerDTO.getEmail())) {
            throw new DuplicateEmailException(
                    "Customer already exists with email: " + customerDTO.getEmail());
        }

        Customer customer = customerMapper.toEntity(customerDTO);

        if (customer.getStatus() == null) {
            customer.setStatus(CustomerStatus.ACTIVE);
        }

        Customer savedCustomer = customerRepository.save(customer);
        log.info("Customer created successfully with ID: {}", savedCustomer.getId());

        return customerMapper.toDTO(savedCustomer);
    }

    @Override
    @Transactional(readOnly = true)
    public CustomerDTO getCustomerById(Long id) {
        log.debug("Fetching customer with ID: {}", id);
        Customer customer = customerRepository.findById(id)
                .orElseThrow(() -> new CustomerNotFoundException(
                        "Customer not found with ID: " + id));
        return customerMapper.toDTO(customer);
    }

    @Override
    @Transactional(readOnly = true)
    public CustomerDTO getCustomerByEmail(String email) {
        log.debug("Fetching customer with email: {}", email);
        Customer customer = customerRepository.findByEmail(email)
                .orElseThrow(() -> new CustomerNotFoundException(
                        "Customer not found with email: " + email));
        return customerMapper.toDTO(customer);
    }

    @Override
    @Transactional(readOnly = true)
    public List<CustomerDTO> getAllCustomers() {
        log.debug("Fetching all customers");
        return customerRepository.findAll().stream()
                .map(customerMapper::toDTO)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<CustomerDTO> getCustomersByStatus(CustomerStatus status) {
        log.debug("Fetching customers with status: {}", status);
        return customerRepository.findAll().stream()
                .filter(c -> c.getStatus() == status)
                .map(customerMapper::toDTO)
                .collect(Collectors.toList());
    }

    @Override
    public CustomerDTO updateCustomer(Long id, CustomerDTO customerDTO) {
        log.info("Updating customer with ID: {}", id);

        Customer customer = customerRepository.findById(id)
                .orElseThrow(() -> new CustomerNotFoundException(
                        "Customer not found with ID: " + id));

        // Check email uniqueness if changed
        if (!customer.getEmail().equals(customerDTO.getEmail()) &&
                customerRepository.existsByEmail(customerDTO.getEmail())) {
            throw new DuplicateEmailException(
                    "Email already in use: " + customerDTO.getEmail());
        }

        // Update fields
        customer.setFirstName(customerDTO.getFirstName());
        customer.setLastName(customerDTO.getLastName());
        customer.setEmail(customerDTO.getEmail());
        customer.setPhone(customerDTO.getPhone());
        customer.setAddress(customerDTO.getAddress());

        Customer updatedCustomer = customerRepository.save(customer);
        log.info("Customer updated successfully: {}", id);

        return customerMapper.toDTO(updatedCustomer);
    }

    @Override
    public void updateCustomerStatus(Long id, CustomerStatus status) {
        log.info("Updating status for customer {} to {}", id, status);

        Customer customer = customerRepository.findById(id)
                .orElseThrow(() -> new CustomerNotFoundException(
                        "Customer not found with ID: " + id));

        CustomerStatus previousStatus = customer.getStatus();
        customer.setStatus(status);
        customerRepository.save(customer);

        log.info("Customer {} status updated from {} to {}",
                id, previousStatus, status);
    }

    @Override
    public void deleteCustomer(Long id) {
        log.info("Deleting customer with ID: {}", id);

        Customer customer = customerRepository.findById(id)
                .orElseThrow(() -> new CustomerNotFoundException(
                        "Customer not found with ID: " + id));

        // Check if customer has orders
        if (!customer.getOrders().isEmpty()) {
            throw new RuntimeException(
                    "Cannot delete customer with existing orders. " +
                            "Please cancel or complete all orders first.");
        }

        customerRepository.delete(customer);
        log.info("Customer deleted successfully: {}", id);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean existsByEmail(String email) {
        return customerRepository.existsByEmail(email);
    }

    @Override
    @Transactional(readOnly = true)
    public CustomerDTO getCustomerWithOrders(Long id) {
        log.debug("Fetching customer with orders for ID: {}", id);
        Customer customer = customerRepository.findById(id)
                .orElseThrow(() -> new CustomerNotFoundException(
                        "Customer not found with ID: " + id));
        return customerMapper.toDTOWithOrders(customer);
    }
}
